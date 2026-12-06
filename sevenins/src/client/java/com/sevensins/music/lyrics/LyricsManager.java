package com.sevensins.music.lyrics;

import com.sevensins.music.spotify.Track;
import com.sevensins.utils.Async;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Memuat dan meng-cache lirik per lagu (LRU 40 entri) di worker thread. */
public final class LyricsManager {
	public record Line(long timeMs, String text) {}
	public enum Status { IDLE, LOADING, NONE, SYNCED }

	private static final LyricsManager INSTANCE = new LyricsManager();
	public static LyricsManager get() { return INSTANCE; }

	private final Map<String, List<Line>> cache = new LinkedHashMap<>(16, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<String, List<Line>> e) { return size() > 40; }
	};
	private volatile List<Line> lines = List.of();
	private volatile Status status = Status.IDLE;
	private volatile String currentUri = "";

	public Status status() { return status; }

	public void load(Track t) {
		if (t == null) return;
		currentUri = t.uri();
		synchronized (cache) {
			List<Line> c = cache.get(t.uri());
			if (c != null) { lines = c; status = c.isEmpty() ? Status.NONE : Status.SYNCED; return; }
		}
		lines = List.of();
		status = Status.LOADING;
		Async.run(() -> {
			List<Line> res;
			try { res = LrcLib.fetch(t); } catch (Exception e) { res = List.of(); }
			synchronized (cache) { cache.put(t.uri(), res); }
			if (t.uri().equals(currentUri)) { lines = res; status = res.isEmpty() ? Status.NONE : Status.SYNCED; }
		});
	}

	/** Baris yang sedang dinyanyikan pada posisi progressMs (kosong jika belum mulai / jeda instrumental). */
	public String lineAt(long progressMs) {
		List<Line> l = lines;
		int lo = 0, hi = l.size() - 1, idx = -1;
		long p = progressMs + 250; // kompensasi latensi polling
		while (lo <= hi) {
			int mid = (lo + hi) >>> 1;
			if (l.get(mid).timeMs() <= p) { idx = mid; lo = mid + 1; } else hi = mid - 1;
		}
		return idx < 0 ? "" : l.get(idx).text();
	}
}
