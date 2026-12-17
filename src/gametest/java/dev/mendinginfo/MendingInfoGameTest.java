package dev.mendinginfo;

import dev.mendinginfo.testmixin.KeyboardAccess;
import dev.mendinginfo.testmixin.WindowViewportAccess;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.ResourceType;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

public final class MendingInfoGameTest implements FabricClientGameTest {
    private float hotbarMagnification = 1;
    private int originalHotbarWidth;
    private int originalHotbarHeight;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            client.options.getSoundVolumeOption(SoundCategory.MASTER).setValue(0.0);
            MendingInfoClient.config = new MendingConfig();
            installScaledHotbarFixture();
            var font = client.textRenderer;
            var one = HudBottleSprite.stackLayout(font, 1, 20);
            var many = HudBottleSprite.stackLayout(font, 12, 20);
            require(one.width() == 16 && many.width() == 16 && one.iconX() == many.iconX()
                            && one.textX() + font.getWidth("1") == 17 && many.textX() + font.getWidth("12") == 17
                            && one.textY() - one.iconY() == 9, "Stack counts should use the vanilla bottom-right alignment");
            var bounds = new HudBottleSprite.Bounds(3, 1, 14, 16);
            var single = HudBottleSprite.layout(font, 7, 30, bounds);
            var doubleDigits = HudBottleSprite.layout(font, 11, 30, bounds);
            require(single.iconX() + bounds.left() == 0 && doubleDigits.iconX() + bounds.left() == 0
                            && doubleDigits.textX() == bounds.width() + 1
                            && doubleDigits.width() == doubleDigits.textX() + font.getWidth("11")
                            && single.iconY() == doubleDigits.iconY() && single.textY() == doubleDigits.textY(),
                    "The bottle's visible bounds and count should form one centered row at a smaller bottle scale");
            var tight = HudBottleSprite.layout(font, 11, 20, bounds);
            require(tight.compact() && tight.width() == 20 && tight.textX() > tight.iconX() + bounds.right(),
                    "Full-scale counts should fit beside the icon using compact digits at the same pixel density");
        });
        checkMathAndPlacement();
        context.runOnClient(client -> client.setScreen(new MendingSettingsScreen(client.currentScreen)));
        context.waitForScreen(MendingSettingsScreen.class);
        context.takeScreenshot("mending-preview-without-world");
        var originalSize = context.computeOnClient(client -> new int[] {
                client.getWindow().getWidth(), client.getWindow().getHeight(), client.options.getGuiScale().getValue()
        });
        context.runOnClient(client -> {
            client.options.getGuiScale().setValue(2);
            client.getWindow().setWindowedSize(640, 480);
        });
        context.waitFor(client -> client.currentScreen.width == 320, 100);
        context.takeScreenshot("mending-preview-compact");
        context.runOnClient(client -> {
            client.getWindow().setWindowedSize(originalSize[0], originalSize[1]);
            client.options.getGuiScale().setValue(originalSize[2]);
        });
        context.waitFor(client -> client.getWindow().getWidth() == originalSize[0], 100);
        context.clickScreenButton("Done");
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            server.runOnServer(game -> {
                var player = game.getPlayerManager().getPlayerList().getFirst();
                var mending = game.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT)
                        .getOrThrow(Enchantments.MENDING);
                EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
                Item[] items = {Items.DIAMOND_BOOTS, Items.DIAMOND_LEGGINGS, Items.DIAMOND_CHESTPLATE,
                        Items.DIAMOND_HELMET};
                int[] damage = {320, 266, 276, 306};
                for (int i = 0; i < slots.length; i++) {
                    var stack = new ItemStack(items[i]);
                    stack.addEnchantment(mending, 1);
                    stack.setDamage(damage[i]);
                    player.equipStack(slots[i], stack);
                }
                player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                player.getInventory().setStack(0, new ItemStack(Items.NETHERITE_SWORD));
                player.getInventory().setStack(1, new ItemStack(Items.ENDER_PEARL, 16));
                player.getInventory().setStack(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 12));
                player.getInventory().setStack(3, new ItemStack(Items.GOLDEN_APPLE, 32));
                player.getInventory().setStack(9, new ItemStack(Items.EXPERIENCE_BOTTLE, 12));
            });
            context.waitFor(client -> client.player.getEquippedStack(EquipmentSlot.HEAD).isOf(Items.DIAMOND_HELMET));
            context.waitTicks(12);
            context.runOnClient(client -> {
                client.inGameHud.getChatHud().clear(false);
                client.getToastManager().clear();
            });
            context.takeScreenshot("mending-hud-limited-bottles");
            checkDurabilityGradient(context, server);
            checkHighlightRanks(context, server);
            checkHighResolutionBottle(context);
            checkTargeting(context, server);
            context.runOnClient(client -> MendingInfoClient.config.useXpPriority = false);
            openInventory(context);
            context.takeScreenshot("mending-inventory-bottles");
            toggleRecipeBook(context);
            context.takeScreenshot("mending-inventory-recipe-book");
            toggleRecipeBook(context);
            context.runOnClient(client -> {
                client.currentScreen.close();
                var player = client.player;
                ItemStack[] armor = {player.getEquippedStack(EquipmentSlot.FEET), player.getEquippedStack(EquipmentSlot.LEGS),
                        player.getEquippedStack(EquipmentSlot.CHEST), player.getEquippedStack(EquipmentSlot.HEAD)};
                require(MendingPlan.equalTarget(armor) == 363, "Equal repair should use the helmet's lower maximum");
                require(Arrays.equals(MendingPlan.allocate(armor, 64), new int[] {19, 10, 8, 22}),
                        "A full budget should preserve the equal-point estimate for each piece");
                require(Arrays.equals(MendingPlan.allocate(armor, 0),
                        new int[4]), "An empty bottle budget should hide all estimates");
                checkRemainderPriority(armor);
                var fixedBoots = new ItemStack(Items.DIAMOND_BOOTS);
                fixedBoots.setDamage(320);
                armor[0] = fixedBoots;
                require(MendingPlan.equalTarget(armor) == 109, "Equal repair should account for armor without Mending");

                var integration = FabricLoader.getInstance().getEntrypoints("modmenu", Object.class).stream()
                        .filter(ModMenuIntegration.class::isInstance).map(ModMenuIntegration.class::cast)
                        .findFirst().orElseThrow();
                client.setScreen(integration.getModConfigScreenFactory().create(client.currentScreen));
            });
            context.waitForScreen(MendingSettingsScreen.class);
            context.takeScreenshot("mending-settings");
            checkHudLayout(context);
            checkToggleKey(context);
            checkMasterSwitch(context);
            checkPaletteAndBottles(context);
            context.clickScreenButton("HUD tint: On");
            context.runOnClient(client -> require(!MendingInfoClient.config.hudHighlights
                    && MendingInfoClient.config.armorHighlights, "HUD and inventory tints should toggle independently"));
            context.takeScreenshot("mending-preview-inventory-tint-only");
            context.clickScreenButton("Zero XP: On");
            context.clickScreenButton("Percent + bar");
            context.takeScreenshot("mending-preview-percent-no-green");
            context.clickScreenButton("Inv. tint: On");
            context.runOnClient(client -> require(MendingHud.highlightColor(client.player,
                    client.player.getEquippedStack(EquipmentSlot.HEAD), MendingInfoClient.config) == 0,
                    "Disabling armor highlights should clear red as well"));
            context.clickScreenButton("Inv. tint: Off");
            context.clickScreenButton("Color: XP priority");
            context.runOnClient(client -> require(!MendingInfoClient.config.useXpPriority,
                    "The color mode should switch to durability"));
            context.clickScreenButton("Color: Durability");
            context.clickScreenButton("Points + bar");
            context.clickScreenButton("Armor HUD: On");
            context.runOnClient(client -> {
                var config = MendingInfoClient.config;
                require(!config.visible && config.hudBottlesVisible && config.inventoryVisible,
                        "Hiding the armor should leave both bottle displays available");
            });
            context.clickScreenButton("HUD bottles: On");
            context.takeScreenshot("mending-preview-hidden-hud");
            context.runOnClient(client -> require(MendingInfoClient.config.inventoryVisible,
                    "Hiding HUD bottles should leave the inventory display available"));
            context.clickScreenButton("Armor HUD: Off");
            context.clickScreenButton("Inventory: On");
            context.runOnClient(client -> {
                var screen = client.currentScreen;
                chooseScale(screen, "HUD scale", 2);
                chooseScale(screen, "HUD bottle scale", 2);
                require(MendingInfoClient.config.inventoryBottleGuiScale == 1,
                        "Changing HUD bottle size should leave the inventory size alone");
                chooseScale(screen, "Inv. bottle scale", 2);
                require(MendingInfoClient.config.hudBottleGuiScale == 2,
                        "Changing inventory bottle size should leave the HUD size alone");
                chooseScale(screen, "HUD bottle scale", 1);
            });
            context.clickScreenButton("Durability colors");
            context.waitForScreen(DurabilityColorScreen.class);
            context.runOnClient(client -> {
                var widgets = client.currentScreen.children();
                var save = widgets.stream().filter(ButtonWidget.class::isInstance).map(ButtonWidget.class::cast)
                        .filter(button -> button.getMessage().getString().equals("Save")).findFirst().orElseThrow();
                var firstColor = widgets.stream().filter(TextFieldWidget.class::isInstance).map(TextFieldWidget.class::cast)
                        .filter(field -> field.getMessage().getString().equals("Hex color for range 1"))
                        .findFirst().orElseThrow();
                var threshold = widgets.stream().filter(TextFieldWidget.class::isInstance).map(TextFieldWidget.class::cast)
                        .filter(field -> field.getMessage().getString().equals("Minimum percent for range 2"))
                        .findFirst().orElseThrow();
                firstColor.setText("#wrong");
                require(!save.active, "Invalid hex must disable Save");
                firstColor.setText("#40DFFF");
                threshold.setText("55");
                require(!save.active, "Overlapping percentage bands must disable Save");
                threshold.setText("20");
                require(save.active, "A valid custom palette should be saveable");
            });
            context.takeScreenshot("mending-durability-colors");
            context.clickScreenButton("Save");
            context.clickScreenButton("Color: Durability");
            context.clickScreenButton("Done");
            context.waitTicks(2);
            context.takeScreenshot("mending-hud-numbers");
            context.runOnClient(client -> {
                var loaded = MendingConfig.load();
                require(loaded.priorityColors.equals(List.of(0xCC55FF, 0xFF8000, 0xFFF323, 0xB1FF00, 0x00BEFF))
                                && loaded.highlightOpacity == 50 && !loaded.bottleGlint && loaded.stackedBottles,
                        "The XP palette, opacity, stack counts and glint choices should persist");
                require(loaded.display == MendingConfig.DurabilityDisplay.POINTS, "Display mode should persist");
                require(loaded.hudGuiScale == 2 && loaded.hudBottleGuiScale == 1 && loaded.inventoryBottleGuiScale == 2,
                        "All three numbered GUI scales should persist independently");
                require(loaded.visible && !loaded.hudBottlesVisible && !loaded.inventoryVisible,
                        "Each display choice should persist independently");
                require(loaded.armorHighlights && !loaded.greenHighlights && !loaded.hudHighlights
                        && loaded.useXpPriority, "Highlight and color settings should persist");
                require(Boolean.TRUE.equals(loaded.customColors)
                                && loaded.colorAt(19) == 0xFF40DFFF && loaded.colorAt(20) == 0xFFFFAA00,
                        "Saved colors should apply at the configured percentage boundaries");
                MendingInfoClient.config.display = MendingConfig.DurabilityDisplay.PERCENT;
            });
            context.waitTicks(2);
            context.takeScreenshot("mending-hud-percent");
            openInventory(context);
            context.takeScreenshot("mending-inventory-hidden");
            context.runOnClient(client -> {
                client.currentScreen.close();
                MendingInfoClient.config.visible = false;
                MendingInfoClient.config.hudBottlesVisible = true;
            });
            context.takeScreenshot("mending-hud-bottles-only");
            checkLastBottleHud(context, server);
        }
        System.out.println("Mending HUD, centered scaled bottle labels, bottle priority, inventory and settings passed.");
    }

    private void installScaledHotbarFixture() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Identifier.of(MendingInfoClient.ID, "test_scaled"),
                (context, ticks) -> {
                    if (hotbarMagnification == 1) return;
                    originalHotbarWidth = context.getScaledWindowWidth();
                    originalHotbarHeight = context.getScaledWindowHeight();
                    int scaledWidth = Math.round(originalHotbarWidth / hotbarMagnification);
                    int scaledHeight = Math.round(originalHotbarHeight / hotbarMagnification);
                    float x = (originalHotbarWidth - scaledWidth * hotbarMagnification) / 2;
                    float y = originalHotbarHeight - scaledHeight * hotbarMagnification;
                    context.getMatrices().pushMatrix().translate(x, y).scale(hotbarMagnification);
                    setHotbarViewport(scaledWidth, scaledHeight);
                });
        HudElementRegistry.attachElementAfter(Identifier.of(MendingInfoClient.ID, "armor"),
                Identifier.of(MendingInfoClient.ID, "test_scaled_end"), (context, ticks) -> {
                    if (hotbarMagnification == 1) return;
                    setHotbarViewport(originalHotbarWidth, originalHotbarHeight);
                    context.getMatrices().popMatrix();
                });
    }

    private static void setHotbarViewport(int width, int height) {
        var viewport = (WindowViewportAccess) (Object) MinecraftClient.getInstance().getWindow();
        viewport.mendingInfoTest$setScaledWidth(width);
        viewport.mendingInfoTest$setScaledHeight(height);
    }

    private static void checkRemainderPriority(ItemStack[] equipped) {
        var armor = Arrays.stream(equipped).map(ItemStack::copy).toArray(ItemStack[]::new);
        for (var stack : armor) stack.setDamage(stack.getMaxDamage() - 100);
        int[] order = {2, 1, 0, 3};
        int[] expected = new int[4];
        for (int i = 0; i < 8; i++) {
            expected[order[i % 4]]++;
            require(Arrays.equals(MendingPlan.allocate(armor, i + 1), expected),
                    "Equal armor should repeat chestplate, leggings, boots, helmet at bottle " + (i + 1));
        }

        armor[2].setDamage(armor[2].getMaxDamage() - 103);
        require(Arrays.equals(MendingPlan.allocate(armor, 1), new int[] {0, 0, 1, 0}),
                "A chestplate three points above the minimum is tied");
        armor[2].setDamage(armor[2].getMaxDamage() - 104);
        armor[1].setDamage(armor[1].getMaxDamage() - 102);
        require(Arrays.equals(MendingPlan.allocate(armor, 1), new int[] {0, 1, 0, 0}),
                "A four-point lead is outside the tie even if leggings are in between");

        int[] points = {321, 336, 333, 320};
        for (int i = 0; i < armor.length; i++) armor[i].setDamage(armor[i].getMaxDamage() - points[i]);
        require(Arrays.equals(MendingPlan.allocate(armor, 2), new int[] {1, 0, 0, 1}),
                "Boots and helmet should both catch up before the chestplate receives a bottle");
        armor[0].setDamage(armor[0].getMaxDamage() - 324);
        require(Arrays.equals(MendingPlan.allocate(armor, 1), new int[] {0, 0, 0, 1}),
                "The helmet wins when the boots are four points ahead");
    }

    private static void checkLastBottleHud(ClientGameTestContext context, TestServerContext server) {
        context.runOnClient(client -> MendingInfoClient.config = new MendingConfig());
        server.runOnServer(game -> {
            var player = game.getPlayerManager().getPlayerList().getFirst();
            int[] points = {321, 336, 333, 320};
            for (int i = 0; i < points.length; i++) {
                var stack = player.getEquippedStack(MendingLoadout.SLOTS[i]);
                stack.setDamage(stack.getMaxDamage() - points[i]);
            }
            player.getInventory().setStack(2, new ItemStack(Items.EXPERIENCE_BOTTLE));
            player.getInventory().setStack(9, ItemStack.EMPTY);
        });
        context.waitFor(client -> MendingPlan.carriedBottles(client.player.getInventory()) == 1
                && MendingPlan.remaining(client.player.getEquippedStack(EquipmentSlot.FEET)) == 321);
        context.waitTicks(2);
        context.runOnClient(client -> require(Arrays.equals(MendingInfoClient.LOADOUT.bottleCounts(client.player),
                new int[] {1, 0, 0, 0}), "With 321/336/333/320 the HUD should give the last bottle to boots"));
        context.takeScreenshot("mending-last-bottle");
    }

    private void checkHighResolutionBottle(ClientGameTestContext context) {
        var sourceId = Identifier.ofVanilla("textures/item/experience_bottle.png");
        var enabled = context.computeOnClient(client -> {
            var packs = client.getResourcePackManager();
            var previous = List.copyOf(packs.getEnabledIds());
            var root = client.getResourcePackDir().resolve("mending-sprite-test");
            var texture = root.resolve("assets/minecraft/textures/item/experience_bottle.png");
            try (var stream = client.getResourceManager().open(sourceId);
                 var vanilla = NativeImage.read(stream);
                 var purple = new NativeImage(32, 32, true)) {
                Files.createDirectories(texture.getParent());
                var version = SharedConstants.getGameVersion().packVersion(ResourceType.CLIENT_RESOURCES);
                Files.writeString(root.resolve("pack.mcmeta"), """
                        {"pack":{"description":"Mending sprite test","min_format":[%d,%d],"max_format":[%d,%d]}}
                        """.formatted(version.major(), version.minor(), version.major(), version.minor()));
                for (int y = 0; y < 32; y++) {
                    for (int x = 0; x < 32; x++) {
                        int pixel = vanilla.getColorArgb(x * vanilla.getWidth() / 32, y * vanilla.getHeight() / 32);
                        int red = 70 + (pixel >> 16 & 255) * 2 / 3;
                        int green = (pixel >> 8 & 255) / 2;
                        int blue = 120 + (pixel & 255) / 2;
                        int tint = (pixel & 0xFF000000) | red << 16 | green << 8 | blue;
                        purple.setColorArgb(x, y, tint);
                    }
                }
                purple.writeTo(texture);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            packs.scanPacks();
            require(packs.enable("file/mending-sprite-test"), "The test resource pack should be enabled");
            return previous;
        });
        var reload = context.computeOnClient(client -> client.reloadResources());
        context.waitFor(client -> reload.isDone(), 400);
        reload.join();
        context.waitFor(client -> client.getOverlay() == null, 160);
        context.runOnClient(client -> {
            try (var stream = client.getResourceManager().open(sourceId); var image = NativeImage.read(stream)) {
                require(image.getWidth() == 32, "The bottle texture should come from the high-resolution pack");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        context.takeScreenshot("mending-hud-high-resolution-bottle");
        context.runOnClient(client -> {
            MendingInfoClient.config.hudGuiScale = 2;
            MendingInfoClient.config.hudBottleGuiScale = 2;
        });
        context.takeScreenshot("mending-hud-high-resolution-bottle-enlarged");
        checkLargeGuiScale(context);
        var restored = context.computeOnClient(client -> {
            MendingInfoClient.config.hudGuiScale = PixelScale.AUTO;
            MendingInfoClient.config.hudBottleGuiScale = 1;
            client.getResourcePackManager().setEnabledProfiles(enabled);
            return client.reloadResources();
        });
        context.waitFor(client -> restored.isDone(), 400);
        restored.join();
        context.waitFor(client -> client.getOverlay() == null, 160);
        context.takeScreenshot("mending-hud-reloaded-bottle");
    }

    private void checkLargeGuiScale(ClientGameTestContext context) {
        var original = context.computeOnClient(client -> new int[] {
                client.getWindow().getWidth(), client.getWindow().getHeight(), client.options.getGuiScale().getValue()
        });
        context.runOnClient(client -> client.getWindow().setWindowedSize(1280, 768));
        context.waitFor(client -> PixelScale.maximum(client) >= 3, 100);
        context.runOnClient(client -> {
            client.options.getGuiScale().setValue(2);
            MendingInfoClient.config.hudGuiScale = 3;
            MendingInfoClient.config.hudBottleGuiScale = 3;
        });
        context.waitFor(client -> client.getWindow().getScaleFactor() == 2, 60);
        context.takeScreenshot("mending-bottle-scale-three");
        context.runOnClient(client -> client.setScreen(new MendingSettingsScreen(null)));
        context.waitForScreen(MendingSettingsScreen.class);
        context.takeScreenshot("mending-preview-large-hud");
        context.clickScreenButton("Done");
        context.runOnClient(client -> client.options.getGuiScale().setValue(3));
        context.waitFor(client -> client.getWindow().getScaleFactor() == 3, 60);
        context.takeScreenshot("mending-bottle-matching-game-scale-three");
        context.runOnClient(client -> {
            MendingInfoClient.config.hudGuiScale = PixelScale.AUTO;
            MendingInfoClient.config.hudBottleGuiScale = 2;
            hotbarMagnification = 1.5f;
        });
        context.takeScreenshot("mending-bottle-scaled-hotbar-150");
        context.runOnClient(client -> hotbarMagnification = 1.25f);
        context.takeScreenshot("mending-bottle-scaled-hotbar-125");
        context.runOnClient(client -> {
            hotbarMagnification = 1;
            client.getWindow().setWindowedSize(original[0], original[1]);
            client.options.getGuiScale().setValue(original[2]);
        });
        context.waitFor(client -> client.getWindow().getWidth() == original[0], 100);
    }

    private static void checkHudLayout(ClientGameTestContext context) {
        context.clickScreenButton("Armor order");
        context.waitForScreen(ArmorOrderScreen.class);
        context.clickScreenButton("Reverse");
        context.clickScreenButton("Helmet");
        context.takeScreenshot("mending-reorder");
        context.clickScreenButton("Chestplate");
        context.clickScreenButton("Done");
        context.waitForScreen(MendingSettingsScreen.class);
        context.runOnClient(client -> require(MendingConfig.load().hudOrder.equals(List.of(2, 3, 1, 0)),
                "Reverse and swap must persist"));
        context.clickScreenButton("Move HUD");
        context.waitForScreen(HudPositionScreen.class);
        context.runOnClient(client -> {
            var editor = (HudPositionScreen) client.currentScreen;
            var box = editor.box();
            var mouse = new MouseInput(0, 0);
            require(editor.mouseClicked(new Click(box.x() + 4, box.y() + 4, mouse), false), "Grab HUD");
            editor.mouseDragged(new Click(-10, -10, mouse), 0, 0);
            require(editor.box().x() == 0 && editor.box().y() == 0, "Clamp top left");
            var drop = new Click(editor.width + 10, editor.height + 10, mouse);
            editor.mouseDragged(drop, 0, 0);
            editor.mouseReleased(drop);
            editor.keyPressed(new KeyInput(GLFW.GLFW_KEY_LEFT, 0, 0));
            var moved = editor.box();
            require(moved.x() + moved.width() == editor.width - 1 && moved.y() + moved.height() == editor.height,
                    "Drag to the bottom corner and nudge left");
        });
        context.takeScreenshot("mending-move");
        context.clickScreenButton("Done");
        context.waitForScreen(MendingSettingsScreen.class);
        context.clickScreenButton("Done");
        context.waitTicks(4);
        context.takeScreenshot("mending-reordered-in-game");
        context.runOnClient(client -> {
            var saved = MendingConfig.load();
            require(saved.hudAnchor.y() == 1, "Bottom anchor persisted");
            var resized = MendingHud.locate(saved, saved.hudAnchor, 320, 240, 2, 2, client.player);
            require(resized.y() + resized.height() == 240, "Stay on screen after resize");
            client.setScreen(new MendingSettingsScreen(null));
        });
        context.waitForScreen(MendingSettingsScreen.class);
        context.clickScreenButton("Move HUD");
        context.clickScreenButton("Reset position");
        context.clickScreenButton("Done");
        context.clickScreenButton("Armor order");
        context.clickScreenButton("Reset order");
        context.clickScreenButton("Done");
        context.waitForScreen(MendingSettingsScreen.class);
        context.runOnClient(client -> {
            var saved = MendingConfig.load();
            require(saved.hudAnchor == null && saved.hudOrder.equals(MendingConfig.DEFAULT_ORDER), "Restore layout");
        });
    }

    private static void checkToggleKey(ClientGameTestContext context) {
        var key = new KeyInput(GLFW.GLFW_KEY_K, 37, 0);
        context.runOnClient(client -> require(MendingInfoClient.config.toggleKey == null, "Unbound by default"));
        context.clickScreenButton("Key: Unbound");
        context.runOnClient(client -> {
            require(client.currentScreen.keyPressed(key), "A key press should bind the shortcut");
            require("key.keyboard.k".equals(MendingInfoClient.config.toggleKey), "Expected K");
            MendingInfoClient.onKeyPress(key);
            require(MendingInfoClient.config.enabled, "Keys must not toggle in settings");
        });
        context.takeScreenshot("mending-key-bound");
        context.clickScreenButton("Done");
        context.runOnClient(client -> {
            require("key.keyboard.k".equals(MendingConfig.load().toggleKey), "Binding should persist");
            var keyboard = (KeyboardAccess) client.keyboard;
            long window = client.getWindow().getHandle();
            keyboard.mendingInfoTest$key(window, GLFW.GLFW_PRESS, key);
            require(!MendingInfoClient.config.enabled && !MendingConfig.load().enabled, "Press should turn off and save");
            keyboard.mendingInfoTest$key(window, GLFW.GLFW_REPEAT, key);
            keyboard.mendingInfoTest$key(window, GLFW.GLFW_RELEASE, key);
            require(!MendingInfoClient.config.enabled, "Repeat and release must not toggle");
            keyboard.mendingInfoTest$key(window, GLFW.GLFW_PRESS, key);
            keyboard.mendingInfoTest$key(window, GLFW.GLFW_RELEASE, key);
            require(MendingInfoClient.config.enabled, "Press again while off should turn on");
            client.setScreen(new MendingSettingsScreen(null));
        });
        context.waitForScreen(MendingSettingsScreen.class);
        context.clickScreenButton("Key: K");
        context.runOnClient(client -> {
            client.currentScreen.keyPressed(new KeyInput(GLFW.GLFW_KEY_ESCAPE, 1, 0));
            require(MendingInfoClient.config.toggleKey == null && client.currentScreen instanceof MendingSettingsScreen,
                    "Escape should unbind without closing settings");
        });
        context.clickScreenButton("Done");
        context.runOnClient(client -> {
            MendingInfoClient.onKeyPress(key);
            require(MendingInfoClient.config.enabled && MendingConfig.load().toggleKey == null, "Clearing should persist");
            client.setScreen(new MendingSettingsScreen(null));
        });
        context.waitForScreen(MendingSettingsScreen.class);
    }

    private static void checkMasterSwitch(ClientGameTestContext context) {
        context.runOnClient(client -> {
            require(MendingInfoClient.config.enabled, "Mend IQ should start enabled");
            require(MendingInfoClient.LOADOUT.bottleCounts(client.player) != null, "Expected an active plan");
        });
        context.clickScreenButton("Mend IQ: On");
        context.takeScreenshot("mending-settings-off");
        context.clickScreenButton("Done");
        context.waitTicks(4);
        context.takeScreenshot("mending-hud-off");
        openInventory(context);
        context.takeScreenshot("mending-inventory-off");
        context.runOnClient(client -> {
            var saved = MendingConfig.load();
            require(!saved.enabled && saved.visible && saved.hudBottlesVisible && saved.inventoryVisible
                    && saved.armorHighlights && saved.hudHighlights, "Off should persist without changing preferences");
            require(MendingInfoClient.LOADOUT.bottleCounts(client.player) == null, "Off should stop tracking");
            client.currentScreen.close();
            client.setScreen(new MendingSettingsScreen(null));
        });
        context.waitForScreen(MendingSettingsScreen.class);
        context.clickScreenButton("Mend IQ: Off");
        context.runOnClient(client -> require(MendingInfoClient.config.enabled
                && MendingInfoClient.LOADOUT.bottleCounts(client.player) != null, "On should restore the plan immediately"));
    }

    private static void checkPaletteAndBottles(ClientGameTestContext context) {
        context.clickScreenButton("Bottle glint: On");
        context.runOnClient(client -> {
            var screen = client.currentScreen;
            var slider = screen.children().stream().filter(SliderWidget.class::isInstance)
                    .map(SliderWidget.class::cast).findFirst().orElseThrow();
            var click = new Click(slider.getX() + slider.getWidth() / 2.0, slider.getY() + 10, new MouseInput(0, 0));
            require(screen.mouseClicked(click, false), "The opacity slider should respond to clicks");
            screen.mouseReleased(click);
            require(MendingInfoClient.config.highlightOpacity == 50, "The slider midpoint should set 50% opacity");
        });
        context.takeScreenshot("mending-preview-plain-bottles");
        context.clickScreenButton("Stack counts: On");
        context.takeScreenshot("mending-preview-side-counts");
        context.clickScreenButton("Stack counts: Off");
        context.clickScreenButton("XP colors");
        context.waitForScreen(PriorityColorScreen.class);
        context.runOnClient(client -> {
            var fields = client.currentScreen.children().stream().filter(TextFieldWidget.class::isInstance)
                    .map(TextFieldWidget.class::cast).toList();
            var save = client.currentScreen.children().stream().filter(ButtonWidget.class::isInstance)
                    .map(ButtonWidget.class::cast).filter(button -> button.getMessage().getString().equals("Save"))
                    .findFirst().orElseThrow();
            require(fields.size() == 5, "The four ranks and zero-bottle color should be editable");
            fields.getFirst().setText("#oops");
            require(!save.active, "Invalid priority colors must disable Save");
            fields.getFirst().setText("#CC55FF");
            fields.getLast().setText("00BEFF");
            require(save.active, "Valid priority colors should be saveable");
        });
        context.takeScreenshot("mending-priority-colors");
        context.clickScreenButton("Save");
        context.runOnClient(client -> {
            var config = MendingInfoClient.config;
            var helmet = client.player.getEquippedStack(EquipmentSlot.HEAD);
            require(MendingHud.highlightColor(client.player, helmet, config) == 0x80CC55FF,
                    "Opacity should apply to the XP tint");
            config.highlightOpacity = 0;
            require(MendingHud.highlightColor(client.player, helmet, config) == 0, "Zero opacity hides the tint");
            config.highlightOpacity = 100;
            require(MendingHud.highlightColor(client.player, helmet, config) == 0xFFCC55FF,
                    "Full opacity should use the exact XP color");
            config.highlightOpacity = 50;
        });
        context.clickScreenButton("XP colors");
        context.clickScreenButton("Reset colors");
        context.clickScreenButton("Cancel");
        context.takeScreenshot("mending-preview-custom-colors");
    }

    private static void checkDurabilityGradient(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(game -> {
            var player = game.getPlayerManager().getPlayerList().getFirst();
            for (var slot : MendingLoadout.SLOTS) player.getEquippedStack(slot).setDamage(5);
            player.getEquippedStack(EquipmentSlot.HEAD).setDamage(18);
        });
        context.waitFor(client -> MendingInfoClient.LOADOUT.bottlesFor(client.player, 3) == 2);
        context.runOnClient(client -> {
            var config = MendingInfoClient.config;
            var helmet = client.player.getEquippedStack(EquipmentSlot.HEAD);
            int rgb = helmet.getItemBarColor() & 0xFFFFFF;
            require(!config.useXpPriority && (rgb & 0xFF00) == 0xFF00
                            && MendingHud.highlightColor(client.player, helmet, config) == (0x4A000000 | rgb),
                    "A 95% helmet should match vanilla green even when it needs the most bottles");
        });
        context.takeScreenshot("mending-high-durability");
        server.runOnServer(game -> {
            var player = game.getPlayerManager().getPlayerList().getFirst();
            int[] damage = {320, 266, 276, 306};
            for (int i = 0; i < damage.length; i++) player.getEquippedStack(MendingLoadout.SLOTS[i]).setDamage(damage[i]);
        });
        context.waitFor(client -> MendingInfoClient.LOADOUT.bottlesFor(client.player, 3) == 13);
    }

    private static void checkHighlightRanks(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(game -> game.getPlayerManager().getPlayerList().getFirst().getInventory()
                .setStack(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 52)));
        context.waitFor(client -> MendingInfoClient.LOADOUT.bottlesFor(client.player, 2) == 8);
        context.runOnClient(client -> {
            var config = MendingInfoClient.config;
            config.useXpPriority = true;
            config.greenHighlights = false;
            int[] expected = {0x4AFF8000, 0x4AFFF323, 0x4AB1FF00, 0x4AFF2B2B};
            for (int i = 0; i < expected.length; i++) {
                var piece = client.player.getEquippedStack(MendingLoadout.SLOTS[i]);
                require(MendingHud.highlightColor(client.player, piece, config) == expected[i],
                        "All four ranks should stay visible when green is disabled");
            }
            int[] tied = {3, 7, 3, 1};
            require(MendingHud.priorityColor(tied, 0, config) == 0xFFFF8000
                            && MendingHud.priorityColor(tied, 2, config) == 0xFFFF8000
                            && MendingHud.priorityColor(tied, 3, config) == 0xFFFFF323,
                    "Equal bottle counts should share a rank without skipping a color");
            var helmet = client.player.getEquippedStack(EquipmentSlot.HEAD);
            var repaired = helmet.copy();
            repaired.setDamage(helmet.getDamage() - 2);
            client.player.equipStack(EquipmentSlot.HEAD, repaired);
            require(MendingHud.highlightColor(client.player, repaired, config) == expected[3],
                    "A repair packet between ticks must preserve the equipped tint");
            client.player.equipStack(EquipmentSlot.HEAD, helmet);
        });
        context.takeScreenshot("mending-hud-four-priorities");
        openInventory(context);
        context.takeScreenshot("mending-inventory-four-priorities");
        context.runOnClient(client -> {
            client.currentScreen.close();
            MendingInfoClient.config.greenHighlights = true;
        });
        server.runOnServer(game -> game.getPlayerManager().getPlayerList().getFirst().getInventory()
                .setStack(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 12)));
        context.waitFor(client -> MendingInfoClient.LOADOUT.bottlesFor(client.player, 3) == 13);
    }

    private static void checkTargeting(ClientGameTestContext context, TestServerContext server) {
        context.runOnClient(client -> {
            var player = client.player;
            require(MendingPlan.carriedBottles(player.getInventory()) == 24,
                    "The budget should include the hotbar and main inventory");
            var loadout = MendingInfoClient.LOADOUT;
            require(loadout.bottlesFor(player, 0) == 10 && loadout.bottlesFor(player, 1) == 1
                            && loadout.bottlesFor(player, 2) == 0 && loadout.bottlesFor(player, 3) == 13,
                    "24 bottles should go mainly to the helmet and boots");
        });
        server.runOnServer(game -> {
            var player = game.getPlayerManager().getPlayerList().getFirst();
            player.getInventory().setStack(4, player.getEquippedStack(EquipmentSlot.FEET).copy());
            player.getInventory().setStack(9, new ItemStack(Items.EXPERIENCE_BOTTLE, 11));
            player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.EXPERIENCE_BOTTLE));
        });
        context.waitFor(client -> client.player.getInventory().getStack(4).isOf(Items.DIAMOND_BOOTS));
        openInventory(context);
        context.waitTicks(2);
        context.runOnClient(client -> {
            for (int slot : new int[] {8, 7, 6}) {
                client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId, slot, 0,
                        SlotActionType.QUICK_MOVE, client.player);
            }
        });
        context.waitFor(client -> client.player.getEquippedStack(EquipmentSlot.FEET).isEmpty()
                && client.player.getInventory().getStack(10).isOf(Items.DIAMOND_BOOTS)
                && client.player.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE));
        context.waitTicks(2);
        context.runOnClient(client -> {
            require(MendingPlan.carriedBottles(client.player.getInventory()) == 24,
                    "Moving a bottle to the offhand should preserve the budget");
            require(MendingInfoClient.LOADOUT.bottlesFor(client.player, 3) == 13,
                    "Removing other armor should preserve the helmet estimate while the pieces are carried");
        });
        context.runOnClient(client -> {
            var player = client.player;
            var config = MendingInfoClient.config;
            var inventory = player.getInventory();
            require(MendingHud.highlightColor(player, inventory.getStack(10), config) == 0x4AFF8000
                            && MendingHud.highlightColor(player, inventory.getStack(11), config) == 0x4AFFF323
                            && MendingHud.highlightColor(player, inventory.getStack(12), config) == 0x4A26E84D,
                    "Stowed armor should retain its orange, yellow and green tints");
            require(MendingHud.highlightColor(player, inventory.getStack(4), config) == 0,
                    "An identical spare should not share the tracked tint");
        });
        context.takeScreenshot("mending-inventory-stowed");
        context.runOnClient(client -> {
            MendingInfoClient.config.greenHighlights = false;
            client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId, 10, 6,
                    SlotActionType.SWAP, client.player);
        });
        context.waitTicks(3);
        context.runOnClient(client -> {
            var player = client.player;
            var config = MendingInfoClient.config;
            require(MendingHud.highlightColor(player, player.getInventory().getStack(6), config) == 0x4AFF8000
                            && MendingHud.highlightColor(player, player.getInventory().getStack(12), config) == 0,
                    "Orange should follow boots into the hotbar while green is hidden");
        });
        context.takeScreenshot("mending-inventory-no-green");
        context.runOnClient(client -> {
            MendingInfoClient.config.greenHighlights = true;
            client.interactionManager.clickSlot(client.player.playerScreenHandler.syncId, 10, 6,
                    SlotActionType.SWAP, client.player);
        });
        context.waitTicks(3);
        context.runOnClient(client -> client.currentScreen.close());
        context.takeScreenshot("mending-hud-targeting-helmet");

        server.runOnServer(game -> {
            var player = game.getPlayerManager().getPlayerList().getFirst();
            player.getEquippedStack(EquipmentSlot.HEAD).setDamage(292);
            player.getInventory().setStack(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 11));
        });
        context.waitFor(client -> client.player.getEquippedStack(EquipmentSlot.HEAD).getDamage() == 292
                && MendingPlan.carriedBottles(client.player.getInventory()) == 23);
        context.waitTicks(2);
        context.runOnClient(client -> require(MendingInfoClient.LOADOUT.bottlesFor(client.player, 3) == 12,
                "Actual durability and bottle changes should update the maintained estimate"));

        server.runOnServer(game -> {
            var player = game.getPlayerManager().getPlayerList().getFirst();
            for (int i = 0; i < 3; i++) {
                player.equipStack(MendingLoadout.SLOTS[i], player.getInventory().removeStack(10 + i));
            }
            player.getInventory().setStack(4, ItemStack.EMPTY);
            player.getEquippedStack(EquipmentSlot.HEAD).setDamage(306);
            player.getInventory().setStack(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 12));
            player.getInventory().setStack(9, new ItemStack(Items.EXPERIENCE_BOTTLE, 12));
            player.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        });
        context.waitFor(client -> client.player.getEquippedStack(EquipmentSlot.FEET).isOf(Items.DIAMOND_BOOTS)
                && client.player.getEquippedStack(EquipmentSlot.HEAD).getDamage() == 306
                && client.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
                && MendingPlan.carriedBottles(client.player.getInventory()) == 24);
        context.waitTicks(2);
        context.runOnClient(client -> require(MendingHud.highlightColor(client.player,
                client.player.getEquippedStack(EquipmentSlot.CHEST), MendingInfoClient.config) == 0x4A26E84D,
                "The chestplate should regain its equipped highlight"));
    }

    private static void openInventory(ClientGameTestContext context) {
        context.runOnClient(client -> client.setScreen(new InventoryScreen(client.player)));
        context.waitForScreen(InventoryScreen.class);
    }

    private static void toggleRecipeBook(ClientGameTestContext context) {
        context.runOnClient(client -> {
            var screen = client.currentScreen;
            var button = screen.children().stream().filter(TexturedButtonWidget.class::isInstance)
                    .map(TexturedButtonWidget.class::cast).findFirst().orElseThrow();
            var click = new Click(button.getX() + button.getWidth() / 2.0,
                    button.getY() + button.getHeight() / 2.0, new MouseInput(0, 0));
            require(screen.mouseClicked(click, false), "The recipe book button should respond to input");
            screen.mouseReleased(click);
        });
        context.waitTicks(2);
    }

    private static void chooseScale(Screen screen, String label, int expected) {
        for (int i = 0; i < 8; i++) {
            var button = screen.children().stream().filter(CyclingButtonWidget.class::isInstance)
                    .map(CyclingButtonWidget.class::cast).filter(widget -> widget.getMessage().getString().startsWith(label + ":"))
                    .findFirst().orElseThrow();
            if (button.getValue().equals(expected)) return;
            var click = new Click(button.getX() + button.getWidth() / 2.0, button.getY() + 8, new MouseInput(0, 0));
            require(screen.mouseClicked(click, false), label + " should respond to input");
            screen.mouseReleased(click);
        }
        throw new AssertionError(label + " should offer GUI scale " + expected);
    }

    private static void checkMathAndPlacement() {
        var defaults = new MendingConfig();
        require(defaults.display == MendingConfig.DurabilityDisplay.POINTS && defaults.hudGuiScale == PixelScale.AUTO
                        && defaults.hudBottleGuiScale == 1 && defaults.inventoryBottleGuiScale == 1
                        && defaults.visible && defaults.hudBottlesVisible
                        && defaults.inventoryVisible,
                "Default settings should show durability points and GUI size one bottles on both displays");
        require(PixelScale.resolve(PixelScale.AUTO, 2, 4) == 2 && PixelScale.resolve(3, 2, 4) == 3
                        && PixelScale.resolve(4, 1, 2) == 2, "GUI sizes should follow Auto or the selected supported number");
        require(PixelScale.legacyHud(2, 100, 4) == PixelScale.AUTO && PixelScale.legacyHud(2, 150, 4) == 3
                        && PixelScale.legacyBottle(2, 50) == 1 && PixelScale.legacyBottle(3, 50) == 2,
                "Old percentage settings should migrate to the closest equivalent GUI size");
        var hotbarPose = new Matrix3x2f().translate(12.2f, 45.1f).scale(1.5f);
        float hotbarPixels = PixelScale.pixelsPerUnit(hotbarPose, 3);
        require(PixelScale.bottleDensity(hotbarPixels, 2, 3) == 3 && PixelScale.bottleDensity(hotbarPixels, 3, 3) == 4
                        && PixelScale.bottleDensity(3.75f, 2, 3) == 3,
                "The bottle raster should follow the actual hotbar scale and fit the armor slots");
        PixelScale.alignToScreen(hotbarPose, 3, 3);
        require(Math.abs(hotbarPose.m00() * 3 - 3) < 0.001f && Math.abs(hotbarPose.m11() * 3 - 3) < 0.001f
                        && Math.abs(hotbarPose.m20() * 3 - 37) < 0.001f && Math.abs(hotbarPose.m21() * 3 - 135) < 0.001f,
                "The bottle's lower edge should land on whole screen pixels after hotbar magnification");
        try (var source = new NativeImage(2, 2, true)) {
            source.setColorArgb(0, 0, 0xFFC060FF);
            source.setColorArgb(1, 1, 0x00FFFFFF);
            try (var icon = HudBottleSprite.resize(source, 1)) {
                require(icon.getColorArgb(0, 0) == 0x40C060FF,
                        "Downsizing should preserve the color and partial coverage of a thin sprite edge");
            }
        }
        require(MendingPlan.bottlesNeeded(82, 481) == 29, "399 missing points should require 29 bottles");
        require(MendingPlan.bottlesNeeded(401, 555) == 11, "154 missing points should require 11 bottles");
        require(MendingPlan.bottlesNeeded(1, 2) == 1, "A partial bottle must round up");
        require(MendingPlan.bottlesNeeded(420, 407) == 0 && MendingPlan.bottlesNeeded(407, 407) == 0,
                "Armor at or past the target should need no bottles");
        var withOffhand = MendingHud.position(427, 240, Arm.LEFT, true, true, 1);
        require(withOffhand.x() == 6 && withOffhand.y() == 218, "The armor HUD should clear a left-side offhand");
        var rightSide = MendingHud.position(400, 240, Arm.LEFT, true, false, 1);
        require(rightSide.x() == 296 && rightSide.y() == 218, "A smaller window can use the right side");
        var centered = MendingHud.position(320, 240, Arm.LEFT, true, true, 1);
        require(centered.x() == 119 && centered.y() < 190, "A narrow GUI should use the space above the hotbar");
        var enlarged = MendingHud.position(427, 240, Arm.LEFT, true, false, 1.25f);
        require(enlarged.x() == 309 && enlarged.y() == 212, "Scaled slots must still clear the hotbar and offhand");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
