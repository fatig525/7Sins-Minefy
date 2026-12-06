package com.sevensins.gui.components;

import com.sevensins.gui.Theme;
import com.sevensins.utils.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/** Kolom teks sederhana: ketik, backspace, paste (Ctrl/Cmd+V), Enter = submit, Esc = lepas fokus. */
public final class GlassTextField extends Widget {
	public String text = "";
	public String placeholder;
	public boolean focused;
	public int maxLen = 120;
	public Consumer<String> onSubmit = s -> {};
	public boolean showSearchIcon;

	public GlassTextField(int x, int y, int w, int h, String placeholder) {
		super(x, y, w, h);
		this.placeholder = placeholder;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		updateHover(contains(mx, my), dt);
		Theme th = Theme.current();
		Glass.pill(g, x, y, w, h, Glass.a(0x0A1A40, 0.30f), Glass.a(focused ? th.accent : 0xFFFFFF, focused ? 0.95f : 0.4f + 0.2f * hover));
		int tx = x + (showSearchIcon ? 18 : 7);
		if (showSearchIcon) Icons.search(g, x + 10, y + h / 2, 8, Glass.a(0xFFFFFF, 0.9f));
		int maxW = w - (tx - x) - 7;
		int ty = y + (h - 8) / 2;
		if (text.isEmpty() && !focused) {
			Glass.text(g, placeholder, tx, ty, Glass.a(0xFFFFFF, 0.6f), 1f);
		} else {
			String shown = Minecraft.getInstance().font.plainSubstrByWidth(text, maxW, true);
			Glass.text(g, shown, tx, ty, Glass.WHITE, 1f);
			if (focused && (System.currentTimeMillis() / 500) % 2 == 0)
				Glass.rect(g, tx + Minecraft.getInstance().font.width(shown) + 1, ty - 1, 1, 10, Glass.WHITE);
		}
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		boolean in = visible && contains(mx, my);
		focused = in;
		return in;
	}

	@Override public boolean keyPressed(int key, int mods) {
		if (!focused) return false;
		if (key == GLFW.GLFW_KEY_ESCAPE) { focused = false; return true; }
		if (key == GLFW.GLFW_KEY_BACKSPACE) { if (!text.isEmpty()) text = text.substring(0, text.length() - 1); return true; }
		if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { onSubmit.accept(text.trim()); return true; }
		if (key == GLFW.GLFW_KEY_V && (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
			String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
			if (clip != null) charTyped(clip.replace("\n", "").replace("\r", ""));
			return true;
		}
		return true; // serap tombol lain agar tidak memicu shortcut saat mengetik
	}

	@Override public boolean charTyped(String s) {
		if (!focused) return false;
		StringBuilder sb = new StringBuilder(text);
		for (char c : s.toCharArray()) if (c >= 32 && sb.length() < maxLen) sb.append(c);
		text = sb.toString();
		return true;
	}
}
