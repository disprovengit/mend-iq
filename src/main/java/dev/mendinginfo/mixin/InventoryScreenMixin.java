package dev.mendinginfo.mixin;

import dev.mendinginfo.MendingHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin extends HandledScreen<PlayerScreenHandler> {
    protected InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "drawForeground", at = @At("TAIL"))
    private void mendingInfo$renderBottleEstimates(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        // The recipe book moves the inventory to the right and occupies the space to its left.
        boolean outsidePanel = x >= 30 && x <= (width - backgroundWidth) / 2;
        MendingHud.renderInventory(context, textRenderer, handler, outsidePanel);
    }
}
