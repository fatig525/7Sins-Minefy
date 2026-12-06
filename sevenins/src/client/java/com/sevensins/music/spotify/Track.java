package com.sevensins.music.spotify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sevensins.utils.Fmt;

public record Track(String uri, String id, String name, String artists, String album, long durationMs, String imageUrl) {

	/** Parse objek track/episode Spotify. Mengembalikan null jika bukan objek valid. */
	public static Track parse(JsonObject t) {
		if (t == null) return null;
		String uri = Fmt.str(t, "uri", "");
		if (uri.isEmpty()) return null;
		StringBuilder artists = new StringBuilder();
		for (JsonElement e : Fmt.arr(t, "artists")) {
			if (!e.isJsonObject()) continue;
			if (artists.length() > 0) artists.append(", ");
			artists.append(Fmt.str(e.getAsJsonObject(), "name", ""));
		}
		JsonObject album = Fmt.obj(t, "album");
		if (artists.length() == 0) artists.append(Fmt.str(Fmt.obj(t, "show"), "name", ""));
		JsonObject imgHolder = album != null ? album : Fmt.obj(t, "show");
		JsonArray imgs = Fmt.arr(imgHolder, "images");
		String img = "";
		if (imgs.size() > 0) {
			JsonElement pick = imgs.size() > 1 ? imgs.get(1) : imgs.get(0); // biasanya 300px
			if (pick.isJsonObject()) img = Fmt.str(pick.getAsJsonObject(), "url", "");
		}
		return new Track(uri, Fmt.str(t, "id", ""), Fmt.str(t, "name", "Unknown"), artists.toString(),
			Fmt.str(album, "name", ""), Fmt.lng(t, "duration_ms", 0), img);
	}
}
