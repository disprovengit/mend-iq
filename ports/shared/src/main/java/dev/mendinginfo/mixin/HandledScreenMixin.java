package dev.mendinginfo.mixin;

import dev.mendinginfo.MendingHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class HandledScreenMixin {
    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void mendingInfo$highlightArmor(GuiGraphicsExtractor context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen && slot.hasItem()) {
            MendingHud.drawHighlight(context, slot);
        }
    }
}
