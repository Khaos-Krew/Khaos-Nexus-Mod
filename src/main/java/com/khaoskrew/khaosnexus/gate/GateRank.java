package com.khaoskrew.khaosnexus.gate;

import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.khaoskrew.khaosnexus.Config;

import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;

public enum GateRank {
    E(0xFFE6E5E5, BossEvent.BossBarColor.WHITE, Config.RANK_E),
    D(0xFF6CBB48, BossEvent.BossBarColor.GREEN, Config.RANK_D),
    C(0xFF1973D2, BossEvent.BossBarColor.BLUE, Config.RANK_C),
    B(0xFF9137CB, BossEvent.BossBarColor.PURPLE, Config.RANK_B),
    A(0xFFDD8723, BossEvent.BossBarColor.YELLOW, Config.RANK_A),
    S(0xFFCC3144, BossEvent.BossBarColor.RED, Config.RANK_S);

    private final int color;
    private final BossEvent.BossBarColor barColor;
    private final Config.RankValues tuning;

    GateRank(int color, BossEvent.BossBarColor barColor, Config.RankValues tuning) {
        this.color = color;
        this.barColor = barColor;
        this.tuning = tuning;
    }

    public int color() {
        return this.color;
    }

    public BossEvent.BossBarColor barColor() {
        return this.barColor;
    }

    public Config.RankValues tuning() {
        return this.tuning;
    }

    public String translationKey() {
        return "khaosnexus.rank." + this.name().toLowerCase(Locale.ROOT);
    }

    public static GateRank byName(String name) {
        if (name == null || name.isEmpty()) {
            return E;
        }
        try {
            return valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return E;
        }
    }

    public static GateRank roll(RandomSource random) {
        return roll(random, null);
    }

    /**
     * Natural gates near a low-rank hunter lean toward E and D so the first hour is soloable.
     * Higher hunters keep the configured weights.
     */
    public static GateRank roll(RandomSource random, @Nullable GateRank hunter) {
        int total = 0;
        int[] weights = new int[values().length];
        for (GateRank rank : values()) {
            int weight = Math.max(0, rank.tuning.weight.get());
            if (hunter != null && hunter.ordinal() <= D.ordinal()) {
                // Early hunters only get E or D natural gates, so a solo first hour stays openable.
                if (rank == E) {
                    weight *= 3;
                } else if (rank == D) {
                    weight *= 2;
                } else {
                    weight = 0;
                }
            } else if (hunter != null && rank.ordinal() > hunter.ordinal() + 1) {
                weight = Math.max(0, weight / 2);
            }
            weights[rank.ordinal()] = weight;
            total += weight;
        }
        if (total <= 0) {
            return E;
        }
        int pick = random.nextInt(total);
        for (GateRank rank : values()) {
            pick -= weights[rank.ordinal()];
            if (pick < 0) {
                return rank;
            }
        }
        return E;
    }
}
