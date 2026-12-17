package dev.mendinginfo;

import dev.mendinginfo.mixin.SpriteContentsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Map;

final class HudBottleSprite {
    private static final int ITEM_SIZE = 16;
    private static final int LABEL_GAP = 1;
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final SpriteId BOTTLE = new SpriteId(TextureAtlas.LOCATION_ITEMS,
            Identifier.withDefaultNamespace("item/experience_bottle"));
    private static final Bounds DEFAULT_BOUNDS = new Bounds(3, 1, 14, 16);
    private final Map<Integer, Identifier> resized = new HashMap<>();
    private TextureAtlasSprite atlasBottle;
    private TextureAtlasSprite sprite;
    private Bounds bounds = DEFAULT_BOUNDS;

    record Bounds(int left, int top, int right, int bottom) {
        int width() { return right - left; }
        int height() { return bottom - top; }
    }

    record Layout(String label, boolean compact, int width, int iconX, int iconY, int textX, int textY) {}

    void drawEstimate(GuiGraphicsExtractor context, Font font, ItemStack stack, int count, int bottlePixels,
                      int parentPixels, int center, int bottom, int columnWidth, boolean stacked) {
        var client = Minecraft.getInstance();
        int guiPixels = client.getWindow().getGuiScale();
        var matrices = context.pose();
        float screenPixels = PixelScale.pixelsPerUnit(matrices, guiPixels);
        if (screenPixels <= 0) return;

        refresh(client, stack);
        int density = PixelScale.bottleDensity(screenPixels, bottlePixels, parentPixels);
        int available = (int) Math.floor(columnWidth * screenPixels / density + 0.0001f);
        var layout = stacked ? stackLayout(font, count, available) : layout(font, count, available, bounds);
        matrices.pushMatrix();
        try {
            matrices.translate(center - layout.width() * density / (2 * screenPixels), bottom);
            PixelScale.alignToScreen(matrices, guiPixels, density);
            matrices.pushMatrix();
            try {
                matrices.translate(layout.iconX(), layout.iconY());
                if (stack.hasFoil() || density == guiPixels || !usable(sprite)) {
                    context.fakeItem(stack, 0, 0);
                } else {
                    drawSprite(context, client, ITEM_SIZE * density);
                }
            } finally {
                matrices.popMatrix();
            }
            if (layout.compact()) {
                PixelNumbers.drawCompactLeft(context, layout.label(), layout.textX(), layout.textY(), TEXT_COLOR);
            } else {
                context.text(font, layout.label(), layout.textX(), layout.textY(), TEXT_COLOR);
            }
        } finally {
            matrices.popMatrix();
        }
    }

    static Layout stackLayout(Font font, int count, int available) {
        String label = Integer.toString(count);
        boolean compact = font.width(label) > Math.min(18, available);
        if (compact) label = PixelNumbers.compactLabel(label);
        int textWidth = compact ? PixelNumbers.compactWidth(label) : font.width(label);
        // Vanilla counts end at x + 17 and start at y + 9, including a visible one.
        return new Layout(label, compact, ITEM_SIZE, 0, -18, 17 - textWidth, compact ? -6 : -9);
    }

    static Layout layout(Font font, int count, int available, Bounds bounds) {
        String label = Integer.toString(count);
        int standardWidth = font.width(label);
        boolean compact = bounds.width() + LABEL_GAP + Math.max(standardWidth, font.width("00")) > available;
        if (compact) label = PixelNumbers.compactLabel(label);
        int textWidth = compact ? PixelNumbers.compactWidth(label) : standardWidth;
        int textHeight = compact ? 6 : font.lineHeight;
        int width = bounds.width() + LABEL_GAP + textWidth;
        int reservedTextWidth = compact ? PixelNumbers.compactWidth("00") : font.width("00");
        boolean stacked = bounds.width() + LABEL_GAP + Math.max(textWidth, reservedTextWidth) > available;
        if (stacked) {
            int stackWidth = Math.max(bounds.width(), textWidth);
            int textY = -1 - textHeight;
            return new Layout(label, compact, stackWidth, (stackWidth - bounds.width()) / 2 - bounds.left(),
                    textY - LABEL_GAP - bounds.bottom(), (stackWidth - textWidth) / 2, textY);
        }
        int rowHeight = Math.max(bounds.height(), textHeight);
        int rowTop = -1 - rowHeight;
        return new Layout(label, compact, width, -bounds.left(), rowTop + (rowHeight - bounds.height()) / 2 - bounds.top(),
                bounds.width() + LABEL_GAP, rowTop + (rowHeight - textHeight) / 2);
    }

