package dev.mendinginfo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;

public final class MendingInfoClient implements ClientModInitializer {
    static final String ID = "mending_info";
    static final MendingLoadout LOADOUT = new MendingLoadout();
    static MendingConfig config;

    static void setEnabled(boolean enabled) {
        config.enabled = enabled;
        LOADOUT.update(enabled ? Minecraft.getInstance().player : null);
    }

    public static void onKeyPress(KeyEvent input) {
        if (config == null || config.toggleKey == null || !config.toggleKey.equals(InputConstants.getKey(input).getName())) return;
        var client = Minecraft.getInstance();
        if (client.player == null || !ScreenBridge.inGame(client)) return;
        setEnabled(!config.enabled);
        config.save();
        String message = config.enabled ? "Mend IQ: On" : "Mend IQ: Off";
        ScreenBridge.showStatus(client, message);
    }

    @Override
    public void onInitializeClient() {
        config = MendingConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (config.enabled) LOADOUT.update(client.player);
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(ID, "armor"),
                (context, tickCounter) -> MendingHud.render(context, config));
    }
}
