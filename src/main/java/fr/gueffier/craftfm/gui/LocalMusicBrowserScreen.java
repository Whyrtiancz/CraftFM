package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.gui.widget.TrackListWidget;
import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import fr.gueffier.craftfm.audio.LoopPlayer;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;

public class LocalMusicBrowserScreen extends Screen {

    private final Screen parent;
    private TrackListWidget trackList;
    private EditBox searchBox;
    /** Tracks the list was built from, to notice when the folder changed. */
    private List<TrackInfo> shownTracks = List.of();

    public LocalMusicBrowserScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.local"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int listTop = 50;
        int listHeight = height - listTop - 50;
        trackList = new TrackListWidget(minecraft, width, listHeight, listTop, 22);
        trackList.setOnDoubleClick(LoopPlayer::play);
        addRenderableWidget(trackList);

        searchBox = new EditBox(font, 8, 24, width - 16, 18, Component.translatable("craftfm.gui.search"));
        searchBox.setHint(Component.translatable("craftfm.gui.search"));
        searchBox.setResponder(query -> refreshList());
        addRenderableWidget(searchBox);
        refreshList();

        addRenderableWidget(net.minecraft.client.gui.components.Button
                .builder(Component.translatable("craftfm.gui.back"), b -> minecraft.gui.setScreen(parent))
                .bounds(8, height - 24, 80, 20).build());

        addRenderableWidget(net.minecraft.client.gui.components.Button
                .builder(Component.translatable("craftfm.local.open_folder"),
                        b -> Blaze3D.openPath(LocalMusicLibrary.getInstance().getFolder()))
                .bounds(width - 128, height - 24, 120, 20).build());
    }

    private void refreshList() {
        LocalMusicLibrary lib = LocalMusicLibrary.getInstance();
        shownTracks = lib.getTracks();
        String query = searchBox.getValue();
        trackList.setTracks(query.isBlank() ? shownTracks : lib.search(query));
    }

    @Override
    public void tick() {
        if (shownTracks != LocalMusicLibrary.getInstance().getTracks()) refreshList();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
        if (shownTracks.isEmpty()) {
            graphics.centeredText(font, Component.translatable("craftfm.local.empty"),
                    width / 2, height / 2, 0xFFAAAAAA);
        }
        TrackInfo failed = AudioEngine.isInitialised() ? AudioEngine.getInstance().getFailedTrack() : null;
        if (failed != null && failed.sourceType() == AudioSourceType.LOCAL_FILE) {
            graphics.centeredText(font, Component.translatable("craftfm.local.error", failed.title()),
                    width / 2, height - 44, 0xFFFF5555);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
