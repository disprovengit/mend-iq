package dev.mendinginfo;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Arrays;

final class PriorityColorScreen extends Screen {
    private static final String[] LABELS = {"Most bottles", "Second most", "Third most", "Fourth most", "Zero bottles"};
    private final Screen parent;
    private final MendingConfig config;
    private final MendingConfig draft = new MendingConfig();
    private final TextFieldWidget[] fields = new TextFieldWidget[LABELS.length];
    private ButtonWidget save;
    private int top;

    PriorityColorScreen(Screen parent, MendingConfig config) {
        super(Text.literal("XP priority colors"));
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
            String value = fields[i] == null ? ColorInput.hex(config.priorityColors.get(i)) : fields[i].getText();
            var field = new TextFieldWidget(textRenderer, left + 111, top + 65 + i * 23, 76, 20,
                    Text.literal(LABELS[i] + " hex color"));
            field.setMaxLength(7);
            field.setText(value);
            field.setChangedListener(input -> validateColors());
            fields[i] = addDrawableChild(field);
        }
        int y = top + 202;
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset colors"), button -> {
            for (int i = 0; i < fields.length; i++) fields[i].setText(ColorInput.hex(MendingConfig.DEFAULT_PRIORITY.get(i)));
        }).dimensions(left, y, 80, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Cancel"), button -> close())
                .dimensions(left + 84, y, 64, 20).build());
        save = addDrawableChild(ButtonWidget.builder(Text.literal("Save"), button -> {
            config.priorityColors = draft.priorityColors;
            config.useXpPriority = true;
            config.save();
            close();
        }).dimensions(left + 152, y, 64, 20).build());
        validateColors();
    }

    private void validateColors() {
        var colors = Arrays.stream(fields).map(field -> ColorInput.parse(field.getText())).toList();
        save.active = !colors.contains(-1);
        if (save.active) draft.priorityColors = colors;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int left = width / 2 - 108;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top, 0xFFFFFFFF);
        MendingPreview.drawColors(context, draft, width / 2, top + 23);
        context.drawTextWithShadow(textRenderer, "XP priority", left, top + 53, 0xFFC4D1DF);
        context.drawTextWithShadow(textRenderer, "Hex color", left + 111, top + 53, 0xFFC4D1DF);
        for (int i = 0; i < fields.length; i++) {
            int y = fields[i].getY();
            context.drawTextWithShadow(textRenderer, LABELS[i], left, y + 6, 0xFFFFFFFF);
            ColorInput.swatch(context, fields[i], left + 196, y + 2);
        }
        if (!save.active) {
            context.drawCenteredTextWithShadow(textRenderer, "Use six hex digits per color.", width / 2, top + 186, 0xFFFFAA55);
        } else if (!config.useXpPriority) {
            context.drawCenteredTextWithShadow(textRenderer, "Saving switches to XP priority.", width / 2, top + 186, 0xFFC4D1DF);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
