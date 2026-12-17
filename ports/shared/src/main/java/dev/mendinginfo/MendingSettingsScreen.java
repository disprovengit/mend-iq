package dev.mendinginfo;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.time.Duration;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;

final class MendingSettingsScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFC4D1DF;
    private final Screen parent;
    private final MendingConfig config = MendingInfoClient.config;
    private final Button[] displays = new Button[3];
    private Button keyButton;
    private boolean binding;
    private MendingPreview preview;
    private int left;
    private int controlsWidth;
    private int half;
    private int top, step, buttonHeight;
    private Button move;

    private void updateMove() {
        move.active = config.visible || config.hudBottlesVisible;
    }

    MendingSettingsScreen(Screen parent) {
        super(Component.literal("Disproven's Mend IQ"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        boolean compact = width < 362;
        controlsWidth = compact ? 204 : 246;
        int third = (controlsWidth - 6) / 3;
        half = (controlsWidth - 4) / 2;
        preview = new MendingPreview(minecraft, width - controlsWidth - 20);
        left = (width - controlsWidth - 10 - preview.width) / 2;
        int middle = left + half + 4;
        int previewLeft = left + controlsWidth + 10;
        int guiPixels = minecraft.getWindow().getGuiScale();
        int maximum = PixelScale.maximum(minecraft);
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
                    keyButton.setMessage(Component.literal("Press a key..."));
                });

        y += step + 13;
        move = button("Move HUD", "Drag the HUD or use arrow keys. Show armor or bottles first.",
                left, y, half, () -> ScreenBridge.open(new HudPositionScreen(this)));
        button("Armor order", "Swap any two armor slots or reverse the entire row.",
                middle, y, half, () -> ScreenBridge.open(new ArmorOrderScreen(this)));
        y += step;
        toggle("Armor HUD", "Show the armor slots and durability.", left, y, half,
                () -> config.visible, visible -> { config.visible = visible; updateMove(); });
        scale("HUD scale", "Auto follows Minecraft's current GUI scale.", middle, y, maximum, config.hudGuiScale,
                value -> { config.hudGuiScale = value; rebuildWidgets(); });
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
                    rebuildWidgets();
                });
        addRenderableWidget(new AbstractSliderButton(middle, y, half, buttonHeight, opacityLabel(), config.highlightOpacity / 100.0) {
            @Override
            protected void applyValue() {
                config.highlightOpacity = (int) Math.round(value * 100);
            }

            @Override
            protected void updateMessage() {
                setMessage(opacityLabel());
            }
        }).setTooltip(Tooltip.create(Component.literal("Adjust the tint opacity on the HUD and in your inventory.")));
        y += step;
        button("XP colors", "Customize each XP priority color and the color for zero bottles.",
                left, y, half, () -> ScreenBridge.open(new PriorityColorScreen(this, config)));
        button("Durability colors", "Use Minecraft's durability colors or set custom colors by percentage.",
                middle, y, half, () -> ScreenBridge.open(new DurabilityColorScreen(this, config)));
        addRenderableWidget(Button.builder(Component.literal("Done"), widget -> onClose())
                .bounds(previewLeft, Math.max(y, (height + preview.height()) / 2 + 4), preview.width, buttonHeight).build());
        for (var child : children()) {
            if (child instanceof AbstractWidget widget) {
                widget.setTooltipDelay(Duration.ofMillis(600));
            }
        }
    }

    private String keyLabel() {
        if (config.toggleKey != null) {
            try {
                return "Key: " + InputConstants.getKey(config.toggleKey).getDisplayName().getString();
            } catch (RuntimeException invalidKey) {
                config.toggleKey = null;
            }
        }
        return "Key: Unbound";
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (!binding) return super.keyPressed(input);
        config.toggleKey = input.key() == InputConstants.KEY_ESCAPE ? null : InputConstants.getKey(input).getName();
        binding = false;
        keyButton.setMessage(Component.literal(keyLabel()));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (binding) {
            binding = false;
            keyButton.setMessage(Component.literal(keyLabel()));
        }
        return super.mouseClicked(click, doubled);
    }

    private Component opacityLabel() {
        return Component.literal("Opacity: " + config.highlightOpacity + "%");
    }

    private void scale(String label, String help, int x, int y, int max, int setting, IntConsumer apply) {
        var options = IntStream.rangeClosed(PixelScale.AUTO, max).boxed().toList();
        addRenderableWidget(CycleButton.<Integer>builder(
                        value -> value == PixelScale.AUTO ? Component.translatable("options.guiScale.auto") : Component.literal(value.toString()),
                        Math.clamp(setting, PixelScale.AUTO, max))
                .withValues(options).withTooltip(value -> Tooltip.create(Component.literal(help)))
                .create(x, y, half, buttonHeight, Component.literal(label), (button, value) -> apply.accept(value)));
    }

    private Button button(String label, String help, int x, int y, int width, Runnable callback) {
        return addRenderableWidget(Button.builder(Component.literal(label), widget -> callback.run())
                .tooltip(Tooltip.create(Component.literal(help))).bounds(x, y, width, buttonHeight).build());
    }

    private void toggle(String label, String help, int x, int y, int width, BooleanSupplier enabled, Consumer<Boolean> apply) {
        addRenderableWidget(Button.builder(toggleMessage(label, enabled.getAsBoolean()), widget -> {
            boolean next = !enabled.getAsBoolean();
            apply.accept(next);
            widget.setMessage(toggleMessage(label, next));
        }).tooltip(Tooltip.create(Component.literal(help))).bounds(x, y, width, buttonHeight).build());
    }

    private static Component toggleMessage(String label, boolean enabled) {
        return Component.literal(label + (enabled ? ": On" : ": Off"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        int previewTop = Math.max(top + 14, (height - preview.height() - 18) / 2);
        context.centeredText(font, title, width / 2, top, 0xFFFFFFFF);
        int first = top + 16 + step;
        section(context, "Armor HUD", first);
        section(context, "XP bottles", first + 3 * step + 13);
        section(context, "Colors & highlights", first + 6 * step + 26);
        underline(context, displays[config.display.ordinal()]);
        int previewLeft = left + controlsWidth + 10;
        if (config.enabled) {
            preview.render(context, config, previewLeft, previewTop);
        } else {
            context.centeredText(font, "Mend IQ is off", previewLeft + preview.width / 2, top + 121, TEXT_COLOR);
        }
    }

    private void section(GuiGraphicsExtractor context, String label, int y) {
        int center = left + controlsWidth / 2;
        int gap = font.width(label) / 2 + 7;
        context.fill(left, y + 4, center - gap, y + 5, 0x90798798);
        context.fill(center + gap, y + 4, left + controlsWidth, y + 5, 0x90798798);
        context.centeredText(font, label, center, y, 0xFF95E8D9);
    }

    private static void underline(GuiGraphicsExtractor context, Button widget) {
        context.fill(widget.getX() + 3, widget.getBottom() - 3, widget.getRight() - 3, widget.getBottom() - 2,
                0xFF7CE3AF);
    }

    @Override
    public void onClose() {
        config.save();
        ScreenBridge.open(parent);
    }
}
