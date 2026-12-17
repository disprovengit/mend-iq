package dev.mendinginfo.mixin;

import dev.mendinginfo.MendingHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends AbstractContainerScreen<InventoryMenu> {
    protected InventoryScreenMixin(InventoryMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    }

    @Inject(method = "extractLabels", at = @At("TAIL"))
    private void mendingInfo$renderBottleEstimates(GuiGraphicsExtractor context, int mouseX, int mouseY, CallbackInfo ci) {
        // The recipe book moves the inventory to the right and occupies the space to its left.
        boolean outsidePanel = leftPos >= 30 && leftPos <= (width - imageWidth) / 2;
        MendingHud.renderInventory(context, font, menu, outsidePanel);
    }
}
