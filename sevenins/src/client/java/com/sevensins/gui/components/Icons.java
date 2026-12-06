package com.sevensins.gui.components;

import net.minecraft.client.gui.GuiGraphics;

/** Ikon piksel/prosedural supaya tidak butuh texture atau font khusus. */
public final class Icons {
	private Icons() {}

	@FunctionalInterface
	public interface Drawer { void draw(GuiGraphics g, int cx, int cy, int size, int color); }

	public static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int c) {
		int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
		if (n == 0) { Glass.px(g, x0, y0, c); return; }
		for (int i = 0; i <= n; i++) Glass.px(g, Math.round(x0 + (x1 - x0) * (float) i / n), Math.round(y0 + (y1 - y0) * (float) i / n), c);
	}

	private static void bmp(GuiGraphics g, int x, int y, String[] p, int c) {
		for (int j = 0; j < p.length; j++)
			for (int i = 0; i < p[j].length(); i++)
				if (p[j].charAt(i) == '#') Glass.px(g, x + i, y + j, c);
	}

	public static void play(GuiGraphics g, int cx, int cy, int s, int c) {
		int left = cx - s / 3;
		for (int i = 0; i < s; i++) {
			int half = (int) Math.round((s / 2.0) * (1 - i / (double) s));
			Glass.rect(g, left + i, cy - half, 1, half * 2 + 1, c);
		}
	}

	public static void pause(GuiGraphics g, int cx, int cy, int s, int c) {
		int w = Math.max(2, s / 3);
		Glass.rect(g, cx - w - 1, cy - s / 2, w, s, c);
		Glass.rect(g, cx + 1, cy - s / 2, w, s, c);
	}

	public static void next(GuiGraphics g, int cx, int cy, int s, int c) {
		play(g, cx - 1, cy, s - 1, c);
		Glass.rect(g, cx + s / 2 - 1, cy - s / 2, 2, s, c);
	}

	public static void prev(GuiGraphics g, int cx, int cy, int s, int c) {
		int left = cx + s / 3;
		for (int i = 0; i < s - 1; i++) {
			int half = (int) Math.round((s / 2.0) * (1 - i / (double) s));
			Glass.rect(g, left - i, cy - half, 1, half * 2 + 1, c);
		}
		Glass.rect(g, cx - s / 2 - 1, cy - s / 2, 2, s, c);
	}

	public static void shuffle(GuiGraphics g, int cx, int cy, int s, int c) {
		line(g, cx - 5, cy + 3, cx + 3, cy - 3, c);
		line(g, cx - 5, cy - 3, cx - 2, cy - 3, c);
		line(g, cx - 2, cy - 3, cx + 3, cy + 3, c);
		Glass.rect(g, cx + 3, cy - 5, 2, 2, c);
		Glass.rect(g, cx + 3, cy + 3, 2, 2, c);
	}

	public static void repeat(GuiGraphics g, int cx, int cy, int s, int c) {
		line(g, cx - 4, cy - 3, cx + 4, cy - 3, c);
		line(g, cx + 4, cy - 3, cx + 4, cy + 1, c);
		line(g, cx + 4, cy + 3, cx - 4, cy + 3, c);
		line(g, cx - 4, cy + 3, cx - 4, cy - 1, c);
		Glass.rect(g, cx + 2, cy - 5, 2, 2, c);
		Glass.rect(g, cx - 4, cy + 3, 2, 2, c);
	}

	public static void heart(GuiGraphics g, int cx, int cy, int s, int c) {
		bmp(g, cx - 3, cy - 3, new String[]{".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."}, c);
	}

	public static void speaker(GuiGraphics g, int cx, int cy, int s, int c) {
		bmp(g, cx - 4, cy - 4, new String[]{"....#...", "...##..#", "####..#.", "####.#.#", "####..#.", "...##..#", "....#..."}, c);
	}

	public static void note(GuiGraphics g, int cx, int cy, int s, int c) {
		bmp(g, cx - 4, cy - 5, new String[]{"....####.", "....#..##", "....#...#", "....#....", "....#....", "....#....", ".####....", "#####....", "#####....", ".###....."}, c);
	}

	public static void cloud(GuiGraphics g, int cx, int cy, int s, int c) {
		bmp(g, cx - 5, cy - 3, new String[]{"....###....", "...#####.#.", ".#########.", "###########", ".#########."}, c);
	}

	public static void bars(GuiGraphics g, int cx, int cy, int s, int c) {
		Glass.rect(g, cx - 5, cy, 3, 5, c);
		Glass.rect(g, cx - 1, cy - 5, 3, 10, c);
		Glass.rect(g, cx + 3, cy - 2, 3, 7, c);
	}

	public static void gear(GuiGraphics g, int cx, int cy, int s, int c) {
		for (int i = 0; i < 8; i++) {
			double ang = i * Math.PI / 4;
			Glass.rect(g, cx + (int) Math.round(Math.cos(ang) * 5) - 1, cy + (int) Math.round(Math.sin(ang) * 5) - 1, 2, 2, c);
		}
		Glass.circle(g, cx, cy, 3, c);
		Glass.circle(g, cx, cy, 4, c);
	}

	public static void search(GuiGraphics g, int cx, int cy, int s, int c) {
		Glass.circle(g, cx - 1, cy - 1, 4, c);
		line(g, cx + 2, cy + 2, cx + 5, cy + 5, c);
	}

	public static void close(GuiGraphics g, int cx, int cy, int s, int c) {
		line(g, cx - 3, cy - 3, cx + 3, cy + 3, c);
		line(g, cx - 3, cy + 3, cx + 3, cy - 3, c);
	}

	public static void chevronUp(GuiGraphics g, int cx, int cy, int s, int c) {
		line(g, cx - 3, cy + 1, cx, cy - 2, c);
		line(g, cx, cy - 2, cx + 3, cy + 1, c);
	}
}
