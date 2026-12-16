package dev.mendinginfo;

import net.minecraft.client.MinecraftClient;
import org.joml.Matrix3x2f;

final class PixelScale {
    static final int AUTO = 0;

    static int maximum(MinecraftClient client) {
        return client.getWindow().calculateScaleFactor(AUTO, client.options.getForceUnicodeFont().getValue());
    }

    static int resolve(int setting, int automatic, int maximum) {
        return setting == AUTO ? Math.clamp(automatic, 1, maximum) : Math.clamp(setting, 1, maximum);
    }

    static int legacyHud(int guiPixels, int percent, int maximum) {
        if (percent == 100) return AUTO;
        return resolve(Math.max(1, density(guiPixels, percent)), guiPixels, maximum);
    }

    static int legacyBottle(int parentPixels, int percent) {
        return Math.clamp(density(parentPixels, percent), 1, parentPixels);
    }

    static float pixelsPerUnit(Matrix3x2f pose, int guiPixels) {
        return (float) Math.hypot(pose.m00(), pose.m01()) * guiPixels;
    }

    static int bottleDensity(float screenPixels, int bottlePixels, int parentPixels) {
        int maximum = Math.max(1, (int) Math.floor(screenPixels + 0.0001f));
        return Math.clamp(Math.round(screenPixels * bottlePixels / parentPixels), 1, maximum);
    }

    static void alignToScreen(Matrix3x2f pose, int guiPixels, int density) {
        float width = (float) Math.hypot(pose.m00(), pose.m01());
        float height = (float) Math.hypot(pose.m10(), pose.m11());
        if (width <= 0 || height <= 0) return;
        float units = density / (float) guiPixels;
        pose.scale(units / width, units / height);
        pose.setTranslation(Math.round(pose.m20() * guiPixels) / (float) guiPixels,
                Math.round(pose.m21() * guiPixels) / (float) guiPixels);
    }

    private static int density(int basePixels, int percent) {
        return Math.round(basePixels * percent / 100.0f);
    }
}
