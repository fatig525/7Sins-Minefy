package com.sevensins.gui.components;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Consumer;

/** Slider 0..1 dengan knob bercahaya. onChange saat digeser, onCommit saat dilepas. */
public final class GlassSlider extends Widget {
	public float value;
	public boolean dragging;
	public Consumer<Float> onChange = v -> {};
	public Consumer<Float> onCommit = v -> {};

	public GlassSlider(int x, int y, int w, int h, float value) { super(x, y, w, h); this.value = value; }

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		updateHover(dragging || contains(mx, my), dt);
		Theme th = Theme.current();
		int ty = y + h / 2 - 2;
		Glass.roundedFill(g, x, ty, w, 4, 2, Glass.a(0xFFFFFF, 0.22f));
		int fw = Math.max(4, Math.round(w * value));
		Glass.roundedFill(g, x, ty, fw, 4, 2, Glass.a(th.accent, 0.95f));
		int kx = x + Math.round(w * value);
		Glass.disc(g, kx, ty + 2, 6, Glass.a(th.accent, (0.14f + 0.14f * hover) * SevenSinsConfig.get().glowIntensity + 0.04f));
		Glass.disc(g, kx, ty + 2, 4, Glass.WHITE);
	}

	private void setFrom(double mx) {
		value = (float) Math.max(0, Math.min(1, (mx - x) / (double) w));
		onChange.accept(value);
	}

	@Override public boolean contains(double mx, double my) { return mx >= x - 4 && mx <= x + w + 4 && my >= y && my < y + h; }

	@Override public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && visible && contains(mx, my)) { dragging = true; setFrom(mx); return true; }
		return false;
	}
	@Override public boolean mouseDragged(double mx, double my, int button) {
		if (dragging) { setFrom(mx); return true; }
		return false;
	}
	@Override public boolean mouseReleased(double mx, double my, int button) {
		if (dragging) { dragging = false; onCommit.accept(value); return true; }
		return false;
	}
}
