package com.taczammobox.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * The three turret models. They share geometry and differ in colour and in who
 * they are allowed to shoot.
 *
 * <p>Exemptions are the same for all three: the owner, players on the owner's
 * team, and the owner's tamed pets. The neutral turret adds the configured
 * whitelist on top of that (see {@link #neutralWhitelisted}).</p>
 */
public enum SentryVariant {
    /** Hostile mobs only; never players, animals or villagers. */
    FRIENDLY("friendly"),
    /** Everything alive that is not exempt. */
    NEUTRAL("neutral"),
    /** Players (except the owner and their team) plus hostile mobs. */
    HOSTILE("hostile");

    /** Set from the settings file; only read by {@link #NEUTRAL}. */
    private static java.util.function.Predicate<LivingEntity> neutralWhitelisted = entity -> false;

    private final String id;

    SentryVariant(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    /** Texture file name, without the path or extension. */
    public String texture() {
        return "sentry_" + this.id;
    }

    public static SentryVariant byId(int ordinal) {
        SentryVariant[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NEUTRAL;
    }

    public static void setNeutralWhitelist(java.util.function.Predicate<LivingEntity> predicate) {
        neutralWhitelisted = predicate == null ? entity -> false : predicate;
    }

    /**
     * Whether this variant may shoot the given target.
     *
     * @param owner the turret's owner, or null when it is not known
     */
    public boolean canAttack(LivingEntity target, @Nullable Player owner) {
        if (!target.isAlive() || target.isSpectator()) {
            return false;
        }
        if (owner != null && isExempt(target, owner)) {
            return false;
        }
        return switch (this) {
            case FRIENDLY -> target instanceof Enemy;
            case NEUTRAL -> !neutralWhitelisted.test(target);
            case HOSTILE -> target instanceof Enemy || target instanceof Player;
        };
    }

    /** Owner, owner's team and owner's tamed pets are never targets. */
    public static boolean isExempt(LivingEntity target, Player owner) {
        if (target == owner || target.getUUID().equals(owner.getUUID())) {
            return true;
        }
        if (target instanceof Player player) {
            if (player.isAlliedTo(owner)) {
                return true;      // vanilla scoreboard team
            }
            if (com.taczammobox.compat.FtbTeamsCompat.isTeammate(owner, player)) {
                return true;      // FTB Teams party, the usual case in modpacks
            }
        }
        if (target instanceof OwnableEntity ownable && owner.getUUID().equals(ownable.getOwnerUUID())) {
            return true;
        }
        return target instanceof TamableAnimal tamable && tamable.isTame()
                && tamable.getOwnerUUID() != null && tamable.getOwnerUUID().equals(owner.getUUID());
    }
}
