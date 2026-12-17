package dev.mendinginfo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

public final class MendingInfoClient implements ClientModInitializer {
    static final String ID = "mending_info";
    static final MendingLoadout LOADOUT = new MendingLoadout();
    static MendingConfig config;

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
