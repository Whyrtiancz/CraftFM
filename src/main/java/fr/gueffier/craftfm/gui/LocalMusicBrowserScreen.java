package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.gui.widget.TrackListWidget;
import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import fr.gueffier.craftfm.source.local.LocalPlaylist;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

public class LocalMusicBrowserScreen extends Screen {

    private final Screen parent;
    private TrackListWidget trackList;
    private EditBox searchBox;
    private final LocalPlaylist playlist = new LocalPlaylist();

    public LocalMusicBrowserScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.local"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        LocalMusicLibrary lib = LocalMusicLibrary.getInstance();
        lib.initialise();

        int listTop = 50;
        int listHeight = height - listTop - 50;
        trackList = new TrackListWidget(minecraft, width, listHeight, listTop, 22);
        trackList.setTracks(lib.getTracks());
        playlist.setTracks(lib.getTracks());
        trackList.setOnDoubleClick(this::playTrack);
        addRenderableWidget(trackList);

        searchBox = new EditBox(font, 8, 24, width - 16, 18, Component.translatable("craftfm.gui.search"));
        searchBox.setHint(Component.translatable("craftfm.gui.search"));
        searchBox.setResponder(query -> {
            if (query.isBlank()) {
                trackList.setTracks(lib.getTracks());
            } else {
                trackList.setTracks(lib.search(query));
            }
        });
        addRenderableWidget(searchBox);

        addRenderableWidget(net.minecraft.client.gui.components.Button
                .builder(Component.translatable("craftfm.gui.back"), b -> minecraft.setScreen(parent))
                .bounds(8, height - 24, 80, 20).build());
    }

    private void playTrack(TrackInfo track) {
        AudioEngine.getInstance().play(track.uri(), track);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
