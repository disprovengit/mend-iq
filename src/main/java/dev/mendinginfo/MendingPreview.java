package dev.mendinginfo;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

final class MendingPreview {
    // A fixed example works from the title screen and keeps each control's effect visible.
    private static final ItemStack[] ARMOR = {
            sample(Items.DIAMOND_BOOTS, 148), sample(Items.DIAMOND_LEGGINGS, 256),
            sample(Items.DIAMOND_CHESTPLATE, 424), sample(Items.DIAMOND_HELMET, 71)
    };
    // Example allocation with 25 bottles available.
    private static final int[] BOTTLES = {9, 2, 0, 14};
    private static final int LABEL = 0xFFC4D1DF;
    private final int guiPixels;
    private final int maximum;
    private final int hudHeight;
    final int width;

    MendingPreview(MinecraftClient client, int availableWidth) {
        guiPixels = client.getWindow().getScaleFactor();
        maximum = PixelScale.maximum(client);
        // Reserve the largest selectable HUD so changing scale never shifts the buttons.
        width = Math.min(availableWidth, Math.max(134, Math.ceilDiv(MendingHud.ARMOR_WIDTH * maximum, guiPixels) + 10));
        hudHeight = Math.max(56, Math.ceilDiv(48 * maximum, guiPixels) + 8);
    }

    private static ItemStack sample(Item item, int remaining) {
        var stack = new ItemStack(item);
        stack.setDamage(stack.getMaxDamage() - remaining);
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    int height() {
        return hudHeight + 118;
    }

    void render(DrawContext context, MendingConfig config, int x, int top) {
        var font = MinecraftClient.getInstance().textRenderer;
        int centerX = x + width / 2;
        context.drawCenteredTextWithShadow(font, "HUD preview", centerX, top, LABEL);
        int hudTop = top + 12;
        panel(context, x, hudTop, hudHeight);
        if (config.visible || config.hudBottlesVisible) {
            int pixels = PixelScale.resolve(config.hudGuiScale, guiPixels, maximum);
            float scale = pixels / (float) guiPixels;
            int numbers = config.visible && config.display != MendingConfig.DurabilityDisplay.BAR_ONLY ? 11 : 0;
            int bottles = config.hudBottlesVisible
                    ? Math.ceilDiv(16 * PixelScale.resolve(config.hudBottleGuiScale, pixels, pixels), pixels) : 0;
            int y = hudTop + hudHeight / 2 + Math.round((numbers + bottles - (config.visible ? 22 : 0)) * scale / 2);
            MendingHud.drawArmor(context, config, null, ARMOR, BOTTLES, pixels,
                    centerX - Math.round(MendingHud.ARMOR_WIDTH * scale / 2), y);
        } else {
            context.drawCenteredTextWithShadow(font, "HUD hidden", centerX, hudTop + hudHeight / 2 - 4, 0xFFAAAAAA);
        }

        int inventoryTop = hudTop + hudHeight + 20;
        context.drawCenteredTextWithShadow(font, "Inventory preview", centerX, inventoryTop - 12, LABEL);
        panel(context, x, inventoryTop, 86);
        drawInventory(context, config, centerX, inventoryTop + 7);
    }

    private void panel(DrawContext context, int x, int y, int height) {
        context.fill(x, y, x + width, y + height, 0x803B424B);
        context.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xB0101116);
    }

    private void drawInventory(DrawContext context, MendingConfig config, int centerX, int y) {
        int x = centerX + (config.inventoryVisible ? 8 : -9);
        int bottlePixels = PixelScale.resolve(config.inventoryBottleGuiScale, guiPixels, guiPixels);
        context.fill(x - 3, y - 3, x + 21, y + 75, 0xFFC6C6C6);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, HandledScreen.BACKGROUND_TEXTURE,
                x, y, 7, 7, 18, 72, 256, 256);
        var font = MinecraftClient.getInstance().textRenderer;
        for (int row = 0; row < ARMOR.length; row++) {
            int piece = ARMOR.length - 1 - row;
            int itemY = y + row * 18 + 1;
            context.drawItemWithoutEntity(ARMOR[piece], x + 1, itemY);
            context.drawStackOverlay(font, ARMOR[piece], x + 1, itemY);
            int color = MendingHud.inventoryTint(ARMOR[piece], BOTTLES, piece, config);
            if (color != 0) context.fill(x + 1, itemY, x + 17, itemY + 16, color);
            if (config.inventoryVisible && BOTTLES[piece] > 0) {
                MendingHud.drawInventoryBottle(context, font, config, BOTTLES[piece], bottlePixels, guiPixels,
                        x - 35, itemY + 16, 28);
            }
        }
    }

    static void drawColors(DrawContext context, MendingConfig draft, int centerX, int y) {
        int pixels = MinecraftClient.getInstance().getWindow().getScaleFactor();
        MendingHud.drawArmor(context, draft, null, ARMOR, BOTTLES, pixels,
                centerX - MendingHud.ARMOR_WIDTH / 2, y);
    }
}
