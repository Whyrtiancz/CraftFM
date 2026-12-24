package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.CraftFMConfig;
import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * Settings screen: music folder, volume, HUD position, Spotify toggle.
 * Opened via the Mods → CraftFM → Config button.
 */
public class CraftFMConfigScreen extends Screen {

    private final Screen parent;
    private EditBox folderBox;
    private EditBox clientIdBox;

    public CraftFMConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.config"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2;

        // Music folder
        folderBox = new EditBox(font, cx - 100, 50, 200, 18,
                Component.translatable("craftfm.configuration.craftfm.client.toml.localMusicFolder"));
        folderBox.setMaxLength(1024); // the default of 32 would cut the path
        folderBox.setHint(Component.literal(LocalMusicLibrary.DEFAULT_FOLDER));
        folderBox.setValue(CraftFMConfig.LOCAL_MUSIC_FOLDER.get());
        addRenderableWidget(folderBox);

        // Spotify Client ID
        clientIdBox = new EditBox(font, cx - 100, 100, 200, 18,
                Component.translatable("craftfm.configuration.craftfm.client.toml.spotifyClientId"));
        clientIdBox.setValue(CraftFMConfig.SPOTIFY_CLIENT_ID.get());
        addRenderableWidget(clientIdBox);

        // HUD position cycle button
        addRenderableWidget(Button.builder(
                hudPositionLabel(CraftFMConfig.HUD_POSITION.get()),
                b -> cycleHudPosition(b))
                .bounds(cx - 100, 140, 200, 20).build());

        // Save
        addRenderableWidget(Button.builder(Component.translatable("craftfm.gui.save"), b -> save())
                .bounds(cx - 50, height - 50, 100, 20).build());

        // Back
        addRenderableWidget(Button.builder(Component.translatable("craftfm.gui.back"), b -> onClose())
                .bounds(8, height - 24, 80, 20).build());
    }

    private static Component hudPositionLabel(String position) {
        return Component.translatable("craftfm.gui.hud_position",
                Component.translatable("craftfm.hud.position." + position.toLowerCase(Locale.ROOT)));
    }

    private void cycleHudPosition(Button btn) {
        String current = CraftFMConfig.HUD_POSITION.get();
        String next = switch (current) {
            case "BOTTOM_LEFT" -> "BOTTOM_RIGHT";
            case "BOTTOM_RIGHT" -> "TOP_LEFT";
            case "TOP_LEFT" -> "TOP_RIGHT";
            default -> "BOTTOM_LEFT";
        };
        CraftFMConfig.HUD_POSITION.set(next);
        btn.setMessage(hudPositionLabel(next));
    }

    private void save() {
        CraftFMConfig.LOCAL_MUSIC_FOLDER.set(folderBox.getValue());
        CraftFMConfig.SPOTIFY_CLIENT_ID.set(clientIdBox.getValue());
        CraftFMConfig.save();
        LocalMusicLibrary.getInstance().initialise();
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        graphics.text(font,
                Component.translatable("craftfm.configuration.craftfm.client.toml.localMusicFolder"),
                width / 2 - 100, 38, 0xFFAAAAAA);
        graphics.text(font,
                Component.translatable("craftfm.configuration.craftfm.client.toml.spotifyClientId"),
                width / 2 - 100, 88, 0xFFAAAAAA);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
