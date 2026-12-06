package com.sevensins.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.screens.SevenSinsScreen;
import com.sevensins.gui.screens.SevenSinsScreen.PageId;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Keybind default: M buka/tutup, N HUD, O Music, P Performance, K Sky. Bisa diubah di Options > Controls. */
public final class Keybinds {
	public static KeyMapping OPEN, HUD, MUSIC, PERFORMANCE, SKY;
	private static KeyMapping.Category category;

	private Keybinds() {}

	public static void register() {
		category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("sevenins", "main"));
		OPEN = reg("open", GLFW.GLFW_KEY_M);
		HUD = reg("hud", GLFW.GLFW_KEY_N);
		MUSIC = reg("music", GLFW.GLFW_KEY_O);
		PERFORMANCE = reg("performance", GLFW.GLFW_KEY_P);
		SKY = reg("sky", GLFW.GLFW_KEY_K);
	}

	private static KeyMapping reg(String id, int key) {
		return KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.sevenins." + id, InputConstants.Type.KEYSYM, key, category));
	}

	/** Nilai GLFW tombol yang saat ini terpasang (mengikuti perubahan di menu Controls). */
	public static int boundKey(KeyMapping m) {
		return KeyBindingHelper.getBoundKeyOf(m).getValue();
	}

	public static void tick(Minecraft mc) {
		while (OPEN.consumeClick()) if (mc.screen == null) mc.setScreen(new SevenSinsScreen(PageId.fromIndex(SevenSinsConfig.get().lastPage)));
		while (MUSIC.consumeClick()) if (mc.screen == null) mc.setScreen(new SevenSinsScreen(PageId.MUSIC));
		while (PERFORMANCE.consumeClick()) if (mc.screen == null) mc.setScreen(new SevenSinsScreen(PageId.PERFORMANCE));
		while (SKY.consumeClick()) if (mc.screen == null) mc.setScreen(new SevenSinsScreen(PageId.SKY));
		while (HUD.consumeClick()) {
			SevenSinsConfig c = SevenSinsConfig.get();
			c.hudVisible = !c.hudVisible;
			SevenSinsConfig.save();
			if (mc.player != null) mc.player.displayClientMessage(
				Component.literal("7Sins Mini HUD: " + (c.hudVisible ? "ON" : "OFF") + " (HUD dirender mulai tahap 5)"), true);
		}
	}
}
