package com.sevensins.utils;

import com.sevensins.client.SevenSinsClient;
import net.minecraft.client.Minecraft;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Worker pool kecil untuk semua I/O (HTTP, disk). Tidak pernah dipakai di render thread. */
public final class Async {
	private static final ScheduledExecutorService POOL = Executors.newScheduledThreadPool(3, r -> {
		Thread t = new Thread(r, "7Sins-Worker");
		t.setDaemon(true);
		return t;
	});

	private Async() {}

	private static Runnable safe(Runnable r) {
		return () -> {
			try {
				r.run();
			} catch (Throwable t) {
				SevenSinsClient.LOGGER.warn("[7Sins] async task failed", t);
			}
		};
	}

	public static void run(Runnable r) {
		if (!POOL.isShutdown()) POOL.execute(safe(r));
	}

	public static void later(long delayMs, Runnable r) {
		if (!POOL.isShutdown()) POOL.schedule(safe(r), delayMs, TimeUnit.MILLISECONDS);
	}

	public static void onMain(Runnable r) {
		Minecraft.getInstance().execute(r);
	}

	public static void shutdown() {
		POOL.shutdownNow();
	}
}
