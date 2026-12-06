package com.sevensins.gui.screens;

import com.sevensins.gui.components.Glass;
import com.sevensins.gui.components.Icons;
import net.minecraft.client.gui.GuiGraphics;

/** Placeholder jujur untuk halaman yang dikerjakan di tahap berikutnya. */
public final class ComingSoonPage implements Page {
	private final String title, desc, stage;
	private final Icons.Drawer icon;

	public ComingSoonPage(String title, String desc, String stage, Icons.Drawer icon) {
		this.title = title; this.desc = desc; this.stage = stage; this.icon = icon;
	}

	@Override public void render(GuiGraphics g, int mx, int my, float dt) {
		Glass.panel(g, 150, 84, 260, 100, 12, 0.9f);
		icon.draw(g, 280, 106, 10, Glass.WHITE);
		Glass.textCenter(g, title, 280, 120, Glass.WHITE, 1.5f);
		Glass.textCenter(g, desc, 280, 140, Glass.a(0xFFFFFF, 0.8f), 0.85f);
		Glass.textCenter(g, "Not built yet - " + stage, 280, 160, Glass.a(0xFFE9A0, 1f), 0.9f);
	}
}
