package com.taczammobox.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Client-side render options for the turrets. Values live in
 * {@code config/taczammobox-client.json} so players can trade visuals for FPS.
 */
public final class SentryRenderConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Turrets farther than this are not drawn at all. */
    public static final int DEFAULT_RENDER_DISTANCE = 64;
    /** Turrets closer than this also draw their mounted gun (the expensive part). */
    public static final int DEFAULT_GUN_RENDER_DISTANCE = 32;
    private static int renderDistance = DEFAULT_RENDER_DISTANCE;
    private static int gunRenderDistance = DEFAULT_GUN_RENDER_DISTANCE;

    private SentryRenderConfig() {
    }

    public static int renderDistance() {
        return renderDistance;
    }

    public static void load() {
        com.taczammobox.config.SentryConfig.load();
    }


    public static boolean isGunVisible(double x, double y, double z) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double limit = com.taczammobox.config.SentryConfig.gunRenderDistance;
        return camera.distanceToSqr(x, y, z) <= limit * limit;
    }

    /** True when the turret is close enough to the camera to be drawn. */
    public static boolean isVisible(double x, double y, double z) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double limit = com.taczammobox.config.SentryConfig.renderDistance;
        return camera.distanceToSqr(x, y, z) <= limit * limit;
    }
}
