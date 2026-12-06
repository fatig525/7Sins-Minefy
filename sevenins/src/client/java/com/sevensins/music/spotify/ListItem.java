package com.sevensins.music.spotify;

/** Satu baris di panel Playlist (track, playlist, atau artis). */
public record ListItem(Kind kind, String uri, String id, String title, String subtitle, long durationMs, String contextUri) {
	public enum Kind { TRACK, PLAYLIST, ARTIST }

	public static ListItem of(Track t, String contextUri) {
		return new ListItem(Kind.TRACK, t.uri(), t.id(), t.name(), t.artists(), t.durationMs(), contextUri);
	}
}
