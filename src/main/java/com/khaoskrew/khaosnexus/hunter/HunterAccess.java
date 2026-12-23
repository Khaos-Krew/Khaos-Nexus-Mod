package com.khaoskrew.khaosnexus.hunter;

import com.khaoskrew.khaosnexus.Config;
import com.khaoskrew.khaosnexus.gate.GateRank;
import com.khaoskrew.khaosnexus.party.PartyService;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

public final class HunterAccess {
    private HunterAccess() {}

    public static boolean canOpen(ServerPlayer player, GateRank gateRank) {
        GameType mode = player.gameMode.getGameModeForPlayer();
        if (!Config.GATE_ACCESS.get() || mode.isCreative() || mode == GameType.SPECTATOR) {
            return true;
        }
        int hunter = HunterRanks.rankOf(player).ordinal();
        int gate = gateRank.ordinal();
        if (hunter >= gate) {
            return true;
        }
        // Early E and D gates stay soloable. A new hunter can open them without a second player.
        if (gateRank.ordinal() <= GateRank.D.ordinal()) {
            return true;
        }
        // A solo hunter may open a gate one rank above their own.
        if (gate <= hunter + Config.GATE_SOLO_RANK_GRACE.get()) {
            return true;
        }
        return PartyService.size(player) >= Config.GATE_PARTY_SIZE.get();
    }
}
