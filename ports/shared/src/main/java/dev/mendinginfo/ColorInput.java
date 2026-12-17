package dev.mendinginfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;

import java.util.Locale;

final class ColorInput {
    static int parse(String text) {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (!hex.matches("[0-9a-fA-F]{6}")) return -1;
        return Integer.parseInt(hex, 16);
    }

    static String hex(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb);
    }

    static void swatch(GuiGraphicsExtractor context, EditBox field, int x, int y) {
        int rgb = parse(field.getValue());
        if (rgb < 0) return;
        context.fill(x, y, x + 18, y + 16, 0xFFFFFFFF);
        context.fill(x + 1, y + 1, x + 17, y + 15, 0xFF000000 | rgb);
    }
}
