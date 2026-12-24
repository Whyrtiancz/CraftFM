package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.gui.widget.TrackListWidget;
import fr.gueffier.craftfm.source.spotify.SpotifyAuthManager;
import fr.gueffier.craftfm.source.spotify.SpotifyLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

public class SpotifyBrowserScreen extends Screen {

    private final Screen parent;
    private TrackListWidget trackList;
    private boolean connecting = false;
    @Nullable
    private Component error;

    public SpotifyBrowserScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.spotify"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("craftfm.gui.back"), b -> minecraft.gui.setScreen(parent))
                .bounds(8, height - 24, 80, 20).build());

        if (!SpotifyAuthManager.getInstance().isAuthenticated()) {
            addRenderableWidget(Button.builder(Component.translatable("craftfm.spotify.connect"), b -> startAuth())
                    .bounds(width / 2 - 80, height / 2 - 10, 160, 20).build());
        } else {
            buildAuthenticatedUI();
        }
    }

    private void startAuth() {
        connecting = true;
        error = null;
        SpotifyAuthManager.getInstance().startAuthFlow().thenAccept(result -> Minecraft.getInstance().execute(() -> {
            // A newer attempt replaced this one and will report its own result.
            if (result == SpotifyAuthManager.AuthResult.CANCELLED) return;
            connecting = false;
            if (result != SpotifyAuthManager.AuthResult.SUCCESS) {
                error = Component.translatable(result.translationKey());
            }
            if (Minecraft.getInstance().gui.screen() == this) {
                clearWidgets();
                init();
            }
        }));
    }

    private void buildAuthenticatedUI() {
        int listTop = 50;
        int listHeight = height - listTop - 50;
        trackList = new TrackListWidget(minecraft, width, listHeight, listTop, 22);
        trackList.setOnDoubleClick(track -> {
            if (AudioEngine.isInitialised()) {
                AudioEngine.getInstance().play(track.uri(), track);
            }
        });
        addRenderableWidget(trackList);

        addRenderableWidget(Button.builder(Component.translatable("craftfm.spotify.my_playlists"), b -> loadPlaylists())
                .bounds(8, 24, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("craftfm.spotify.disconnect"), b -> {
            SpotifyAuthManager.getInstance().logout();
            clearWidgets();
            init();
        }).bounds(width - 108, 24, 100, 20).build());

        loadPlaylists();
    }

    private void loadPlaylists() {
        Thread.ofVirtual().name("craftfm-spotify-library").start(() -> {
            var playlists = SpotifyLibrary.getInstance().getUserPlaylists();
            minecraft.execute(() -> {
                if (trackList != null) trackList.setTracks(playlists);
            });
        });
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
        if (connecting) {
            graphics.centeredText(font,
                    Component.translatable("craftfm.spotify.connecting"),
                    width / 2, height / 2 - 20, 0xFFFFFF55);
        }
        if (!SpotifyAuthManager.getInstance().isAuthenticated() && !connecting) {
            graphics.centeredText(font,
                    Component.translatable("craftfm.spotify.disclaimer"),
                    width / 2, height / 2 + 20, 0xFFAAAAAA);
        }
        if (error != null) {
            graphics.textWithWordWrap(font, error, width / 2 - 150, height / 2 + 36, 300, 0xFFFF5555);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
