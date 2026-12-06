package com.sevensins.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sevensins.client.SevenSinsClient;
import com.sevensins.utils.Async;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Semua pengaturan, disimpan ke config/7sins-client.json dan dimuat ulang saat Minecraft start. */
public final class SevenSinsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SevenSinsConfig instance = new SevenSinsConfig();

	public static class Favorite {
		public String uri = "", name = "", artists = "";
		public long durationMs;
	}

	// Spotify
	public String spotifyClientId = "";
	public int redirectPort = 8888;
	public boolean lyricsEnabled = true;
	public List<Favorite> favorites = new ArrayList<>();

	// Tampilan
	public String theme = "ICE_BLUE";
	public float uiScale = 1.0f;
	public float glassAlpha = 0.55f;
	public float glowIntensity = 0.8f;
	public boolean animations = true;

	// State
	public int lastPage = 0;
	public boolean hudVisible = false;

	public static SevenSinsConfig get() { return instance; }

	public static Path dir() {
		Path p = FabricLoader.getInstance().getConfigDir().resolve("7sins");
		try { Files.createDirectories(p); } catch (IOException ignored) {}
		return p;
	}

	private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("7sins-client.json"); }

	public static void load() {
		Path f = file();
		if (!Files.exists(f)) { saveNow(); return; }
		try {
			SevenSinsConfig c = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), SevenSinsConfig.class);
			if (c != null) {
				if (c.favorites == null) c.favorites = new ArrayList<>();
				instance = c;
			}
		} catch (Exception e) {
			SevenSinsClient.LOGGER.warn("[7Sins] config rusak, memakai default", e);
		}
	}

	public static void save() { Async.run(SevenSinsConfig::saveNow); }

	public static synchronized void saveNow() {
		try {
			Files.writeString(file(), GSON.toJson(instance), StandardCharsets.UTF_8);
		} catch (IOException e) {
			SevenSinsClient.LOGGER.warn("[7Sins] gagal menyimpan config", e);
		}
	}

	/** Reset tampilan saja; Client ID Spotify dan favorit tidak dihapus. */
	public void resetAppearance() {
		SevenSinsConfig d = new SevenSinsConfig();
		theme = d.theme; uiScale = d.uiScale; glassAlpha = d.glassAlpha;
		glowIntensity = d.glowIntensity; animations = d.animations;
		save();
	}
}
