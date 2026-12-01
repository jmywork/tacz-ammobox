package com.taczammobox.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Runtime toggle, persisted in {@code config/taczammobox/settings.json} and
 * changed with {@code /taczammobox waste <true|false>}.
 *
 * <p>One shared switch: when enabled, both a single box and a crate may be
 * poured partially and the remainder is discarded. When disabled, the source
 * is only consumed if the ammo box has room for the whole package.</p>
 */
public final class WasteSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int DEFAULT_TICKS = 5;
    public static final List<String> BOX_PRIORITY_OPTIONS =
            List.of("main_hand", "inventory", "curios", "open_container");

    private static boolean waste = true;
    private static boolean autoRefill = true;
    private static boolean oneKeyPack = true;
    private static int packerTicks = DEFAULT_TICKS;
    private static int loaderTicks = DEFAULT_TICKS;
    private static int boxStackSize = 64;
    /** Maximum rounds the ammo belt may cache; 0 = unlimited. */
    private static int beltMaxStore = 0;
    private static int crateStackSize = 64;
    private static String capacityRounding = "round";
    private static List<String> boxPriority = new ArrayList<>(BOX_PRIORITY_OPTIONS);
    private static final Map<String, Integer> BOX_CAPACITY = new HashMap<>();
    /** Bumped whenever the capacity overrides change, so lookup caches can invalidate. */
    private static int capacityGeneration;
    private static final Map<String, Double> BOX_MULTIPLIER = new HashMap<>();

    private WasteSettings() {
    }

    public static boolean waste() {
        return waste;
    }

    public static void setWaste(boolean value) {
        waste = value;
        save();
    }

    public static boolean autoRefill() {
        return autoRefill;
    }

    public static void setAutoRefill(boolean value) {
        autoRefill = value;
        save();
    }

    public static boolean oneKeyPack() {
        return oneKeyPack;
    }

    public static void setOneKeyPack(boolean value) {
        oneKeyPack = value;
        save();
    }

    public static int boxStackSize() {
        return boxStackSize;
    }

    public static int beltMaxStore() {
        return beltMaxStore;
    }

    public static int crateStackSize() {
        return crateStackSize;
    }

    public static int packerTicks() {
        return packerTicks;
    }

    public static int loaderTicks() {
        return loaderTicks;
    }

    public static List<String> boxPriority() {
        return List.copyOf(boxPriority);
    }

    /** Parse a comma/space separated order; all four groups are required exactly once. */
    public static boolean setBoxPriority(String raw) {
        List<String> parsed = new ArrayList<>();
        for (String token : raw.toLowerCase().split("[,\\s]+")) {
            if (!token.isBlank()) {
                parsed.add(token);
            }
        }
        Set<String> unique = new HashSet<>(parsed);
        if (parsed.size() != BOX_PRIORITY_OPTIONS.size()
                || !unique.containsAll(BOX_PRIORITY_OPTIONS)) {
            return false;
        }
        boxPriority = parsed;
        save();
        return true;
    }

    /** Client-side values from the server. Does not write the local file. */
    public static void applyFromServer(boolean wasteValue, int packer, int loader) {
        waste = wasteValue;
        packerTicks = clampTicks(packer);
        loaderTicks = clampTicks(loader);
    }

    /**
     * Optional per-item capacity override for third-party ammo boxes whose
     * capacity is not TACZ's stackSize * AMMO_BOX_STACK_SIZE * (level + 1).
     * Key accepts {@code item_id} or {@code item_id#level}.
     */
    public static Integer boxCapacity(String itemId, int level) {
        return boxCapacity(itemId, level, null);
    }

    /**
     * Lookup order: exact ammo + level, then level for all ammo, then item-wide.
     * TACZ's normal capacity also varies by the ammo's stack_size, so the
     * {@code item#level#ammo} form is the safest override for standard boxes.
     */
    public static Integer boxCapacity(String itemId, int level, ResourceLocation ammoId) {
        if (ammoId != null) {
            Integer exact = BOX_CAPACITY.get(itemId + "#" + level + "#" + ammoId);
            if (exact != null) {
                return exact;
            }
        }
        Integer levelOverride = BOX_CAPACITY.get(itemId + "#" + level);
        return levelOverride != null ? levelOverride : BOX_CAPACITY.get(itemId);
    }

    public static Double boxCapacityMultiplier(String itemId, int level, ResourceLocation ammoId) {
        if (ammoId != null) {
            Double exact = BOX_MULTIPLIER.get(itemId + "#" + level + "#" + ammoId);
            if (exact != null) {
                return exact;
            }
        }
        Double levelOverride = BOX_MULTIPLIER.get(itemId + "#" + level);
        return levelOverride != null ? levelOverride : BOX_MULTIPLIER.get(itemId);
    }

    public static String capacityRounding() {
        return capacityRounding;
    }

    public static int roundCapacity(double value) {
        return switch (capacityRounding) {
            case "floor" -> (int) Math.floor(value);
            case "ceil" -> (int) Math.ceil(value);
            default -> (int) Math.round(value);
        };
    }

    public static boolean setCapacityRounding(String mode) {
        if (!mode.equals("round") && !mode.equals("floor") && !mode.equals("ceil")) {
            return false;
        }
        capacityRounding = mode;
        save();
        return true;
    }

    public static void recordDetectedMultiplier(String key, double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier <= 0 || BOX_MULTIPLIER.containsKey(key)) {
            return;
        }
        BOX_MULTIPLIER.put(key, multiplier);
        save();
        TaczAmmoBoxMod.LOGGER.info("Wrote detected ammo box multiplier {} = {}", key, multiplier);
    }

    public static java.util.Set<String> capacityKeys() {
        return java.util.Set.copyOf(BOX_CAPACITY.keySet());
    }

    public static java.util.Set<String> multiplierKeys() {
        return java.util.Set.copyOf(BOX_MULTIPLIER.keySet());
    }

    /** Persist an automatically detected custom capacity so the player can inspect/edit it. */
    public static void recordDetectedCapacity(String key, int capacity) {
        if (capacity <= 0 || BOX_CAPACITY.containsKey(key)) {
            return;
        }
        BOX_CAPACITY.put(key, capacity);
        save();
        TaczAmmoBoxMod.LOGGER.info("Wrote detected ammo box capacity {} = {}", key, capacity);
    }

    public static void setBoxCapacity(String key, int capacity) {
        BOX_CAPACITY.put(key, capacity);
        save();
    }

    public static void setBoxCapacityMultiplier(String key, double multiplier) {
        BOX_MULTIPLIER.put(key, multiplier);
        save();
    }

    public static boolean removeBoxCapacity(String key) {
        boolean changed = BOX_CAPACITY.remove(key) != null;
        changed |= BOX_MULTIPLIER.remove(key) != null;
        if (changed) {
            save();
        }
        return changed;
    }

    public static int removeBoxCapacitiesForItem(String itemId) {
        int before = BOX_CAPACITY.size() + BOX_MULTIPLIER.size();
        BOX_CAPACITY.keySet().removeIf(key -> key.equals(itemId) || key.startsWith(itemId + "#"));
        BOX_MULTIPLIER.keySet().removeIf(key -> key.equals(itemId) || key.startsWith(itemId + "#"));
        int removed = before - BOX_CAPACITY.size() - BOX_MULTIPLIER.size();
        if (removed > 0) {
            save();
        }
        return removed;
    }

    public static Map<String, Integer> boxCapacities() {
        return Map.copyOf(BOX_CAPACITY);
    }

    public static Map<String, Double> boxMultipliers() {
        return Map.copyOf(BOX_MULTIPLIER);
    }

    public static int capacityGeneration() {
        return capacityGeneration;
    }

    public static void load() {
        capacityGeneration++;
        TomlConfig config = ConfigFile.load();
        waste = config.getBool("filling.waste", waste);
        autoRefill = config.getBool("filling.auto_refill", autoRefill);
        oneKeyPack = config.getBool("filling.one_key_pack", oneKeyPack);
        packerTicks = clampTicks(config.getInt("machines.packer_ticks", DEFAULT_TICKS));
        loaderTicks = clampTicks(config.getInt("machines.loader_ticks", DEFAULT_TICKS));
        beltMaxStore = Math.max(0, config.getInt("items.belt_max_store", beltMaxStore));
        boxStackSize = clampStack(config.getInt("items.box_stack_size", boxStackSize));
        crateStackSize = clampStack(config.getInt("items.crate_stack_size", crateStackSize));
        String rounding = config.getString("filling.capacity_rounding", capacityRounding);
        if (rounding.equals("round") || rounding.equals("floor") || rounding.equals("ceil")) {
            capacityRounding = rounding;
        }
        java.util.List<String> priority = config.getStringList("filling.box_priority", java.util.List.of());
        if (!priority.isEmpty()) {
            java.util.List<String> parsed = new ArrayList<>();
            for (String token : priority) {
                if (BOX_PRIORITY_OPTIONS.contains(token) && !parsed.contains(token)) {
                    parsed.add(token);
                }
            }
            if (!parsed.isEmpty()) {
                for (String option : BOX_PRIORITY_OPTIONS) {
                    if (!parsed.contains(option)) {
                        parsed.add(option);
                    }
                }
                boxPriority = parsed;
            }
        }
        BOX_CAPACITY.clear();
        BOX_MULTIPLIER.clear();
        for (String entry : config.getStringList("capacity.overrides", java.util.List.of())) {
            int split = entry.lastIndexOf('=');
            if (split <= 0) {
                continue;
            }
            try {
                int capacity = Integer.parseInt(entry.substring(split + 1).trim());
                if (capacity > 0) {
                    BOX_CAPACITY.put(entry.substring(0, split).trim(), capacity);
                }
            } catch (RuntimeException ignored) {
                // Ignore malformed single entries; the rest still load.
            }
        }
        for (String entry : config.getStringList("capacity.multipliers", java.util.List.of())) {
            int split = entry.lastIndexOf('=');
            if (split <= 0) {
                continue;
            }
            try {
                double multiplier = Double.parseDouble(entry.substring(split + 1).trim());
                if (Double.isFinite(multiplier) && multiplier > 0) {
                    BOX_MULTIPLIER.put(entry.substring(0, split).trim(), multiplier);
                }
            } catch (RuntimeException ignored) {
                // Ignore malformed single entries; the rest still load.
            }
        }
    }

    private static int clampTicks(int value) {
        return Math.max(1, Math.min(200, value));
    }

    private static int clampStack(int value) {
        return Math.max(1, Math.min(64, value));
    }

    private static void save() {
        capacityGeneration++;
        ConfigFile.save();
    }

    /** Called by {@link ConfigFile#save()}; appends the machine, item and filling sections. */
    static void appendSections(StringBuilder builder) {
        builder.append("\n#How fast the machines work / 机器加工速度\n");
        builder.append("[machines]\n");
        ConfigFile.entry(builder, "packer_ticks", String.valueOf(packerTicks),
                "Ticks per packer operation (Range: 1 ~ 200, 20 = 1 second)", "打包机每次操作耗时（范围 1 ~ 200，20 tick = 1 秒）");
        ConfigFile.entry(builder, "loader_ticks", String.valueOf(loaderTicks),
                "Ticks per loader operation (Range: 1 ~ 200, 20 = 1 second)", "装填机每次操作耗时（范围 1 ~ 200，20 tick = 1 秒）");

        builder.append("\n#Stack sizes and belt storage / 物品堆叠与弹链缓存\n");
        builder.append("[items]\n");
        ConfigFile.entry(builder, "box_stack_size", String.valueOf(boxStackSize),
                "Maximum ammo box stack size (Range: 1 ~ 64)", "弹药盒最大堆叠（范围 1 ~ 64）");
        ConfigFile.entry(builder, "crate_stack_size", String.valueOf(crateStackSize),
                "Maximum crate stack size (Range: 1 ~ 64)", "弹药箱最大堆叠（范围 1 ~ 64）");
        ConfigFile.entry(builder, "belt_max_store", String.valueOf(beltMaxStore),
                "Maximum rounds cached in the ammo belt, 0 = unlimited", "弹链最多缓存多少发，0 = 不限");

        builder.append("\n#How boxes are consumed when filling / 装盒与装填时的消耗规则\n");
        builder.append("[filling]\n");
        ConfigFile.entry(builder, "waste", String.valueOf(waste),
                "true = consume a package even when it only partially fits (the rest is wasted)",
                "true = 盒/箱装不满时也消耗，剩余被浪费");
        ConfigFile.entry(builder, "auto_refill", String.valueOf(autoRefill),
                "Pull a matching item back to the main hand after a fill", "装填后自动从背包补同类物品到主手");
        ConfigFile.entry(builder, "one_key_pack", String.valueOf(oneKeyPack),
                "Allow H / one-key packing", "允许 H / 一键打包");
        ConfigFile.entry(builder, "capacity_rounding", "\"" + capacityRounding + "\"",
                "Rounding for fractional capacity multipliers: round / floor / ceil",
                "小数容量倍率的取整方式：round / floor / ceil");
        builder.append("\t#Search order for the fill target; the first entry that has a box wins\n");
        builder.append("\t#装填目标搜索顺序，靠前的优先\n");
        builder.append("\tbox_priority = ").append(quoteList(boxPriority)).append('\n');

        builder.append("\n#Per-item capacity overrides (rarely needed) / 按物品的容量覆盖（一般不需要）\n");
        builder.append("[capacity]\n");
        builder.append("\t#Absolute capacity overrides, one per entry: \"item_id=1080\" or \"item_id#level=1080\"\n");
        builder.append("\t#绝对容量覆盖，每项写成 \"item_id=1080\" 或 \"item_id#level=1080\"\n");
        builder.append("\toverrides = ").append(quoteList(capacityEntries())).append('\n');
        builder.append("\t#Capacity multipliers: \"tacz:ammo_box=2.0\" or \"tacz:ammo_box#0=2.0\"\n");
        builder.append("\t#容量倍率覆盖：\"tacz:ammo_box=2.0\" 或 \"tacz:ammo_box#0=2.0\"\n");
        builder.append("\tmultipliers = ").append(quoteList(multiplierEntries())).append('\n');
    }

    private static java.util.List<String> capacityEntries() {
        java.util.List<String> entries = new ArrayList<>();
        BOX_CAPACITY.forEach((key, value) -> entries.add(key + "=" + value));
        return entries;
    }

    private static java.util.List<String> multiplierEntries() {
        java.util.List<String> entries = new ArrayList<>();
        BOX_MULTIPLIER.forEach((key, value) -> entries.add(key + "=" + value));
        return entries;
    }

    private static String quoteList(java.util.List<String> values) {
        StringBuilder builder = new StringBuilder("[");
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                builder.append(", ");
            }
            builder.append('"').append(values.get(index).replace("\"", "")).append('"');
        }
        return builder.append(']').toString();
    }
}
