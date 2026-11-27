package com.taczammobox.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps neighbouring turrets from all shooting the same mob. A turret claims its
 * target for a few ticks; others prefer a free one and only share when nothing
 * else is available.
 */
public final class SentryTargets {
    private static final long HOLD_TICKS = 10L;
    private static final Map<Level, Map<UUID, Claim>> CLAIMS = new HashMap<>();

    private SentryTargets() {
    }

    private record Claim(long tick, BlockPos pos) {
    }

    public static boolean claimedByOther(Level level, LivingEntity entity, BlockPos self) {
        Map<UUID, Claim> map = CLAIMS.get(level);
        if (map == null) {
            return false;
        }
        Claim claim = map.get(entity.getUUID());
        if (claim == null) {
            return false;
        }
        if (level.getGameTime() - claim.tick() > HOLD_TICKS) {
            map.remove(entity.getUUID());
            return false;
        }
        return !claim.pos().equals(self);
    }

    public static void claim(Level level, LivingEntity entity, BlockPos self) {
        Map<UUID, Claim> map = CLAIMS.computeIfAbsent(level, l -> new HashMap<>());
        map.put(entity.getUUID(), new Claim(level.getGameTime(), self.immutable()));
        if (map.size() > 1024) {
            map.entrySet().removeIf(e -> level.getGameTime() - e.getValue().tick() > HOLD_TICKS);
        }
    }

    public static void release(Level level, LivingEntity entity, BlockPos self) {
        Map<UUID, Claim> map = CLAIMS.get(level);
        if (map != null) {
            Claim claim = map.get(entity.getUUID());
            if (claim != null && claim.pos().equals(self)) {
                map.remove(entity.getUUID());
            }
        }
    }

    public static void clear(Level level) {
        CLAIMS.remove(level);
    }
}
