package com.taczammobox.compat;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlockEntity;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;

/**
 * Sends the mounted gun to a player who starts tracking a sentry's chunk later.
 *
 * <p>{@code SentryBlockEntity#getUpdateTag} only carries the gun when its one-shot
 * {@code syncGun} flag is set, which keeps the ten-per-second angle updates light. That
 * flag is consumed by whoever receives the first update, so a player entering render
 * distance after the gun was mounted never saw it until the gun changed again. Marking
 * and pushing the update on chunk-watch closes that gap per player.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class SentryChunkSync {

    private SentryChunkSync() {
    }

    @SubscribeEvent
    public static void onChunkWatch(ChunkWatchEvent.Watch event) {
        ServerLevel level = event.getLevel();
        ChunkPos pos = event.getPos();
        LevelChunk chunk = event.getChunk();
        if (chunk == null) {
            chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
        }
        if (chunk == null) {
            return;
        }
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            if (blockEntity instanceof SentryBlockEntity sentry && !sentry.gun().isEmpty()) {
                sentry.markGunDirty();
                event.getPlayer().connection.send(ClientboundBlockEntityDataPacket.create(sentry));
            }
        }
    }
}
