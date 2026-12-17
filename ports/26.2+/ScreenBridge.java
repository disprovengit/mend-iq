package dev.mendinginfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ScreenBridge {
    static boolean movingHud(Minecraft game) {
        return game.gui.screen() instanceof HudPositionScreen;
    }

    static boolean inGame(Minecraft game) {
        return game.gui.screen() == null && game.gui.overlay() == null;
    }

    static void showStatus(Minecraft game, String message) {
        game.gui.hud.setOverlayMessage(Component.literal(message), false);
    }

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
