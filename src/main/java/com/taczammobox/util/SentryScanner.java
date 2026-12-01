package com.taczammobox.util;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared entity scan for turrets. Several turrets standing in the same 16-block
 * column share one entity query instead of each running its own
 * {@code getEntitiesOfClass} every scan tick.
 */
public final class SentryScanner {
    private static final int CELL_SHIFT = 4;          // 16 blocks
    private static final long CACHE_TICKS = 10L;
    // Weak keys: a ServerLevel must not be kept alive by this cache after it unloads.
    private static final Map<Level, Map<Long, Entry>> CACHE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private SentryScanner() {
    }

    private static final class Entry {
        private final long tick;
        private final List<LivingEntity> entities;

        private Entry(long tick, List<LivingEntity> entities) {
            this.tick = tick;
            this.entities = entities;
        }
    }

    /** Living entities within {@code radius} blocks, shared per 16-block cell. */
    public static List<LivingEntity> nearby(ServerLevel level, double x, double y, double z, double radius) {
        long now = level.getGameTime();
        long key = cellKey((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        var perLevel = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        Entry entry = perLevel.get(key);
        if (entry != null && now - entry.tick < CACHE_TICKS) {
            return entry.entities;
        }
        List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius),
                entity -> true);
        perLevel.put(key, new Entry(now, found));
        if (perLevel.size() > 512) {
            perLevel.clear();
        }
        return found;
    }

    private static long cellKey(int x, int y, int z) {
        long cx = x >> CELL_SHIFT;
        long cy = y >> CELL_SHIFT;
        long cz = z >> CELL_SHIFT;
        return (cx & 0x1FFFFF) << 42 | (cz & 0x1FFFFF) << 21 | (cy & 0x1FFFFF);
    }

    /** Drops cached scans for a level, e.g. when it unloads. */
    public static void clear(Level level) {
        CACHE.remove(level);
    }
}
