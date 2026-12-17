package dev.mendinginfo;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

final class DurabilityColorScreen extends Screen {
    private static final int BAND_COUNT = MendingConfig.DEFAULT_BANDS.size();
    private static final int ROW_STEP = 23;
    private static final int LEFT_OFFSET = 123;
    private static final int LABEL_COLOR = 0xFFC4D1DF;
    private final Screen parent;
    private final MendingConfig config;
    private final MendingConfig draft = new MendingConfig();
    private final TextFieldWidget[] minimums = new TextFieldWidget[BAND_COUNT];
    private final TextFieldWidget[] colors = new TextFieldWidget[BAND_COUNT];
    private ButtonWidget save;
    private int top;

    DurabilityColorScreen(Screen parent, MendingConfig config) {
        super(Text.literal("Durability colors"));
        this.parent = parent;
        this.config = config;
        draft.hudBottlesVisible = false;
        draft.hudHighlights = config.hudHighlights;
        draft.greenHighlights = config.greenHighlights;
        draft.hudOrder = config.hudOrder;
        draft.highlightOpacity = config.highlightOpacity;
        draft.customColors = true;
        draft.bands = config.bands;
        if (config.display == MendingConfig.DurabilityDisplay.PERCENT) draft.display = config.display;
    }

    @Override
    protected void init() {
        int left = width / 2 - LEFT_OFFSET;
        top = Math.max(8, (height - 214) / 2) + 40;
        for (int i = 0; i < BAND_COUNT; i++) {
            var band = config.bands.get(i);
            int y = top + 34 + i * ROW_STEP;
            colors[i] = field(left + 151, y, 68, 7, "Hex color for range " + (i + 1),
                    colors[i] == null ? ColorInput.hex(band.rgb()) : colors[i].getText());
            if (i > 0) {
                minimums[i] = field(left + 15, y, 41, 3, "Minimum percent for range " + (i + 1),
                        minimums[i] == null ? Integer.toString(band.minimum()) : minimums[i].getText());
            }
        }

        int buttonY = top + 147;
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset colors"), widget -> resetColors())
                .dimensions(left, buttonY, 69, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Use vanilla"), widget -> {
            config.useXpPriority = false;
            config.customColors = false;
            config.save();
            close();
        }).dimensions(left + 73, buttonY, 66, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), widget -> close())
                .dimensions(left + 143, buttonY, 50, 20).build());
        save = addDrawableChild(ButtonWidget.builder(Text.literal("Save"), widget -> {
            config.useXpPriority = false;
            config.bands = draft.bands;
            config.customColors = true;
            config.save();
            close();
        }).dimensions(left + 197, buttonY, 49, 20).build());
        for (int i = 0; i < BAND_COUNT; i++) {
            colors[i].setChangedListener(value -> validate());
            if (i > 0) minimums[i].setChangedListener(value -> validate());
        }
        validate();
    }

    private TextFieldWidget field(int x, int y, int width, int maxLength, String label, String text) {
        var field = addDrawableChild(new TextFieldWidget(textRenderer, x, y, width, 20, Text.literal(label)));
        field.setMaxLength(maxLength);
        field.setText(text);
        return field;
    }

    private void resetColors() {
        for (int i = 0; i < BAND_COUNT; i++) {
            var band = MendingConfig.DEFAULT_BANDS.get(i);
            colors[i].setText(ColorInput.hex(band.rgb()));
            if (i > 0) minimums[i].setText(Integer.toString(band.minimum()));
        }
    }

    private void validate() {
        var bands = readBands();
        save.active = MendingConfig.validBands(bands);
        if (save.active) draft.bands = List.copyOf(bands);
    }

    private List<MendingConfig.Band> readBands() {
        var bands = new ArrayList<MendingConfig.Band>(BAND_COUNT);
        for (int i = 0; i < BAND_COUNT; i++) {
            bands.add(new MendingConfig.Band(minimum(i), ColorInput.parse(colors[i].getText())));
        }
        return bands;
    }

    private int minimum(int index) {
        if (index == 0) return 0;
        try {
            return Integer.parseInt(minimums[index].getText());
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int left = width / 2 - LEFT_OFFSET;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top - 40, 0xFFFFFFFF);
        MendingPreview.drawColors(context, draft, width / 2, top - 10);
        context.drawTextWithShadow(textRenderer, "From %", left + 15, top + 22, LABEL_COLOR);
        context.drawTextWithShadow(textRenderer, "Through %", left + 74, top + 22, LABEL_COLOR);
        context.drawTextWithShadow(textRenderer, "Hex color", left + 151, top + 22, LABEL_COLOR);
        context.drawTextWithShadow(textRenderer, "0", left + 20, top + 40, LABEL_COLOR);
        for (int i = 0; i < BAND_COUNT; i++) {
            int y = top + 34 + i * ROW_STEP;
            int upper = i == BAND_COUNT - 1 ? 100 : minimum(i + 1) - 1;
            String last = upper >= minimum(i) && upper <= 100 ? Integer.toString(upper) : "—";
            context.drawTextWithShadow(textRenderer, last, left + 77, y + 6, LABEL_COLOR);
            ColorInput.swatch(context, colors[i], left + 225, y + 2);
        }
        if (!save.active) {
            context.drawCenteredTextWithShadow(textRenderer, "Use increasing percentages and six-digit hex colors.",
                    width / 2, top + 132, 0xFFFFAA55);
        } else if (config.useXpPriority) {
            context.drawCenteredTextWithShadow(textRenderer, "Saving switches to durability colors.",
                    width / 2, top + 132, LABEL_COLOR);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
