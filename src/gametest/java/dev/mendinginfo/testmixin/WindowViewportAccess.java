package dev.mendinginfo.testmixin;

import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Window.class)
public interface WindowViewportAccess {
    @Accessor("scaledWidth")
    void mendingInfoTest$setScaledWidth(int width);

    @Accessor("scaledHeight")
    void mendingInfoTest$setScaledHeight(int height);
}
