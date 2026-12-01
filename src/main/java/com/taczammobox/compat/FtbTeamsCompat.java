package com.taczammobox.compat;

import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Soft FTB Teams compatibility: a sentry treats the owner's FTB teammates as friends.
 *
 * <p>Done entirely through reflection, so the mod neither hard-depends on FTB Teams nor
 * breaks when it is absent. Most modpacks ship FTB Teams, and there the "team" players
 * care about is an FTB party - the vanilla scoreboard check alone would make sentries
 * shoot their own party members.</p>
 *
 * <p>Uses {@code TeamManager#arePlayersInSameTeam(UUID, UUID)} from
 * dev.ftb.mods.ftbteams (verified against ftb-teams-forge-2001.3.2).</p>
 */
public final class FtbTeamsCompat {

    private static boolean initialised;
    private static Object teamManager;
    private static Method arePlayersInSameTeam;

    private FtbTeamsCompat() {
    }

    private static boolean init() {
        if (initialised) {
            return teamManager != null;
        }
        if (!ModList.get().isLoaded("ftbteams")) {
            // No FTB Teams at all: latch that answer, there is nothing to retry.
            initialised = true;
            return false;
        }
        try {
            Class<?> apiClass = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
            Object api = apiClass.getMethod("api").invoke(null);
            if (api == null) {
                return false;
            }
            Object managerLoaded = api.getClass().getMethod("isManagerLoaded").invoke(api);
            if (!(managerLoaded instanceof Boolean loaded) || !loaded) {
                // The server manager is not up yet (or this is the client). Do NOT latch
                // this as final: the next call must be allowed to retry, otherwise a
                // sentry would shoot its owner's teammates for the whole session.
                return false;
            }
            teamManager = api.getClass().getMethod("getManager").invoke(api);
            if (teamManager == null) {
                return false;
            }
            arePlayersInSameTeam = teamManager.getClass()
                    .getMethod("arePlayersInSameTeam", UUID.class, UUID.class);
            initialised = true;   // latch only a definite success
            return true;
        } catch (Throwable ignored) {
            teamManager = null;
            return false;
        }
    }

    /** True when both players belong to the same FTB team (or are the same player). */
    public static boolean isTeammate(Player owner, Player other) {
        if (other == owner) {
            return true;
        }
        if (!init()) {
            return false;
        }
        try {
            Object result = arePlayersInSameTeam.invoke(teamManager,
                    owner.getUUID(), other.getUUID());
            return result instanceof Boolean same && same;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
