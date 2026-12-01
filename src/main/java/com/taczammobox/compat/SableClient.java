package com.taczammobox.compat;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Client-side glue: where a plot block actually appears in the world. */
public final class SableClient {
    private SableClient() {
    }

    /**
     * World position the block is rendered at. Our BER culls by distance, and a plot
     * position is hundreds of thousands of blocks away from the camera, so the culling
     * must use the transformed position instead.
     */
    public static Vec3 displayPos(BlockEntity blockEntity, float partialTick) {
        Vec3 local = Vec3.atCenterOf(blockEntity.getBlockPos());
        ClientSubLevel subLevel = Sable.HELPER.getContainingClient(blockEntity);
        if (subLevel == null) {
            return local;
        }
        return subLevel.renderPose(partialTick).transformPosition(local);
    }
}
