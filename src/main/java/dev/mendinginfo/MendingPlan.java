package dev.mendinginfo;

import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

final class MendingPlan {
    private static final int DURABILITY_PER_BOTTLE = 14;
    private static final int TIE_TOLERANCE = 3;

    static int carriedBottles(PlayerInventory inventory) {
        var offhand = inventory.getStack(PlayerInventory.OFF_HAND_SLOT);
        int count = offhand.isOf(Items.EXPERIENCE_BOTTLE) ? offhand.getCount() : 0;
        for (var stack : inventory.getMainStacks()) {
            if (stack.isOf(Items.EXPERIENCE_BOTTLE)) count += stack.getCount();
        }
        return count;
    }

    static int[] allocate(ItemStack[] armor, int available) {
        var allocated = new int[armor.length];
        if (available <= 0) return allocated;

        int target = equalTarget(armor);
        var needed = new int[armor.length];
        var projected = new long[armor.length];
        int total = 0;
        for (int i = 0; i < armor.length; i++) {
            var stack = armor[i];
            if (!stack.isDamageable() || !hasMending(stack)) continue;
            int points = remaining(stack);
            projected[i] = points;
            needed[i] = bottlesNeeded(points, Math.min(stack.getMaxDamage(), target));
            total += needed[i];
        }
        if (available >= total) return needed;

        // Anchor each tie to the actual minimum so small gaps cannot chain across pieces.
        for (int bottle = 0; bottle < available; bottle++) {
            long lowest = Long.MAX_VALUE;
            for (int i = 0; i < armor.length; i++) {
                if (allocated[i] < needed[i]) lowest = Math.min(lowest, projected[i]);
            }

            int best = -1;
            for (int i = 0; i < armor.length; i++) {
                if (allocated[i] >= needed[i] || projected[i] > lowest + TIE_TOLERANCE) continue;
                if (best == -1 || priority(i) > priority(best)) best = i;
            }
            allocated[best]++;
            projected[best] += DURABILITY_PER_BOTTLE;
        }
        return allocated;
    }

    private static int priority(int slot) {
        return switch (MendingLoadout.SLOTS[slot]) {
            case CHEST -> 3;
            case LEGS -> 2;
            case FEET -> 1;
            default -> 0;
        };
    }

    static int remaining(ItemStack stack) {
        return Math.max(0, stack.getMaxDamage() - stack.getDamage());
    }

    static boolean hasMending(ItemStack stack) {
        for (var enchantment : stack.getEnchantments().getEnchantments()) {
            if (enchantment.matchesKey(Enchantments.MENDING)) return true;
        }
        return false;
    }

    static int equalTarget(ItemStack[] armor) {
        int target = Integer.MAX_VALUE;
        for (var stack : armor) {
            if (stack.isDamageable()) {
                target = Math.min(target, hasMending(stack) ? stack.getMaxDamage() : remaining(stack));
            }
        }
        return target;
    }

    static int bottlesNeeded(int remaining, int target) {
        return Math.ceilDiv(Math.max(0, target - remaining), DURABILITY_PER_BOTTLE);
    }
}
