package com.sevensins.gui.components;

import com.sevensins.config.SevenSinsConfig;
import com.sevensins.gui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Primitif gambar Liquid Glass: rounded rect, gradient, ring, panel kaca, teks berskala.
 * Catatan: ini efek "frosted" lewat lapisan semi-transparan + highlight, bukan shader blur.
 */
public final class Glass {
	public static final int WHITE = 0xFFFFFFFF;
	private Glass() {}

	public static Font font() { return Minecraft.getInstance().font; }

	/** rgb + alpha (0..1) -> ARGB. */
	public static int a(int rgb, float alpha) {
		int al = Math.max(0, Math.min(255, (int) (alpha * 255)));
		return (al << 24) | (rgb & 0xFFFFFF);
	}

	public static int lerp(int c1, int c2, float t) {
		t = Math.max(0, Math.min(1, t));
		int a = (int) (((c1 >>> 24) & 255) * (1 - t) + ((c2 >>> 24) & 255) * t);
		int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
		int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
		int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static void f(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
		if ((c >>> 24) < 3 || x2 <= x1 || y2 <= y1) return;
		g.fill(x1, y1, x2, y2, c);
	}

	public static void rect(GuiGraphics g, int x, int y, int w, int h, int c) { f(g, x, y, x + w, y + h, c); }
	public static void px(GuiGraphics g, int x, int y, int c) { f(g, x, y, x + 1, y + 1, c); }

	private static int inset(int r, int row) {
		double dy = r - row - 0.5;
		double dx = Math.sqrt(Math.max(0, (double) r * r - dy * dy));
		return (int) Math.round(r - dx);
	}

	public static void roundedFill(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		for (int i = 0; i < r; i++) {
			int in = inset(r, i);
			f(g, x + in, y + i, x + w - in, y + i + 1, c);
			f(g, x + in, y + h - 1 - i, x + w - in, y + h - i, c);
		}
		f(g, x, y + r, x + w, y + h - r, c);
	}

	public static void roundedGradient(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		for (int j = 0; j < h; j++) {
			int in = j < r ? inset(r, j) : (j >= h - r ? inset(r, h - 1 - j) : 0);
			f(g, x + in, y + j, x + w - in, y + j + 1, lerp(top, bottom, h <= 1 ? 0 : j / (float) (h - 1)));
		}
	}

	public static void roundedRing(GuiGraphics g, int x, int y, int w, int h, int r, int c) {
		r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
		for (int j = 0; j < h; j++) {
			boolean top = j < r, bot = j >= h - r;
			int in = top ? inset(r, j) : (bot ? inset(r, h - 1 - j) : 0);
			if (j == 0 || j == h - 1) {
				f(g, x + in, y + j, x + w - in, y + j + 1, c);
			} else if (top || bot) {
				int next = top ? inset(r, j + 1) : inset(r, h - 2 - j);
				int seg = Math.max(in + 1, next);
				f(g, x + in, y + j, x + seg, y + j + 1, c);
				f(g, x + w - seg, y + j, x + w - in, y + j + 1, c);
			} else {
				f(g, x, y + j, x + 1, y + j + 1, c);
				f(g, x + w - 1, y + j, x + w, y + j + 1, c);
			}
		}
	}

	public static void disc(GuiGraphics g, int cx, int cy, int r, int c) {
		double rr = (r + 0.5) * (r + 0.5);
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.floor(Math.sqrt(rr - dy * dy));
			f(g, cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, c);
		}
	}

	public static void circle(GuiGraphics g, int cx, int cy, int r, int c) {
		double o = (r + 0.5) * (r + 0.5), in = (r - 0.5) * (r - 0.5);
		for (int dy = -r; dy <= r; dy++) {
			int dx0 = (int) Math.floor(Math.sqrt(o - dy * dy));
			double v = in - dy * dy;
			if (v < 0) {
				f(g, cx - dx0, cy + dy, cx + dx0 + 1, cy + dy + 1, c);
			} else {
				int dx1 = (int) Math.floor(Math.sqrt(v));
				f(g, cx - dx0, cy + dy, cx - dx1, cy + dy + 1, c);
				f(g, cx + dx1 + 1, cy + dy, cx + dx0 + 1, cy + dy + 1, c);
			}
		}
	}

	/** Panel kaca utama. strength mengalikan transparansi global (Settings > Glass Transparency). */
	public static void panel(GuiGraphics g, int x, int y, int w, int h, int r, float strength) {
		SevenSinsConfig cfg = SevenSinsConfig.get();
		Theme th = Theme.current();
		float al = Math.min(1f, cfg.glassAlpha * strength);
		float glow = cfg.glowIntensity;
		if (glow > 0.01f) {
			for (int k = 3; k >= 1; k--) roundedFill(g, x - k, y - k, w + 2 * k, h + 2 * k, r + k, a(th.accent, 0.035f * glow * (4 - k)));
		}
		roundedGradient(g, x, y, w, h, r, a(th.light, al * 0.62f), a(th.deep, al * 0.55f));
		roundedGradient(g, x + 1, y + 1, w - 2, Math.max(4, h / 3), Math.max(2, r - 1), a(0xFFFFFF, 0.15f * strength), a(0xFFFFFF, 0f));
		roundedRing(g, x, y, w, h, r, a(0xFFFFFF, 0.42f));
		f(g, x + r, y + 1, x + w - r, y + 2, a(0xFFFFFF, 0.5f));
	}

	public static void pill(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
		roundedFill(g, x, y, w, h, h / 2, fill);
		if ((border >>> 24) > 2) roundedRing(g, x, y, w, h, h / 2, border);
	}

	// ---- teks ----
	public static void text(GuiGraphics g, String s, float x, float y, int color, float scale) {
		if (s == null || s.isEmpty()) return;
		if (((color >>> 24) & 255) < 12) color = (color & 0xFFFFFF) | (12 << 24);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		if (scale != 1f) g.pose().scale(scale, scale);
		g.drawString(font(), s, 0, 0, color, false);
		g.pose().popMatrix();
	}

	public static float width(String s, float scale) { return font().width(s) * scale; }

	public static void textRight(GuiGraphics g, String s, float rightX, float y, int color, float scale) {
		text(g, s, rightX - width(s, scale), y, color, scale);
	}

	public static void textCenter(GuiGraphics g, String s, float cx, float y, int color, float scale) {
		text(g, s, cx - width(s, scale) / 2f, y, color, scale);
	}
}
