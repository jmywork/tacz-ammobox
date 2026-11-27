package com.taczammobox.block;

import com.taczammobox.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public class AmmoBoxPileBlockEntity extends BlockEntity {
    @Nullable
    private ResourceLocation ammoId;

    public AmmoBoxPileBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOX_PILE.get(), pos, state);
    }

    @Nullable
    public ResourceLocation getAmmoId() {
        return ammoId;
    }

    public void setAmmoId(@Nullable ResourceLocation ammoId) {
        this.ammoId = ammoId;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ammoId != null) {
            tag.putString("AmmoId", ammoId.toString());
        }
    }

    @Override
    public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ammoId = tag.contains("AmmoId") ? ResourceLocation.tryParse(tag.getString("AmmoId")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
