package dev.mendinginfo;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

import java.util.Arrays;

final class MendingLoadout {
    static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private final ItemStack[] lastWorn = new ItemStack[SLOTS.length];
    private final ItemStack[] armor = new ItemStack[SLOTS.length];
    private final ItemStack[] previousMain = new ItemStack[PlayerInventory.MAIN_SIZE];
    private ItemStack previousOffhand = ItemStack.EMPTY;
    private PlayerEntity owner;
    private int[] bottles = new int[SLOTS.length];

    void update(PlayerEntity player) {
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
        var cursor = player.currentScreenHandler.getCursorStack();
        for (int i = 0; i < SLOTS.length; i++) {
            var equipped = player.getEquippedStack(SLOTS[i]);
            armor[i] = equipped.isEmpty() ? findCarried(i, inventory, cursor) : equipped;
            if (!armor[i].isEmpty() && !ItemStack.areItemsAndComponentsEqual(lastWorn[i], armor[i])) {
                lastWorn[i] = armor[i].copy();
            }
        }
        inventory.getMainStacks().toArray(previousMain);
        previousOffhand = player.getOffHandStack();
        bottles = MendingPlan.allocate(armor, MendingPlan.carriedBottles(inventory));
    }

    int bottlesFor(PlayerEntity player, int slot) {
        return owner == player ? bottles[slot] : 0;
    }

    int[] bottleCounts(PlayerEntity player) {
        return owner == player ? bottles : null;
    }

    int trackedPiece(PlayerEntity player, ItemStack stack) {
        if (owner != player || stack.isEmpty() || !stack.isDamageable()) return -1;
        for (int i = 0; i < armor.length; i++) {
            // A durability packet can replace the equipped stack between the tick and the next frame.
            // Keep using that slot's plan until the next calculation, even if its object changed.
            if (stack == player.getEquippedStack(SLOTS[i]) || stack == armor[i]) {
                return MendingPlan.hasMending(stack) ? i : -1;
            }
        }
        return -1;
    }

    private ItemStack findCarried(int piece, PlayerInventory inventory, ItemStack cursor) {
        var last = lastWorn[piece];
        if (last.isEmpty()) return ItemStack.EMPTY;

        // Quick moves can copy a stack. Prefer the live item, then a new match over a spare.
        var tracked = armor[piece];
        var offhand = inventory.getStack(PlayerInventory.OFF_HAND_SLOT);
        var candidate = ItemStack.EMPTY;
        for (int i = 0; i < previousMain.length; i++) {
            var stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            if (stack == tracked) return stack;
            if (stack != previousMain[i] && ItemStack.areItemsAndComponentsEqual(last, stack)) {
                candidate = stack;
            }
        }
        if (!offhand.isEmpty() && offhand == tracked) return offhand;
        if (ItemStack.areItemsAndComponentsEqual(last, cursor)) return cursor;
        if (offhand != previousOffhand && ItemStack.areItemsAndComponentsEqual(last, offhand)) return offhand;
        return candidate;
    }
}
