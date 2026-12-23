package com.khaoskrew.khaosnexus.compat;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.khaoskrew.khaosnexus.KhaosNexus;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/**
 * Optional FTB Teams lookup. Missing mods, missing API classes, or unreadable team data all fall back to an empty set
 * so hunter parties keep working on their own.
 */
public final class FtbTeamsBridge {
    private FtbTeamsBridge() {}

    public static boolean active() {
        try {
            return SoftCompat.FTB_TEAMS.active();
        } catch (RuntimeException | LinkageError ignored) {
            return ModList.get().isLoaded("ftbteams");
        }
    }

    /** Online and offline member ids of this player's FTB team. Empty when FTB Teams is absent or unreadable. */
    public static Set<UUID> members(ServerPlayer player) {
        Set<UUID> out = new LinkedHashSet<>();
        if (player == null || !active()) {
            return out;
        }
        try {
            Class<?> apiClass = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
            Object api = apiClass.getMethod("api").invoke(null);
            if (api == null) {
                return out;
            }
            Object manager = api.getClass().getMethod("getManager").invoke(api);
            if (manager == null) {
                return out;
            }
            Object found = manager.getClass().getMethod("getTeamForPlayerID", UUID.class).invoke(manager, player.getUUID());
            Object team = found instanceof Optional<?> optional ? optional.orElse(null) : found;
            if (team == null) {
                return out;
            }
            Object members = team.getClass().getMethod("getMembers").invoke(team);
            if (members instanceof Collection<?> collection) {
                for (Object id : collection) {
                    if (id instanceof UUID uuid) {
                        out.add(uuid);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            KhaosNexus.LOGGER.debug("FTB Teams lookup skipped: {}", ex.toString());
        }
        return out;
    }

    /** True when the lookup path can be touched without throwing. Used by game tests. */
    public static boolean probe(ServerPlayer player) {
        try {
            members(player);
            return true;
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }
}
