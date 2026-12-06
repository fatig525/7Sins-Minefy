package com.sevensins.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.Font;

public final class Fmt {
	private Fmt() {}

	public static String time(long ms) {
		long s = Math.max(0, ms / 1000);
		return (s / 60) + ":" + String.format("%02d", s % 60);
	}

	/** Potong teks agar muat dalam maxPx (piksel font), tambah "..." bila terpotong. */
	public static String fit(Font f, String s, float maxPx) {
		if (s == null) return "";
		int max = (int) maxPx;
		if (f.width(s) <= max) return s;
		return f.plainSubstrByWidth(s, Math.max(0, max - f.width("..."))) + "...";
	}

	// --- helper JSON aman-null ---
	public static JsonObject obj(JsonObject o, String k) {
		if (o == null) return null;
		JsonElement e = o.get(k);
		return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
	}

	public static JsonArray arr(JsonObject o, String k) {
		if (o == null) return new JsonArray();
		JsonElement e = o.get(k);
		return e != null && e.isJsonArray() ? e.getAsJsonArray() : new JsonArray();
	}

	public static String str(JsonObject o, String k, String def) {
		if (o == null) return def;
		JsonElement e = o.get(k);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
	}

	public static long lng(JsonObject o, String k, long def) {
		if (o == null) return def;
		JsonElement e = o.get(k);
		return e != null && e.isJsonPrimitive() ? e.getAsLong() : def;
	}

	public static boolean bool(JsonObject o, String k) {
		if (o == null) return false;
		JsonElement e = o.get(k);
		return e != null && e.isJsonPrimitive() && e.getAsBoolean();
	}
}
