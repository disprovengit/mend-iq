package dev.mendinginfo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class MendingInfoClient implements ClientModInitializer {
    static final String ID = "mending_info";
    static final MendingLoadout LOADOUT = new MendingLoadout();
    static MendingConfig config;

    static void setEnabled(boolean enabled) {
        config.enabled = enabled;
        LOADOUT.update(enabled ? MinecraftClient.getInstance().player : null);
    }

    public static void onKeyPress(KeyInput input) {
        if (config == null || config.toggleKey == null || !config.toggleKey.equals(InputUtil.fromKeyCode(input).getTranslationKey())) return;
        var client = MinecraftClient.getInstance();
        if (client.player == null || client.currentScreen != null || client.getOverlay() != null) return;
        setEnabled(!config.enabled);
        config.save();
        String message = config.enabled ? "Mend IQ: On" : "Mend IQ: Off";
        client.inGameHud.setOverlayMessage(Text.literal(message), false);
    }

    @Override
    public void onInitializeClient() {
        config = MendingConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (config.enabled) LOADOUT.update(client.player);
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.of(ID, "armor"),
                (context, tickCounter) -> MendingHud.render(context, config));
    }
}
