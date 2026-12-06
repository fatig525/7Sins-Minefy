package com.sevensins.gui.screens;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import com.sevensins.gui.components.Glass;
import com.sevensins.gui.components.Icons;
import com.sevensins.keybind.Keybinds;
import com.sevensins.music.spotify.PlaybackState;
import com.sevensins.music.spotify.SpotifyAuth;
import com.sevensins.music.spotify.SpotifyManager;
import com.sevensins.utils.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Menu utama Liquid Glass. Layout dirancang pada kanvas 480x270 lalu diskalakan agar muat di layar mana pun.
 * Tiap halaman (Music/Sky/Performance/Settings) adalah Page terpisah dan hanya satu yang tampil.
 */
public class SevenSinsScreen extends Screen {
	public enum PageId {
		MUSIC("Music"), SKY("Sky"), PERFORMANCE("Performance"), SETTINGS("Settings");
		public final String label;
		PageId(String l) { label = l; }
		public static PageId fromIndex(int i) { PageId[] v = values(); return v[Math.max(0, Math.min(v.length - 1, i))]; }
	}

	private static final int DW = 480, DH = 270;
	private static final int NAV_X = 31, NAV_W = 64, NAV_H = 20;
	private static final int[] NAV_Y = {82, 105, 128, 151};

	private final SevenSinsConfig cfg = SevenSinsConfig.get();
	private final SpotifyManager sm = SpotifyManager.get();
	private PageId pageId;
	private Page page;
	private float scale = 1f, ox, oy;
	private long lastNs = System.nanoTime();

	public SevenSinsScreen(PageId id) {
		super(Component.literal("7Sins Client"));
		open(id);
	}

	private void open(PageId id) {
		if (page != null) page.onClose();
		pageId = id;
		cfg.lastPage = id.ordinal();
		page = switch (id) {
			case MUSIC -> new MusicPage();
			case SETTINGS -> new SettingsPage();
			case SKY -> new ComingSoonPage("Sky", "Custom galaxy sky presets rendered in the world", "stage 4", Icons::cloud);
			case PERFORMANCE -> new ComingSoonPage("Performance", "Real-time CPU / GPU / RAM / FPS / network monitor", "stage 3", Icons::bars);
		};
	}

	@Override protected void init() { sm.setUiOpen(true); }
	@Override public void removed() { sm.setUiOpen(false); SevenSinsConfig.save(); }
	@Override public boolean isPauseScreen() { return false; }

	private void layout() {
		float fit = Math.min((width - 8f) / DW, (height - 8f) / DH);
		fit = Math.min(fit, 2.2f);
		scale = fit * Math.max(0.6f, Math.min(1f, cfg.uiScale));
		ox = (width - DW * scale) / 2f;
		oy = (height - DH * scale) / 2f;
	}

	private double lx(double x) { return (x - ox) / scale; }
	private double ly(double y) { return (y - oy) / scale; }

