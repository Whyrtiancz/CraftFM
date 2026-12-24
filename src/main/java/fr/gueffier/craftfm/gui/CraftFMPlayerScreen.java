package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.gui.widget.PlaybackControlsWidget;
import fr.gueffier.craftfm.audio.LoopPlayer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

/**
 * Main CraftFM screen: tab bar (Local / Spotify / Radio) + persistent playback controls.
 */
public class CraftFMPlayerScreen extends Screen {

    private static final int CONTROLS_HEIGHT = 50;
    private final Screen parent;
    private PlaybackControlsWidget controls;

    public CraftFMPlayerScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.player"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int tabW = width / 3;

        addRenderableWidget(Button.builder(Component.translatable("screen.craftfm.local"),
                b -> minecraft.gui.setScreen(new LocalMusicBrowserScreen(this)))
                .bounds(0, 0, tabW, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.craftfm.spotify"),
                b -> minecraft.gui.setScreen(new SpotifyBrowserScreen(this)))
                .bounds(tabW, 0, tabW, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("screen.craftfm.radio"),
                b -> minecraft.gui.setScreen(new RadioBrowserScreen(this)))
                .bounds(tabW * 2, 0, tabW, 20).build());

        // Close
        addRenderableWidget(Button.builder(Component.literal("✕"), b -> onClose())
                .bounds(width - 20, 0, 20, 20).build());

        // Persistent playback controls at the bottom
        controls = new PlaybackControlsWidget(0, height - CONTROLS_HEIGHT, width, CONTROLS_HEIGHT,
                () -> null,
                LoopPlayer::previous,
                LoopPlayer::next);
        addRenderableWidget(controls);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 28, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
