package com.sevensins.music.spotify;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sevensins.utils.Fmt;
import com.sevensins.utils.Http;

import java.io.IOException;
import java.util.Map;

/** Pembungkus Web API Spotify: auto-refresh token, retry sekali setelah 401. Selalu dipanggil dari worker thread. */
public final class SpotifyApi {
	public static final String BASE = "https://api.spotify.com/v1";

	public record Result(int code, JsonObject json, String raw) {
		public boolean ok() { return code >= 200 && code < 300; }
		/** Kode alasan error Spotify, mis. NO_ACTIVE_DEVICE, PREMIUM_REQUIRED. */
		public String reason() { return Fmt.str(Fmt.obj(json, "error"), "reason", ""); }
		public String errorMessage() { return Fmt.str(Fmt.obj(json, "error"), "message", raw == null ? "" : raw); }
	}

	private final SpotifyAuth auth;

	public SpotifyApi(SpotifyAuth auth) { this.auth = auth; }

	public Result get(String path) { return call("GET", path, null); }

	public Result call(String method, String path, String jsonBody) {
		for (int attempt = 0; attempt < 2; attempt++) {
			String token;
			try {
				token = auth.validToken(attempt > 0);
			} catch (IOException e) {
				return new Result(-2, null, String.valueOf(e.getMessage()));
			}
			try {
				Http.Response r = Http.request(method, BASE + path,
					Map.of("Authorization", "Bearer " + token, "Content-Type", "application/json"), jsonBody);
				if (r.code() == 401 && attempt == 0) continue;
				return new Result(r.code(), parse(r.body()), r.body());
			} catch (IOException e) {
				return new Result(-1, null, String.valueOf(e.getMessage()));
			}
		}
		return new Result(401, null, "");
	}

	private static JsonObject parse(String body) {
		if (body == null || body.isBlank()) return null;
		try {
			var e = JsonParser.parseString(body);
			return e.isJsonObject() ? e.getAsJsonObject() : null;
		} catch (Exception ex) {
			return null;
		}
	}
}
