package dev.mendinginfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

final class PriorityColorScreen extends Screen {
    private static final String[] LABELS = {"Most bottles", "Second most", "Third most", "Fourth most", "Zero bottles"};
    private final Screen parent;
    private final MendingConfig config;
    private final MendingConfig draft = new MendingConfig();
    private final EditBox[] fields = new EditBox[LABELS.length];
    private Button save;
    private int top;

    PriorityColorScreen(Screen parent, MendingConfig config) {
        super(Component.literal("XP priority colors"));
        this.parent = parent;
        this.config = config;
        draft.hudOrder = config.hudOrder;
        draft.highlightOpacity = config.highlightOpacity;
        draft.useXpPriority = true;
        draft.priorityColors = config.priorityColors;
        draft.hudBottlesVisible = false;
        draft.hudHighlights = config.hudHighlights;
        draft.greenHighlights = config.greenHighlights;
        if (config.display == MendingConfig.DurabilityDisplay.PERCENT) draft.display = config.display;
    }

    @Override
    protected void init() {
        int left = width / 2 - 108;
        top = (height - 222) / 2;
        for (int i = 0; i < fields.length; i++) {
            String value = fields[i] == null ? ColorInput.hex(config.priorityColors.get(i)) : fields[i].getValue();
            var field = new EditBox(font, left + 111, top + 65 + i * 23, 76, 20,
                    Component.literal(LABELS[i] + " hex color"));
            field.setMaxLength(7);
            field.setValue(value);
            field.setResponder(input -> validateColors());
            fields[i] = addRenderableWidget(field);
        }
        int y = top + 202;
        addRenderableWidget(Button.builder(Component.literal("Reset colors"), button -> {
            for (int i = 0; i < fields.length; i++) fields[i].setValue(ColorInput.hex(MendingConfig.DEFAULT_PRIORITY.get(i)));
        }).bounds(left, y, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(left + 84, y, 64, 20).build());
        save = addRenderableWidget(Button.builder(Component.literal("Save"), button -> {
            config.priorityColors = draft.priorityColors;
            config.useXpPriority = true;
            config.save();
            onClose();
        }).bounds(left + 152, y, 64, 20).build());
        validateColors();
    }

    private void validateColors() {
        var colors = Arrays.stream(fields).map(field -> ColorInput.parse(field.getValue())).toList();
        save.active = !colors.contains(-1);
        if (save.active) draft.priorityColors = colors;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        int left = width / 2 - 108;
        context.centeredText(font, title, width / 2, top, 0xFFFFFFFF);
        MendingPreview.drawColors(context, draft, width / 2, top + 23);
        context.text(font, "XP priority", left, top + 53, 0xFFC4D1DF);
        context.text(font, "Hex color", left + 111, top + 53, 0xFFC4D1DF);
        for (int i = 0; i < fields.length; i++) {
            int y = fields[i].getY();
            context.text(font, LABELS[i], left, y + 6, 0xFFFFFFFF);
            ColorInput.swatch(context, fields[i], left + 196, y + 2);
        }
        if (!save.active) {
            context.centeredText(font, "Use six hex digits per color.", width / 2, top + 186, 0xFFFFAA55);
        } else if (!config.useXpPriority) {
            context.centeredText(font, "Saving switches to XP priority.", width / 2, top + 186, 0xFFC4D1DF);
        }
    }

    @Override
    public void onClose() {
        ScreenBridge.open(parent);
    }
}
