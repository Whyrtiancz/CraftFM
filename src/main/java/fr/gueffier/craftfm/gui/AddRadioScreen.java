package fr.gueffier.craftfm.gui;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.source.radio.RadioStation;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/** Form to add a radio station, which is only added once it answered, unless the user insists. */
public class AddRadioScreen extends Screen {

    private static final int GREY = 0xFFAAAAAA;
    private static final int YELLOW = 0xFFFFFF55;
    private static final int RED = 0xFFFF5555;

    private final Screen parent;
    private EditBox nameField;
    private EditBox urlField;
    private Button addButton;

    private Component status = Component.empty();
    private int statusColor = GREY;
    private boolean checking = false;
    /** The station did not answer: the button now adds it anyway. */
    private boolean unreachable = false;
    /** Identifies the last check, so that the result of an outdated one is ignored. */
    private int checkId = 0;

    public AddRadioScreen(Screen parent) {
        super(Component.translatable("craftfm.radio.add_station"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // Also called when the window is resized: keep what was typed
        String name = nameField == null ? "" : nameField.getValue();
        String url = urlField == null ? "" : urlField.getValue();

        int fieldWidth = Math.min(300, width - 40);
        int left = (width - fieldWidth) / 2;
        nameField = addField(left, height / 2 - 52, fieldWidth, 64, "craftfm.radio.station_name", name);
        urlField = addField(left, height / 2 - 16, fieldWidth, 1024, "craftfm.radio.stream_url", url);

        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 - 124, height / 2 + 62, 120, 20).build());
        addButton = addRenderableWidget(Button.builder(Component.empty(), b -> submit())
                .bounds(width / 2 + 4, height / 2 + 62, 120, 20).build());
        updateButton();
        setInitialFocus(nameField);
    }

    private EditBox addField(int x, int y, int fieldWidth, int maxLength, String labelKey, String value) {
        EditBox field = new EditBox(font, x, y, fieldWidth, 18, Component.translatable(labelKey));
        field.setMaxLength(maxLength);
        field.setValue(value);
        field.setResponder(text -> resetCheck());
        return addRenderableWidget(field);
    }

    /** Whatever was found out no longer applies once a field changed. */
    private void resetCheck() {
        checkId++;
        checking = false;
        unreachable = false;
        setStatus(Component.empty(), GREY);
        updateButton();
    }

    private void updateButton() {
        addButton.active = !checking;
        addButton.setMessage(Component.translatable(unreachable ? "craftfm.radio.add_anyway" : "craftfm.gui.add"));
    }

    private void setStatus(Component message, int color) {
        status = message;
        statusColor = color;
    }

    private void submit() {
        if (checking) return;
        RadioStation station = new RadioStation(nameField.getValue().strip(), urlField.getValue().strip(), "", "");
        RadioStationRegistry.Problem problem = RadioStationRegistry.getInstance().check(station);
        if (problem != null) {
            setStatus(Component.translatable(problem.translationKey()), RED);
            return;
        }
        if (unreachable) {
            add(station);
            return;
        }

        checking = true;
        updateButton();
        setStatus(Component.translatable("craftfm.radio.connecting", station.name()), YELLOW);
        int id = ++checkId;
        AudioEngine.getInstance().testStream(station.streamUrl(), answered -> {
            if (id != checkId) return;
            checking = false;
            if (answered) {
                add(station);
            } else {
                unreachable = true;
                setStatus(Component.translatable("craftfm.radio.unreachable"), RED);
            }
            updateButton();
        });
    }

    private void add(RadioStation station) {
        if (RadioStationRegistry.getInstance().addStation(station)) {
            onClose();
        } else {
            setStatus(Component.translatable("craftfm.radio.save_failed"), RED);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean enter = event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER;
        if (enter && getFocused() instanceof EditBox) {
            submit();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Draws the blurred background: anything drawn before it would be hidden.
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
        graphics.text(font, nameField.getMessage(), nameField.getX(), nameField.getY() - 11, 0xFFFFFFFF);
        graphics.text(font, urlField.getMessage(), urlField.getX(), urlField.getY() - 11, 0xFFFFFFFF);
        drawWrapped(graphics, Component.translatable("craftfm.radio.url_hint"), height / 2 + 7, GREY);
        drawWrapped(graphics, status, height / 2 + 36, statusColor);
    }

    private void drawWrapped(GuiGraphicsExtractor graphics, Component text, int y, int color) {
        for (FormattedCharSequence line : font.split(text, urlField.getWidth())) {
            graphics.centeredText(font, line, width / 2, y, color);
            y += font.lineHeight + 1;
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    /** Leaving the form cancels the check: the station must not be added afterwards. */
    @Override
    public void removed() {
        checkId++;
        checking = false;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
