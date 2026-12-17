package dev.mendinginfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ScreenBridge {
    static boolean movingHud(Minecraft game) {
        return game.screen instanceof HudPositionScreen;
    }

    static boolean inGame(Minecraft game) {
        return game.screen == null && game.getOverlay() == null;
    }

    static void showStatus(Minecraft game, String message) {
        game.gui.setOverlayMessage(Component.literal(message), false);
    }

    static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }
}
