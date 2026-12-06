package com.sevensins.gui;

import com.sevensins.config.SevenSinsConfig;

public enum Theme {
	ICE_BLUE("Ice Blue", 0x8FCBFF, 0xCFE8FF, 0x5C8FE0),
	PURPLE_GALAXY("Purple Galaxy", 0xB89CFF, 0xE0D4FF, 0x7A5CE0),
	MIDNIGHT("Midnight", 0x6C8CFF, 0x9FB4F0, 0x2A3A80),
	CRYSTAL_WHITE("Crystal White", 0xFFFFFF, 0xF0F6FF, 0xA9C4E8),
	OCEAN_BLUE("Ocean Blue", 0x35B6FF, 0xA6E0FF, 0x1E78C8);

	public final String label;
	/** accent = elemen aktif/glow, light = bagian atas panel, deep = bagian bawah panel (RGB). */
	public final int accent, light, deep;

	Theme(String label, int accent, int light, int deep) {
		this.label = label; this.accent = accent; this.light = light; this.deep = deep;
	}

	public static Theme current() {
		try { return valueOf(SevenSinsConfig.get().theme); } catch (Exception e) { return ICE_BLUE; }
	}
}
