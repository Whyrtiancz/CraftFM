package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.LoopPlayer;
import fr.gueffier.craftfm.audio.PlaybackState;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.source.radio.RadioStation;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;

public class RadioBrowserScreen extends Screen {

    private final Screen parent;
    private StationList stationList;
    private boolean showAddForm = false;
    private EditBox nameField;
    private EditBox urlField;

    public RadioBrowserScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.radio"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        RadioStationRegistry.getInstance().load();

        stationList = new StationList();
        addRenderableWidget(stationList);

        addRenderableWidget(Button.builder(Component.translatable("craftfm.gui.back"), b -> minecraft.setScreen(parent))
                .bounds(8, height - 24, 80, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("craftfm.radio.add_station"), b -> toggleAddForm())
                .bounds(width - 108, height - 24, 100, 20).build());

        if (showAddForm) buildAddForm();
    }

    private void toggleAddForm() {
        showAddForm = !showAddForm;
        clearWidgets();
        init();
    }

    private void buildAddForm() {
        nameField = new EditBox(font, width / 2 - 100, height / 2 - 30, 200, 18,
                Component.translatable("craftfm.radio.station_name"));
        urlField = new EditBox(font, width / 2 - 100, height / 2, 200, 18,
                Component.translatable("craftfm.radio.stream_url"));
        nameField.setHint(Component.translatable("craftfm.radio.station_name"));
        urlField.setHint(Component.translatable("craftfm.radio.stream_url"));
        urlField.setMaxLength(512);
        addRenderableWidget(nameField);
        addRenderableWidget(urlField);

        addRenderableWidget(Button.builder(Component.translatable("craftfm.gui.add"), b -> addStation())
                .bounds(width / 2 - 35, height / 2 + 30, 70, 20).build());
    }

    private void addStation() {
        if (nameField == null || urlField == null) return;
        String name = nameField.getValue();
        String url = urlField.getValue();
        if (!name.isBlank() && !url.isBlank()) {
            RadioStationRegistry.getInstance().addStation(new RadioStation(name, url, "", ""));
            showAddForm = false;
            clearWidgets();
            init();
        }
    }

    private void playStation(RadioStation station) {
        LoopPlayer.play(RadioStationRegistry.toTrack(station));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        if (AudioEngine.isInitialised()) renderStatus(graphics, AudioEngine.getInstance());
    }

    /** Shows the station being played, which may not be the one clicked if that one is off air. */
    private void renderStatus(GuiGraphics graphics, AudioEngine engine) {
        TrackInfo current = engine.getCurrentTrack();
        TrackInfo failed = engine.getFailedTrack();
        if (current != null && current.sourceType() == AudioSourceType.RADIO_STREAM) {
            boolean connecting = engine.getState() == PlaybackState.BUFFERING;
            graphics.drawCenteredString(font, Component.translatable(
                            connecting ? "craftfm.radio.connecting" : "craftfm.radio.playing", current.title()),
                    width / 2, 19, connecting ? 0xFFFF55 : 0x55FF55);
        } else if (failed != null && failed.sourceType() == AudioSourceType.RADIO_STREAM) {
            graphics.drawCenteredString(font, Component.translatable("craftfm.radio.error"),
                    width / 2, 19, 0xFF5555);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private class StationList extends ObjectSelectionList<StationList.Entry> {

        public StationList() {
            super(RadioBrowserScreen.this.minecraft, RadioBrowserScreen.this.width,
                    RadioBrowserScreen.this.height - 60, 30, 20);
            List<RadioStation> stations = RadioStationRegistry.getInstance().getStations();
            for (RadioStation s : stations) addEntry(new Entry(s));
        }

        class Entry extends ObjectSelectionList.Entry<Entry> {
            private final RadioStation station;

            Entry(RadioStation station) { this.station = station; }

            @Override
            public void render(GuiGraphics g, int index, int top, int left, int w, int h,
                               int mx, int my, boolean hovered, float partial) {
                g.drawString(minecraft.font, station.name(), left + 4, top + 2, 0xFFFFFF);
                g.drawString(minecraft.font, station.genre(), left + 4, top + 11, 0x888888);
            }

            @Override
            public boolean mouseClicked(double mx, double my, int button) {
                long now = System.currentTimeMillis();
                StationList.this.setSelected(this);
                playStation(station);
                return true;
            }

            @Override
            public Component getNarration() { return Component.literal(station.name()); }
        }
    }
}
