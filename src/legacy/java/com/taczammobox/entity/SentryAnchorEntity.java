package com.taczammobox.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Invisible anchor placed at a sentry's muzzle.
 *
 * <p>TACZ's gun sounds are sound instances bound to a living entity, and the "another
 * player fired" path only works when the client can resolve the entity id carried by the
 * sound packet. A sentry is a block entity, so it needs this real (but invisible) entity
 * for its shots to be audible at all.</p>
 */
public class SentryAnchorEntity extends Mob {

    public SentryAnchorEntity(EntityType<? extends SentryAnchorEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvisible(true);
        // Must stay NOT silent: TACZ's tracking sound instance refuses to play for a
        // silent entity (EntityTrackingGunSoundInstance.canPlay checks !isSilent()).
        this.setSilent(false);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public void tick() {
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void kill() {
    }

    @Override
    public boolean isCustomNameVisible() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }
}
