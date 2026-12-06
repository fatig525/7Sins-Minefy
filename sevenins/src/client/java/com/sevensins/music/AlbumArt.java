package com.sevensins.music;

import com.mojang.blaze3d.platform.NativeImage;
import com.sevensins.client.SevenSinsClient;
import com.sevensins.utils.Async;
import com.sevensins.utils.Http;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

/** Mengunduh cover album (JPEG) di background, konversi ke PNG 192x192, lalu daftarkan sebagai texture di main thread. */
public final class AlbumArt {
	public static final int SIZE = 192;
	private static volatile Identifier current;
	private static String requestedUrl = "";
	private static int counter;

	private AlbumArt() {}

	public static Identifier texture() { return current; }

	public static void clear() {
		requestedUrl = "";
		Identifier old = current;
		current = null;
		if (old != null) Async.onMain(() -> Minecraft.getInstance().getTextureManager().release(old));
	}

	public static void request(String url) {
		if (url == null || url.isEmpty() || url.equals(requestedUrl)) return;
		requestedUrl = url;
		Async.run(() -> {
			try {
				BufferedImage src = ImageIO.read(new ByteArrayInputStream(Http.getBytes(url)));
				if (src == null) return;
				BufferedImage dst = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g2 = dst.createGraphics();
				g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
				g2.drawImage(src, 0, 0, SIZE, SIZE, null);
				g2.dispose();
				ByteArrayOutputStream png = new ByteArrayOutputStream();
				ImageIO.write(dst, "png", png);
				byte[] bytes = png.toByteArray();
				Async.onMain(() -> upload(url, bytes));
			} catch (Exception e) {
				SevenSinsClient.LOGGER.warn("[7Sins] gagal memuat cover album", e);
			}
		});
	}

	private static void upload(String url, byte[] png) {
		if (!url.equals(requestedUrl)) return; // lagu sudah berganti
		try {
			NativeImage img = NativeImage.read(new ByteArrayInputStream(png));
			Identifier id = Identifier.fromNamespaceAndPath(SevenSinsClient.MOD_ID, "cover/" + (counter++));
			Minecraft mc = Minecraft.getInstance();
			mc.getTextureManager().register(id, new DynamicTexture(() -> "7sins_cover", img));
			Identifier old = current;
			current = id;
			if (old != null) mc.getTextureManager().release(old);
		} catch (Exception e) {
			SevenSinsClient.LOGGER.warn("[7Sins] gagal upload texture cover", e);
		}
	}
}
