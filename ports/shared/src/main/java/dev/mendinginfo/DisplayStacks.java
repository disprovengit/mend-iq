package dev.mendinginfo;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class DisplayStacks {
    // Base components are only bound after joining a world in 26.x. A display-only
    // holder lets the title screen preview use the resource pack's item models too.
    static ItemStack icon(Item item, boolean glint) {
        var data = DataComponentMap.builder()
                .set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(item))
                .set(DataComponents.MAX_STACK_SIZE, 1)
                .set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint)
                .build();
        return new ItemStack(Holder.direct(item, data));
    }
}
