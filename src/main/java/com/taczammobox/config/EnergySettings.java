package com.taczammobox.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.taczammobox.TaczAmmoBoxMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Forge Energy settings for the three machines and the three sentries.
 *
 * <p>Everything lives in {@code config/taczammobox/energy.json}. The feature is off by
 * default ({@code features.json → energy}); while it is off the machines and sentries
 * behave exactly as before and never ask for power. Per block the file controls the
 * internal buffer size and how much FE one unit of work costs: machines pay per tick
 * while they are actually processing, sentries pay per shot.</p>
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

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int DEFAULT_CAPACITY = 20_000;
    private static final int DEFAULT_PER_TICK = 20;
    private static final int DEFAULT_PER_SHOT = 8;
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static boolean loaded;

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
        Path file = path();
        try {
            if (Files.exists(file)) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                JsonObject root = JsonParser.parseString(text).getAsJsonObject();
                JsonObject machines = root.has("machines") ? root.getAsJsonObject("machines") : new JsonObject();
                for (String key : new String[]{MACHINE_PACKER, MACHINE_LOADER, MACHINE_ASSEMBLER}) {
                    ENTRIES.put(key, read(machines, key, DEFAULT_PER_TICK, 0));
                }
                JsonObject sentries = root.has("sentries") ? root.getAsJsonObject("sentries") : new JsonObject();
                for (String key : new String[]{SENTRY_FRIENDLY, SENTRY_NEUTRAL, SENTRY_HOSTILE}) {
                    ENTRIES.put(key, read(sentries, key, 0, DEFAULT_PER_SHOT));
                }
            } else {
                for (String key : new String[]{MACHINE_PACKER, MACHINE_LOADER, MACHINE_ASSEMBLER}) {
                    ENTRIES.put(key, new Entry(DEFAULT_CAPACITY, DEFAULT_PER_TICK, 0));
                }
                for (String key : new String[]{SENTRY_FRIENDLY, SENTRY_NEUTRAL, SENTRY_HOSTILE}) {
                    ENTRIES.put(key, new Entry(DEFAULT_CAPACITY, 0, DEFAULT_PER_SHOT));
                }
            }
            // Always rewrite so the file carries the current comments/notices while
            // keeping the player's values.
            writeFile(file);
        } catch (Exception exception) {
            TaczAmmoBoxMod.LOGGER.error("[taczammobox] could not read energy.json; using defaults", exception);
            for (String key : new String[]{MACHINE_PACKER, MACHINE_LOADER, MACHINE_ASSEMBLER}) {
                ENTRIES.put(key, new Entry(DEFAULT_CAPACITY, DEFAULT_PER_TICK, 0));
            }
            for (String key : new String[]{SENTRY_FRIENDLY, SENTRY_NEUTRAL, SENTRY_HOSTILE}) {
                ENTRIES.put(key, new Entry(DEFAULT_CAPACITY, 0, DEFAULT_PER_SHOT));
            }
        }
    }

    private static Entry read(JsonObject parent, String key, int defaultTick, int defaultShot) {
        JsonObject entry = parent.has(key) ? parent.getAsJsonObject(key) : new JsonObject();
        int capacity = clamp(intOf(entry, "capacity", DEFAULT_CAPACITY), 0, 10_000_000);
        int perTick = clamp(intOf(entry, "per_tick", defaultTick), 0, 100_000);
        int perShot = clamp(intOf(entry, "per_shot", defaultShot), 0, 100_000);
        return new Entry(capacity, perTick, perShot);
    }

    private static int intOf(JsonObject object, String key, int fallback) {
        return object.has(key) ? object.get(key).getAsInt() : fallback;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static Entry machine(String key) {
        ensureLoaded();
        return ENTRIES.getOrDefault(key, new Entry(DEFAULT_CAPACITY, DEFAULT_PER_TICK, 0));
    }

    public static Entry sentry(String key) {
        ensureLoaded();
        return ENTRIES.getOrDefault(key, new Entry(DEFAULT_CAPACITY, 0, DEFAULT_PER_SHOT));
    }

    private static Path path() {
        return FMLPaths.CONFIGDIR.get().resolve("taczammobox").resolve("energy.json");
    }

    /**
     * Rewrites the file with up-to-date comments while keeping the loaded values.
     *
     * <p>Running this on every load means configs written by older builds pick up the
     * current notes (notably the "capability is attached when the block entity is
     * created" warning) without the player deleting their file.</p>
     */
    private static void writeFile(Path file) throws Exception {
        Files.createDirectories(file.getParent());
        StringBuilder builder = new StringBuilder();
        builder.append("{\n");
        builder.append("  \"_comment_cn\": \"机器在真正加工时按 tick 扣 FE，炮台按发扣 FE；features.json 里的 energy 关闭时全部不耗电。capacity 是内部缓存，per_tick / per_shot 是单次消耗。\",\n");
        builder.append("  \"_comment_en\": \"Machines pay FE per tick while processing, sentries pay per shot. Nothing is consumed while features.json energy is false. capacity is the internal buffer; per_tick / per_shot is the unit cost.\",\n");
        builder.append("  \"_notice_cn\": \"注意：能量口是在方块实体创建时挂载的。开启 energy 之前已经放下的机器/炮台不会自动获得能量口，需要拆掉重放（换维度或重进存档后新放置的方块才会带）。\",\n");
        builder.append("  \"_notice_en\": \"Note: the energy capability is attached when a block entity is created. Machines/sentries placed BEFORE you enabled energy will not gain an energy port; break and replace them (blocks placed after a reload or dimension change do get it).\",\n");
        builder.append("  \"machines\": {\n");
        String[] machines = {MACHINE_PACKER, MACHINE_LOADER, MACHINE_ASSEMBLER};
        for (int index = 0; index < machines.length; index++) {
            String key = machines[index];
            Entry entry = ENTRIES.getOrDefault(key, new Entry(DEFAULT_CAPACITY, DEFAULT_PER_TICK, 0));
            builder.append("    \"").append(key).append("\": { \"capacity\": ").append(entry.capacity())
                    .append(", \"per_tick\": ").append(entry.perTick()).append(" }")
                    .append(index == machines.length - 1 ? "\n" : ",\n");
        }
        builder.append("  },\n");
        builder.append("  \"sentries\": {\n");
        String[] sentries = {SENTRY_FRIENDLY, SENTRY_NEUTRAL, SENTRY_HOSTILE};
        for (int index = 0; index < sentries.length; index++) {
            String key = sentries[index];
            Entry entry = ENTRIES.getOrDefault(key, new Entry(DEFAULT_CAPACITY, 0, DEFAULT_PER_SHOT));
            builder.append("    \"").append(key).append("\": { \"capacity\": ").append(entry.capacity())
                    .append(", \"per_shot\": ").append(entry.perShot()).append(" }")
                    .append(index == sentries.length - 1 ? "\n" : ",\n");
        }
        builder.append("  }\n");
        builder.append("}\n");
        Files.writeString(file, builder.toString(), StandardCharsets.UTF_8);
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
