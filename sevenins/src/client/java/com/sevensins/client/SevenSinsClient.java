package com.sevensins.client;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.keybind.Keybinds;
import com.sevensins.music.spotify.SpotifyManager;
import com.sevensins.utils.Async;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SevenSinsClient implements ClientModInitializer {
	public static final String MOD_ID = "sevenins";
	public static final Logger LOGGER = LoggerFactory.getLogger("7SinsClient");

	@Override
	public void onInitializeClient() {
		SevenSinsConfig.load();
		Keybinds.register();
		SpotifyManager.get().init();
		ClientTickEvents.END_CLIENT_TICK.register(Keybinds::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			SevenSinsConfig.saveNow();
			SpotifyManager.get().shutdown();
			Async.shutdown();
		});
		LOGGER.info("7Sins Client loaded - Created by 7Sins Community");
	}
}
