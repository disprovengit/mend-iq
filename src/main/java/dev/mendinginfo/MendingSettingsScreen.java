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
    private int top;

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
        top = Math.max(5, (height - 229) / 2);
        toggle("Mend IQ", "Turn off all overlays and bottle calculations without changing your settings.",
                left, top + 11, half, () -> config.enabled, MendingInfoClient::setEnabled);
        binding = false;
        keyButton = button(keyLabel(), "Press a key to toggle Mend IQ in game. Esc clears the binding. Click away to cancel.",
                middle, top + 11, half, () -> {
                    binding = true;
                    keyButton.setMessage(Text.literal("Press a key..."));
                });
        displays[0] = button("Bar only", "Use Minecraft's item durability bar.", left, top + 34, third,
                () -> config.display = MendingConfig.DurabilityDisplay.BAR_ONLY);
        displays[1] = button(compact ? "Points" : "Points + bar", "Show exact durability points above each armor slot.",
                left + third + 3, top + 34, third,
                () -> config.display = MendingConfig.DurabilityDisplay.POINTS);
        displays[2] = button(compact ? "Percent" : "Percent + bar", "Show the percentage of durability remaining above each armor slot.",
                left + controlsWidth - third, top + 34, third,
                () -> config.display = MendingConfig.DurabilityDisplay.PERCENT);

        int outer = compact ? third : 77;
        toggle(compact ? "Armor" : "Armor HUD", "Show the armor slots and durability beside the hotbar.", left, top + 59, outer,
                () -> config.visible, visible -> config.visible = visible);
        toggle(compact ? "Bottles" : "HUD bottles", "Show bottle estimates beside the hotbar.",
                left + outer + 3, top + 59, controlsWidth - 2 * outer - 6,
                () -> config.hudBottlesVisible, visible -> config.hudBottlesVisible = visible);
        toggle(compact ? "Inv." : "Inventory", "Show bottle estimates beside the armor slots in the inventory.",
                left + controlsWidth - outer, top + 59, outer,
                () -> config.inventoryVisible, visible -> config.inventoryVisible = visible);

        int guiPixels = client.getWindow().getScaleFactor();
        int maximum = PixelScale.maximum(client);
        config.migrateScales(guiPixels, maximum);
        int hudPixels = PixelScale.resolve(config.hudGuiScale, guiPixels, maximum);
        scale("HUD scale", "Auto follows Minecraft's current GUI scale.", left, top + 84, maximum, config.hudGuiScale,
                value -> {
                    config.hudGuiScale = value;
                    clearAndInit();
                });
        addDrawableChild(new SliderWidget(middle, top + 84, half, 20, opacityLabel(), config.highlightOpacity / 100.0) {
            @Override
            protected void applyValue() {
                config.highlightOpacity = (int) Math.round(value * 100);
            }

            @Override
            protected void updateMessage() {
                setMessage(opacityLabel());
            }
        }).setTooltip(Tooltip.of(Text.literal("Adjust the tint opacity on the HUD and in your inventory. Numbers stay fully visible.")));
        scale(compact ? "HUD bottles" : "HUD bottle scale", "Auto matches the armor HUD. The largest size fits its armor slots.",
                left, top + 109, hudPixels, config.hudBottleGuiScale, value -> config.hudBottleGuiScale = value);
        scale(compact ? "Inv. bottles" : "Inv. bottle scale", "Auto matches Minecraft's inventory scale. The largest size fits its armor slots.",
                middle, top + 109, guiPixels, config.inventoryBottleGuiScale, value -> config.inventoryBottleGuiScale = value);
        toggle("Stack counts", "Place the number over each bottle like an inventory stack. Turn off for side-by-side counts.",
                left, top + 134, half, () -> config.stackedBottles, enabled -> config.stackedBottles = enabled);
        toggle("Bottle glint", "Show the enchantment glint on the mod's XP bottles.",
                middle, top + 134, half, () -> config.bottleGlint, enabled -> config.bottleGlint = enabled);
        toggle("HUD tint", "Tint armor slots beside the hotbar. The numbers keep their colors when this is off.",
                left, top + 159, third, () -> config.hudHighlights, enabled -> config.hudHighlights = enabled);
        toggle("Inv. tint", "Tint armor in your inventory, including pieces you take off.",
                left + third + 3, top + 159, third, () -> config.armorHighlights, enabled -> config.armorHighlights = enabled);
        toggle("Zero XP", "Highlight pieces assigned zero bottles.",
                left + controlsWidth - third, top + 159, third, () -> config.greenHighlights, enabled -> config.greenHighlights = enabled);
        button("XP colors", "Customize each XP priority color and the color for zero bottles.",
                left, top + 184, half, () -> client.setScreen(new PriorityColorScreen(this, config)));
        button("Durability colors", "Use Minecraft's durability colors or set custom colors by percentage.",
                middle, top + 184, half, () -> client.setScreen(new DurabilityColorScreen(this, config)));
        button(config.useXpPriority ? "Color: XP priority" : "Color: Durability",
                "Color numbers and tints by durability or by bottles needed. Ties share a priority color.",
                left, top + 209, half, () -> {
                    config.useXpPriority = !config.useXpPriority;
                    clearAndInit();
                });
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), widget -> close())
                .dimensions(middle, top + 209, half, 20).build());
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
                .build(x, y, half, 20, Text.literal(label), (button, value) -> apply.accept(value)));
    }

    private ButtonWidget button(String label, String help, int x, int y, int width, Runnable callback) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), widget -> callback.run())
                .tooltip(Tooltip.of(Text.literal(help))).dimensions(x, y, width, 20).build());
    }

    private void toggle(String label, String help, int x, int y, int width, BooleanSupplier enabled, Consumer<Boolean> apply) {
        addDrawableChild(ButtonWidget.builder(toggleMessage(label, enabled.getAsBoolean()), widget -> {
            boolean next = !enabled.getAsBoolean();
            apply.accept(next);
            widget.setMessage(toggleMessage(label, next));
        }).tooltip(Tooltip.of(Text.literal(help))).dimensions(x, y, width, 20).build());
    }

    private static Text toggleMessage(String label, boolean enabled) {
        return Text.literal(label + (enabled ? ": On" : ": Off"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int previewTop = top + 125 - preview.height() / 2;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, Math.min(top, previewTop - 22), 0xFFFFFFFF);
        underline(context, displays[config.display.ordinal()]);
        int previewLeft = left + controlsWidth + 10;
        if (config.enabled) {
            preview.render(context, config, previewLeft, previewTop);
        } else {
            context.drawCenteredTextWithShadow(textRenderer, "Mend IQ is off", previewLeft + preview.width / 2, top + 121, TEXT_COLOR);
        }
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
