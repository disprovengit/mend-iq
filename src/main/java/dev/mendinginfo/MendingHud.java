package dev.mendinginfo;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.AttackIndicator;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;

public final class MendingHud {
    private static final Identifier HOTBAR = Identifier.ofVanilla("hud/hotbar");
    private static final int HOTBAR_WIDTH = 182;
    private static final int SLOT_STEP = 20;
    private static final int FRAME_HEIGHT = 22;
    private static final int OFFHAND_WIDTH = 29;
    private static final int ATTACK_INDICATOR_WIDTH = 24;
    private static final int GAP = 5;
    private static final int ITEM_SIZE = 16;
    private static final int NUMBER_Y = -9;
    private static final int BOTTLES_ABOVE_NUMBER = -11;
    private static final ItemStack BOTTLE = new ItemStack(Items.EXPERIENCE_BOTTLE);
    private static final ItemStack PLAIN_BOTTLE = new ItemStack(Items.EXPERIENCE_BOTTLE);
    static {
        PLAIN_BOTTLE.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, false);
    }
    private static final HudBottleSprite HUD_BOTTLE = new HudBottleSprite();
    static final int ARMOR_WIDTH = MendingLoadout.SLOTS.length * SLOT_STEP + 2;

    record Position(int x, int y) {}

    static void render(DrawContext context, MendingConfig config) {
        if (!config.enabled) return;
        var client = MinecraftClient.getInstance();
        if (client.currentScreen instanceof HudPositionScreen) return;
        if ((!config.visible && !config.hudBottlesVisible) || client.player == null || client.player.isSpectator()
                || !(client.getCameraEntity() instanceof PlayerEntity player)) {
            return;
        }

        var armor = new ItemStack[MendingLoadout.SLOTS.length];
        boolean equipped = false;
        for (int i = 0; i < armor.length; i++) {
            armor[i] = player.getEquippedStack(MendingLoadout.SLOTS[i]);
            equipped |= !armor[i].isEmpty();
        }
        if (!equipped) {
            return;
        }

        int guiPixels = client.getWindow().getScaleFactor();
        int maximum = PixelScale.maximum(client);
        config.migrateScales(guiPixels, maximum);
        int hudPixels = PixelScale.resolve(config.hudGuiScale, guiPixels, maximum);
        var position = locate(config, config.hudAnchor, context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                guiPixels, hudPixels, player);
        drawArmor(context, config, player, armor, MendingInfoClient.LOADOUT.bottleCounts(player),
                hudPixels, position.x(), position.frameY());
    }

    // The drag box includes the labels above the armor, even when a piece needs zero bottles.
    record Box(int x, int y, int width, int height, int above) {
        int frameY() { return y + above; }
        MendingConfig.HudAnchor move(double left, double top, int screenWidth, int screenHeight) {
            return new MendingConfig.HudAnchor(
                    Math.clamp(left / Math.max(1, screenWidth - width), 0, 1),
                    Math.clamp(top / Math.max(1, screenHeight - height), 0, 1));
        }
    }

    static Box locate(MendingConfig config, MendingConfig.HudAnchor anchor, int width, int height,
                      int guiPixels, int hudPixels, PlayerEntity player) {
        float scale = hudPixels / (float) guiPixels;
        int w = Math.ceilDiv(ARMOR_WIDTH * hudPixels, guiPixels);
        int frame = config.visible ? Math.ceilDiv(FRAME_HEIGHT * hudPixels, guiPixels) : 0;
        boolean numbers = config.visible && config.display != MendingConfig.DurabilityDisplay.BAR_ONLY;
        int bottlePixels = PixelScale.resolve(config.hudBottleGuiScale, hudPixels, hudPixels);
        int above = numbers ? Math.ceilDiv(11 * hudPixels, guiPixels) : 0;
        if (config.hudBottlesVisible) {
            above += Math.ceilDiv((config.stackedBottles ? 18 : 24) * bottlePixels, guiPixels);
        }
        int h = above + frame;
        int maxX = Math.max(0, width - w), maxY = Math.max(0, height - h);
        if (anchor != null) {
            return new Box((int) Math.round(maxX * anchor.x()), (int) Math.round(maxY * anchor.y()), w, h, above);
        }
        var client = MinecraftClient.getInstance();
        var auto = position(width, height, player == null ? Arm.LEFT : player.getMainArm().getOpposite(),
                player != null && !player.getOffHandStack().isEmpty(),
                client.options.getAttackIndicator().getValue() == AttackIndicator.HOTBAR, scale);
        return new Box(Math.clamp(auto.x(), 0, maxX), Math.clamp(auto.y() - above, 0, maxY), w, h, above);
    }

    static void drawArmor(DrawContext context, MendingConfig config, PlayerEntity player, ItemStack[] armor,
                          int[] counts, int hudPixels, int left, int top) {
        var client = MinecraftClient.getInstance();
        float scale = hudPixels / (float) client.getWindow().getScaleFactor();
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(left, top).scale(scale);
            if (config.visible) drawFrame(context);
            drawPieces(context, client.textRenderer, config, player, armor, counts, hudPixels);
        } finally {
            matrices.popMatrix();
        }
    }

    private static void drawPieces(DrawContext context, TextRenderer font, MendingConfig config, PlayerEntity player,
                                   ItemStack[] armor, int[] counts, int hudPixels) {
        boolean showNumbers = config.visible && config.display != MendingConfig.DurabilityDisplay.BAR_ONLY;
        int bottleBottom = showNumbers ? BOTTLES_ABOVE_NUMBER : 0;
        int bottlePixels = PixelScale.resolve(config.hudBottleGuiScale, hudPixels, hudPixels);
        for (int column = 0; column < armor.length; column++) {
            int i = config.hudOrder.get(column);
            var stack = armor[i];
            if (stack.isEmpty()) continue;

            int slotLeft = column * SLOT_STEP + 1;
            int x = slotLeft + 2;
            if (config.visible) {
                if (player == null) context.drawItemWithoutEntity(stack, x, 3, i);
                else context.drawItem(player, stack, x, 3, i);
            }
            if (!stack.isDamageable()) continue;

            int count = counts == null ? 0 : counts[i];
            if (config.hudBottlesVisible && count > 0) {
                HUD_BOTTLE.drawEstimate(context, font, config.bottleGlint ? BOTTLE : PLAIN_BOTTLE,
                        count, bottlePixels, hudPixels, x + 8, bottleBottom, SLOT_STEP, config.stackedBottles);
            }
            if (!config.visible) continue;
            context.drawStackOverlay(font, stack, x, 3);
            int piece = player == null ? i : MendingInfoClient.LOADOUT.trackedPiece(player, stack);
            int color = pieceColor(stack, counts, piece, config);
            int tint = config.hudHighlights && piece >= 0 ? slotTint(color, count, config) : 0;
            if (tint != 0) context.fill(slotLeft + 1, 2, slotLeft + 19, FRAME_HEIGHT - 2, tint);
            if (showNumbers) {
                int remaining = MendingPlan.remaining(stack);
                int percent = (int) (100L * remaining / stack.getMaxDamage());
                String value = config.display == MendingConfig.DurabilityDisplay.PERCENT
                        ? percent + "%" : Integer.toString(remaining);
                PixelNumbers.draw(context, font, value, x + 8, NUMBER_Y, color, hudPixels);
            }
        }
    }

    private static int pieceColor(ItemStack stack, int[] counts, int piece, MendingConfig config) {
        if (piece >= 0 && config.useXpPriority) return priorityColor(counts, piece, config);
        if (Boolean.TRUE.equals(config.customColors)) {
            int percent = (int) (100L * MendingPlan.remaining(stack) / stack.getMaxDamage());
            return config.colorAt(percent);
        }
        return 0xFF000000 | stack.getItemBarColor();
    }

    public static void drawHighlight(DrawContext context, Slot slot) {
        if (!MendingInfoClient.config.enabled) return;
        var player = MinecraftClient.getInstance().player;
        if (player == null || slot.inventory != player.getInventory()) return;
        int color = highlightColor(player, slot.getStack(), MendingInfoClient.config);
        if (color != 0) context.fill(slot.x, slot.y, slot.x + ITEM_SIZE, slot.y + ITEM_SIZE, color);
    }

    static int highlightColor(PlayerEntity player, ItemStack stack, MendingConfig config) {
        if (!config.armorHighlights) return 0;
        var loadout = MendingInfoClient.LOADOUT;
        int piece = loadout.trackedPiece(player, stack);
        if (piece < 0) return 0;
        return inventoryTint(stack, loadout.bottleCounts(player), piece, config);
    }

    static int inventoryTint(ItemStack stack, int[] counts, int piece, MendingConfig config) {
        if (!config.armorHighlights) return 0;
        return slotTint(pieceColor(stack, counts, piece, config), counts[piece], config);
    }

    private static int slotTint(int color, int count, MendingConfig config) {
        if (config.highlightOpacity == 0 || (count == 0 && !config.greenHighlights)) return 0;
        int alpha = Math.round(255 * config.highlightOpacity / 100f);
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    static int priorityColor(int[] counts, int piece, MendingConfig config) {
        int count = counts[piece];
        if (count == 0) return 0xFF000000 | config.priorityColors.getLast();
        // Rank distinct allocations so equal estimates always share a tint.
        int rank = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] <= count) continue;
            int first = 0;
            while (counts[first] != counts[i]) first++;
            if (first == i) rank++;
        }
        return 0xFF000000 | config.priorityColors.get(rank);
    }

    public static void renderInventory(DrawContext context, TextRenderer font, PlayerScreenHandler handler,
                                       boolean outsidePanel) {
        var config = MendingInfoClient.config;
        var client = MinecraftClient.getInstance();
        var player = client.player;
        if (!config.enabled || !config.inventoryVisible || player == null) return;
        int guiPixels = client.getWindow().getScaleFactor();
        config.migrateScales(guiPixels, PixelScale.maximum(client));
        int bottlePixels = PixelScale.resolve(config.inventoryBottleGuiScale, guiPixels, guiPixels);

        // Inventory slots always follow vanilla equipment order, regardless of the HUD.
        int last = PlayerScreenHandler.EQUIPMENT_END - 1;
        int width = 28;
        for (int i = 0; i < PlayerScreenHandler.EQUIPMENT_COUNT; i++) {
            var slot = handler.getSlot(last - i);
            int count = MendingInfoClient.LOADOUT.bottlesFor(player, i);
            if (count == 0 || !slot.hasStack()) continue;

            int left = outsidePanel ? -width - 2 : slot.x + 18;
            int bottom = slot.y + ITEM_SIZE;
            drawInventoryBottle(context, font, config, count, bottlePixels, guiPixels, left, bottom, width);
        }
    }

    static void drawInventoryBottle(DrawContext context, TextRenderer font, MendingConfig config, int count,
                                    int bottlePixels, int parentPixels, int left, int bottom, int width) {
        var bottle = config.bottleGlint ? BOTTLE : PLAIN_BOTTLE;
        if (config.stackedBottles) {
            int stackBottom = bottom - 8 + Math.round(9f * bottlePixels / parentPixels);
            HUD_BOTTLE.drawEstimate(context, font, bottle, count, bottlePixels, parentPixels,
                    left + width / 2, stackBottom, width, true);
            return;
        }
        var matrices = context.getMatrices();
        int size = Math.ceilDiv(ITEM_SIZE * bottlePixels, parentPixels);
        String number = Integer.toString(count);
        int countWidth = Math.min(font.getWidth(number), SLOT_STEP - 2);
        int gap = width - size - 1 - countWidth;
        int iconLeft = left + Math.max(-2, gap / 2);
        int textRight = Math.min(left + width - 1, iconLeft + size + 1 + countWidth);

        matrices.pushMatrix();
        try {
            int raise = Math.clamp(-gap, 0, 4);
            matrices.translate(iconLeft, bottom - 2 - size - raise).scale(bottlePixels / (float) parentPixels);
            context.drawItemWithoutEntity(bottle, 0, 0);
        } finally {
            matrices.popMatrix();
        }
        PixelNumbers.draw(context, font, number, textRight - countWidth / 2, bottom - 10, 0xFFFFFFFF, parentPixels);
    }

    static Position position(int width, int height, Arm offhandSide, boolean offhandItem,
                             boolean hotbarAttackIndicator, float scale) {
        int hotbarLeft = width / 2 - HOTBAR_WIDTH / 2;
        int hotbarRight = hotbarLeft + HOTBAR_WIDTH;
        int armorWidth = (int) Math.ceil(ARMOR_WIDTH * scale);
        int armorHeight = (int) Math.ceil(FRAME_HEIGHT * scale);
        // Reserve the attack indicator's space even while it's hidden so a swing won't shift the panel.
        int leftReserved = offhandSide == Arm.LEFT ? (offhandItem ? OFFHAND_WIDTH : 0)
                : (hotbarAttackIndicator ? ATTACK_INDICATOR_WIDTH : 0);
        int rightReserved = offhandSide == Arm.RIGHT ? (offhandItem ? OFFHAND_WIDTH : 0)
                : (hotbarAttackIndicator ? ATTACK_INDICATOR_WIDTH : 0);
        int left = hotbarLeft - leftReserved - GAP - armorWidth;
        if (left >= GAP) {
            return new Position(left, height - armorHeight);
        }
        int right = hotbarRight + rightReserved + GAP;
        if (right + armorWidth + GAP <= width) {
            return new Position(right, height - armorHeight);
        }
        return new Position((width - armorWidth) / 2, Math.max((int) Math.ceil(34 * scale), height - 66 - armorHeight));
    }

    private static void drawFrame(DrawContext context) {
        // Take four unscaled slots from the live hotbar sprite, then draw its right edge.
        int rowWidth = ARMOR_WIDTH - 2;
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HOTBAR, HOTBAR_WIDTH, FRAME_HEIGHT,
                0, 0, 0, 0, rowWidth, FRAME_HEIGHT);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HOTBAR, HOTBAR_WIDTH, FRAME_HEIGHT,
                HOTBAR_WIDTH - 2, 0, rowWidth, 0, 2, FRAME_HEIGHT);
    }

}
