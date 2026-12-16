package dev.mendinginfo;

import dev.mendinginfo.mixin.SpriteContentsAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.Map;

final class HudBottleSprite {
    private static final int ITEM_SIZE = 16;
    private static final int LABEL_GAP = 1;
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final SpriteIdentifier BOTTLE = new SpriteIdentifier(SpriteAtlasTexture.ITEMS_ATLAS_TEXTURE,
            Identifier.ofVanilla("item/experience_bottle"));
    private static final Bounds DEFAULT_BOUNDS = new Bounds(3, 1, 14, 16);
    private final Map<Integer, Identifier> resized = new HashMap<>();
    private Sprite atlasBottle;
    private Sprite sprite;
    private Bounds bounds = DEFAULT_BOUNDS;

    record Bounds(int left, int top, int right, int bottom) {
        int width() { return right - left; }
        int height() { return bottom - top; }
    }

    record Layout(String label, boolean compact, int width, int iconX, int iconY, int textX, int textY) {}

    void drawEstimate(DrawContext context, TextRenderer font, ItemStack stack, int count, int bottlePixels,
                      int parentPixels, int center, int bottom, int columnWidth, boolean stacked) {
        var client = MinecraftClient.getInstance();
        int guiPixels = client.getWindow().getScaleFactor();
        var matrices = context.getMatrices();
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
                if (stack.hasGlint() || density == guiPixels || !usable(sprite)) {
                    context.drawItemWithoutEntity(stack, 0, 0);
                } else {
                    drawSprite(context, client, ITEM_SIZE * density);
                }
            } finally {
                matrices.popMatrix();
            }
            if (layout.compact()) {
                PixelNumbers.drawCompactLeft(context, layout.label(), layout.textX(), layout.textY(), TEXT_COLOR);
            } else {
                context.drawTextWithShadow(font, layout.label(), layout.textX(), layout.textY(), TEXT_COLOR);
            }
        } finally {
            matrices.popMatrix();
        }
    }

    static Layout stackLayout(TextRenderer font, int count, int available) {
        String label = Integer.toString(count);
        boolean compact = font.getWidth(label) > Math.min(18, available);
        if (compact) label = PixelNumbers.compactLabel(label);
        int textWidth = compact ? PixelNumbers.compactWidth(label) : font.getWidth(label);
        // Vanilla counts end at x + 17 and start at y + 9, including a visible one.
        return new Layout(label, compact, ITEM_SIZE, 0, -18, 17 - textWidth, compact ? -6 : -9);
    }

    static Layout layout(TextRenderer font, int count, int available, Bounds bounds) {
        String label = Integer.toString(count);
        int standardWidth = font.getWidth(label);
        boolean compact = bounds.width() + LABEL_GAP + Math.max(standardWidth, font.getWidth("00")) > available;
        if (compact) label = PixelNumbers.compactLabel(label);
        int textWidth = compact ? PixelNumbers.compactWidth(label) : standardWidth;
        int textHeight = compact ? 6 : font.fontHeight;
        int width = bounds.width() + LABEL_GAP + textWidth;
        int reservedTextWidth = compact ? PixelNumbers.compactWidth("00") : font.getWidth("00");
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

    private void refresh(MinecraftClient client, ItemStack stack) {
        var current = client.getAtlasManager().getSprite(BOTTLE);
        if (current != atlasBottle) {
            resized.values().forEach(client.getTextureManager()::destroyTexture);
            resized.clear();
            atlasBottle = current;
            var model = new ItemRenderState();
            client.getItemModelManager().clearAndUpdate(model, stack, ItemDisplayContext.GUI, client.world, null, 0);
            var particle = model.getParticleSprite(Random.create(0));
            sprite = usable(particle) ? particle : current;
            bounds = usable(sprite) ? visibleBounds(sprite) : DEFAULT_BOUNDS;
        }
    }

    private void drawSprite(DrawContext context, MinecraftClient client, int physicalSize) {
        var contents = sprite.getContents();
        var source = ((SpriteContentsAccessor) (Object) contents).mendingInfo$getImage();
        // Draw directly from the atlas for exact texel multiples and animated texture sheets.
        if (source.getWidth() != contents.getWidth() || source.getHeight() != contents.getHeight()
                || physicalSize % contents.getWidth() == 0 && physicalSize % contents.getHeight() == 0) {
            context.drawSpriteStretched(RenderPipelines.GUI_TEXTURED, sprite, 0, 0, ITEM_SIZE, ITEM_SIZE);
            return;
        }
        var texture = resized.computeIfAbsent(physicalSize, size -> {
            var id = Identifier.of(MendingInfoClient.ID, "hud_bottle/" + size);
            client.getTextureManager().registerTexture(id,
                    new NativeImageBackedTexture(() -> id.toString(), resize(source, size)));
            return id;
        });
        context.drawTexture(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0, 0, ITEM_SIZE, ITEM_SIZE,
                physicalSize, physicalSize, physicalSize, physicalSize);
    }

    private static Bounds visibleBounds(Sprite sprite) {
        var contents = sprite.getContents();
        var source = ((SpriteContentsAccessor) (Object) contents).mendingInfo$getImage();
        int frameWidth = contents.getWidth();
        int frameHeight = contents.getHeight();
        int left = frameWidth, top = frameHeight, right = 0, bottom = 0;
        for (int y = 0; y < source.getHeight(); y++) {
            int frameY = y % frameHeight;
            for (int x = 0; x < source.getWidth(); x++) {
                if ((source.getColorArgb(x, y) >>> 24) == 0) continue;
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

    private static boolean usable(Sprite sprite) {
        return sprite != null && !sprite.getContents().getId().equals(MissingSprite.getMissingSpriteId());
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
                        int pixel = source.getColorArgb(sx, sy);
                        long weight = (long) coverageX * coverageY * (pixel >>> 24);
                        alpha += weight;
                        red += weight * (pixel >> 16 & 255);
                        green += weight * (pixel >> 8 & 255);
                        blue += weight * (pixel & 255);
                    }
                }
                int opacity = rounded(alpha, area);
                output.setColorArgb(x, y, opacity == 0 ? 0 : opacity << 24 | rounded(red, alpha) << 16
                        | rounded(green, alpha) << 8 | rounded(blue, alpha));
            }
        }
        return output;
    }

    private static int rounded(long value, long divisor) {
        return (int) ((value + divisor / 2) / divisor);
    }
}
