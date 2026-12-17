package dev.mendinginfo;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class ArmorOrderScreen extends Screen {
    private static final String[] NAMES = {"Boots", "Leggings", "Chestplate", "Helmet"};
    private final Screen parent;
    private final List<Integer> order = new ArrayList<>(MendingInfoClient.config.hudOrder);
    private final ButtonWidget[] slots = new ButtonWidget[4];
    private int selected = -1;

    ArmorOrderScreen(Screen parent) {
        super(Text.literal("Armor order"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = width / 2 - 150, y = height / 2 - 10;
        for (int i = 0; i < slots.length; i++) {
            int index = i;
            slots[i] = addDrawableChild(ButtonWidget.builder(Text.literal(NAMES[order.get(i)]),
                    button -> select(index)).dimensions(left + 76 * i, y, 72, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Reverse"), button -> {
            Collections.reverse(order);
            refresh();
        }).dimensions(left, y + 32, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset order"), button -> {
            Collections.copy(order, MendingConfig.DEFAULT_ORDER);
            refresh();
        }).dimensions(left + 102, y + 32, 96, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> {
            MendingInfoClient.config.hudOrder = List.copyOf(order);
            MendingInfoClient.config.save();
            client.setScreen(parent);
        }).dimensions(left + 204, y + 32, 96, 20).build());
    }

    private void select(int column) {
        if (selected < 0) {
            selected = column;
        } else {
            Collections.swap(order, selected, column);
            refresh();
        }
    }

    private void refresh() {
        selected = -1;
        for (int i = 0; i < slots.length; i++) slots[i].setMessage(Text.literal(NAMES[order.get(i)]));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int y = slots[0].getY();
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 62, 0xFFFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, selected < 0 ? "Select two pieces to swap their HUD slots"
                : "Swap " + NAMES[order.get(selected)] + " with...", width / 2, y - 46, 0xFFC4D1DF);
        for (int i = 0; i < slots.length; i++) {
            int x = slots[i].getX();
            context.drawItemWithoutEntity(MendingPreview.piece(order.get(i)), x + 28, y - 24);
            if (selected == i) context.fill(x + 3, y + 17, x + 69, y + 18, 0xFF7CE3AF);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
