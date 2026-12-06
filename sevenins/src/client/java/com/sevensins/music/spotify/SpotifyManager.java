package com.sevensins.music.spotify;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sevensins.config.SevenSinsConfig;
import com.sevensins.music.AlbumArt;
import com.sevensins.music.lyrics.LyricsManager;
import com.sevensins.utils.Async;
import com.sevensins.utils.Fmt;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Pusat state Spotify: polling /me/player (async), perintah kontrol, daftar playlist/queue/recent/search,
 * favorit lokal. Semua request jalan di worker thread; UI hanya membaca snapshot volatile.
 *
 * BATASAN: ini mengendalikan perangkat Spotify yang aktif (Spotify Connect). Audio tidak diputar di dalam
 * Minecraft. Kontrol playback butuh Spotify Premium dan app Spotify terbuka di suatu perangkat.
 */
public final class SpotifyManager {
	private static final SpotifyManager INSTANCE = new SpotifyManager();
	public static SpotifyManager get() { return INSTANCE; }

	private final SpotifyAuth auth = new SpotifyAuth();
	private final SpotifyApi api = new SpotifyApi(auth);

	private volatile PlaybackState state = PlaybackState.EMPTY;
	private volatile String message = "";
	private volatile long messageUntil;
	private volatile boolean uiOpen;
	private volatile boolean running;
	private final java.util.concurrent.atomic.AtomicInteger loading = new java.util.concurrent.atomic.AtomicInteger();

	private volatile List<ListItem> queue = List.of(), recent = List.of(), playlists = List.of(),
		playlistTracks = List.of(), searchResults = List.of();

	private String lastTrackUri = "";
	private int pendingVolume = -1;
	private boolean volumeScheduled;

	private SpotifyManager() {}

	// ---------- lifecycle ----------
	public void init() {
		auth.loadSaved();
		running = true;
		Async.later(500, this::pollLoop);
	}

	public void shutdown() { running = false; }
	public void setUiOpen(boolean v) { uiOpen = v; if (v) Async.later(0, this::pollNow); }

	private void pollLoop() {
		if (!running) return;
		try { pollNow(); } finally { Async.later(uiOpen ? 2000 : 10000, this::pollLoop); }
	}

	// ---------- auth ----------
	public boolean isConnected() { return auth.isConnected(); }
	public SpotifyAuth.Status authStatus() { return auth.status(); }
	public String authError() { return auth.error(); }
	public void connect(String clientId) {
		SevenSinsConfig c = SevenSinsConfig.get();
		c.spotifyClientId = clientId == null ? "" : clientId.trim();
		SevenSinsConfig.save();
		auth.startLogin(c.spotifyClientId, c.redirectPort);
	}
	public void disconnect() {
		auth.logout();
		state = PlaybackState.EMPTY;
		queue = recent = playlists = playlistTracks = searchResults = List.of();
		lastTrackUri = "";
		AlbumArt.clear();
	}

	// ---------- snapshot untuk UI ----------
	public PlaybackState state() { return state; }
	public List<ListItem> queue() { return queue; }
	public List<ListItem> recent() { return recent; }
	public List<ListItem> playlists() { return playlists; }
	public List<ListItem> playlistTracks() { return playlistTracks; }
	public List<ListItem> searchResults() { return searchResults; }
	public boolean isLoading() { return loading.get() > 0; }
	public String message() { return System.currentTimeMillis() < messageUntil ? message : ""; }

	private void toast(String m) { message = m; messageUntil = System.currentTimeMillis() + 5000; }

	// ---------- polling ----------
	private void pollNow() {
		if (!auth.isConnected()) return;
		SpotifyApi.Result r = api.get("/me/player?additional_types=track,episode");
		if (r.code() == 204 || (r.ok() && r.json() == null)) { state = state.noDevice(); return; }
		if (!r.ok()) { if (r.code() != -1) reportError(r); return; }
		JsonObject j = r.json();
		Track t = Track.parse(Fmt.obj(j, "item"));
		if (t == null) t = state.track();
		JsonObject dev = Fmt.obj(j, "device");
		state = new PlaybackState(t, Fmt.bool(j, "is_playing"), Fmt.lng(j, "progress_ms", 0), System.nanoTime(),
			Fmt.bool(j, "shuffle_state"), Fmt.str(j, "repeat_state", "off"),
			(int) Fmt.lng(dev, "volume_percent", state.volume()), Fmt.str(dev, "name", ""), true);
		if (t != null && !t.uri().equals(lastTrackUri)) {
			lastTrackUri = t.uri();
			AlbumArt.request(t.imageUrl());
			LyricsManager.get().load(t);
			if (uiOpen) loadQueue();
		}
	}

	private void pollLater(long ms) { Async.later(ms, this::pollNow); }

