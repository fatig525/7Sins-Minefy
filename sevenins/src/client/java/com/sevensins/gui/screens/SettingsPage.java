package com.sevensins.gui.screens;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import com.sevensins.gui.components.*;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Pengaturan global: tema, transparansi kaca, glow, skala UI, animasi. Semua tersimpan ke config. */
public final class SettingsPage implements Page {
	private final SevenSinsConfig cfg = SevenSinsConfig.get();
	private final List<Widget> widgets = new ArrayList<>();
	private final GlassSlider alpha, glow, scale;
	private final GlassToggle anim;

	public SettingsPage() {
		alpha = slider(124, (cfg.glassAlpha - 0.2f) / 0.7f, v -> cfg.glassAlpha = 0.2f + 0.7f * v);
		glow = slider(144, cfg.glowIntensity, v -> cfg.glowIntensity = v);
		scale = slider(164, (cfg.uiScale - 0.6f) / 0.4f, v -> cfg.uiScale = 0.6f + 0.4f * v);
		anim = new GlassToggle(250, 182, cfg.animations, v -> { cfg.animations = v; SevenSinsConfig.save(); });
		widgets.add(anim);
		widgets.add(new GlassButton(250, 204, 110, 16, "Reset appearance", false, () -> {
			cfg.resetAppearance();
			alpha.value = (cfg.glassAlpha - 0.2f) / 0.7f;
			glow.value = cfg.glowIntensity;
			scale.value = (cfg.uiScale - 0.6f) / 0.4f;
			anim.on = cfg.animations;
		}));
		Theme[] ts = Theme.values();
		for (int i = 0; i < ts.length; i++) {
			final Theme t = ts[i];
			int cx = 200 + (i % 3) * 84, cy = 78 + (i / 3) * 20;
			widgets.add(new GlassButton(cx, cy, 80, 16, t.label, false, () -> { cfg.theme = t.name(); SevenSinsConfig.save(); }) {
				@Override public void render(GuiGraphics g, int mx, int my, float dt) {
					primary = Theme.current() == t;
					super.render(g, mx, my, dt);
				}
			});
		}
	}

	private GlassSlider slider(int y, float v, java.util.function.Consumer<Float> apply) {
		GlassSlider s = new GlassSlider(250, y, 160, 10, Math.max(0, Math.min(1, v)));
		s.onChange = apply;
		s.onCommit = x -> SevenSinsConfig.save();
		widgets.add(s);
		return s;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		Icons.gear(g, 121, 52, 10, Glass.WHITE);
		Glass.text(g, "Settings", 138, 41, Glass.WHITE, 1.5f);
		Glass.text(g, "Appearance and behaviour of 7Sins Client", 138, 56, Glass.a(0xFFFFFF, 0.75f), 0.85f);
		Glass.rect(g, 110, 67, 340, 1, Glass.a(0xFFFFFF, 0.15f));

		int dim = Glass.a(0xFFFFFF, 0.85f);
		Glass.text(g, "Theme", 118, 84, dim, 1f);
		Glass.text(g, "Glass transparency", 118, 125, dim, 1f);
		Glass.text(g, "Glow intensity", 118, 145, dim, 1f);
		Glass.text(g, "UI scale", 118, 165, dim, 1f);
		Glass.text(g, "UI animations", 118, 183, dim, 1f);
		Glass.textRight(g, Math.round(alpha.value * 100) + "%", 448, 125, dim, 1f);
		Glass.textRight(g, Math.round(glow.value * 100) + "%", 448, 145, dim, 1f);
		Glass.textRight(g, Math.round(cfg.uiScale * 100) + "%", 448, 165, dim, 1f);
		Glass.text(g, "Keybinds: Options > Controls > 7Sins Client", 118, 208, Glass.a(0xFFFFFF, 0.55f), 0.8f);
		for (Widget w : widgets) w.render(g, mx, my, dt);
	}

	@Override public boolean mouseClicked(double mx, double my, int b) {
		for (Widget w : widgets) if (w.mouseClicked(mx, my, b)) return true;
		return false;
	}
	@Override public boolean mouseReleased(double mx, double my, int b) {
		boolean r = false;
		for (Widget w : widgets) r |= w.mouseReleased(mx, my, b);
		return r;
	}
	@Override public boolean mouseDragged(double mx, double my, int b) {
		for (Widget w : widgets) if (w.mouseDragged(mx, my, b)) return true;
		return false;
	}
}
