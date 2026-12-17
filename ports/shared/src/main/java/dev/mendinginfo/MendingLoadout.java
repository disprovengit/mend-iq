package dev.mendinginfo;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

final class MendingLoadout {
    static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private final ItemStack[] lastWorn = new ItemStack[SLOTS.length];
    private final ItemStack[] armor = new ItemStack[SLOTS.length];
    private final ItemStack[] previousMain = new ItemStack[Inventory.INVENTORY_SIZE];
    private ItemStack previousOffhand = ItemStack.EMPTY;
    private Player owner;
    private int[] bottles = new int[SLOTS.length];

    void update(Player player) {
        if (player != owner) {
            owner = player;
            Arrays.fill(lastWorn, ItemStack.EMPTY);
            Arrays.fill(armor, ItemStack.EMPTY);
            Arrays.fill(previousMain, ItemStack.EMPTY);
            previousOffhand = ItemStack.EMPTY;
            Arrays.fill(bottles, 0);
        }
        if (player == null) return;

        var inventory = player.getInventory();
        var cursor = player.containerMenu.getCarried();
        for (int i = 0; i < SLOTS.length; i++) {
            var equipped = player.getItemBySlot(SLOTS[i]);
            armor[i] = equipped.isEmpty() ? findCarried(i, inventory, cursor) : equipped;
            if (!armor[i].isEmpty() && !ItemStack.isSameItemSameComponents(lastWorn[i], armor[i])) {
                lastWorn[i] = armor[i].copy();
            }
        }
        inventory.getNonEquipmentItems().toArray(previousMain);
        previousOffhand = player.getOffhandItem();
        bottles = MendingPlan.allocate(armor, MendingPlan.carriedBottles(inventory));
    }

    int bottlesFor(Player player, int slot) {
        return owner == player ? bottles[slot] : 0;
    }

    int[] bottleCounts(Player player) {
        return owner == player ? bottles : null;
    }

    int trackedPiece(Player player, ItemStack stack) {
        if (owner != player || stack.isEmpty() || !stack.isDamageableItem()) return -1;
        for (int i = 0; i < armor.length; i++) {
            // A durability packet can replace the equipped stack between the tick and the next frame.
            // Keep using that slot's plan until the next calculation, even if its object changed.
            if (stack == player.getItemBySlot(SLOTS[i]) || stack == armor[i]) {
                return MendingPlan.hasMending(stack) ? i : -1;
            }
        }
        return -1;
    }

    private ItemStack findCarried(int piece, Inventory inventory, ItemStack cursor) {
        var last = lastWorn[piece];
        if (last.isEmpty()) return ItemStack.EMPTY;

        // Quick moves can copy a stack. Prefer the live item, then a new match over a spare.
        var tracked = armor[piece];
        var offhand = inventory.getItem(Inventory.SLOT_OFFHAND);
        var candidate = ItemStack.EMPTY;
        for (int i = 0; i < previousMain.length; i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack == tracked) return stack;
            if (stack != previousMain[i] && ItemStack.isSameItemSameComponents(last, stack)) {
                candidate = stack;
            }
        }
        if (!offhand.isEmpty() && offhand == tracked) return offhand;
        if (ItemStack.isSameItemSameComponents(last, cursor)) return cursor;
        if (offhand != previousOffhand && ItemStack.isSameItemSameComponents(last, offhand)) return offhand;
        return candidate;
    }
}
