package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.LoopPlayer;
import fr.gueffier.craftfm.audio.PlaybackState;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.source.radio.RadioStation;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.List;

public class RadioBrowserScreen extends Screen {

    private final Screen parent;
    private StationList stationList;

    public RadioBrowserScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.craftfm.radio"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        RadioStationRegistry.getInstance().load();

        stationList = new StationList();
        addRenderableWidget(stationList);

        addRenderableWidget(Button.builder(Component.translatable("craftfm.gui.back"), b -> minecraft.gui.setScreen(parent))
                .bounds(8, height - 24, 80, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("craftfm.radio.add_station"), b -> minecraft.gui.setScreen(new AddRadioScreen(this)))
                .bounds(width - 108, height - 24, 100, 20).build());
    }

    private void removeStation(RadioStation station) {
        if (!RadioStationRegistry.getInstance().removeStation(station)) return;
        double scroll = stationList.scrollAmount();
        rebuildWidgets();
        stationList.setScrollAmount(scroll);
    }

    private void playStation(RadioStation station) {
        LoopPlayer.play(RadioStationRegistry.toTrack(station));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
        if (AudioEngine.isInitialised()) renderStatus(graphics, AudioEngine.getInstance());
    }

    /** Shows the station being played, which may not be the one clicked if that one is off air. */
    private void renderStatus(GuiGraphicsExtractor graphics, AudioEngine engine) {
        TrackInfo current = engine.getCurrentTrack();
        TrackInfo failed = engine.getFailedTrack();
        if (current != null && current.sourceType() == AudioSourceType.RADIO_STREAM) {
            boolean connecting = engine.getState() == PlaybackState.BUFFERING;
            graphics.centeredText(font, Component.translatable(
                            connecting ? "craftfm.radio.connecting" : "craftfm.radio.playing", current.title()),
                    width / 2, 19, connecting ? 0xFFFFFF55 : 0xFF55FF55);
        } else if (failed != null && failed.sourceType() == AudioSourceType.RADIO_STREAM) {
            graphics.centeredText(font, Component.translatable("craftfm.radio.error"),
                    width / 2, 19, 0xFFFF5555);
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
            private static final int REMOVE_WIDTH = 16;

            private final RadioStation station;
            /** Bundled stations cannot be removed. */
            private final boolean removable;

            Entry(RadioStation station) {
                this.station = station;
                this.removable = RadioStationRegistry.getInstance().isUserStation(station);
            }

            private boolean isOverRemove(double mx) {
                int right = getContentX() + getContentWidth();
                return removable && mx >= right - REMOVE_WIDTH && mx < right;
            }

            @Override
            public void extractContent(GuiGraphicsExtractor g, int mouseX, int mouseY, boolean hovered, float a) {
                String name = minecraft.font.plainSubstrByWidth(station.name(), getContentWidth() - 8 - REMOVE_WIDTH);
                g.text(minecraft.font, name, getContentX() + 4, getContentY() + 2, 0xFFFFFFFF);
                g.text(minecraft.font, station.genre(), getContentX() + 4, getContentY() + 11, 0xFF888888);
                if (removable) {
                    boolean overRemove = hovered && isOverRemove(mouseX);
                    g.centeredText(minecraft.font, "✕", getContentX() + getContentWidth() - REMOVE_WIDTH / 2, getContentY() + 4,
                            overRemove ? 0xFFFF5555 : 0xFFAAAAAA);
                    if (overRemove) g.setTooltipForNextFrame(Component.translatable("craftfm.radio.remove"), mouseX, mouseY);
                }
            }

            @Override
            public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                if (isOverRemove(event.x())) {
                    removeStation(station);
                    return true;
                }
                StationList.this.setSelected(this);
                playStation(station);
                return true;
            }

            @Override
            public Component getNarration() { return Component.literal(station.name()); }
        }
    }
}
