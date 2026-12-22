package fr.gueffier.craftfm.audio;

public record TrackInfo(
        String title,
        String artist,
        String album,
        long durationMs,
        AudioSourceType sourceType,
        String uri
) {
    /** Fallback display title when metadata is unavailable. */
    public String displayTitle() {
        return (title != null && !title.isBlank()) ? title : uri;
    }

    /** Short one-line representation for HUD and tooltips. */
    public String toShortString() {
        if (artist != null && !artist.isBlank()) {
            return artist + " - " + displayTitle();
        }
        return displayTitle();
    }
}
