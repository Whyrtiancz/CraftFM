package fr.gueffier.craftfm.gui.widget;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.PlaybackState;
import fr.gueffier.craftfm.audio.TrackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/**
 * Bottom-of-screen playback controls: play/pause, prev, next, progress bar, volume.
 */
public class PlaybackControlsWidget extends AbstractWidget {

    @Nullable
    private final Supplier<TrackInfo> nextTrackSupplier;
    private final Runnable onPrev;
    private final Runnable onNext;

    private Button btnPlayPause;
    private Button btnPrev;
    private Button btnNext;

    public PlaybackControlsWidget(int x, int y, int width, int height,
                                   Supplier<TrackInfo> nextTrackSupplier,
                                   Runnable onPrev, Runnable onNext) {
        super(x, y, width, height, Component.empty());
        this.nextTrackSupplier = nextTrackSupplier;
        this.onPrev = onPrev;
        this.onNext = onNext;
        buildButtons();
    }

    private void buildButtons() {
        int bw = 20, bh = 20;
        int cx = getX() + getWidth() / 2;
        int by = getY() + 2;

        btnPrev = Button.builder(Component.literal("◀◀"), b -> onPrev.run())
                .bounds(cx - 46, by, bw, bh).build();
        btnPlayPause = Button.builder(Component.literal("▶"), b -> togglePlayPause())
                .bounds(cx - 10, by, 20, bh).build();
        btnNext = Button.builder(Component.literal("▶▶"), b -> onNext.run())
                .bounds(cx + 26, by, bw, bh).build();
    }

    private void togglePlayPause() {
        if (!AudioEngine.isInitialised()) return;
        AudioEngine engine = AudioEngine.getInstance();
        if (engine.getState() == PlaybackState.PLAYING) {
            engine.pause();
        } else if (engine.getState() == PlaybackState.PAUSED) {
            engine.resume();
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Background bar
        graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0xCC000000);

        // Track info
        if (AudioEngine.isInitialised()) {
            TrackInfo track = AudioEngine.getInstance().getCurrentTrack();
            if (track != null) {
                graphics.text(Minecraft.getInstance().font,
                        track.toShortString(), getX() + 8, getY() + 6, 0xFFFFFFFF);
            }

            // Progress bar
            long pos = AudioEngine.getInstance().getPositionMs();
            long dur = track != null ? track.durationMs() : 0;
            if (dur > 0) {
                int barX = getX() + 8;
                int barY = getY() + getHeight() - 6;
                int barW = getWidth() - 16;
                int filled = (int) (barW * pos / dur);
                graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF555555);
                graphics.fill(barX, barY, barX + filled, barY + 3, 0xFF4CAF50);
            }
        }

        // Render child buttons
        btnPrev.extractRenderState(graphics, mouseX, mouseY, a);
        btnPlayPause.extractRenderState(graphics, mouseX, mouseY, a);
        btnNext.extractRenderState(graphics, mouseX, mouseY, a);

        // Update play/pause label
        if (AudioEngine.isInitialised()) {
            PlaybackState state = AudioEngine.getInstance().getState();
            btnPlayPause.setMessage(state == PlaybackState.PLAYING
                    ? Component.literal("⏸") : Component.literal("▶"));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return btnPrev.mouseClicked(event, doubleClick)
                || btnPlayPause.mouseClicked(event, doubleClick)
                || btnNext.mouseClicked(event, doubleClick);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}
}
