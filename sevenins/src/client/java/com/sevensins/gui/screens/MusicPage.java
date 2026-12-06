package com.sevensins.gui.screens;

import com.mojang.blaze3d.platform.InputConstants;
import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import com.sevensins.gui.components.*;
import com.sevensins.music.AlbumArt;
import com.sevensins.music.lyrics.LyricsManager;
import com.sevensins.music.spotify.ListItem;
import com.sevensins.music.spotify.PlaybackState;
import com.sevensins.music.spotify.SpotifyAuth;
import com.sevensins.music.spotify.SpotifyManager;
import com.sevensins.music.spotify.Track;
import com.sevensins.utils.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.awt.Desktop;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/** Halaman MUSIC: Now Playing, kontrol, playlist/queue/recent/favorit, search, lirik, visualizer ambient. */
public final class MusicPage implements Page {
	private static final int LX = 303, LY = 73, LW = 147, LH = 109, ROW_Y = 91, ROW_H = 18, ROWS = 5;

	private enum Tab {
		QUEUE("Queue"), RECENT("Recent"), LISTS("Lists"), FAVS("Favs");
		final String label;
		Tab(String l) { label = l; }
	}

	private final SpotifyManager sm = SpotifyManager.get();
	private final LyricsManager lyrics = LyricsManager.get();
	private final SevenSinsConfig cfg = SevenSinsConfig.get();
	private final Font font = Minecraft.getInstance().font;

	// halaman "belum terhubung"
	private final GlassTextField clientId = new GlassTextField(164, 142, 232, 16, "Spotify Client ID");
	private final GlassButton connectBtn, dashBtn, copyBtn;
	// halaman player
	private final GlassTextField search = new GlassTextField(299, 43, 126, 17, "Search songs, artists...");
	private final IconButton shuffle, prev, play, next, repeat, heart;
	private final GlassSlider progress = new GlassSlider(189, 117, 103, 10, 0);
	private final GlassSlider volume = new GlassSlider(58, 233, 64, 10, 0.5f);
	private final GlassToggle lyricsToggle;
	private final List<Widget> playerWidgets = new ArrayList<>();

	private Tab tab = Tab.QUEUE;
	private boolean inPlaylist, showSearch, wasConnected;
	private String openListName = "";
	private int scroll;
	private String lastLine = "";
	private float lineAnim, energy, time;

