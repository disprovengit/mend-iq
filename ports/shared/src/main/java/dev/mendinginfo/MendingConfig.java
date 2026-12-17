package dev.mendinginfo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class MendingConfig {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mending-info.json");
    static final List<Band> DEFAULT_BANDS = List.of(new Band(0, 0xFF5555), new Band(25, 0xFFAA00),
            new Band(50, 0xFFFF55), new Band(75, 0x55FF55));
    static final List<Integer> DEFAULT_PRIORITY = List.of(0xFF2B2B, 0xFF8000, 0xFFF323, 0xB1FF00, 0x26E84D);

    enum DurabilityDisplay { BAR_ONLY, POINTS, PERCENT }
    record Band(int minimum, int rgb) {}

    // Each HUD column points to its original equipment index, independent of repair priority.
    static final List<Integer> DEFAULT_ORDER = List.of(0, 1, 2, 3);
    List<Integer> hudOrder = DEFAULT_ORDER;
    HudAnchor hudAnchor;

    record HudAnchor(double x, double y) {
        boolean valid() {
            return x >= 0 && x <= 1 && y >= 0 && y <= 1;
        }
    }

    boolean enabled = true;
    String toggleKey;
    boolean visible = true;
    boolean hudBottlesVisible = true;
    boolean inventoryVisible = true;
    boolean armorHighlights = true;
    boolean greenHighlights = true;
    boolean hudHighlights = true;
    // The previous colorByDurability field defaulted to false, even for untouched settings.
    // Only an explicit XP priority choice in the new settings should override durability.
    boolean useXpPriority;
    boolean stackedBottles = true;
    boolean bottleGlint = true;
    int highlightOpacity = 29;
    List<Integer> priorityColors = DEFAULT_PRIORITY;
    int hudGuiScale = PixelScale.AUTO;
    int hudBottleGuiScale = 1;
    int inventoryBottleGuiScale = 1;
    private Integer hudScale;
    private Integer bottleScale;
    private Integer inventoryBottleScale;
    DurabilityDisplay display = DurabilityDisplay.POINTS;
    List<Band> bands = DEFAULT_BANDS;
    Boolean customColors;

    void migrateScales(int gameGui, int maximum) {
        if (hudScale != null) {
            hudGuiScale = PixelScale.legacyHud(gameGui, Math.clamp(hudScale, 50, 150), maximum);
            hudScale = null;
        }
        if (bottleScale != null) {
            int parent = PixelScale.resolve(hudGuiScale, gameGui, maximum);
            hudBottleGuiScale = PixelScale.legacyBottle(parent, Math.clamp(bottleScale, 25, 100));
            if (inventoryBottleScale == null) inventoryBottleScale = bottleScale;
            bottleScale = null;
        }
        if (inventoryBottleScale != null) {
            inventoryBottleGuiScale = PixelScale.legacyBottle(gameGui, Math.clamp(inventoryBottleScale, 25, 100));
            inventoryBottleScale = null;
        }
    }

    int colorAt(int percent) {
        for (int i = bands.size() - 1; i > 0; i--) {
            if (percent >= bands.get(i).minimum()) {
                return 0xFF000000 | bands.get(i).rgb();
            }
        }
        return 0xFF000000 | bands.getFirst().rgb();
    }

    static boolean validBands(List<Band> bands) {
        if (bands == null || bands.size() != DEFAULT_BANDS.size() || bands.getFirst() == null
                || bands.getFirst().minimum() != 0) {
            return false;
        }
        int previous = -1;
        for (var band : bands) {
            if (band == null || band.minimum() <= previous || band.minimum() > 100
                    || band.rgb() < 0 || band.rgb() > 0xFFFFFF) {
                return false;
            }
            previous = band.minimum();
        }
        return true;
    }

    static MendingConfig load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                var config = JSON.fromJson(reader, MendingConfig.class);
                if (config != null) {
                    config.hudOrder = config.hudOrder != null && config.hudOrder.size() == DEFAULT_ORDER.size()
                            && config.hudOrder.containsAll(DEFAULT_ORDER) ? List.copyOf(config.hudOrder) : DEFAULT_ORDER;
                    if (config.hudAnchor != null && !config.hudAnchor.valid()) config.hudAnchor = null;
                    if (config.display == null) config.display = DurabilityDisplay.POINTS;
                    config.highlightOpacity = Math.clamp(config.highlightOpacity, 0, 100);
                    if (config.priorityColors == null || config.priorityColors.size() != DEFAULT_PRIORITY.size()
                            || config.priorityColors.stream().anyMatch(rgb -> rgb == null || rgb < 0 || rgb > 0xFFFFFF)) {
                        config.priorityColors = DEFAULT_PRIORITY;
                    } else {
                        config.priorityColors = List.copyOf(config.priorityColors);
                    }
                    config.bands = validBands(config.bands) ? List.copyOf(config.bands) : DEFAULT_BANDS;
                    if (config.customColors == null) config.customColors = !config.bands.equals(DEFAULT_BANDS);
                    return config;
                }
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger(MendingInfoClient.ID).warn("Could not load Mend IQ settings", e);
            }
        }
        return new MendingConfig();
    }

    void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (var writer = Files.newBufferedWriter(FILE)) {
                JSON.toJson(this, writer);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger(MendingInfoClient.ID).warn("Could not save Mend IQ settings", e);
        }
    }
}
