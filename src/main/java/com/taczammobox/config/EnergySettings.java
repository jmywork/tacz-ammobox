package com.taczammobox.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Forge Energy settings for the three machines and the three sentries.
 *
 * <p>Stored in {@code taczammobox-common.toml} under {@code [energy.*]}. The feature is off
 * by default ({@code [features] energy}); while it is off the machines and sentries behave
 * exactly as before and never ask for power. Per block the file controls the internal
 * buffer size and how much FE one unit of work costs: machines pay per tick while they are
 * actually processing, sentries pay per shot.</p>
 */
public final class EnergySettings {
    public static final String MACHINE_PACKER = "packer";
    public static final String MACHINE_LOADER = "loader";
    public static final String MACHINE_ASSEMBLER = "assembler";
    public static final String SENTRY_FRIENDLY = "friendly";
    public static final String SENTRY_NEUTRAL = "neutral";
    public static final String SENTRY_HOSTILE = "hostile";

    public record Entry(int capacity, int perTick, int perShot) {
    }

    private static final int DEFAULT_CAPACITY = 20_000;
    private static final int DEFAULT_PER_TICK = 20;
    private static final int DEFAULT_PER_SHOT = 8;
    private static final String[] MACHINES = {MACHINE_PACKER, MACHINE_LOADER, MACHINE_ASSEMBLER};
    private static final String[] SENTRIES = {SENTRY_FRIENDLY, SENTRY_NEUTRAL, SENTRY_HOSTILE};
    /** Pre-allocated fallbacks: the hot path must not allocate a record when a key is missing. */
    private static final Entry DEFAULT_MACHINE = new Entry(DEFAULT_CAPACITY, DEFAULT_PER_TICK, 0);
    private static final Entry DEFAULT_SENTRY = new Entry(DEFAULT_CAPACITY, 0, DEFAULT_PER_SHOT);
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static volatile boolean loaded;

    private EnergySettings() {
    }

    private static synchronized void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    public static synchronized void load() {
        loaded = true;
        ENTRIES.clear();
        TomlConfig config = ConfigFile.load();
        for (String key : MACHINES) {
            String section = "energy.machines." + key;
            ENTRIES.put(key, new Entry(
                    clamp(config.getInt(section + ".capacity", DEFAULT_CAPACITY), 0, 10_000_000),
                    clamp(config.getInt(section + ".per_tick", DEFAULT_PER_TICK), 0, 100_000),
                    0));
        }
        for (String key : SENTRIES) {
            String section = "energy.sentries." + key;
            ENTRIES.put(key, new Entry(
                    clamp(config.getInt(section + ".capacity", DEFAULT_CAPACITY), 0, 10_000_000),
                    0,
                    clamp(config.getInt(section + ".per_shot", DEFAULT_PER_SHOT), 0, 100_000)));
        }
    }

    static void appendSections(StringBuilder builder) {
        builder.append("\n[energy]\n");
        builder.append("\t#TACZ Ammo Box FE settings. Every machine pays per tick of real work, every sentry pays per shot.\n");
        builder.append("\t#FE 设置：机器按真正加工的 tick 扣电，炮台按发扣电。\n");
        builder.append("\t#Machines and sentries placed BEFORE energy was enabled have no energy port; break and replace them.\n");
        builder.append("\t#在开启 energy 之前放下的机器/炮台没有能量口，需要拆掉重放。\n");
        for (String key : MACHINES) {
            Entry entry = ENTRIES.getOrDefault(key, new Entry(DEFAULT_CAPACITY, DEFAULT_PER_TICK, 0));
            builder.append("\n#").append(machineLabel(key)).append("\n");
            builder.append("[energy.machines.").append(key).append("]\n");
            ConfigFile.entry(builder, "capacity", String.valueOf(entry.capacity()),
                    "Internal FE buffer (Range: 0 ~ 10000000)", "内部 FE 缓存（范围 0 ~ 10000000）");
            ConfigFile.entry(builder, "per_tick", String.valueOf(entry.perTick()),
                    "FE per tick while processing (Range: 0 ~ 100000)", "加工时每 tick 消耗的 FE（范围 0 ~ 100000）");
        }
        for (String key : SENTRIES) {
            Entry entry = ENTRIES.getOrDefault(key, new Entry(DEFAULT_CAPACITY, 0, DEFAULT_PER_SHOT));
            builder.append("\n#").append(sentryLabel(key)).append("\n");
            builder.append("[energy.sentries.").append(key).append("]\n");
            ConfigFile.entry(builder, "capacity", String.valueOf(entry.capacity()),
                    "Internal FE buffer (Range: 0 ~ 10000000)", "内部 FE 缓存（范围 0 ~ 10000000）");
            ConfigFile.entry(builder, "per_shot", String.valueOf(entry.perShot()),
                    "FE per shot (Range: 0 ~ 100000)", "每次开火消耗的 FE（范围 0 ~ 100000）");
        }
    }


    /** Bilingual one-line description shown above each machine table. */
    private static String machineLabel(String key) {
        return switch (key) {
            case MACHINE_PACKER -> "Ammo packer / 弹药打包机";
            case MACHINE_LOADER -> "Ammo loader / 弹药装填机";
            case MACHINE_ASSEMBLER -> "Ammo assembler / 弹药装配机";
            default -> key;
        };
    }

    /** Bilingual one-line description shown above each sentry table. */
    private static String sentryLabel(String key) {
        return switch (key) {
            case SENTRY_FRIENDLY -> "Friendly sentry / 友善哨戒炮";
            case SENTRY_NEUTRAL -> "Neutral sentry / 中立哨戒炮";
            case SENTRY_HOSTILE -> "Hostile sentry / 敌对哨戒炮";
            default -> key;
        };
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static Entry machine(String key) {
        if (!loaded) {
            load();
        }
        Entry entry = ENTRIES.get(key);
        return entry == null ? DEFAULT_MACHINE : entry;
    }

    public static Entry sentry(String key) {
        if (!loaded) {
            load();
        }
        Entry entry = ENTRIES.get(key);
        return entry == null ? DEFAULT_SENTRY : entry;
    }

    /** Short readable form for /taczammobox doctor. */
    public static String describe() {
        ensureLoaded();
        StringBuilder builder = new StringBuilder();
        ENTRIES.forEach((key, entry) -> builder.append(key.toLowerCase(Locale.ROOT))
                .append('=').append(entry.perTick() > 0 ? entry.perTick() + "FE/t" : entry.perShot() + "FE/shot")
                .append('/').append(entry.capacity()).append(' '));
        return builder.toString().trim();
    }
}
