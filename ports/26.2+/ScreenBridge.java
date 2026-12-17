package dev.mendinginfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

final class ScreenBridge {
    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
