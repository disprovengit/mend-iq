package dev.mendinginfo;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

final class HudPositionScreen extends Screen {
    private final Screen parent;
    private final MendingConfig config = MendingInfoClient.config;
    private MendingConfig.HudAnchor anchor = config.hudAnchor;
    private int guiPixels, pixels;
    private ButtonWidget reset, done;
    private boolean dragging;
    private double grabX, grabY;

    HudPositionScreen(Screen parent) {
        super(Text.literal("Drag the HUD or use the arrow keys"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        dragging = false;
        guiPixels = client.getWindow().getScaleFactor();
        pixels = PixelScale.resolve(config.hudGuiScale, guiPixels, PixelScale.maximum(client));
        reset = addDrawableChild(ButtonWidget.builder(Text.literal("Reset position"), button -> {
            anchor = null;
            positionButtons();
        }).dimensions(width / 2 - 102, 0, 100, 20).build());
        done = addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> {
            config.hudAnchor = anchor;
            config.save();
            client.setScreen(parent);
        }).dimensions(width / 2 + 2, 0, 100, 20).build());
        positionButtons();
    }

    MendingHud.Box box() {
        return MendingHud.locate(config, anchor, width, height, guiPixels, pixels, client.player);
    }

    private void positionButtons() {
        int y = box().y() < height / 2 ? height - 28 : 23;
        reset.setY(y);
        done.setY(y);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        var box = box();
        if (!dragging) {
            context.drawCenteredTextWithShadow(textRenderer, title, width / 2, reset.getY() - 14, 0xFFFFFFFF);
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
    public boolean mouseClicked(Click click, boolean doubled) {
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
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (!dragging || click.button() != 0) return super.mouseDragged(click, dx, dy);
        anchor = box().move(click.x() - grabX, click.y() - grabY, width, height);
        positionButtons();
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (!dragging || click.button() != 0) return super.mouseReleased(click);
        dragging = false;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput key) {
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
    public void close() {
        client.setScreen(parent);
    }
}
