package com.taczammobox.client;

import net.minecraft.client.Minecraft;

/**
 * Client-side render distance checks for the turrets.
 *
 * <p>The values come from the {@code [rendering]} section of
 * {@code config/taczammobox-sentry.json} (see {@link com.taczammobox.config.SentryConfig});
 * this class only applies them.</p>
 */
public final class SentryRenderConfig {
    private SentryRenderConfig() {
    }

    /** True when the turret is close enough to the camera to be drawn. */
    public static boolean isVisible(double x, double y, double z) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double limit = com.taczammobox.config.SentryConfig.renderDistance;
        return camera.distanceToSqr(x, y, z) <= limit * limit;
    }

    /** Turrets closer than the gun distance also draw their mounted gun (the expensive part). */
    public static boolean isGunVisible(double x, double y, double z) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double limit = com.taczammobox.config.SentryConfig.gunRenderDistance;
        return camera.distanceToSqr(x, y, z) <= limit * limit;
    }
}
