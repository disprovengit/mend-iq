package dev.mendinginfo;

import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.time.Duration;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

final class MendingSettingsScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFC4D1DF;
    private final Screen parent;
    private final MendingConfig config = MendingInfoClient.config;
    private final ButtonWidget[] displays = new ButtonWidget[3];
    private ButtonWidget keyButton;
    private boolean binding;
    private MendingPreview preview;
    private int left;
    private int controlsWidth;
    private int half;
    private int top, step, buttonHeight;
    private ButtonWidget move;

    private void updateMove() {
        move.active = config.visible || config.hudBottlesVisible;
    }

    MendingSettingsScreen(Screen parent) {
        super(Text.literal("Disproven's Mend IQ"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        boolean compact = width < 362;
        controlsWidth = compact ? 204 : 246;
        int third = (controlsWidth - 6) / 3;
        half = (controlsWidth - 4) / 2;
        preview = new MendingPreview(client, width - controlsWidth - 20);
        left = (width - controlsWidth - 10 - preview.width) / 2;
        int middle = left + half + 4;
        int previewLeft = left + controlsWidth + 10;
        int guiPixels = client.getWindow().getScaleFactor();
        int maximum = PixelScale.maximum(client);
        config.migrateScales(guiPixels, maximum);
        int hudPixels = PixelScale.resolve(config.hudGuiScale, guiPixels, maximum);
        step = Math.clamp((height - 64) / 10, 17, 24);
        buttonHeight = Math.min(20, step - 2);
        top = Math.max(3, (height - (10 * step + 54)) / 2);
        int y = top + 15;
        toggle("Mend IQ", "Turn off all overlays and bottle calculations without changing your settings.",
                left, y, half, () -> config.enabled, MendingInfoClient::setEnabled);
        binding = false;
        keyButton = button(keyLabel(), "Press a key to toggle Mend IQ in game. Esc clears the binding. Click away to cancel.",
                middle, y, half, () -> {
                    binding = true;
                    keyButton.setMessage(Text.literal("Press a key..."));
                });

        y += step + 13;
        move = button("Move HUD", "Drag the HUD or use arrow keys. Show armor or bottles first.",
                left, y, half, () -> client.setScreen(new HudPositionScreen(this)));
        button("Armor order", "Swap any two armor slots or reverse the entire row.",
                middle, y, half, () -> client.setScreen(new ArmorOrderScreen(this)));
        y += step;
        toggle("Armor HUD", "Show the armor slots and durability.", left, y, half,
                () -> config.visible, visible -> { config.visible = visible; updateMove(); });
        scale("HUD scale", "Auto follows Minecraft's current GUI scale.", middle, y, maximum, config.hudGuiScale,
                value -> { config.hudGuiScale = value; clearAndInit(); });
        y += step;
        displays[0] = button("Bar only", "Use Minecraft's item durability bar.", left, y, third,
                () -> config.display = MendingConfig.DurabilityDisplay.BAR_ONLY);
        displays[1] = button(compact ? "Points" : "Points + bar", "Show exact durability points above each armor slot.",
                left + third + 3, y, third, () -> config.display = MendingConfig.DurabilityDisplay.POINTS);
        displays[2] = button(compact ? "Percent" : "Percent + bar", "Show the percentage remaining above each armor slot.",
                left + controlsWidth - third, y, third, () -> config.display = MendingConfig.DurabilityDisplay.PERCENT);

        y += step + 13;
        toggle("HUD bottles", "Show bottle estimates on the armor HUD.", left, y, half,
                () -> config.hudBottlesVisible, visible -> { config.hudBottlesVisible = visible; updateMove(); });
        updateMove();
        scale(compact ? "HUD size" : "HUD bottle scale", "Auto matches the armor HUD. The largest size fits its armor slots.",
                middle, y, hudPixels, config.hudBottleGuiScale, value -> config.hudBottleGuiScale = value);
        y += step;
        toggle("Inventory", "Show bottle estimates beside equipped armor in your inventory.", left, y, half,
                () -> config.inventoryVisible, visible -> config.inventoryVisible = visible);
        scale(compact ? "Inv. size" : "Inv. bottle scale", "Auto matches Minecraft's inventory scale.",
                middle, y, guiPixels, config.inventoryBottleGuiScale, value -> config.inventoryBottleGuiScale = value);
        y += step;
        toggle("Stack counts", "Place the number over each bottle. Turn off for side-by-side counts.",
                left, y, half, () -> config.stackedBottles, enabled -> config.stackedBottles = enabled);
        toggle("Bottle glint", "Show the enchantment glint on the mod's XP bottles.",
                middle, y, half, () -> config.bottleGlint, enabled -> config.bottleGlint = enabled);

        y += step + 13;
        toggle("HUD tint", "Tint armor slots on the HUD. Numbers keep their colors when this is off.",
                left, y, third, () -> config.hudHighlights, enabled -> config.hudHighlights = enabled);
        toggle("Inv. tint", "Tint armor in your inventory, including pieces you take off.",
                left + third + 3, y, third, () -> config.armorHighlights, enabled -> config.armorHighlights = enabled);
        toggle("Zero XP", "Highlight pieces assigned zero bottles.",
                left + controlsWidth - third, y, third, () -> config.greenHighlights, enabled -> config.greenHighlights = enabled);
        y += step;
        button(config.useXpPriority ? "Color: XP priority" : "Color: Durability",
                "Color numbers and tints by durability or by bottles needed. Ties share a priority color.",
                left, y, half, () -> {
                    config.useXpPriority = !config.useXpPriority;
                    clearAndInit();
                });
        addDrawableChild(new SliderWidget(middle, y, half, buttonHeight, opacityLabel(), config.highlightOpacity / 100.0) {
            @Override
            protected void applyValue() {
                config.highlightOpacity = (int) Math.round(value * 100);
            }

            @Override
            protected void updateMessage() {
                setMessage(opacityLabel());
            }
        }).setTooltip(Tooltip.of(Text.literal("Adjust the tint opacity on the HUD and in your inventory.")));
        y += step;
        button("XP colors", "Customize each XP priority color and the color for zero bottles.",
                left, y, half, () -> client.setScreen(new PriorityColorScreen(this, config)));
        button("Durability colors", "Use Minecraft's durability colors or set custom colors by percentage.",
                middle, y, half, () -> client.setScreen(new DurabilityColorScreen(this, config)));
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), widget -> close())
                .dimensions(previewLeft, Math.max(y, (height + preview.height()) / 2 + 4), preview.width, buttonHeight).build());
        for (var child : children()) {
            if (child instanceof ClickableWidget widget) {
                widget.setTooltipDelay(Duration.ofMillis(600));
            }
        }
    }

    private String keyLabel() {
        if (config.toggleKey != null) {
            try {
                return "Key: " + InputUtil.fromTranslationKey(config.toggleKey).getLocalizedText().getString();
            } catch (RuntimeException invalidKey) {
                config.toggleKey = null;
            }
        }
        return "Key: Unbound";
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (!binding) return super.keyPressed(input);
        config.toggleKey = input.key() == InputUtil.GLFW_KEY_ESCAPE ? null : InputUtil.fromKeyCode(input).getTranslationKey();
        binding = false;
        keyButton.setMessage(Text.literal(keyLabel()));
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (binding) {
            binding = false;
            keyButton.setMessage(Text.literal(keyLabel()));
        }
        return super.mouseClicked(click, doubled);
    }

    private Text opacityLabel() {
        return Text.literal("Opacity: " + config.highlightOpacity + "%");
    }

    private void scale(String label, String help, int x, int y, int max, int setting, IntConsumer apply) {
        var options = IntStream.rangeClosed(PixelScale.AUTO, max).boxed().toList();
        addDrawableChild(CyclingButtonWidget.<Integer>builder(
                        value -> value == PixelScale.AUTO ? Text.translatable("options.guiScale.auto") : Text.literal(value.toString()),
                        Math.clamp(setting, PixelScale.AUTO, max))
                .values(options).tooltip(value -> Tooltip.of(Text.literal(help)))
                .build(x, y, half, buttonHeight, Text.literal(label), (button, value) -> apply.accept(value)));
    }

    private ButtonWidget button(String label, String help, int x, int y, int width, Runnable callback) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), widget -> callback.run())
                .tooltip(Tooltip.of(Text.literal(help))).dimensions(x, y, width, buttonHeight).build());
    }

    private void toggle(String label, String help, int x, int y, int width, BooleanSupplier enabled, Consumer<Boolean> apply) {
        addDrawableChild(ButtonWidget.builder(toggleMessage(label, enabled.getAsBoolean()), widget -> {
            boolean next = !enabled.getAsBoolean();
            apply.accept(next);
            widget.setMessage(toggleMessage(label, next));
        }).tooltip(Tooltip.of(Text.literal(help))).dimensions(x, y, width, buttonHeight).build());
    }

    private static Text toggleMessage(String label, boolean enabled) {
        return Text.literal(label + (enabled ? ": On" : ": Off"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int previewTop = Math.max(top + 14, (height - preview.height() - 18) / 2);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top, 0xFFFFFFFF);
        int first = top + 16 + step;
        section(context, "Armor HUD", first);
        section(context, "XP bottles", first + 3 * step + 13);
        section(context, "Colors & highlights", first + 6 * step + 26);
        underline(context, displays[config.display.ordinal()]);
        int previewLeft = left + controlsWidth + 10;
        if (config.enabled) {
            preview.render(context, config, previewLeft, previewTop);
        } else {
            context.drawCenteredTextWithShadow(textRenderer, "Mend IQ is off", previewLeft + preview.width / 2, top + 121, TEXT_COLOR);
        }
    }

    private void section(DrawContext context, String label, int y) {
        int center = left + controlsWidth / 2;
        int gap = textRenderer.getWidth(label) / 2 + 7;
        context.fill(left, y + 4, center - gap, y + 5, 0x90798798);
        context.fill(center + gap, y + 4, left + controlsWidth, y + 5, 0x90798798);
        context.drawCenteredTextWithShadow(textRenderer, label, center, y, 0xFF95E8D9);
    }

    private static void underline(DrawContext context, ButtonWidget widget) {
        context.fill(widget.getX() + 3, widget.getBottom() - 3, widget.getRight() - 3, widget.getBottom() - 2,
                0xFF7CE3AF);
    }

    @Override
    public void close() {
        config.save();
        client.setScreen(parent);
    }
}
