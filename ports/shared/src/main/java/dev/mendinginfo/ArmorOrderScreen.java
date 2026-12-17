package dev.mendinginfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class ArmorOrderScreen extends Screen {
    private static final String[] NAMES = {"Boots", "Leggings", "Chestplate", "Helmet"};
    private final Screen parent;
    private final List<Integer> order = new ArrayList<>(MendingInfoClient.config.hudOrder);
    private final Button[] slots = new Button[4];
    private int selected = -1;

    ArmorOrderScreen(Screen parent) {
        super(Component.literal("Armor order"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = width / 2 - 150, y = height / 2 - 10;
        for (int i = 0; i < slots.length; i++) {
            int index = i;
            slots[i] = addRenderableWidget(Button.builder(Component.literal(NAMES[order.get(i)]),
                    button -> select(index)).bounds(left + 76 * i, y, 72, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Reverse"), button -> {
            Collections.reverse(order);
            refresh();
        }).bounds(left, y + 32, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset order"), button -> {
            Collections.copy(order, MendingConfig.DEFAULT_ORDER);
            refresh();
        }).bounds(left + 102, y + 32, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), button -> {
            MendingInfoClient.config.hudOrder = List.copyOf(order);
            MendingInfoClient.config.save();
            ScreenBridge.open(parent);
        }).bounds(left + 204, y + 32, 96, 20).build());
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
        for (int i = 0; i < slots.length; i++) slots[i].setMessage(Component.literal(NAMES[order.get(i)]));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        int y = slots[0].getY();
        context.centeredText(font, title, width / 2, y - 62, 0xFFFFFFFF);
        context.centeredText(font, selected < 0 ? "Select two pieces to swap their HUD slots"
                : "Swap " + NAMES[order.get(selected)] + " with...", width / 2, y - 46, 0xFFC4D1DF);
        for (int i = 0; i < slots.length; i++) {
            int x = slots[i].getX();
            context.fakeItem(MendingPreview.piece(order.get(i)), x + 28, y - 24);
            if (selected == i) context.fill(x + 3, y + 17, x + 69, y + 18, 0xFF7CE3AF);
        }
    }

    @Override
    public void onClose() {
        ScreenBridge.open(parent);
    }
}
