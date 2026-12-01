package com.taczammobox.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Tunables for the turret. Everything the player might want to adjust lives in
 * {@code config/taczammobox-sentry.json}, with defaults equal to the values the
 * turret shipped with. Server-side values are read once on load; the two render
 * distances are consulted on the client.
 */
public final class SentryConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("taczammobox-sentry.json");
    /** Old, superseded file: only read so existing setups keep working. */


    // ---- targeting ----
    public static double scanRadius = 24.0D;
    public static int scanTicksLocked = 8;
    public static int scanTicksIdle = 20;

    // ---- motion ----
    public static float turnSpeedDegrees = 12.0F;
    public static float pitchLimitDegrees = 60.0F;
    public static int lockDelayTicks = 2;

    // ---- audio ----
    public static float soundVolume = 1.6F;
    public static float transferSwingDegrees = 30.0F;
    public static int transferCooldownTicks = 60;
    public static int transferQuietTicks = 60;
    /**
     * How long a lost target may stay gone before the unlock beep plays. Keep it longer
     * than a full retarget: 180 / turnSpeedDegrees ticks to swing round, plus the idle
     * scan interval and the settle delay (about 37 ticks with the defaults).
     */
    public static int unlockGraceTicks = 40;

    // ---- client rendering ----
    public static int renderDistance = 32;
    public static int gunRenderDistance = 16;
    /**
     * Draw the turret with the opaque render type (no alpha test per fragment).
     * Turn this off if the model shows black edges instead of transparency.
     */
    public static boolean solidModel = true;

    private SentryConfig() {
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                save();
                return;
            }
            JsonObject json = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), JsonObject.class);
            if (json == null) {
                return;
            }
            scanRadius = readSectionDouble(json, "targeting", "scanRadius", scanRadius, 4.0D, 64.0D);
            scanTicksLocked = readSectionInt(json, "targeting", "scanTicksLocked", scanTicksLocked, 2, 200);
            scanTicksIdle = readSectionInt(json, "targeting", "scanTicksIdle", scanTicksIdle, 2, 200);
            turnSpeedDegrees = (float) readSectionDouble(json, "motion", "turnSpeedDegrees", turnSpeedDegrees, 1.0D, 90.0D);
            pitchLimitDegrees = (float) readSectionDouble(json, "motion", "pitchLimitDegrees", pitchLimitDegrees, 5.0D, 90.0D);
            lockDelayTicks = readSectionInt(json, "motion", "lockDelayTicks", lockDelayTicks, 0, 100);
            soundVolume = (float) readSectionDouble(json, "audio", "soundVolume", soundVolume, 0.0D, 4.0D);
            transferSwingDegrees = (float) readSectionDouble(json, "audio", "transferSwingDegrees", transferSwingDegrees, 0.0D, 180.0D);
            transferCooldownTicks = readSectionInt(json, "audio", "transferCooldownTicks", transferCooldownTicks, 0, 200);
            transferQuietTicks = readSectionInt(json, "audio", "transferQuietTicks", transferQuietTicks, 0, 400);
            unlockGraceTicks = readSectionInt(json, "audio", "unlockGraceTicks", unlockGraceTicks, 0, 600);
            renderDistance = readSectionInt(json, "rendering", "renderDistance", renderDistance, 16, 256);
            gunRenderDistance = readSectionInt(json, "rendering", "gunRenderDistance", gunRenderDistance, 8, 256);
            solidModel = readSectionBool(json, "rendering", "solidModel", solidModel);
        } catch (Exception exception) {
            com.taczammobox.TaczAmmoBoxMod.LOGGER.warn(
                    "[taczammobox] could not read the sentry settings; the values before the broken entry stay, "
                            + "everything after it uses defaults", exception);
            // a broken config must never stop the mod from loading
        }
    }


    private static boolean readSectionBool(JsonObject root, String section, String key, boolean fallback) {
        JsonObject sec = section(root, section);
        if (sec.has(key)) {
            return sec.get(key).getAsBoolean();
        }
        return root.has(key) ? root.get(key).getAsBoolean() : fallback;
    }

    private static JsonObject section(JsonObject root, String name) {
        return root.has(name) && root.get(name).isJsonObject()
                ? root.getAsJsonObject(name) : new JsonObject();
    }

    private static int readSectionInt(JsonObject root, String section, String key, int fallback, int min, int max) {
        JsonObject sec = section(root, section);
        if (sec.has(key)) {
            return Math.max(min, Math.min(max, sec.get(key).getAsInt()));
        }
        return readInt(root, key, fallback, min, max);
    }

    private static double readSectionDouble(JsonObject root, String section, String key, double fallback,
                                             double min, double max) {
        JsonObject sec = section(root, section);
        if (sec.has(key)) {
            return Math.max(min, Math.min(max, sec.get(key).getAsDouble()));
        }
        return readDouble(root, key, fallback, min, max);
    }
    private static int readInt(JsonObject json, String key, int fallback, int min, int max) {
        if (!json.has(key)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, json.get(key).getAsInt()));
    }

    private static double readDouble(JsonObject json, String key, double fallback, double min, double max) {
        if (!json.has(key)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, json.get(key).getAsDouble()));
    }

    private static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("_comment", "Turret settings, grouped by purpose. Distances in blocks, times in ticks (20 = 1 s). "
                + "Section _comment entries are explanations and are ignored by the game.");

        JsonObject targeting = new JsonObject();
        targeting.addProperty("_comment", "What the turret looks for and how often.");
        targeting.addProperty("scanRadius", scanRadius);
        targeting.addProperty("scanTicksLocked", scanTicksLocked);
        targeting.addProperty("scanTicksIdle", scanTicksIdle);
        root.add("targeting", targeting);

        JsonObject motion = new JsonObject();
        motion.addProperty("_comment", "How the head moves and when it is allowed to shoot.");
        motion.addProperty("turnSpeedDegrees", turnSpeedDegrees);
        motion.addProperty("pitchLimitDegrees", pitchLimitDegrees);
        motion.addProperty("lockDelayTicks", lockDelayTicks);
        root.add("motion", motion);

        JsonObject audio = new JsonObject();
        audio.addProperty("_comment", "Beep feedback. transferSwingDegrees: swing needed for the transfer beep. "
                + "transferCooldownTicks: gap after a big swing. transferQuietTicks: gap after a small retarget.");
        audio.addProperty("soundVolume", soundVolume);
        audio.addProperty("transferSwingDegrees", transferSwingDegrees);
        audio.addProperty("transferCooldownTicks", transferCooldownTicks);
        audio.addProperty("transferQuietTicks", transferQuietTicks);
        audio.addProperty("unlockGraceTicks", unlockGraceTicks);
        root.add("audio", audio);

        JsonObject rendering = new JsonObject();
        rendering.addProperty("_comment", "Client only. Lower values trade visuals for FPS.");
        rendering.addProperty("renderDistance", renderDistance);
        rendering.addProperty("gunRenderDistance", gunRenderDistance);
        rendering.addProperty("solidModel", solidModel);
        root.add("rendering", rendering);

        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(root) + System.lineSeparator(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // read-only config dir: keep the defaults
        }
    }
}