	// ------------------------------------------------------------------ render
	@Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNs) / 1e9f);
		lastNs = now;
		layout();
		Theme th = Theme.current();
		g.fill(0, 0, width, height, Glass.a(th.deep, 0.22f));

		g.pose().pushMatrix();
		g.pose().translate(ox, oy);
		g.pose().scale(scale, scale);
		int mx = (int) Math.floor(lx(mouseX)), my = (int) Math.floor(ly(mouseY));
		drawFrame(g, mx, my);
		page.render(g, mx, my, dt);
		drawTopBar(g, mx, my);
		g.pose().popMatrix();
	}

	private void drawFrame(GuiGraphics g, int mx, int my) {
		Theme th = Theme.current();
		Glass.panel(g, 25, 34, 432, 214, 16, 1f);       // panel utama
		Glass.panel(g, 28, 37, 72, 189, 13, 0.7f);      // sidebar

		// logo
		Glass.text(g, "7Sins", 40, 49, Glass.WHITE, 2.2f);
		float cx = 40;
		for (char ch : "CLIENT".toCharArray()) { Glass.text(g, String.valueOf(ch), cx, 71, Glass.a(0xFFFFFF, 0.7f), 0.8f); cx += 8.3f; }

		// navigasi
		PageId[] ids = PageId.values();
		Icons.Drawer[] icons = {Icons::note, Icons::cloud, Icons::bars, Icons::gear};
		for (int i = 0; i < ids.length; i++) {
			int y = NAV_Y[i];
			boolean sel = ids[i] == pageId, hov = mx >= NAV_X && mx < NAV_X + NAV_W && my >= y && my < y + NAV_H;
			if (sel) Glass.pill(g, NAV_X, y, NAV_W, NAV_H, Glass.a(th.accent, 0.5f), Glass.a(0xFFFFFF, 0.8f));
			else if (hov) Glass.pill(g, NAV_X, y, NAV_W, NAV_H, Glass.a(0xFFFFFF, 0.14f), Glass.a(0xFFFFFF, 0.3f));
			icons[i].draw(g, NAV_X + 12, y + NAV_H / 2, 8, Glass.WHITE);
			Glass.text(g, ids[i].label, NAV_X + 22, y + 6, Glass.WHITE, ids[i] == PageId.PERFORMANCE ? 0.8f : 0.95f);
		}

		// chip Spotify
		boolean conn = sm.isConnected();
		boolean chovHover = mx >= 31 && mx < 95 && my >= 190 && my < 214;
		Glass.pill(g, 31, 190, 64, 24, Glass.a(0xFFFFFF, chovHover ? 0.2f : 0.1f), Glass.a(0xFFFFFF, 0.3f));
		Glass.disc(g, 43, 202, 8, 0xFF1ED760);
		for (int i = 0; i < 3; i++) Icons.line(g, 39 + i, 199 + i * 3, 47 - i, 199 + i * 3 - (i == 0 ? 1 : 0), 0xFF0B2A12);
		String label = conn ? (chovHover ? "Disconnect" : "Connected") : switch (sm.authStatus()) {
			case WAITING_BROWSER, EXCHANGING -> "Connecting...";
			case ERROR -> "Error";
			default -> "Not connected";
		};
		Glass.text(g, "Spotify", 54, 195, Glass.WHITE, 0.9f);
		Glass.disc(g, 56, 207, 1, conn ? 0xFF3DDC6E : 0xFFE06060);
		Glass.text(g, label, 60, 204, conn ? 0xFF8CF0B0 : Glass.a(0xFFFFFF, 0.8f), 0.7f);

		// tombol tutup
		boolean ch = (mx - 441) * (mx - 441) + (my - 45) * (my - 45) <= 64;
		Glass.disc(g, 441, 45, 8, Glass.a(0xFFFFFF, ch ? 0.3f : 0.16f));
		Glass.circle(g, 441, 45, 8, Glass.a(0xFFFFFF, 0.75f));
		Icons.close(g, 441, 45, 6, Glass.WHITE);

		// bar bawah: hint keybind
		String key = Keybinds.OPEN.getTranslatedKeyMessage().getString();
		String hint = key + " to open / close";
		float hw = Glass.width(hint, 0.85f);
		Glass.text(g, hint, 448 - hw, 235, Glass.a(0xFFFFFF, 0.85f), 0.85f);
	}

	private void drawTopBar(GuiGraphics g, int mx, int my) {
		Glass.panel(g, 126, 7, 228, 20, 10, 0.95f);
		Icons.note(g, 137, 17, 8, Glass.WHITE);
		PlaybackState st = sm.state();
		String info = (st.track() != null && sm.isConnected()) ? st.track().name() + " - " + st.track().artists() : "Nothing playing";
		Glass.text(g, "7Sins Client", 148, 13, Glass.WHITE, 0.9f);
		Glass.text(g, "v1.0", 202, 14, Glass.a(0xFFFFFF, 0.7f), 0.8f);
		Glass.rect(g, 218, 11, 1, 12, Glass.a(0xFFFFFF, 0.35f));
		Glass.text(g, Fmt.fit(Glass.font(), info, 105 / 0.85f), 224, 13, Glass.a(0xFFFFFF, 0.95f), 0.85f);
		Icons.chevronUp(g, 342, 17, 6, Glass.WHITE);
	}

	// ------------------------------------------------------------------ input
	@Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = lx(e.x()), my = ly(e.y());
		if (e.button() == 0) {
			if ((mx - 441) * (mx - 441) + (my - 45) * (my - 45) <= 64) { onClose(); return true; }
			PageId[] ids = PageId.values();
			for (int i = 0; i < ids.length; i++)
				if (mx >= NAV_X && mx < NAV_X + NAV_W && my >= NAV_Y[i] && my < NAV_Y[i] + NAV_H) {
					if (ids[i] != pageId) open(ids[i]);
					return true;
				}
			if (mx >= 31 && mx < 95 && my >= 190 && my < 214) {
				if (sm.isConnected()) sm.disconnect(); else if (pageId != PageId.MUSIC) open(PageId.MUSIC);
				return true;
			}
			if (mx >= 126 && mx < 354 && my >= 7 && my < 27) { if (pageId != PageId.MUSIC) open(PageId.MUSIC); return true; }
		}
		return page.mouseClicked(mx, my, e.button()) || super.mouseClicked(e, dbl);
	}

	@Override public boolean mouseReleased(MouseButtonEvent e) {
		return page.mouseReleased(lx(e.x()), ly(e.y()), e.button()) || super.mouseReleased(e);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return page.mouseDragged(lx(e.x()), ly(e.y()), e.button()) || super.mouseDragged(e, dx, dy);
	}

	@Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		return page.mouseScrolled(lx(mx), ly(my), sy) || super.mouseScrolled(mx, my, sx, sy);
	}

	@Override public boolean keyPressed(KeyEvent e) {
		int key = e.key();
		if (page.keyPressed(key, e.modifiers())) return true;
		if (!page.wantsTextInput()) {
			if (key == Keybinds.boundKey(Keybinds.OPEN)) { onClose(); return true; }
			if (key == Keybinds.boundKey(Keybinds.MUSIC)) { open(PageId.MUSIC); return true; }
			if (key == Keybinds.boundKey(Keybinds.PERFORMANCE)) { open(PageId.PERFORMANCE); return true; }
			if (key == Keybinds.boundKey(Keybinds.SKY)) { open(PageId.SKY); return true; }
		}
		return super.keyPressed(e);
	}

	@Override public boolean charTyped(CharacterEvent e) {
		return page.charTyped(Character.toString(e.codepoint())) || super.charTyped(e);
	}

	@Override public void onClose() {
		Minecraft.getInstance().setScreen(null);
	}
}