    private void refresh(Minecraft client, ItemStack stack) {
        var current = client.getAtlasManager().get(BOTTLE);
        if (current != atlasBottle) {
            resized.values().forEach(client.getTextureManager()::release);
            resized.clear();
            atlasBottle = current;
            var model = new ItemStackRenderState();
            client.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.GUI, client.level, null, 0);
            var particle = model.pickParticleMaterial(RandomSource.create(0));
            sprite = particle != null && usable(particle.sprite()) ? particle.sprite() : current;
            bounds = usable(sprite) ? visibleBounds(sprite) : DEFAULT_BOUNDS;
        }
    }

    private void drawSprite(GuiGraphicsExtractor context, Minecraft client, int physicalSize) {
        var contents = sprite.contents();
        var source = ((SpriteContentsAccessor) (Object) contents).mendingInfo$getImage();
        // Draw directly from the atlas for exact texel multiples and animated texture sheets.
        if (source.getWidth() != contents.width() || source.getHeight() != contents.height()
                || physicalSize % contents.width() == 0 && physicalSize % contents.height() == 0) {
            context.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 0, 0, ITEM_SIZE, ITEM_SIZE);
            return;
        }
        var texture = resized.computeIfAbsent(physicalSize, size -> {
            var id = Identifier.fromNamespaceAndPath(MendingInfoClient.ID, "hud_bottle/" + size);
            client.getTextureManager().register(id,
                    new DynamicTexture(() -> id.toString(), resize(source, size)));
            return id;
        });
        context.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0, 0, ITEM_SIZE, ITEM_SIZE,
                physicalSize, physicalSize, physicalSize, physicalSize);
    }

    private static Bounds visibleBounds(TextureAtlasSprite sprite) {
        var contents = sprite.contents();
        var source = ((SpriteContentsAccessor) (Object) contents).mendingInfo$getImage();
        int frameWidth = contents.width();
        int frameHeight = contents.height();
        int left = frameWidth, top = frameHeight, right = 0, bottom = 0;
        for (int y = 0; y < source.getHeight(); y++) {
            int frameY = y % frameHeight;
            for (int x = 0; x < source.getWidth(); x++) {
                if ((source.getPixel(x, y) >>> 24) == 0) continue;
                int frameX = x % frameWidth;
                left = Math.min(left, frameX);
                top = Math.min(top, frameY);
                right = Math.max(right, frameX + 1);
                bottom = Math.max(bottom, frameY + 1);
            }
        }
        if (right == 0) return DEFAULT_BOUNDS;
        return new Bounds(left * ITEM_SIZE / frameWidth, top * ITEM_SIZE / frameHeight,
                Math.ceilDiv(right * ITEM_SIZE, frameWidth), Math.ceilDiv(bottom * ITEM_SIZE, frameHeight));
    }

    private static boolean usable(TextureAtlasSprite sprite) {
        return sprite != null && !sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }

    static NativeImage resize(NativeImage source, int size) {
        var output = new NativeImage(size, size, false);
        int width = source.getWidth();
        int height = source.getHeight();
        long area = (long) width * height;
        for (int y = 0; y < size; y++) {
            int top = y * height;
            int bottom = top + height;
            for (int x = 0; x < size; x++) {
                int left = x * width;
                int right = left + width;
                long alpha = 0, red = 0, green = 0, blue = 0;
                // Average the covered texels in premultiplied alpha so thin edges survive resizing.
                for (int sy = top / size; sy < Math.ceilDiv(bottom, size); sy++) {
                    int coverageY = Math.min(bottom, (sy + 1) * size) - Math.max(top, sy * size);
                    for (int sx = left / size; sx < Math.ceilDiv(right, size); sx++) {
                        int coverageX = Math.min(right, (sx + 1) * size) - Math.max(left, sx * size);
                        int pixel = source.getPixel(sx, sy);
                        long weight = (long) coverageX * coverageY * (pixel >>> 24);
                        alpha += weight;
                        red += weight * (pixel >> 16 & 255);
                        green += weight * (pixel >> 8 & 255);
                        blue += weight * (pixel & 255);
                    }
                }
                int opacity = rounded(alpha, area);
                output.setPixel(x, y, opacity == 0 ? 0 : opacity << 24 | rounded(red, alpha) << 16
                        | rounded(green, alpha) << 8 | rounded(blue, alpha));
            }
        }
        return output;
    }

    private static int rounded(long value, long divisor) {
        return (int) ((value + divisor / 2) / divisor);
    }
}
