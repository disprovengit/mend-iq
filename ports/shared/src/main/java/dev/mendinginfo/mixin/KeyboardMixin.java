package dev.mendinginfo.mixin;

import dev.mendinginfo.MendingInfoClient;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardHandler.class, remap = false)
abstract class KeyboardMixin {
    // Observe gameplay presses only, leaving vanilla bindings and key repeats untouched.
    @Inject(method = "keyPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"))
    private void mendingInfo$toggle(long window, int action, KeyEvent input, CallbackInfo ci) {
        if (action == InputConstants.PRESS) MendingInfoClient.onKeyPress(input);
    }
}
