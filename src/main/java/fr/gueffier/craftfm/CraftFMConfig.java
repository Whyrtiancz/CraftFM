package fr.gueffier.craftfm;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CraftFMConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // --- general ---
    public static final ModConfigSpec.ConfigValue<String> LOCAL_MUSIC_FOLDER;
    public static final ModConfigSpec.DoubleValue DEFAULT_VOLUME;
    public static final ModConfigSpec.ConfigValue<String> HUD_POSITION;
    public static final ModConfigSpec.BooleanValue HUD_ENABLED;
    public static final ModConfigSpec.BooleanValue SHOW_IN_THIRD_PERSON;

    // --- spotify ---
    public static final ModConfigSpec.BooleanValue SPOTIFY_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> SPOTIFY_CLIENT_ID;
    public static final ModConfigSpec.IntValue SPOTIFY_REDIRECT_PORT;

    // --- radio ---
    public static final ModConfigSpec.BooleanValue RADIO_ENABLED;

    static final ModConfigSpec SPEC;

    static {
        BUILDER.push("general");

        LOCAL_MUSIC_FOLDER = BUILDER
                .comment("Absolute path to the music folder on disk. Leave empty to use .CraftFM in the game directory")
                .define("localMusicFolder", "");

        DEFAULT_VOLUME = BUILDER
                .comment("Playback volume (0.0 to 1.0), updated by the volume keys")
                .defineInRange("defaultVolume", 0.8, 0.0, 1.0);

        HUD_POSITION = BUILDER
                .comment("HUD overlay position: BOTTOM_LEFT, BOTTOM_RIGHT, TOP_LEFT, TOP_RIGHT")
                .define("hudPosition", "BOTTOM_LEFT");

        HUD_ENABLED = BUILDER
                .comment("Show the now-playing HUD overlay while music is playing")
                .define("hudEnabled", true);

        SHOW_IN_THIRD_PERSON = BUILDER
                .comment("Show the HUD in third-person camera modes")
                .define("showInThirdPerson", false);

        BUILDER.pop();
        BUILDER.push("spotify");

        SPOTIFY_ENABLED = BUILDER
                .comment("Enable Spotify Premium integration")
                .define("enabled", false);

        SPOTIFY_CLIENT_ID = BUILDER
                .comment("Spotify application Client ID from the Developer Dashboard")
                .define("clientId", "");

        SPOTIFY_REDIRECT_PORT = BUILDER
                .comment("Local port used for the OAuth redirect callback")
                .defineInRange("redirectPort", 8765, 1024, 65535);

        BUILDER.pop();
        BUILDER.push("radio");

        RADIO_ENABLED = BUILDER
                .comment("Enable internet radio streaming")
                .define("enabled", true);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    /** Writes values changed with {@code set()} to disk. */
    public static void save() {
        SPEC.save();
    }
}