	private void reportError(SpotifyApi.Result r) {
		String reason = r.reason();
		if (r.code() == -1) toast("Cannot reach Spotify. Check your internet connection.");
		else if (reason.equals("NO_ACTIVE_DEVICE") || r.code() == 404) toast("No active Spotify device. Open Spotify and play a song once.");
		else if (reason.equals("PREMIUM_REQUIRED")) toast("Playback control requires Spotify Premium.");
		else if (reason.equals("VOLUME_CONTROL_DISALLOW")) toast("This device does not allow volume control.");
		else if (r.code() == 429) toast("Too many requests to Spotify. Try again shortly.");
		else if (r.code() == 403) toast("Spotify refused (403): " + r.errorMessage());
		else if (r.code() != 401 && r.code() != -2) toast("Spotify error " + r.code() + ": " + r.errorMessage());
	}

	// ---------- kontrol ----------
	private void command(String method, String path, String body) {
		Async.run(() -> {
			SpotifyApi.Result r = api.call(method, path, body);
			if (!r.ok()) reportError(r);
			pollLater(500);
		});
	}

	public void togglePlay() {
		PlaybackState s = state;
		if (s.playing()) { state = s.withPlaying(false); command("PUT", "/me/player/pause", null); }
		else { state = s.withPlaying(true); putPlay(null); }
	}

	public void next() { command("POST", "/me/player/next", null); }
	public void previous() { command("POST", "/me/player/previous", null); }

	public void toggleShuffle() {
		boolean v = !state.shuffle();
		state = state.withShuffle(v);
		command("PUT", "/me/player/shuffle?state=" + v, null);
	}

	public void cycleRepeat() {
		String next = switch (state.repeat()) { case "off" -> "context"; case "context" -> "track"; default -> "off"; };
		state = state.withRepeat(next);
		command("PUT", "/me/player/repeat?state=" + next, null);
	}

	public void seek(long ms) {
		state = state.withProgress(ms);
		command("PUT", "/me/player/seek?position_ms=" + ms, null);
	}

	/** Dipanggil saat slider digeser; request dikirim paling cepat tiap ~250ms. */
	public synchronized void setVolume(int pct) {
		pct = Math.max(0, Math.min(100, pct));
		state = state.withVolume(pct);
		pendingVolume = pct;
		if (volumeScheduled) return;
		volumeScheduled = true;
		Async.later(250, () -> {
			int v;
			synchronized (this) { v = pendingVolume; volumeScheduled = false; }
			SpotifyApi.Result r = api.call("PUT", "/me/player/volume?volume_percent=" + v, null);
			if (!r.ok()) reportError(r);
		});
	}

	private void putPlay(String body) {
		Async.run(() -> {
			SpotifyApi.Result r = api.call("PUT", "/me/player/play", body);
			if (r.code() == 404 && transferToFirstDevice()) r = api.call("PUT", "/me/player/play", body);
			if (!r.ok()) reportError(r);
			pollLater(600);
		});
	}

	private boolean transferToFirstDevice() {
		SpotifyApi.Result d = api.get("/me/player/devices");
		if (!d.ok()) return false;
		String id = null;
		for (JsonElement e : Fmt.arr(d.json(), "devices")) {
			JsonObject o = e.getAsJsonObject();
			if (id == null || Fmt.bool(o, "is_active")) id = Fmt.str(o, "id", null);
		}
		if (id == null) return false;
		SpotifyApi.Result t = api.call("PUT", "/me/player", "{\"device_ids\":[\"" + id + "\"],\"play\":false}");
		if (!t.ok()) return false;
		try { Thread.sleep(700); } catch (InterruptedException ignored) {}
		return true;
	}

	public void play(ListItem it) {
		switch (it.kind()) {
			case PLAYLIST -> openPlaylist(it);
			case ARTIST -> putPlay("{\"context_uri\":\"" + it.uri() + "\"}");
			case TRACK -> {
				if (it.contextUri() != null && !it.contextUri().isEmpty())
					putPlay("{\"context_uri\":\"" + it.contextUri() + "\",\"offset\":{\"uri\":\"" + it.uri() + "\"}}");
				else putPlay("{\"uris\":[\"" + it.uri() + "\"]}");
			}
		}
	}

	public void enqueue(ListItem it) {
		if (it.kind() != ListItem.Kind.TRACK) return;
		Async.run(() -> {
			SpotifyApi.Result r = api.call("POST", "/me/player/queue?uri=" + enc(it.uri()), null);
			if (r.code() == 404) { transferToFirstDevice(); r = api.call("POST", "/me/player/queue?uri=" + enc(it.uri()), null); }
			if (r.ok()) { toast("Added to queue: " + it.title()); loadQueue(); } else reportError(r);
		});
	}

	// ---------- daftar ----------
	private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

	private void load(Runnable job) {
		loading.incrementAndGet();
		Async.run(() -> { try { job.run(); } finally { loading.decrementAndGet(); } });
	}

	public void loadQueue() {
		if (!auth.isConnected()) return;
		load(() -> {
			SpotifyApi.Result r = api.get("/me/player/queue");
			if (!r.ok()) { if (r.code() != 204) reportError(r); return; }
			List<ListItem> out = new ArrayList<>();
			for (JsonElement e : Fmt.arr(r.json(), "queue")) {
				Track t = e.isJsonObject() ? Track.parse(e.getAsJsonObject()) : null;
				if (t != null) out.add(ListItem.of(t, null));
			}
			queue = out;
		});
	}

