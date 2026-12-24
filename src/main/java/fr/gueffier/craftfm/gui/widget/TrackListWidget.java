package fr.gueffier.craftfm.gui.widget;

import fr.gueffier.craftfm.audio.TrackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;

public class TrackListWidget extends ObjectSelectionList<TrackListWidget.TrackEntry> {

    private Consumer<TrackInfo> onDoubleClick;

    public TrackListWidget(Minecraft mc, int width, int height, int y, int itemHeight) {
        super(mc, width, height, y, itemHeight);
    }

    public void setOnDoubleClick(Consumer<TrackInfo> callback) {
        this.onDoubleClick = callback;
    }

    public void setTracks(List<TrackInfo> tracks) {
        clearEntries();
        for (TrackInfo track : tracks) {
            addEntry(new TrackEntry(track));
        }
    }

    public class TrackEntry extends ObjectSelectionList.Entry<TrackEntry> {

        private final TrackInfo track;

        public TrackEntry(TrackInfo track) {
            this.track = track;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean isHovered, float a) {
            String title = track.displayTitle();
            String artist = track.artist();
            graphics.text(Minecraft.getInstance().font, title, getContentX() + 4, getContentY() + 2, 0xFFFFFFFF);
            if (!artist.isBlank()) {
                graphics.text(Minecraft.getInstance().font, artist, getContentX() + 4, getContentY() + 12, 0xFFAAAAAA);
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (doubleClick && onDoubleClick != null) {
                onDoubleClick.accept(track);
            }
            TrackListWidget.this.setSelected(this);
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.literal(track.toShortString());
        }

        public TrackInfo getTrack() { return track; }
    }
}
