package dev.mendinginfo.mixin;

import dev.mendinginfo.MendingHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
abstract class HandledScreenMixin {
    @Inject(method = "drawSlot", at = @At("TAIL"))
    private void mendingInfo$highlightArmor(DrawContext context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen && slot.hasStack()) {
            MendingHud.drawHighlight(context, slot);
        }
    }
}
