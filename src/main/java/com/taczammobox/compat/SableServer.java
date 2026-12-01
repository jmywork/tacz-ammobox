package com.taczammobox.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * Server-side glue for sentries that live inside a Sable sub-level.
 *
 * <p>Sub-level blocks are stored in "plot" coordinates far away from the real world, and
 * their chunks are removed from the vanilla chunk ticker, so a block entity placed there
 * never ticks and its plot position has no entities around it. This class bridges that:
 * it ticks the sentries itself and exposes the world-space position of a plot block.</p>
 */
public final class SableServer {
    private SableServer() {
    }

    /** Sub-level containing the block entity, or null for a normal world block. */
    private static SubLevel containing(BlockEntity blockEntity) {
        return Sable.HELPER.getContaining(blockEntity);
    }

    /** World-space centre of the block entity (plot position transformed by the pose). */
    public static Vec3 worldCenter(BlockEntity blockEntity) {
        Vec3 local = Vec3.atCenterOf(blockEntity.getBlockPos());
        SubLevel subLevel = containing(blockEntity);
        return subLevel == null ? local : subLevel.logicalPose().transformPosition(local);
    }

    /** Transforms a plot-space point of this block entity into world space. */
    public static Vec3 worldPos(BlockEntity blockEntity, Vec3 local) {
        SubLevel subLevel = containing(blockEntity);
        return subLevel == null ? local : subLevel.logicalPose().transformPosition(local);
    }

    /** Transforms a world-space direction into the plot-space frame of this block entity. */
    public static Vec3 toLocalDirection(BlockEntity blockEntity, Vec3 worldDirection) {
        SubLevel subLevel = containing(blockEntity);
        return subLevel == null ? worldDirection : subLevel.logicalPose().transformNormalInverse(worldDirection);
    }

    /** Sentries found inside sub-levels, refreshed every 20 ticks instead of every tick. */
    private static final java.util.List<com.taczammobox.block.SentryBlockEntity> CACHED =
            new java.util.ArrayList<>();
    private static long nextRescan;

    /** Ticks the sentries of every sub-level; vanilla never ticks those chunks. */
    public static void tickAll(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (now >= nextRescan) {
            nextRescan = now + 20L;
            rescan(server);
        }
        for (var sentry : CACHED) {
            if (sentry.isRemoved() || sentry.getLevel() == null) {
                continue;
            }
            sentry.serverTick();
        }
    }

    private static void rescan(MinecraftServer server) {
        CACHED.clear();
        for (ServerLevel level : server.getAllLevels()) {
            SubLevelContainer container = SubLevelContainer.getContainer(level);
            if (container == null) {
                continue;
            }
            for (SubLevel subLevel : container.getAllSubLevels()) {
                LevelPlot plot = subLevel.getPlot();
                ChunkPos min = plot.getChunkMin();
                ChunkPos max = plot.getChunkMax();
                for (int chunkX = min.x; chunkX <= max.x; chunkX++) {
                    for (int chunkZ = min.z; chunkZ <= max.z; chunkZ++) {
                        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                        if (chunk == null) {
                            continue;
                        }
                        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                            if (blockEntity instanceof com.taczammobox.block.SentryBlockEntity sentry) {
                                CACHED.add(sentry);
                            }
                        }
                    }
                }
            }
        }
    }
}
