package com.taczammobox.block;

import com.tacz.guns.api.item.IGun;
import com.taczammobox.entity.SentryVariant;
import com.taczammobox.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Block-backed turret: gun slot, nine ammo slots, per-caliber cache and the two gimbal angles. */
public class SentryBlockEntity extends BlockEntity implements IItemHandlerModifiable,
        com.taczammobox.util.FePower.Consumer {
    /** Height of the qzj (gun mount) pivot above the block bottom, in blocks: 21.5 model px / 16. */
    public static final double GUN_MOUNT_HEIGHT = 1.75D;
    public static final int AMMO_SLOTS = 5;
    /** Slot index of the whitelist item; slots 1..5 are ammo. */
    public static final int WHITELIST_SLOT = AMMO_SLOTS + 1;
    public static final int SLOTS = 1 + AMMO_SLOTS + 1;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? IGun.getIGunOrNull(stack) != null : true;
        }
    };
    private final Map<ResourceLocation, Integer> cache = new HashMap<>();

    private float homeYaw;
    private float gimbal;
    private float pitch;

    // ---- client presentation only (never saved) ----
    private float renderGimbal;
    private float renderGimbalFrom;
    private float renderPitch;
    private float renderPitchFrom;
    private long renderSyncTick;


    public SentryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SENTRY.get(), pos, state);
        this.feBuffer = new com.taczammobox.util.EnergyBuffer(
                com.taczammobox.util.FePower.capacityFor(energyKeyFor(state), false));
    }

    /** FE buffer; unused while energy is disabled in the config. */
    private final com.taczammobox.util.EnergyBuffer feBuffer;

    private static String energyKeyFor(BlockState state) {
        if (state.getBlock() instanceof SentryBlock block) {
            return block.variant().name().toLowerCase(java.util.Locale.ROOT);
        }
        return "neutral";
    }

    @Override
    public com.taczammobox.util.EnergyBuffer energyBuffer() {
        return this.feBuffer;
    }

    @Override
    public String energyKey() {
        return energyKeyFor(getBlockState());
    }

    @Override
    public boolean isMachineFe() {
        return false;
    }

    public SentryVariant variant() {
        return getBlockState().getBlock() instanceof SentryBlock block ? block.variant() : SentryVariant.NEUTRAL;
    }

    public ItemStack gun() {
        return this.items.getStackInSlot(0);
    }

    public float homeYaw() {
        return this.homeYaw;
    }

    public void setHomeYaw(float yaw) {
        this.homeYaw = yaw;
        setChanged();
    }

    /**
     * Yaw to draw this frame. Mirrors how vanilla interpolates entity rotation: sample
     * the angle once per client tick into prev/cur and lerp them with partialTick. The
     * old version keyed the blend off the packet arrival time, so network jitter showed
     * up directly as stutter.
     */
    public float smoothGimbal(float partialTick) {
        this.rollRenderTick();
        return this.renderGimbalFrom
                + net.minecraft.util.Mth.wrapDegrees(this.renderGimbal - this.renderGimbalFrom) * partialTick;
    }

    public float smoothPitch(float partialTick) {
        this.rollRenderTick();
        return this.renderPitchFrom + (this.renderPitch - this.renderPitchFrom) * partialTick;
    }

    /** Once per client tick: the current sample becomes the previous one. */
    private void rollRenderTick() {
        if (this.level == null) {
            return;
        }
        long now = this.level.getGameTime();
        if (now != this.renderSyncTick) {
            this.renderSyncTick = now;
            this.renderGimbalFrom = this.renderGimbal;
            this.renderPitchFrom = this.renderPitch;
        }
    }

    /** Client-side: angles received from {@code SentryAnglesPacket}. */
    public void applyRemoteAngles(float gimbal, float pitch, float homeYaw) {
        this.gimbal = gimbal;
        this.pitch = pitch;
        this.homeYaw = homeYaw;
        this.renderGimbal = gimbal;
        this.renderPitch = pitch;
    }

    public float gimbal() {
        return this.gimbal;
    }

    public void setGimbal(float yaw) {
        // full rotation: the head is free to turn all the way round
        this.gimbal = yaw;
        setChanged();
    }

    public float pitch() {
        return this.pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = pitch;
        setChanged();
    }

    public Map<ResourceLocation, Integer> cache() {
        return this.cache;
    }

    // ------------------------------------------------------------------ IItemHandler

    @Override
    public int getSlots() {
        return this.items.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return this.items.getStackInSlot(slot);
    }

    /** Set when the client needs the mounted gun again (world load or gun change). */
    /** Creative ammo boxes lent to the shooter; discarded instead of returned. */
    private int virtualCreativeCopies;


    /** Test-path counters. */
    private long shotsFired;
    /** Throttle for the draw-state diagnostic. */
    private long lastDrawLogTick;
    private long nextFireTick;
    private net.neoforged.neoforge.common.util.FakePlayer ownShooter;

    private boolean syncGun = true;

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        boolean gunChanged = slot == 0
                && !net.minecraft.world.item.ItemStack.matches(this.items.getStackInSlot(0), stack);
        this.items.setStackInSlot(slot, stack);
        setChanged();
        if (gunChanged) {
            // The renderer only learns the mounted gun through the update tag, so push it
            // right away. Waiting for a rotation update meant other players never saw the
            // gun at all - only the player who opened the GUI got it from container sync.
            this.syncGun = true;
            if (this.level != null && !this.level.isClientSide) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(),
                        this.getBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        boolean valid = isValidItem(slot, stack);
        ItemStack out = valid ? this.items.insertItem(slot, stack, simulate) : stack;
        if (!simulate) {
            this.debug(
                    "[turret] insert slot={} stack={} valid={} left={} stored={}",
                    slot, stack, valid, out.getCount(), getStackInSlot(slot));
        }
        return out;
    }

    private boolean isValidItem(int slot, ItemStack stack) {
        return slot != 0 || IGun.getIGunOrNull(stack) != null;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return this.items.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return this.items.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return isValidItem(slot, stack);
    }

    // ------------------------------------------------------------------ capability

    // ------------------------------------------------------------------ save / sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", this.items.serializeNBT(registries));
        if (this.owner != null) {
            tag.putUUID("Owner", this.owner);
        }
        tag.putFloat("HomeYaw", this.homeYaw);
        tag.putFloat("Gimbal", this.gimbal);
        tag.putFloat("Pitch", this.pitch);
        CompoundTag cached = new CompoundTag();
        this.cache.forEach((id, rounds) -> cached.putInt(id.toString(), rounds));
        tag.put("Cache", cached);
        this.feBuffer.saveFe(tag, "Fe");
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            // Old saves carry fewer stacks and deserializeNBT shrinks the handler.
        // setSize() clears every slot, so snapshot the loaded stacks first and
        // put them back afterwards - otherwise loading a chunk eats the gun.
        this.items.deserializeNBT(registries, tag.getCompound("Items"));
        if (this.items.getSlots() != SLOTS) {
            var loaded = new java.util.ArrayList<net.minecraft.world.item.ItemStack>(this.items.getSlots());
            for (int i = 0; i < this.items.getSlots(); i++) {
                loaded.add(this.items.getStackInSlot(i));
            }
            this.items.setSize(SLOTS);
            for (int i = 0; i < loaded.size() && i < SLOTS; i++) {
                this.items.setStackInSlot(i, loaded.get(i));
            }
        }
        }
        if (tag.hasUUID("Owner")) {
            this.owner = tag.getUUID("Owner");
        }
        this.homeYaw = tag.getFloat("HomeYaw");
        this.gimbal = tag.getFloat("Gimbal");
        this.pitch = tag.getFloat("Pitch");
        this.renderGimbal = this.gimbal;
        this.renderPitch = this.pitch;
        this.syncGun = true;
        this.cache.clear();
        this.feBuffer.loadFe(tag, "Fe");
        CompoundTag cached = tag.getCompound("Cache");
        for (String key : cached.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                this.cache.put(id, cached.getInt(key));
            }
        }
        // Restore the mounted gun LAST: the inventory deserialize above wipes slot 0.
        if (tag.contains("Gun")) {
            net.minecraft.world.item.ItemStack.parse(registries, tag.getCompound("Gun"))
                    .ifPresent(parsed -> this.items.setStackInSlot(0, parsed));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // Only the render-relevant angles travel to clients. Serialising the whole
        // block entity here shipped the entire inventory (gun NBT included) ten
        // times a second per turret - far heavier than an entity rotation packet.
        CompoundTag tag = new CompoundTag();
        // The client renderer needs the mounted gun, but only on world load and when it
        // changes - not on every angle update.
        // The gun always travels with the update tag: chunk packets carry block
        // entities through this method, so a player re-entering the world would
        // otherwise get an empty gun slot until the next gun change.
        var mounted = gun();
        if (!mounted.isEmpty()) {
            tag.put("Gun", mounted.save(registries, new CompoundTag()));
        }
        tag.putFloat("Gimbal", this.gimbal);
        tag.putFloat("Pitch", this.pitch);
        tag.putFloat("HomeYaw", this.homeYaw);
        return tag;
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ------------------------------------------------------------------ targeting

    @javax.annotation.Nullable
    private java.util.UUID owner;
    private long nextScan;
    private long lastSyncTick;
    private float lastSentGimbal = 720.0F;
    private float lastSentPitch = 720.0F;
    private long lastDirtyTick;
    /** Sound feedback (UN style): beep on lock, double high beep on unlock. */
    private int lastTargetId;
    private long lastBeepTick;
    private long lockTick;
    /** Earliest tick the next lock/transfer beep may play. */
    private long nextBeepTick;
    /** Tick the current target was lost; 0 when locked or idle. */
    private long retargetSince;
    private static final int LOCK_DELAY = 8;
    private net.minecraft.resources.ResourceLocation cachedGunId;
    @javax.annotation.Nullable
    private net.minecraft.world.entity.LivingEntity target;

    public void setOwner(@javax.annotation.Nullable java.util.UUID owner) {
        this.owner = owner;
        setChanged();
    }

    @javax.annotation.Nullable
    public java.util.UUID owner() {
        return this.owner;
    }

    @javax.annotation.Nullable
    private net.minecraft.world.entity.player.Player ownerPlayer() {
        if (this.owner == null || this.level == null) {
            return null;
        }
        return this.level.getPlayerByUUID(this.owner);
    }

    /** One server tick: rescan now and then, then steer the gimbal towards the target. */
    public void serverTick() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        long now = this.level.getGameTime();
        // Nobody nearby means nobody can see it fire: keep idle turrets off the CPU.
        net.minecraft.world.phys.Vec3 centre = com.taczammobox.compat.SableCompat.present()
                ? com.taczammobox.compat.SableServer.worldCenter(this)
                : new net.minecraft.world.phys.Vec3(this.worldPosition.getX() + 0.5D,
                        this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D);
        boolean playerNearby = this.level.getNearestPlayer(centre.x, centre.y, centre.z, 48.0D, false) != null;
        if (!playerNearby && this.target == null) {
            return;
        }
        // Drop a target only when it is really gone: keeps the lock from flickering.
        if (this.target != null && (!this.target.isAlive() || this.target.level() != this.level
                || this.target.isSpectator() || this.target.isInvisible())) {
            this.target = null;
        }
        if (now >= this.nextScan) {
            // Hunt faster while engaged, slower when idle.
            this.nextScan = now + (this.target != null
                    ? com.taczammobox.config.SentryConfig.scanTicksLocked
                    : com.taczammobox.config.SentryConfig.scanTicksIdle);
            // Keep the current target while it is still visible; only look for a new one otherwise.
            if (this.target == null || !canSee(this.target)) {
                this.target = findTarget();
            }
        }
        // UN-style audio: one beep when a target appears, one when it is lost, and a
        // distinct chirp when the turret switches from one target straight to another.
        // Losing a target starts a short grace window: a new target inside it counts as
        // a transfer, which is what actually happens when a mob dies mid-burst.
        int targetId = this.target == null ? 0 : this.target.getId();
        if (targetId != this.lastTargetId) {
            if (targetId != 0) {
                boolean retarget = this.retargetSince != 0L
                        && now - this.retargetSince <= com.taczammobox.config.SentryConfig.unlockGraceTicks;
                // Switching is either target -> target, or a target regained inside the grace window.
                boolean switching = retarget || this.lastTargetId != 0;
                this.beepForTarget(now, switching);
                this.retargetSince = 0L;
                this.lockTick = now;
            } else {
                // do not beep yet: wait out the grace window first
                this.retargetSince = now;
            }
            this.lastTargetId = targetId;
        } else if (targetId == 0 && this.retargetSince != 0L
                && now - this.retargetSince > com.taczammobox.config.SentryConfig.unlockGraceTicks) {
            // Losing sight is a real unlock - locking through walls would be cheating. The
            // long grace window is what keeps a brief step behind cover from beeping.
            this.playSound(com.taczammobox.registry.ModSounds.SENTRY_UNLOCK.get(), 1.0F);
            this.retargetSince = 0L;
        }
        if (now % 40L == 0L && true) {
            this.debug(
                    "[TURRET DEBUG] pos={} gimbal={} pitch={} target={} mag={} ammo={}",
                    this.worldPosition, Math.round(net.minecraft.util.Mth.wrapDegrees(this.gimbal)),
                    Math.round(this.pitch),
                    this.target == null ? "-" : this.target.getName().getString(),
                    this.ammoId() == null ? "-" : this.ammoId().toString());
        }
        if (this.target == null) {
            return;
        }
        // Aim the head at the same point the trigger uses, so the barrel visually points
        // where the bullets go. The demand is computed in world space and then rotated
        // into the block's own frame, which is what the gimbal angles describe.
        var fromWorld = this.muzzleWorld();
        var steerAim = this.visibleAimPoint(this.target);
        double aimX = steerAim != null ? steerAim.x : this.target.getX();
        double aimY = steerAim != null ? steerAim.y : this.target.getEyeY();
        double aimZ = steerAim != null ? steerAim.z : this.target.getZ();
        var steerLocal = this.toLocalDirection(new net.minecraft.world.phys.Vec3(
                aimX - fromWorld.x, aimY - fromWorld.y, aimZ - fromWorld.z));
        float wantYaw = (float) Math.toDegrees(Math.atan2(-steerLocal.x, steerLocal.z));
        float wantPitch = (float) -Math.toDegrees(Math.atan2(steerLocal.y,
                Math.hypot(steerLocal.x, steerLocal.z)));
        // A target that is only visible at its feet can need more depression than the
        // mount allows; clamp the demand so the turret still fires at its limit.
        float pitchLimitNow = com.taczammobox.config.SentryConfig.pitchLimitDegrees;
        wantPitch = net.minecraft.util.Mth.clamp(wantPitch, -pitchLimitNow, pitchLimitNow);
        float targetYaw = wantYaw;
        float step = com.taczammobox.config.SentryConfig.turnSpeedDegrees;
        float diff = net.minecraft.util.Mth.wrapDegrees(targetYaw - this.gimbal);
        this.gimbal += Math.abs(diff) <= step ? diff : Math.signum(diff) * step;
        float pdiff = wantPitch - this.pitch;
        this.pitch += Math.abs(pdiff) <= step ? pdiff : Math.signum(pdiff) * step;
        float limit = com.taczammobox.config.SentryConfig.pitchLimitDegrees;
        this.pitch = net.minecraft.util.Mth.clamp(this.pitch, -limit, limit);
        if (now % 20L == 0L) {
            this.debug(
                    "[TURRET STEER] gimbal={} wantYaw={} pitch={} wantPitch={} step={}",
                    Math.round(net.minecraft.util.Mth.wrapDegrees(this.gimbal)), Math.round(wantYaw),
                    this.pitch, wantPitch, step);
        }
        // Sync angles at most every other tick and only mark the chunk dirty now and
        // then: doing either every tick floods the network and forces constant saves
        // once several turrets run at once.
        // Only push an update when the head actually moved: an entity-style tracker
        // behaves this way, and it keeps static turrets silent.
        boolean moved = Math.abs(now - this.lastSyncTick) >= 1L
                && (Math.abs(net.minecraft.util.Mth.wrapDegrees(this.gimbal - this.lastSentGimbal)) > 0.2F
                    || Math.abs(this.pitch - this.lastSentPitch) > 0.2F);
        if (moved) {
            this.lastSyncTick = now;
            this.lastSentGimbal = this.gimbal;
            this.lastSentPitch = this.pitch;
            // Angles go in their own slim payload: a block update would drag the gun's
            // NBT along on every tick the head turns.
            if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingChunk(
                        serverLevel, new net.minecraft.world.level.ChunkPos(this.worldPosition),
                        new com.taczammobox.network.SentryAnglesPacket(
                                this.worldPosition, this.gimbal, this.pitch, this.homeYaw));
            }
        }
        if (now - this.lastDirtyTick >= 20L) {
            this.lastDirtyTick = now;
            setChanged();
        }
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            simpleFire(serverLevel);
        }
    }

    @javax.annotation.Nullable
    private net.minecraft.world.entity.LivingEntity findTarget() {
        if (this.level == null) {
            return null;
        }
        var owner = ownerPlayer();
        if (!(this.level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return null;
        }
        // Shared per-cell scan: turrets standing together reuse one entity query.
        // Search around where the turret actually is: inside a Sable sub-level the block
        // entity sits at a far-away plot position with no entities anywhere near it.
        var scanCentre = this.muzzleWorld();
        var candidates = new java.util.ArrayList<>(com.taczammobox.util.SentryScanner.nearby(serverLevel,
                scanCentre.x, scanCentre.y, scanCentre.z, com.taczammobox.config.SentryConfig.scanRadius));
        candidates.removeIf(e -> !variant().canAttack(e, owner)
                || e instanceof com.taczammobox.entity.SentryAnchorEntity
                || (variant() == com.taczammobox.entity.SentryVariant.NEUTRAL && isWhitelisted(e)));
        candidates.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(
                scanCentre.x, scanCentre.y, scanCentre.z)));
        // First pass: take the nearest target that no other turret has claimed.
        int checked = 0;
        for (var e : candidates) {
            if (checked++ >= 6) {
                break;
            }
            if (com.taczammobox.util.SentryTargets.claimedByOther(this.level, e, this.worldPosition)) {
                continue;
            }
            if (canSee(e)) {
                com.taczammobox.util.SentryTargets.claim(this.level, e, this.worldPosition);
                return e;
            }
        }
        // Second pass: everything is taken, so sharing beats idling.
        checked = 0;
        for (var e : candidates) {
            if (checked++ >= 6) {
                break;
            }
            if (canSee(e)) {
                com.taczammobox.util.SentryTargets.claim(this.level, e, this.worldPosition);
                return e;
            }
        }
        return null;
    }

    /**
     * Line of sight against the target's collision box, not its eyes: aiming at
     * the eye point made grass, slabs and block edges hide an otherwise exposed
     * mob. A block only blocks the lock when it is hit <em>before</em> the box.
     */
    private boolean canSee(net.minecraft.world.entity.LivingEntity target) {
        return this.visibleAimPoint(target) != null;
    }

    /**
     * Picks a point on the target that the turret can actually see. Sampling several
     * heights and sides matters when only a sliver of the body is exposed: aiming at
     * the centre would put the shot into the wall the mob hides behind.
     *
     * @return a point inside the box with clear line of sight, or {@code null}
     */
    @javax.annotation.Nullable
    private net.minecraft.world.phys.Vec3 visibleAimPoint(net.minecraft.world.entity.LivingEntity target) {
        if (this.level == null) {
            return null;
        }
        var from = this.muzzleWorld();
        var box = target.getBoundingBox();
        // Sample top-down like the sentry_neutral arm does: head, chest, legs, feet. The
        // first visible point becomes the aim point, so a mob showing only its feet
        // still gets shot, while a fully visible one is aimed at the head.
        double[] heights = {0.90D, 0.60D, 0.25D, 0.10D};
        for (double hy : heights) {
            var candidate = new net.minecraft.world.phys.Vec3(
                    box.getCenter().x,
                    box.minY + (box.maxY - box.minY) * hy,
                    box.getCenter().z);
            // the Entity overload and the CollisionContext overload both accept null, so pick one
            net.minecraft.world.level.ClipContext ctx = new net.minecraft.world.level.ClipContext(
                    from, candidate, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    net.minecraft.world.phys.shapes.CollisionContext.empty());
            var hit = this.level.clip(ctx);
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                    || hit.getLocation().distanceToSqr(from) >= candidate.distanceToSqr(from) - 0.04D) {
                return candidate;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ ammo

    /** Caliber this turret eats, or null when no gun is mounted. */
    @javax.annotation.Nullable
    public net.minecraft.resources.ResourceLocation ammoId() {
        var gunStack = gun();
        var gun = com.tacz.guns.api.item.IGun.getIGunOrNull(gunStack);
        if (gun == null) {
            return null;
        }
        return com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack))
                .map(index -> index.getGunData().getAmmoId())
                .orElse(null);
    }

    /**
     * Pulls up to {@code want} rounds of the given caliber out of the five ammo
     * slots. Only matching calibers are touched.
     */
    public int drawRounds(net.minecraft.resources.ResourceLocation ammoId, int want) {
        int taken = 0;
        for (int slot = 1; slot <= AMMO_SLOTS && taken < want; slot++) {
            var stack = this.items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int need = want - taken;
            if (stack.getItem() instanceof com.tacz.guns.api.item.IAmmoBox box) {
                // Creative boxes hold no real count: treat them as bottomless.
                if (box.isAllTypeCreative(stack) || box.isCreative(stack)) {
                    taken += need;
                    continue;
                }
                boolean matches = box.isAmmoBoxOfGun(stack, gun())
                        || ammoId.equals(box.getAmmoId(stack));
                if (!matches) {
                    continue;
                }
                int have = box.getAmmoCount(stack);
                int use = Math.min(need, have);
                if (use > 0) {
                    box.setAmmoCount(stack, have - use);
                    taken += use;
                    setChanged();
                }
                continue;
            }
            var ammo = com.tacz.guns.api.item.IAmmo.getIAmmoOrNull(stack);
            if (ammo != null) {
                if (!ammoId.equals(ammo.getAmmoId(stack))) {
                    continue;
                }
                int use = Math.min(need, stack.getCount());
                stack.shrink(use);
                taken += use;
                setChanged();
                continue;
            }
            if (stack.getItem() instanceof com.taczammobox.item.PackagedAmmo packaged) {
                if (!packaged.getType().ammoId().equals(ammoId)) {
                    continue;
                }
                int rounds = com.taczammobox.util.AmmoBoxHelper.roundsPerBox(packaged.getType())
                        * packaged.boxesPerItem();
                int use = Math.min(need, rounds);
                stack.shrink(1);
                taken += use;
                setChanged();
                continue;
            }
        }
        return taken;
    }

    /**
     * Lock/transfer beep, throttled so a pack of mobs cannot rattle it.
     *
     * <p>A swing wider than {@code transferSwingDegrees} plays the transfer chirp and
     * blocks the next beep for {@code transferCooldownTicks}; anything smaller plays the
     * plain lock beep and is limited by {@code transferQuietTicks}. Holding the same
     * target never beeps at all.</p>
     */
    private void beepForTarget(long now, boolean switching) {
        if (now < this.nextBeepTick || this.target == null) {
            return;
        }
        var muzzle = this.muzzleWorld();
        var beepLocal = this.toLocalDirection(new net.minecraft.world.phys.Vec3(
                this.target.getX() - muzzle.x, this.target.getEyeY() - muzzle.y,
                this.target.getZ() - muzzle.z));
        float bearing = (float) Math.toDegrees(Math.atan2(-beepLocal.x, beepLocal.z));
        float swing = Math.abs(net.minecraft.util.Mth.wrapDegrees(bearing - this.gimbal));
        boolean bigSwing = swing > com.taczammobox.config.SentryConfig.transferSwingDegrees;
        // Acquiring a target plays the lock beep; switching between targets always plays
        // the transfer chirp, and the swing only decides how long the next beep waits.
        this.playSound(switching
                ? com.taczammobox.registry.ModSounds.SENTRY_TRANSFER.get()
                : com.taczammobox.registry.ModSounds.SENTRY_LOCK.get(), 1.0F);
        this.lastBeepTick = now;
        long gap = bigSwing
                ? com.taczammobox.config.SentryConfig.transferCooldownTicks
                : com.taczammobox.config.SentryConfig.transferQuietTicks;
        this.nextBeepTick = now + Math.max(0L, gap);
    }

    private void playSound(net.minecraft.sounds.SoundEvent event, float pitch) {
        if (this.level == null) {
            return;
        }
        // Play at the world position: a turret in a Sable sub-level lives at a plot
        // position far away, where nobody would hear it.
        var at = this.muzzleWorld();
        this.level.playSound(null, at.x, at.y, at.z,
                event, net.minecraft.sounds.SoundSource.BLOCKS, com.taczammobox.config.SentryConfig.soundVolume, pitch);
    }

    public boolean hasAmmoInSlots() {
        for (int slot = 1; slot <= AMMO_SLOTS; slot++) {
            if (!this.items.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ firing


    // ------------------------------------------------------------------ firing (test)

    /** Muzzle point: the one place used for visibility, aiming and bullets alike. */
    private net.minecraft.world.phys.Vec3 muzzlePos() {
        return new net.minecraft.world.phys.Vec3(this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + GUN_MOUNT_HEIGHT, this.worldPosition.getZ() + 0.5D);
    }

    /** Muzzle point in world space (plot position transformed for Sable sub-levels). */
    private net.minecraft.world.phys.Vec3 muzzleWorld() {
        return this.toWorld(this.muzzlePos());
    }

    /** Plot-space point to world space; identity when the sentry is in the real world. */
    private net.minecraft.world.phys.Vec3 toWorld(net.minecraft.world.phys.Vec3 local) {
        return com.taczammobox.compat.SableCompat.present()
                ? com.taczammobox.compat.SableServer.worldPos(this, local)
                : local;
    }

    /** World-space direction to the plot-space frame the gimbal angles live in. */
    private net.minecraft.world.phys.Vec3 toLocalDirection(net.minecraft.world.phys.Vec3 worldDirection) {
        return com.taczammobox.compat.SableCompat.present()
                ? com.taczammobox.compat.SableServer.toLocalDirection(this, worldDirection)
                : worldDirection;
    }

    @javax.annotation.Nullable
    private net.neoforged.neoforge.common.util.FakePlayer shooter(net.minecraft.server.level.ServerLevel level) {
        if (this.ownShooter == null || this.ownShooter.level() != level) {
            var profile = new com.mojang.authlib.GameProfile(
                    java.util.UUID.nameUUIDFromBytes(("taczammobox:sentry:" + this.worldPosition)
                            .getBytes(java.nio.charset.StandardCharsets.UTF_8)), "sentry");
            this.ownShooter = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile);
        }
        return this.ownShooter;
    }

    /**
     * Minimal test firing path: aim at the exposed point and pull the trigger. No reload,
     * no bolt handling - it exists only to validate the aiming against the sentry_neutral arm.
     */
    private void simpleFire(net.minecraft.server.level.ServerLevel level) {
        var target = this.target;
        var gunStack = gun();
        var gun = com.tacz.guns.api.item.IGun.getIGunOrNull(gunStack);
        if (gun == null || this.ammoId() == null) {
            return;
        }
        var shooter = this.shooter(level);
        if (shooter == null) {
            return;
        }

        // 1. aim at the exposed point, or hold the current heading when idle
        var from = this.muzzleWorld();
        var aim = target == null ? null : this.visibleAimPoint(target);
        float wantYaw;
        float wantPitch;
        if (aim != null) {
            double dx = aim.x - from.x;
            double dy = aim.y - from.y;
            double dz = aim.z - from.z;
            wantYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            wantPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        } else {
            wantYaw = net.minecraft.util.Mth.wrapDegrees(this.gimbal);
            wantPitch = this.pitch;
        }
        shooter.moveTo(from.x, from.y - shooter.getEyeHeight(), from.z,
                net.minecraft.util.Mth.wrapDegrees(wantYaw), wantPitch);
        // Teleporting every tick would read as high movement speed, and TACZ widens the
        // spread for a moving shooter. Zero the motion so it counts as standing still.
        shooter.setDeltaMovement(0.0D, 0.0D, 0.0D);
        shooter.xo = shooter.getX();
        shooter.yo = shooter.getY();
        shooter.zo = shooter.getZ();
        shooter.walkDist = 0.0F;
        shooter.walkDistO = 0.0F;

        var operator = com.tacz.guns.api.entity.IGunOperator.fromLivingEntity(shooter);

        // 2. draw only when the mounted gun actually changed
        var held = shooter.getMainHandItem();
        var heldGun = com.tacz.guns.api.item.IGun.getIGunOrNull(held);
        boolean sameGun = heldGun != null && heldGun.getGunId(held).equals(gun.getGunId(gunStack));
        if (!sameGun) {
            var fakeGun = gunStack.copy();
            shooter.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, fakeGun);
            if (operator.getDataHolder().currentGunItem == null) {
                operator.initialData();
            }
            operator.draw(() -> fakeGun);
            operator.getDataHolder().drawTimestamp = com.tacz.guns.util.time.GunTime.nowMillis() - 10000L;
            operator.aim(true);
            this.debug(
                    "[TURRET] drew {}", gun.getGunId(gunStack));
        } else {
            // Same gun, but the slot may have been refilled while it was off the turret:
            // push the slot's data into the shooter's copy so they agree.
            int slotAmmo = gun.getCurrentAmmoCount(gunStack);
            int fakeAmmo = heldGun.getCurrentAmmoCount(held);
            if (slotAmmo != fakeAmmo) {
                held.applyComponents(gunStack.getComponentsPatch());
            }
        }

        // 3. drive the fake player and the gun every tick, exactly like the sentry_neutral arm
        shooter.tick();
        var hand = shooter.getMainHandItem();
        if (!hand.isEmpty()) {
            hand.inventoryTick(level, shooter, 0, true);
            if (hand.getItem() instanceof com.tacz.guns.api.item.gun.AbstractGunItem gunItem) {
                gunItem.tickHeat(operator.getDataHolder(), hand, shooter);
            }
        }

        if (target == null || aim == null) {
            // release the aim when there is nothing to shoot at
            operator.aim(false);
            return;
        }

        // The barrel has to be on target before the trigger is pulled, otherwise shots
        // leave while the head is still swinging and it looks like firing at nothing.
        // The trigger angles are world-space; the turret angles are local, so compare
        // against the local equivalent of the same direction.
        var fireLocalDir = this.toLocalDirection(new net.minecraft.world.phys.Vec3(
                aim.x - from.x, aim.y - from.y, aim.z - from.z));
        float localYaw = (float) Math.toDegrees(Math.atan2(-fireLocalDir.x, fireLocalDir.z));
        float localPitch = (float) -Math.toDegrees(Math.atan2(fireLocalDir.y,
                Math.hypot(fireLocalDir.x, fireLocalDir.z)));
        float yawErr = Math.abs(net.minecraft.util.Mth.wrapDegrees(localYaw - this.gimbal));
        float pitchErr = Math.abs(localPitch - this.pitch);
        if (yawErr > 2.0F || pitchErr > 2.0F) {
            operator.aim(true);
            return;
        }

        // Hold the aim like a player holding right-click: TACZ only tightens the spread
        // once its aiming progress completes, otherwise every shot is hip fire.
        operator.aim(true);
        // The fake player is not in the player list, so TACZ never ticks its aiming
        // state; drive it here or every shot stays hip fire (huge spread).
        var aimData = operator.getDataHolder();
        aimData.isAiming = true;
        if (aimData.aimingTimestamp <= 0L) {
            aimData.aimingTimestamp = com.tacz.guns.util.time.GunTime.nowMillis();
        }
        aimData.aimingProgress = 1.0F;
        // TACZ decides the shot spread from its own synced keys, not from the holder:
        // InaccuracyType reads getSynAimingProgress(), so writing this is what actually
        // takes the sentry out of hip-fire spread.
        com.tacz.guns.entity.sync.ModSyncedEntityData.AIMING_PROGRESS_KEY.setValue(shooter, 1.0F);
        com.tacz.guns.entity.sync.ModSyncedEntityData.IS_AIMING_KEY.setValue(shooter, true);

        // 4. pull the trigger; TACZ decides whether the shot is allowed
        if (level.getGameTime() - this.lastDrawLogTick >= 20L) {
            this.lastDrawLogTick = level.getGameTime();
            var dh = operator.getDataHolder();
            long drawTimeMs = 0L;
            var idxOpt = com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack));
            if (idxOpt.isPresent()) {
                drawTimeMs = (long) (idxOpt.get().getGunData().getDrawTime() * 1000.0F);
            }
            long cd = drawTimeMs - com.tacz.guns.util.time.GunTime.nowMillis() + dh.drawTimestamp - 5L;
            this.debug(
                    "[TURRET DRAW] drawTs={} now={} drawTime={} cd={} held={}",
                    dh.drawTimestamp, com.tacz.guns.util.time.GunTime.nowMillis(),
                    drawTimeMs, cd, shooter.getMainHandItem().getItem());
        }
        // Bolt-action settles itself: a fake player has no client to report the action
        // finished, so once the bolt time has elapsed the state is cleared here and the
        // next round is chambered (the approach the Create sentry arm uses).
        var boltData = operator.getDataHolder();
        if (boltData.isBolting) {
            long boltMs = 500L;
            var boltIndex = com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack));
            if (boltIndex.isPresent()) {
                boltMs = (long) (boltIndex.get().getGunData().getBoltActionTime() * 1000.0F);
            }
            if (boltData.boltTimestamp <= 0L) {
                boltData.boltTimestamp = com.tacz.guns.util.time.GunTime.nowMillis();
            }
            long elapsed = com.tacz.guns.util.time.GunTime.nowMillis() - boltData.boltTimestamp;
            if (elapsed > boltMs + 500L) {
                if (!gun.hasBulletInBarrel(gunStack) && gun.getCurrentAmmoCount(gunStack) > 0) {
                    gun.reduceCurrentAmmoCount(gunStack);
                    gun.setBulletInBarrel(gunStack, true);
                }
                boltData.isBolting = false;
                boltData.boltTimestamp = -1L;
                com.tacz.guns.entity.sync.ModSyncedEntityData.IS_BOLTING_KEY.setValue(shooter, false);
            }
        }

        if (level.getGameTime() % 20L == 0L) {
            var dbg = operator.getDataHolder();
            this.debug(
                    "[BOLT] isBolting={} boltTs={} inBarrel={} ammo={} synBolting={}",
                    dbg.isBolting, dbg.boltTimestamp,
                    gun.hasBulletInBarrel(gunStack), gun.getCurrentAmmoCount(gunStack),
                    operator.getSynIsBolting());
        }
        if (!com.taczammobox.util.FePower.sentryShot(this)) {
            // Out of FE: hold fire. Targeting is untouched so it resumes once refilled.
            return;
        }
        // TACZ fires along these angles in world space, so they must not be the local
        // gimbal values when the sentry sits inside a rotated sub-level.
        float firePitch = wantPitch;
        float fireYaw = net.minecraft.util.Mth.wrapDegrees(wantYaw);
        var result = operator.shoot(() -> firePitch, () -> fireYaw);
            if (result == com.tacz.guns.api.entity.ShootResult.NEED_BOLT
                    || result == com.tacz.guns.api.entity.ShootResult.IS_BOLTING) {
                // A bolt gun answers NEED_BOLT while its chamber is empty; cycling the
                // action means chambering a round and waiting out the bolt time.
                var bd = operator.getDataHolder();
                if (!gun.hasBulletInBarrel(gunStack) && gun.getCurrentAmmoCount(gunStack) > 0) {
                    gun.reduceCurrentAmmoCount(gunStack);
                    gun.setBulletInBarrel(gunStack, true);
                }
                bd.isBolting = false;
                bd.boltTimestamp = -1L;
                com.tacz.guns.entity.sync.ModSyncedEntityData.IS_BOLTING_KEY.setValue(shooter, false);

                long boltTicks = 4L;
                var bIndex = com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack));
                if (bIndex.isPresent()) {
                    boltTicks = Math.max(2L, (long) (bIndex.get().getGunData().getBoltActionTime() * 20.0F));
                }
                this.nextFireTick = level.getGameTime() + boltTicks;
                if (level.getGameTime() % 20L == 0L) {
                    this.debug(
                            "[BOLT] cycled: inBarrel={} ammo={} delay={}",
                            gun.hasBulletInBarrel(gunStack), gun.getCurrentAmmoCount(gunStack), boltTicks);
                }
                return;
            }
            if (result == com.tacz.guns.api.entity.ShootResult.NO_AMMO) {
                this.reloadFromSlots(level, gunStack, gun, this.ammoId());
                this.nextFireTick = level.getGameTime() + 4L;
                return;
            }
        if (result == com.tacz.guns.api.entity.ShootResult.SUCCESS) {
            this.shotsFired++;
            // write the shooter's gun state back so the slot keeps the real ammo count
            var after = shooter.getMainHandItem();
            if (!after.isEmpty()) {
                this.items.setStackInSlot(0, after.copy());
            }
            setChanged();
            // Play the shot exactly the way TACZ plays another player's shot: it sends the
            // 3P sample at 0.8 volume with 0.9 + random * 0.125 pitch, attached to the
            // shooter entity. The anchor exists so the client can resolve that entity.
            // TACZ's own "another player fired" path: the packet carries the anchor's
            // entity id and the client plays it exactly like a real player's shot.
            var anchor = this.anchor(level);
            if (anchor != null) {
                // Same distance TACZ uses for a player's shot: the config default scaled by
                // the gun's own fire-sound multiplier.
                int soundDistance = com.tacz.guns.config.common.GunConfig.DEFAULT_GUN_FIRE_SOUND_DISTANCE.get();
                var indexOpt = com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack));
                if (indexOpt.isPresent() && indexOpt.get().getGunData().getFireSound() != null) {
                    soundDistance = (int) (soundDistance
                            * indexOpt.get().getGunData().getFireSound().getFireMultiplier());
                }
                com.tacz.guns.sound.SoundManager.sendSoundToNearby(anchor, soundDistance,
                        gun.getGunId(gunStack), gun.getGunDisplayId(gunStack),
                        com.tacz.guns.sound.SoundManager.SHOOT_3P_SOUND,
                        0.8F, 0.9F + level.random.nextFloat() * 0.125F);
            }
            this.debug(
                    "[TURRET FIRE] #{} aim=({},{},{}) yaw={} pitch={} ammo={}",
                    this.shotsFired,
                    String.format("%.2f", aim.x), String.format("%.2f", aim.y), String.format("%.2f", aim.z),
                    Math.round(wantYaw), Math.round(wantPitch), gun.getCurrentAmmoCount(gunStack));
            if (this.shotsFired % 10L == 0L) {
                this.debug(
                        "[TURRET AIM] progress={} aiming={}",
                        operator.getSynAimingProgress(), operator.getSynIsAiming());
            }
        } else if (result != com.tacz.guns.api.entity.ShootResult.COOL_DOWN) {
            if (level.getGameTime() % 20L == 0L) {
                this.debug("[TURRET FIRE] blocked={}", result);
            }
        }
    }

    private com.taczammobox.entity.SentryAnchorEntity ownAnchor;

    /** Keeps the invisible sound anchor at the muzzle. */
    @javax.annotation.Nullable
    private com.taczammobox.entity.SentryAnchorEntity anchor(net.minecraft.server.level.ServerLevel level) {
        var from = this.muzzlePos();
        if (this.ownAnchor == null || this.ownAnchor.isRemoved() || this.ownAnchor.level() != level) {
            this.ownAnchor = com.taczammobox.registry.ModEntities.SENTRY_ANCHOR.get().create(level);
            if (this.ownAnchor == null) {
                return null;
            }
            this.ownAnchor.moveTo(from.x, from.y, from.z,
                    net.minecraft.util.Mth.wrapDegrees(this.gimbal), this.pitch);
            level.addFreshEntity(this.ownAnchor);
        } else {
            this.ownAnchor.moveTo(from.x, from.y, from.z,
                    net.minecraft.util.Mth.wrapDegrees(this.gimbal), this.pitch);
        }
        return this.ownAnchor;
    }

    /** A TACZ loose-ammo item, used to build inventory ammo stacks. */
    @javax.annotation.Nullable
    private static net.minecraft.world.item.Item taczAmmoItem() {
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (item instanceof com.tacz.guns.api.item.IAmmo) {
                return item;
            }
        }
        return null;
    }

    /** Moves rounds from the sentry slots into the shooter inventory as loose ammo. */
    private int moveRoundsToShooter(net.minecraft.resources.ResourceLocation ammoId, int want) {
        int rounds = this.drawRounds(ammoId, want);
        if (rounds <= 0 || this.ownShooter == null) {
            return 0;
        }
        var item = taczAmmoItem();
        if (item == null) {
            return 0;
        }
        int given = 0;
        while (rounds > 0) {
            int n = Math.min(64, rounds);
            var stack = new net.minecraft.world.item.ItemStack(item, n);
            var ammo = com.tacz.guns.api.item.IAmmo.getIAmmoOrNull(stack);
            if (ammo == null) {
                break;
            }
            ammo.setAmmoId(stack, ammoId);
            if (!this.ownShooter.getInventory().add(stack)) {
                break;
            }
            given += n;
            rounds -= n;
        }
        return given;
    }

    /**
     * Refills the gun from the ammo slots. Magazine guns get their magazine topped up
     * (never past capacity); inventory-ammo guns such as the minigun get loose rounds
     * pushed into the shooter inventory, which is where TACZ takes them from.
     */
    private void reloadFromSlots(net.minecraft.server.level.ServerLevel level,
                                 net.minecraft.world.item.ItemStack gunStack,
                                 com.tacz.guns.api.item.IGun gun,
                                 net.minecraft.resources.ResourceLocation ammoId) {
        if (gun.useInventoryAmmo(gunStack)) {
            int moved = this.moveRoundsToShooter(ammoId, 128);
            if (level.getGameTime() % 20L == 0L) {
                this.debug("[RELOAD] inventory moved={}", moved);
            }
            return;
        }

        int capacity = 0;
        var gunIndex = com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack));
        if (gunIndex.isPresent()) {
            capacity = Math.max(0, gunIndex.get().getGunData().getAmmoAmount());
        }
        int current = gun.getCurrentAmmoCount(gunStack);
        int needed = capacity - current;
        int got = needed > 0 ? this.drawRounds(ammoId, needed) : 0;
        if (got > 0) {
            gun.setCurrentAmmoCount(gunStack, Math.min(current + got, capacity));
        }
        if (!gun.hasBulletInBarrel(gunStack) && gun.getCurrentAmmoCount(gunStack) > 0) {
            gun.reduceCurrentAmmoCount(gunStack);
            gun.setBulletInBarrel(gunStack, true);
        }
        if (level.getGameTime() % 20L == 0L) {
            this.debug("[RELOAD] magazine got={} now={}/{}",
                    got, gun.getCurrentAmmoCount(gunStack), capacity);
        }
    }

    /** Developer diagnostics: compiled away when {@link com.taczammobox.util.Debug#ON} is false. */
    /** Pushes the current gun to nearby clients (used after any gun slot write). */
    private void syncGunNow() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        this.syncGun = true;
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(),
                this.getBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
    }

    /**
     * Marks the gun for the next {@link #getUpdateTag(HolderLookup.Provider)} so a player
     * who only starts tracking this chunk later still receives it; see
     * {@code SentryChunkSync}.
     */
    public void markGunDirty() {
        this.syncGun = true;
    }

    private void debug(String message, Object... args) {
        if (com.taczammobox.util.Debug.ON) {
            com.taczammobox.TaczAmmoBoxMod.LOGGER.info(message, args);
        }
    }

    /** True when the whitelist item in its slot names this entity type. */
    public boolean isWhitelisted(net.minecraft.world.entity.LivingEntity entity) {
        if (this.items.getSlots() <= WHITELIST_SLOT) {
            return false;
        }
        var stack = this.items.getStackInSlot(WHITELIST_SLOT);
        if (stack.isEmpty() || !(stack.getItem() instanceof com.taczammobox.item.EntityWhitelistItem)) {
            return false;
        }
        return com.taczammobox.item.EntityWhitelistItem.contains(stack, entity);
    }
}
