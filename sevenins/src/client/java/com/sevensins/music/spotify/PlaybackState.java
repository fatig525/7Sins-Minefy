package com.sevensins.music.spotify;

public record PlaybackState(Track track, boolean playing, long progressMs, long fetchedNanos,
							boolean shuffle, String repeat, int volume, String device, boolean hasDevice) {

	public static final PlaybackState EMPTY = new PlaybackState(null, false, 0, 0, false, "off", 50, "", false);

	/** Progress diekstrapolasi secara lokal di antara dua polling agar bar bergerak mulus. */
	public long progressNow() {
		if (track == null) return 0;
		long p = progressMs;
		if (playing) p += (System.nanoTime() - fetchedNanos) / 1_000_000L;
		return Math.min(p, Math.max(track.durationMs(), 0));
	}

	public PlaybackState withPlaying(boolean v) {
		return new PlaybackState(track, v, progressNow(), System.nanoTime(), shuffle, repeat, volume, device, hasDevice);
	}
	public PlaybackState withShuffle(boolean v) {
		return new PlaybackState(track, playing, progressNow(), System.nanoTime(), v, repeat, volume, device, hasDevice);
	}
	public PlaybackState withRepeat(String v) {
		return new PlaybackState(track, playing, progressNow(), System.nanoTime(), shuffle, v, volume, device, hasDevice);
	}
	public PlaybackState withProgress(long ms) {
		return new PlaybackState(track, playing, ms, System.nanoTime(), shuffle, repeat, volume, device, hasDevice);
	}
	public PlaybackState withVolume(int v) {
		return new PlaybackState(track, playing, progressNow(), System.nanoTime(), shuffle, repeat, v, device, hasDevice);
	}
	public PlaybackState noDevice() {
		return new PlaybackState(track, false, progressMs, System.nanoTime(), shuffle, repeat, volume, device, false);
	}
}
