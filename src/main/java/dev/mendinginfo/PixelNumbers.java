package dev.mendinginfo;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

final class PixelNumbers {
    private static final int MAX_WIDTH = 18;

    static void draw(DrawContext context, TextRenderer font, String value, int center, int y, int color, int parentPixels) {
        int width = font.getWidth(value);
        if (width <= MAX_WIDTH) {
            context.drawCenteredTextWithShadow(font, value, center, y, color);
            return;
        }

        int textPixels = MAX_WIDTH * parentPixels / width;
        if (textPixels == 0) {
            String label = compactLabel(value);
            drawCompactLeft(context, label, center - (compactWidth(label) - 1) / 2, y + 2, color);
            return;
        }

        // Each font pixel still covers a whole number of display pixels at the smaller size.
        int left = center * parentPixels - width * textPixels / 2;
        int top = (y + 8) * parentPixels - 8 * textPixels;
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate(left / (float) parentPixels, top / (float) parentPixels)
                    .scale(textPixels / (float) parentPixels);
            context.drawTextWithShadow(font, value, 0, 0, color);
        } finally {
            matrices.popMatrix();
        }
    }

    static String compactLabel(String value) {
        if (value.length() <= 4) return value;
        int number = Integer.parseInt(value);
        if (number >= 1_000_000_000) return number / 1_000_000_000 + "B";
        if (number >= 1_000_000) return number / 1_000_000 + "M";
        return number / 1_000 + "K";
    }

    static int compactWidth(String value) {
        return value.length() * 4;
    }

    static void drawCompactLeft(DrawContext context, String value, int left, int y, int color) {
        int shadow = 0xFF000000 | ((color & 0xFCFCFC) >>> 2);
        for (int offset = 1; offset >= 0; offset--) {
            for (int i = 0; i < value.length(); i++) {
                int rows = glyph(value.charAt(i));
                for (int row = 0; row < 5; row++) {
                    for (int column = 0; column < 3; column++) {
                        if ((rows & (1 << (14 - 3 * row - column))) == 0) continue;
                        int x = left + i * 4 + column + offset;
                        int top = y + row + offset;
                        context.fill(x, top, x + 1, top + 1, offset == 0 ? color : shadow);
                    }
                }
            }
        }
    }

    private static int glyph(char digit) {
        return switch (digit) {
            case '0' -> 0b111_101_101_101_111;
            case '1' -> 0b010_110_010_010_111;
            case '2' -> 0b111_001_111_100_111;
            case '3' -> 0b111_001_111_001_111;
            case '4' -> 0b101_101_111_001_001;
            case '5' -> 0b111_100_111_001_111;
            case '6' -> 0b111_100_111_101_111;
            case '7' -> 0b111_001_010_010_010;
            case '8' -> 0b111_101_111_101_111;
            case '9' -> 0b111_101_111_001_111;
            case '%' -> 0b101_001_010_100_101;
            case 'K' -> 0b101_110_100_110_101;
            case 'M' -> 0b101_111_111_101_101;
            case 'B' -> 0b110_101_110_101_110;
            default -> 0;
        };
    }
}
