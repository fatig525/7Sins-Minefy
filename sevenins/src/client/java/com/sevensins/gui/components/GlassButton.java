package com.sevensins.gui.components;

import com.sevensins.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

public class GlassButton extends Widget {
	public String label;
	public final Runnable action;
	public boolean enabled = true;
	public boolean primary;
	private float press;

	public GlassButton(int x, int y, int w, int h, String label, boolean primary, Runnable action) {
		super(x, y, w, h);
		this.label = label; this.primary = primary; this.action = action;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		updateHover(enabled && contains(mx, my), dt);
		press = Math.max(0, press - dt * 6f);
		Theme th = Theme.current();
		int fill = primary ? Glass.a(th.accent, 0.45f + 0.25f * hover) : Glass.a(0xFFFFFF, 0.12f + 0.16f * hover);
		if (!enabled) fill = Glass.a(0xFFFFFF, 0.07f);
		int off = Math.round(press);
		Glass.pill(g, x + off, y + off, w - 2 * off, h - 2 * off, fill, Glass.a(0xFFFFFF, enabled ? 0.45f + 0.3f * hover : 0.2f));
		Glass.textCenter(g, label, x + w / 2f, y + (h - 8) / 2f, enabled ? Glass.WHITE : Glass.a(0xFFFFFF, 0.5f), 1f);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && visible && enabled && contains(mx, my)) { press = 1f; action.run(); return true; }
		return false;
	}
}
