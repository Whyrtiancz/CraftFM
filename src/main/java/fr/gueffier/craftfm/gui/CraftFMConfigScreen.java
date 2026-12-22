package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.CraftFMConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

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
        folderBox.setValue(CraftFMConfig.LOCAL_MUSIC_FOLDER.get());
        addRenderableWidget(folderBox);

        // Spotify Client ID
        clientIdBox = new EditBox(font, cx - 100, 100, 200, 18,
                Component.translatable("craftfm.configuration.craftfm.client.toml.spotifyClientId"));
        clientIdBox.setValue(CraftFMConfig.SPOTIFY_CLIENT_ID.get());
        addRenderableWidget(clientIdBox);

        // HUD position cycle button
        addRenderableWidget(Button.builder(
                Component.literal("HUD: " + CraftFMConfig.HUD_POSITION.get()),
                b -> cycleHudPosition(b))
                .bounds(cx - 60, 140, 120, 20).build());

        // Save
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> save())
                .bounds(cx - 50, height - 50, 100, 20).build());

        // Back
        addRenderableWidget(Button.builder(Component.literal("← Back"), b -> onClose())
                .bounds(8, height - 24, 80, 20).build());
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
        btn.setMessage(Component.literal("HUD: " + next));
    }

    private void save() {
        CraftFMConfig.LOCAL_MUSIC_FOLDER.set(folderBox.getValue());
        CraftFMConfig.SPOTIFY_CLIENT_ID.set(clientIdBox.getValue());
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        graphics.drawString(font,
                Component.translatable("craftfm.configuration.craftfm.client.toml.localMusicFolder"),
                width / 2 - 100, 38, 0xAAAAAA);
        graphics.drawString(font,
                Component.translatable("craftfm.configuration.craftfm.client.toml.spotifyClientId"),
                width / 2 - 100, 88, 0xAAAAAA);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