	public void loadRecent() {
		if (!auth.isConnected()) return;
		load(() -> {
			SpotifyApi.Result r = api.get("/me/player/recently-played?limit=30");
			if (!r.ok()) { reportError(r); return; }
			List<ListItem> out = new ArrayList<>();
			java.util.Set<String> seen = new java.util.HashSet<>();
			for (JsonElement e : Fmt.arr(r.json(), "items")) {
				Track t = Track.parse(Fmt.obj(e.getAsJsonObject(), "track"));
				if (t != null && seen.add(t.uri())) out.add(ListItem.of(t, null));
			}
			recent = out;
		});
	}

	public void loadPlaylists() {
		if (!auth.isConnected()) return;
		load(() -> {
			SpotifyApi.Result r = api.get("/me/playlists?limit=50");
			if (!r.ok()) { reportError(r); return; }
			List<ListItem> out = new ArrayList<>();
			for (JsonElement e : Fmt.arr(r.json(), "items")) {
				if (!e.isJsonObject()) continue;
				JsonObject p = e.getAsJsonObject();
				JsonObject cnt = Fmt.obj(p, "items") != null ? Fmt.obj(p, "items") : Fmt.obj(p, "tracks"); // Feb 2026: tracks -> items
				long total = Fmt.lng(cnt, "total", -1);
				out.add(new ListItem(ListItem.Kind.PLAYLIST, Fmt.str(p, "uri", ""), Fmt.str(p, "id", ""), Fmt.str(p, "name", "Playlist"),
					total >= 0 ? total + " tracks" : "Playlist", 0, null));
			}
			playlists = out;
		});
	}

	public void openPlaylist(ListItem pl) {
		playlistTracks = List.of();
		load(() -> {
			// Feb 2026: /tracks diganti /items, dan di Development Mode hanya untuk playlist milik/kolaborasi sendiri.
			SpotifyApi.Result r = api.get("/playlists/" + pl.id() + "/items?limit=50");
			if (r.code() == 404) r = api.get("/playlists/" + pl.id() + "/tracks?limit=50");
			if (r.code() == 403) { toast("Spotify restricts this playlist (Development Mode only allows your own playlists)."); return; }
			if (!r.ok()) { reportError(r); return; }
			List<ListItem> out = new ArrayList<>();
			for (JsonElement e : Fmt.arr(r.json(), "items")) {
				if (!e.isJsonObject()) continue;
				JsonObject w = e.getAsJsonObject();
				JsonObject t = Fmt.obj(w, "item") != null ? Fmt.obj(w, "item") : Fmt.obj(w, "track");
				Track tr = Track.parse(t);
				if (tr != null) out.add(ListItem.of(tr, pl.uri()));
			}
			playlistTracks = out;
		});
	}

	public void search(String q) {
		if (!auth.isConnected() || q == null || q.isBlank()) return;
		searchResults = List.of();
		load(() -> {
			SpotifyApi.Result r = api.get("/search?type=track,artist&limit=10&q=" + enc(q));
			if (!r.ok()) { reportError(r); return; }
			List<ListItem> out = new ArrayList<>();
			for (JsonElement e : Fmt.arr(Fmt.obj(r.json(), "tracks"), "items")) {
				Track t = e.isJsonObject() ? Track.parse(e.getAsJsonObject()) : null;
				if (t != null) out.add(ListItem.of(t, null));
			}
			for (JsonElement e : Fmt.arr(Fmt.obj(r.json(), "artists"), "items")) {
				if (!e.isJsonObject()) continue;
				JsonObject a = e.getAsJsonObject();
				out.add(new ListItem(ListItem.Kind.ARTIST, Fmt.str(a, "uri", ""), Fmt.str(a, "id", ""), Fmt.str(a, "name", ""), "Artist", 0, null));
			}
			searchResults = out;
			if (out.isEmpty()) toast("No results for \"" + q + "\"");
		});
	}

	// ---------- favorit (lokal) ----------
	public boolean isFavorite(Track t) {
		if (t == null) return false;
		for (SevenSinsConfig.Favorite f : SevenSinsConfig.get().favorites) if (f.uri.equals(t.uri())) return true;
		return false;
	}

	public void toggleFavorite(Track t) {
		if (t == null) return;
		List<SevenSinsConfig.Favorite> fav = SevenSinsConfig.get().favorites;
		if (!fav.removeIf(f -> f.uri.equals(t.uri()))) {
			SevenSinsConfig.Favorite f = new SevenSinsConfig.Favorite();
			f.uri = t.uri(); f.name = t.name(); f.artists = t.artists(); f.durationMs = t.durationMs();
			fav.add(0, f);
		}
		SevenSinsConfig.save();
	}

	public List<ListItem> favorites() {
		List<ListItem> out = new ArrayList<>();
		for (SevenSinsConfig.Favorite f : SevenSinsConfig.get().favorites)
			out.add(new ListItem(ListItem.Kind.TRACK, f.uri, "", f.name, f.artists, f.durationMs, null));
		return out;
	}
}
