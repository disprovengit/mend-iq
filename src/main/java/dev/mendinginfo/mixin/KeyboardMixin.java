package dev.mendinginfo.mixin;

import dev.mendinginfo.MendingInfoClient;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
abstract class KeyboardMixin {
    // Observe gameplay presses only, leaving vanilla bindings and key repeats untouched.
    @Inject(method = "onKey", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/option/KeyBinding;onKeyPressed(Lnet/minecraft/client/util/InputUtil$Key;)V"))
    private void mendingInfo$toggle(long window, int action, KeyInput input, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS) MendingInfoClient.onKeyPress(input);
    }
}
