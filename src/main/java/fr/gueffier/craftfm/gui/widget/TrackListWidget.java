package fr.gueffier.craftfm.gui.widget;

import fr.gueffier.craftfm.audio.TrackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
        private long lastClickTime;

        public TrackEntry(TrackInfo track) {
            this.track = track;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width,
                           int height, int mouseX, int mouseY, boolean isHovered, float partialTick) {
            String title = track.displayTitle();
            String artist = track.artist();
            graphics.drawString(Minecraft.getInstance().font, title, left + 4, top + 2, 0xFFFFFF);
            if (!artist.isBlank()) {
                graphics.drawString(Minecraft.getInstance().font, artist, left + 4, top + 12, 0xAAAAAA);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            long now = System.currentTimeMillis();
            if (now - lastClickTime < 500 && onDoubleClick != null) {
                onDoubleClick.accept(track);
            }
            lastClickTime = now;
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
