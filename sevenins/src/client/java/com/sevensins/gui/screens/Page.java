package com.sevensins.gui.screens;

import net.minecraft.client.gui.GuiGraphics;

/** Satu halaman terpisah (Music / Sky / Performance / Settings). Koordinat = ruang desain 480x270. */
public interface Page {
	void render(GuiGraphics g, int mx, int my, float dt);
	default boolean mouseClicked(double mx, double my, int button) { return false; }
	default boolean mouseReleased(double mx, double my, int button) { return false; }
	default boolean mouseDragged(double mx, double my, int button) { return false; }
	default boolean mouseScrolled(double mx, double my, double dy) { return false; }
	default boolean keyPressed(int key, int mods) { return false; }
	default boolean charTyped(String s) { return false; }
	/** true bila ada kolom teks fokus, supaya tombol shortcut (M/O/P/K) tidak ikut terpicu. */
	default boolean wantsTextInput() { return false; }
	default void onClose() {}
}
