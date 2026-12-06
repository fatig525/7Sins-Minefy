package com.sevensins.gui.components;

import com.sevensins.config.SevenSinsConfig;
import net.minecraft.client.gui.GuiGraphics;

/** Basis widget ringan. Semua koordinat memakai ruang desain 480x270 (sudah diskalakan oleh screen). */
public abstract class Widget {
	public int x, y, w, h;
	public boolean visible = true;
	protected float hover;

	protected Widget(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }

	public boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	protected void updateHover(boolean over, float dt) {
		float target = over ? 1f : 0f;
		if (!SevenSinsConfig.get().animations) { hover = target; return; }
		hover += (target - hover) * Math.min(1f, dt * 14f);
	}

	public abstract void render(GuiGraphics g, int mx, int my, float dt);
	public boolean mouseClicked(double mx, double my, int button) { return false; }
	public boolean mouseReleased(double mx, double my, int button) { return false; }
	public boolean mouseDragged(double mx, double my, int button) { return false; }
	public boolean keyPressed(int key, int mods) { return false; }
	public boolean charTyped(String s) { return false; }
}
