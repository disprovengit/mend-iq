package dev.mendinginfo;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

final class HudPositionScreen extends Screen {
    private final Screen parent;
    private final MendingConfig config = MendingInfoClient.config;
    private MendingConfig.HudAnchor anchor = config.hudAnchor;
    private int guiPixels, pixels;
    private Button reset, done;
    private boolean dragging;
    private double grabX, grabY;

    HudPositionScreen(Screen parent) {
        super(Component.literal("Drag the HUD or use the arrow keys"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        dragging = false;
        guiPixels = minecraft.getWindow().getGuiScale();
        pixels = PixelScale.resolve(config.hudGuiScale, guiPixels, PixelScale.maximum(minecraft));
        reset = addRenderableWidget(Button.builder(Component.literal("Reset position"), button -> {
            anchor = null;
            positionButtons();
        }).bounds(width / 2 - 102, 0, 100, 20).build());
        done = addRenderableWidget(Button.builder(Component.literal("Done"), button -> {
            config.hudAnchor = anchor;
            config.save();
            ScreenBridge.open(parent);
        }).bounds(width / 2 + 2, 0, 100, 20).build());
        positionButtons();
    }

    MendingHud.Box box() {
        return MendingHud.locate(config, anchor, width, height, guiPixels, pixels, minecraft.player);
    }

    private void positionButtons() {
        int y = box().y() < height / 2 ? height - 28 : 23;
        reset.setY(y);
        done.setY(y);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        var box = box();
        if (!dragging) {
            context.centeredText(font, title, width / 2, reset.getY() - 14, 0xFFFFFFFF);
        }
        int x = box.x(), y = box.y(), right = x + box.width(), bottom = y + box.height();
        int line = dragging ? 0xFFFFFFFF : 0xFF7CE3AF;
        context.fill(x - 1, y - 1, right + 1, y, line);
        context.fill(x - 1, bottom, right + 1, bottom + 1, line);
        context.fill(x - 1, y, x, bottom, line);
        context.fill(right, y, right + 1, bottom, line);
        MendingPreview.drawHud(context, config, pixels, box);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        var box = box();
        if (click.button() != 0 || click.x() < box.x() - 2 || click.x() >= box.x() + box.width() + 2
                || click.y() < box.y() - 2 || click.y() >= box.y() + box.height() + 2) {
            return super.mouseClicked(click, doubled);
        }
        grabX = click.x() - box.x();
        grabY = click.y() - box.y();
        dragging = true;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        if (!dragging || click.button() != 0) return super.mouseDragged(click, dx, dy);
        anchor = box().move(click.x() - grabX, click.y() - grabY, width, height);
        positionButtons();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (!dragging || click.button() != 0) return super.mouseReleased(click);
        dragging = false;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        int dx = 0, dy = 0;
        switch (key.key()) {
            case GLFW.GLFW_KEY_LEFT -> dx = -1;
            case GLFW.GLFW_KEY_RIGHT -> dx = 1;
            case GLFW.GLFW_KEY_UP -> dy = -1;
            case GLFW.GLFW_KEY_DOWN -> dy = 1;
            default -> { return super.keyPressed(key); }
        }
        var box = box();
        anchor = box.move(box.x() + dx, box.y() + dy, width, height);
        positionButtons();
        return true;
    }

    @Override
    public void onClose() {
        ScreenBridge.open(parent);
    }
}
