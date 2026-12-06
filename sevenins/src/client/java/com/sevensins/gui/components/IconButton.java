package com.sevensins.gui.components;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.BooleanSupplier;

/** Tombol bulat kaca dengan ikon. Efek: hover, glow saat aktif, mengecil sesaat ketika diklik. */
public final class IconButton extends Widget {
	public final int cx, cy, radius;
	public Icons.Drawer icon;
	public final Runnable action;
	public BooleanSupplier active;
	private float press;

	public IconButton(int cx, int cy, int radius, Icons.Drawer icon, Runnable action) {
		super(cx - radius, cy - radius, radius * 2 + 1, radius * 2 + 1);
		this.cx = cx; this.cy = cy; this.radius = radius; this.icon = icon; this.action = action;
	}

	@Override public boolean contains(double mx, double my) {
		double dx = mx - cx, dy = my - cy;
		return dx * dx + dy * dy <= (radius + 1) * (radius + 1);
	}

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		updateHover(contains(mx, my), dt);
		press = Math.max(0, press - dt * 6f);
		Theme th = Theme.current();
		boolean on = active != null && active.getAsBoolean();
		float glow = SevenSinsConfig.get().glowIntensity;
		int r = radius - Math.round(press * 1.5f);
		if (on || radius > 10) Glass.disc(g, cx, cy, r + 2, Glass.a(th.accent, 0.16f * glow + 0.1f * hover));
		Glass.disc(g, cx, cy, r, on ? Glass.a(th.accent, 0.5f + 0.2f * hover) : Glass.a(0xFFFFFF, 0.12f + 0.16f * hover));
		Glass.circle(g, cx, cy, r, Glass.a(0xFFFFFF, 0.5f + 0.35f * hover));
		if (icon != null) icon.draw(g, cx, cy, radius > 10 ? 12 : 8, Glass.WHITE);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && visible && contains(mx, my)) { press = 1f; action.run(); return true; }
		return false;
	}
}
