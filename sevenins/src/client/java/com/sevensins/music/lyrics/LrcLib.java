package com.sevensins.music.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sevensins.music.spotify.Track;
import com.sevensins.utils.Fmt;
import com.sevensins.utils.Http;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Klien LRCLIB (https://lrclib.net) - sumber lirik tersinkron gratis. Spotify sendiri tidak menyediakan lirik. */
public final class LrcLib {
	private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+)(?:[.:](\\d+))?]");
	private LrcLib() {}

	private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

	/** Mengembalikan baris tersinkron, atau list kosong bila tidak ada. */
	public static List<LyricsManager.Line> fetch(Track t) throws IOException {
		String artist = t.artists().split(",")[0].trim();
		String url = "https://lrclib.net/api/get?track_name=" + enc(t.name()) + "&artist_name=" + enc(artist)
			+ "&album_name=" + enc(t.album()) + "&duration=" + (t.durationMs() / 1000);
		Http.Response r = Http.request("GET", url, null, null);
		if (r.ok()) {
			List<LyricsManager.Line> l = parseLrc(Fmt.str(JsonParser.parseString(r.body()).getAsJsonObject(), "syncedLyrics", ""));
			if (!l.isEmpty()) return l;
		}
		Http.Response s = Http.request("GET", "https://lrclib.net/api/search?track_name=" + enc(t.name()) + "&artist_name=" + enc(artist), null, null);
		if (s.ok()) {
			JsonArray arr = JsonParser.parseString(s.body()).getAsJsonArray();
			for (JsonElement e : arr) {
				List<LyricsManager.Line> l = parseLrc(Fmt.str(e.getAsJsonObject(), "syncedLyrics", ""));
				if (!l.isEmpty()) return l;
			}
		}
		return List.of();
	}

	static List<LyricsManager.Line> parseLrc(String lrc) {
		List<LyricsManager.Line> out = new ArrayList<>();
		if (lrc == null || lrc.isBlank()) return out;
		for (String raw : lrc.split("\n")) {
			Matcher m = TS.matcher(raw);
			List<Long> times = new ArrayList<>();
			int end = 0;
			while (m.find()) {
				long min = Long.parseLong(m.group(1)), sec = Long.parseLong(m.group(2));
				long frac = 0;
				if (m.group(3) != null) {
					String f = (m.group(3) + "00").substring(0, 3);
					frac = Long.parseLong(f);
				}
				times.add(min * 60_000 + sec * 1000 + frac);
				end = m.end();
			}
			if (times.isEmpty()) continue;
			String text = raw.substring(end).trim();
			for (long tm : times) out.add(new LyricsManager.Line(tm, text));
		}
		out.sort((a, b) -> Long.compare(a.timeMs(), b.timeMs()));
		return out;
	}
}
