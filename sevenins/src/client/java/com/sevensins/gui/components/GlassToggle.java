package com.sevensins.gui.components;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Consumer;

public final class GlassToggle extends Widget {
	public boolean on;
	private float anim;
	private final Consumer<Boolean> onChange;

	public GlassToggle(int x, int y, boolean on, Consumer<Boolean> onChange) {
		super(x, y, 24, 12);
		this.on = on; this.anim = on ? 1 : 0; this.onChange = onChange;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		updateHover(contains(mx, my), dt);
		float target = on ? 1 : 0;
		anim = SevenSinsConfig.get().animations ? anim + (target - anim) * Math.min(1f, dt * 12f) : target;
		Theme th = Theme.current();
		int track = Glass.lerp(Glass.a(0xFFFFFF, 0.22f), Glass.a(th.accent, 0.9f), anim);
		Glass.pill(g, x, y, w, h, track, Glass.a(0xFFFFFF, 0.5f + 0.2f * hover));
		int kx = x + 6 + Math.round(anim * (w - 12));
		Glass.disc(g, kx, y + h / 2, 4, Glass.WHITE);
	}

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && visible && contains(mx, my)) { on = !on; onChange.accept(on); return true; }
		return false;
	}
}
