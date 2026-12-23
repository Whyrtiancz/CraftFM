package fr.gueffier.craftfm.audio;

/** Where the music comes from, in the order of the player tabs. */
public enum AudioSourceType {
    LOCAL_FILE("screen.craftfm.local"),
    SPOTIFY("screen.craftfm.spotify"),
    RADIO_STREAM("screen.craftfm.radio");

    private final String translationKey;

    AudioSourceType(String translationKey) {
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return translationKey;
    }
}