	public MusicPage() {
		search.showSearchIcon = true;
		search.onSubmit = q -> { if (!q.isEmpty()) { showSearch = true; scroll = 0; sm.search(q); } };
		clientId.text = cfg.spotifyClientId;
		clientId.maxLen = 64;
		clientId.onSubmit = id -> sm.connect(id);
		connectBtn = new GlassButton(164, 164, 112, 18, "Connect Spotify", true, () -> sm.connect(clientId.text));
		dashBtn = new GlassButton(284, 164, 112, 18, "Open Dashboard", false,
			() -> {
                try {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().browse(
                            URI.create("https://developer.spotify.com/dashboard")
                        );
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
		copyBtn = new GlassButton(164, 186, 232, 16, "Copy Redirect URI", false,
			() -> Minecraft.getInstance().keyboardHandler.setClipboard(redirectUri()));

		shuffle = new IconButton(191, 155, 8, Icons::shuffle, sm::toggleShuffle);
		shuffle.active = () -> sm.state().shuffle();
		prev = new IconButton(213, 155, 8, Icons::prev, sm::previous);
		play = new IconButton(240, 155, 13, Icons::play, sm::togglePlay);
		next = new IconButton(266, 155, 8, Icons::next, sm::next);
		repeat = new IconButton(289, 155, 8, Icons::repeat, sm::cycleRepeat);
		repeat.active = () -> !sm.state().repeat().equals("off");
		heart = new IconButton(168, 134, 6, Icons::heart, () -> sm.toggleFavorite(sm.state().track()));
		heart.active = () -> sm.isFavorite(sm.state().track());

		progress.onCommit = v -> {
			Track t = sm.state().track();
			if (t != null) sm.seek((long) (v * t.durationMs()));
		};
		volume.onChange = v -> sm.setVolume(Math.round(v * 100));
		lyricsToggle = new GlassToggle(424, 191, cfg.lyricsEnabled, v -> { cfg.lyricsEnabled = v; SevenSinsConfig.save(); });

		playerWidgets.addAll(List.of(search, shuffle, prev, play, next, repeat, heart, progress, volume, lyricsToggle));
	}

	private String redirectUri() { return "http://127.0.0.1:" + cfg.redirectPort + "/callback"; }

	private void loadAll() { sm.loadQueue(); sm.loadPlaylists(); sm.loadRecent(); }

	// ------------------------------------------------------------------ render
	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		boolean connected = sm.isConnected();
		if (connected && !wasConnected) loadAll();
		wasConnected = connected;
		time += dt;
		if (!connected) { renderConnect(g, mx, my, dt); return; }
		renderPlayer(g, mx, my, dt);
	}

	private void renderConnect(GuiGraphics g, int mx, int my, float dt) {
		header(g, "Music Player", "Connect your Spotify account to get started");
		Glass.panel(g, 150, 76, 260, 142, 12, 0.9f);
		Glass.text(g, "Connect Spotify", 164, 86, Glass.WHITE, 1.4f);
		String body = "Create a free app at developer.spotify.com/dashboard, add the Redirect URI below, paste its Client ID and press Connect. Playback control needs Spotify Premium and Spotify open on a device.";
		List<FormattedCharSequence> ls = font.split(Component.literal(body), (int) (232 / 0.8f));
		for (int i = 0; i < Math.min(4, ls.size()); i++) seq(g, ls.get(i), 164, 102 + i * 7.5f, Glass.a(0xFFFFFF, 0.85f), 0.8f);
		Glass.text(g, redirectUri(), 164, 132, Glass.a(Theme.current().accent, 1f), 0.85f);
		clientId.render(g, mx, my, dt);
		SpotifyAuth.Status st = sm.authStatus();
		connectBtn.enabled = st != SpotifyAuth.Status.WAITING_BROWSER && st != SpotifyAuth.Status.EXCHANGING;
		connectBtn.render(g, mx, my, dt);
		dashBtn.render(g, mx, my, dt);
		copyBtn.render(g, mx, my, dt);
		String status = switch (st) {
			case WAITING_BROWSER -> "Waiting for you to approve in the browser...";
			case EXCHANGING -> "Finishing login...";
			case ERROR -> sm.authError();
			default -> "Not connected";
		};
		int col = st == SpotifyAuth.Status.ERROR ? Glass.a(0xFFB0B0, 1f) : Glass.a(0xFFFFFF, 0.75f);
		Glass.text(g, Fmt.fit(font, status, 232 / 0.8f), 164, 207, col, 0.8f);
	}

	private void header(GuiGraphics g, String title, String sub) {
		g.pose().pushMatrix();
		g.pose().translate(120, 47);
		g.pose().scale(1.6f, 1.6f);
		Icons.note(g, 0, 0, 10, Glass.WHITE);
		g.pose().popMatrix();
		Glass.text(g, title, 138, 41, Glass.WHITE, 1.5f);
		Glass.text(g, sub, 138, 56, Glass.a(0xFFFFFF, 0.75f), 0.85f);
		Glass.rect(g, 110, 67, 340, 1, Glass.a(0xFFFFFF, 0.15f));
	}

	private void renderPlayer(GuiGraphics g, int mx, int my, float dt) {
		Theme th = Theme.current();
		PlaybackState st = sm.state();
		Track t = st.track();

		header(g, "Music Player", "Listen to your favorite music with Spotify");
		search.render(g, mx, my, dt);

		// --- album art ---
		Glass.panel(g, 109, 73, 70, 70, 8, 0.5f);
		Identifier tex = AlbumArt.texture();
		if (tex != null) {
			try {
				g.blit(RenderPipelines.GUI_TEXTURED, tex, 110, 74, 0f, 0f, 68, 68, AlbumArt.SIZE, AlbumArt.SIZE, AlbumArt.SIZE, AlbumArt.SIZE);
			} catch (Exception ignored) {}
		} else {
			Glass.roundedGradient(g, 110, 74, 68, 68, 8, Glass.a(th.light, 0.5f), Glass.a(th.deep, 0.5f));
			Icons.note(g, 144, 108, 10, Glass.a(0xFFFFFF, 0.8f));
		}
		Glass.roundedRing(g, 109, 73, 70, 70, 8, Glass.a(0xFFFFFF, 0.6f));
		heart.render(g, mx, my, dt);

		// --- judul / artis ---
		String title, artist;
		if (t != null) { title = t.name(); artist = t.artists(); }
		else if (!st.hasDevice()) { title = "Nothing playing"; artist = "Open Spotify and press play"; }
		else { title = "Nothing playing"; artist = ""; }
		Glass.text(g, Fmt.fit(font, title, 108 / 1.5f), 189, 82, Glass.WHITE, 1.5f);
		Glass.text(g, Fmt.fit(font, artist, 108), 189, 98, Glass.a(0xFFFFFF, 0.8f), 1f);

		// --- progress ---
		long dur = t == null ? 0 : t.durationMs();
		if (!progress.dragging && dur > 0) progress.value = Math.min(1f, st.progressNow() / (float) dur);
		progress.render(g, mx, my, dt);
		long shown = progress.dragging ? (long) (progress.value * dur) : st.progressNow();
		Glass.text(g, Fmt.time(shown), 189, 129, Glass.a(0xFFFFFF, 0.85f), 0.85f);
		Glass.textRight(g, Fmt.time(dur), 292, 129, Glass.a(0xFFFFFF, 0.85f), 0.85f);

		// --- kontrol ---
		play.icon = st.playing() ? Icons::pause : Icons::play;
		for (IconButton b : new IconButton[]{shuffle, prev, play, next, repeat}) b.render(g, mx, my, dt);
		if (st.repeat().equals("track")) Glass.text(g, "1", 293, 157, Glass.WHITE, 0.8f);

		// --- panel playlist ---
		renderList(g, mx, my, dt);

		// --- visualizer + lirik ---
		renderVisualizer(g, st, dt);

		// --- volume + toast ---
		Icons.speaker(g, 45, 238, 8, Glass.WHITE);
		if (!volume.dragging) volume.value = st.volume() / 100f;
		volume.render(g, mx, my, dt);
		String msg = sm.message();
		if (!msg.isEmpty()) Glass.text(g, Fmt.fit(font, msg, 240 / 0.85f), 135, 235, Glass.a(0xFFE9A0, 1f), 0.85f);
		else if (!st.device().isEmpty()) Glass.text(g, Fmt.fit(font, "on " + st.device(), 240 / 0.85f), 135, 235, Glass.a(0xFFFFFF, 0.6f), 0.85f);
	}

	private List<ListItem> items() {
		if (showSearch) return sm.searchResults();
		return switch (tab) {
			case QUEUE -> sm.queue();
			case RECENT -> sm.recent();
			case LISTS -> inPlaylist ? sm.playlistTracks() : sm.playlists();
			case FAVS -> sm.favorites();
		};
	}

	private void renderList(GuiGraphics g, int mx, int my, float dt) {
		Theme th = Theme.current();
		Track cur = sm.state().track();
		Glass.panel(g, LX, LY, LW, LH, 10, 0.8f);

		if (showSearch || inPlaylist) {
			boolean hov = mx >= LX + 6 && mx < LX + 40 && my >= LY + 4 && my < LY + 16;
			Glass.pill(g, LX + 6, LY + 4, 34, 12, Glass.a(0xFFFFFF, hov ? 0.28f : 0.14f), Glass.a(0xFFFFFF, 0.4f));
			Glass.textCenter(g, "< Back", LX + 23, LY + 6, Glass.WHITE, 0.85f);
			Glass.text(g, Fmt.fit(font, showSearch ? "Results" : openListName, 95 / 0.9f), LX + 46, LY + 6, Glass.WHITE, 0.9f);
		} else {
			for (Tab tb : Tab.values()) {
				int tx = LX + 6 + tb.ordinal() * 35;
				boolean sel = tb == tab, hov = mx >= tx && mx < tx + 33 && my >= LY + 4 && my < LY + 16;
				if (sel || hov) Glass.pill(g, tx, LY + 4, 33, 12, Glass.a(sel ? th.accent : 0xFFFFFF, sel ? 0.55f : 0.16f), Glass.a(0xFFFFFF, sel ? 0.7f : 0.3f));
				Glass.textCenter(g, tb.label, tx + 16.5f, LY + 6, Glass.WHITE, 0.85f);
			}
		}
		Glass.rect(g, LX + 6, LY + 18, LW - 12, 1, Glass.a(0xFFFFFF, 0.14f));

		List<ListItem> items = items();
		int maxScroll = Math.max(0, items.size() - ROWS);
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		if (items.isEmpty()) {
			String m = sm.isLoading() ? "Loading..." : (showSearch ? "No results" : switch (tab) {
				case QUEUE -> "Queue is empty";
				case RECENT -> "No recent tracks";
				case LISTS -> "No playlists";
				case FAVS -> "Tap the heart to add favorites";
			});
			Glass.textCenter(g, m, LX + LW / 2f, ROW_Y + 30, Glass.a(0xFFFFFF, 0.7f), 0.9f);
			return;
		}
		for (int i = 0; i < ROWS && scroll + i < items.size(); i++) {
			ListItem it = items.get(scroll + i);
			int ry = ROW_Y + i * ROW_H;
			boolean hov = mx >= LX + 4 && mx < LX + LW - 8 && my >= ry && my < ry + ROW_H - 1;
			boolean isCur = cur != null && it.kind() == ListItem.Kind.TRACK && it.uri().equals(cur.uri());
			if (isCur || hov) Glass.roundedFill(g, LX + 4, ry, LW - 12, ROW_H - 1, 6, Glass.a(isCur ? th.accent : 0xFFFFFF, isCur ? 0.55f : 0.16f));
			int textW = LW - 12 - 8 - (it.durationMs() > 0 ? 28 : 6);
			if (isCur) Icons.play(g, LX + 11, ry + 8, 6, Glass.WHITE);
			int tx = LX + (isCur ? 18 : 10);
			Glass.text(g, Fmt.fit(font, it.title(), (textW - (isCur ? 8 : 0))), tx, ry + 1, Glass.WHITE, 1f);
			Glass.text(g, Fmt.fit(font, it.subtitle(), (textW - (isCur ? 8 : 0)) / 0.75f), tx, ry + 10.5f, Glass.a(0xFFFFFF, 0.7f), 0.75f);
			if (it.durationMs() > 0) Glass.textRight(g, Fmt.time(it.durationMs()), LX + LW - 12, ry + 5, Glass.WHITE, 0.85f);
		}
		if (maxScroll > 0) {
			int trackH = ROWS * ROW_H - 4;
			int thumbH = Math.max(10, trackH * ROWS / items.size());
			int thumbY = ROW_Y + 2 + (trackH - thumbH) * scroll / maxScroll;
			Glass.roundedFill(g, LX + LW - 6, thumbY, 2, thumbH, 1, Glass.a(0xFFFFFF, 0.6f));
		}
	}

	/**
	 * Visualizer ini AMBIENT: animasi yang bereaksi pada status play/pause, BUKAN analisis audio nyata.
	 * Spotify tidak mengizinkan akses ke stream audio dan endpoint audio-analysis sudah dicabut untuk app baru.
	 */
	private void renderVisualizer(GuiGraphics g, PlaybackState st, float dt) {
		Theme th = Theme.current();
		Glass.panel(g, 109, 187, 341, 38, 10, 0.8f);
		// planet
		Glass.disc(g, 128, 206, 8, Glass.a(th.accent, 0.55f));
		Glass.circle(g, 128, 206, 8, Glass.a(0xFFFFFF, 0.7f));
		for (double a = 0; a < Math.PI * 2; a += 0.09) {
			double x = Math.cos(a) * 15, y = Math.sin(a) * 4.5;
			int px = (int) Math.round(128 + x * 0.87 + y * 0.5), py = (int) Math.round(206 - x * 0.5 + y * 0.87);
			Glass.px(g, px, py, Glass.a(0xFFFFFF, 0.8f));
		}
		// bar
		float target = st.playing() ? 1f : 0.07f;
		energy += (target - energy) * Math.min(1f, dt * 4f);
		int n = 50;
		for (int i = 0; i < n; i++) {
			double wave = Math.sin(time * 3.1 + i * 0.55) * 0.6 + Math.sin(time * 5.7 + i * 1.37) * 0.4;
			float env = 0.35f + 0.65f * (float) Math.sin(Math.PI * (i + 0.5) / n);
			int h = 2 + Math.round(26f * (0.5f + 0.5f * (float) wave) * env * energy);
			int bx = 152 + i * 4;
			Glass.roundedFill(g, bx, 219 - h, 3, h, 1, Glass.lerp(Glass.a(th.accent, 0.9f), Glass.WHITE, h / 28f));
		}
		// lirik
		Glass.rect(g, 360, 192, 1, 28, Glass.a(0xFFFFFF, 0.2f));
		Glass.text(g, "Lyrics", 368, 192, Glass.WHITE, 1f);
		lyricsToggle.render(g, 0, 0, dt);
		String line = lyricText(st);
		if (!line.equals(lastLine)) { lastLine = line; lineAnim = 1f; }
		lineAnim = cfg.animations ? Math.max(0, lineAnim - dt * 5f) : 0;
		List<FormattedCharSequence> ls = font.split(Component.literal(line), (int) (80 / 0.85f));
		for (int i = 0; i < Math.min(2, ls.size()); i++)
			seq(g, ls.get(i), 368, 206 + i * 8 + lineAnim * 5f, Glass.a(0xFFFFFF, 0.4f + 0.6f * (1 - lineAnim)), 0.85f);
	}

	private String lyricText(PlaybackState st) {
		if (!cfg.lyricsEnabled) return "Lyrics are off";
		if (st.track() == null) return "Play a song to see lyrics";
		return switch (lyrics.status()) {
			case LOADING -> "Searching lyrics...";
			case NONE -> "No synced lyrics found";
			case SYNCED -> { String l = lyrics.lineAt(st.progressNow()); yield l.isEmpty() ? "..." : l; }
			default -> "";
		};
	}

	private void seq(GuiGraphics g, FormattedCharSequence s, float x, float y, int color, float scale) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawString(font, s, 0, 0, color, false);
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ input
	private int rowAt(double mx, double my) {
		if (mx < LX + 4 || mx >= LX + LW - 8 || my < ROW_Y || my >= ROW_Y + ROWS * ROW_H) return -1;
		int i = (int) ((my - ROW_Y) / ROW_H);
		int idx = scroll + i;
		return idx < items().size() ? idx : -1;
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (!sm.isConnected()) {
			if (clientId.mouseClicked(mx, my, button)) return true;
			return connectBtn.mouseClicked(mx, my, button) || dashBtn.mouseClicked(mx, my, button) || copyBtn.mouseClicked(mx, my, button);
		}
		if (search.mouseClicked(mx, my, button)) return true;
		for (Widget w : playerWidgets) if (w != search && w.mouseClicked(mx, my, button)) return true;

		if (button == 0 && my >= LY + 4 && my < LY + 16 && mx >= LX + 4 && mx < LX + LW - 4) {
			if (showSearch || inPlaylist) {
				if (mx < LX + 40) { if (showSearch) showSearch = false; else inPlaylist = false; scroll = 0; return true; }
			} else {
				int i = (int) ((mx - (LX + 6)) / 35);
				if (i >= 0 && i < Tab.values().length) {
					tab = Tab.values()[i]; inPlaylist = false; scroll = 0;
					switch (tab) { case QUEUE -> sm.loadQueue(); case RECENT -> sm.loadRecent(); case LISTS -> sm.loadPlaylists(); default -> {} }
					return true;
				}
			}
		}
		int row = rowAt(mx, my);
		if (row >= 0) {
			ListItem it = items().get(row);
			if (button == 0) {
				if (it.kind() == ListItem.Kind.PLAYLIST) { inPlaylist = true; openListName = it.title(); scroll = 0; }
				sm.play(it);
				return true;
			}
			if (button == 1) { sm.enqueue(it); return true; } // klik kanan = tambah ke queue
		}
		return false;
	}

	@Override public boolean mouseReleased(double mx, double my, int button) {
		boolean r = false;
		if (sm.isConnected()) for (Widget w : playerWidgets) r |= w.mouseReleased(mx, my, button);
		return r;
	}

	@Override public boolean mouseDragged(double mx, double my, int button) {
		if (!sm.isConnected()) return false;
		for (Widget w : playerWidgets) if (w.mouseDragged(mx, my, button)) return true;
		return false;
	}

	@Override public boolean mouseScrolled(double mx, double my, double dy) {
		if (sm.isConnected() && mx >= LX && mx < LX + LW && my >= LY && my < LY + LH) { scroll -= (int) Math.signum(dy); return true; }
		return false;
	}

	@Override public boolean keyPressed(int key, int mods) {
		if (!sm.isConnected()) return clientId.keyPressed(key, mods);
		return search.keyPressed(key, mods);
	}

	@Override public boolean charTyped(String s) {
		if (!sm.isConnected()) return clientId.charTyped(s);
		return search.charTyped(s);
	}

	@Override public boolean wantsTextInput() { return search.focused || clientId.focused; }
}
