package dev.mendinginfo.testmixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Keyboard.class)
public interface KeyboardAccess {
    @Invoker("onKey")
    void mendingInfoTest$key(long window, int action, KeyInput input);
}
