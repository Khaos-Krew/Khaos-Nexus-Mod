package com.khaoskrew.khaosnexus.raid;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.khaoskrew.khaosnexus.Config;
import com.khaoskrew.khaosnexus.bounty.Bounties;
import com.khaoskrew.khaosnexus.hunter.HunterProfile;
import com.khaoskrew.khaosnexus.hunter.HunterRanks;
import com.khaoskrew.khaosnexus.party.PartyService;
import com.khaoskrew.khaosnexus.registry.ModRegistries;
import com.khaoskrew.khaosnexus.title.Titles;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;

public final class RaidService {
    public static final String BOSS = "khaosnexus_raid";
    public static final String PARTY = "khaosnexus_raid_party";
    public static final String ARENA = "khaosnexus_raid_arena";
    private static final Map<UUID, Map<UUID, Float>> DAMAGE = new ConcurrentHashMap<>();
    private static final int ARENA_RADIUS = 5;
    private static final int ARENA_HEIGHT = 6;

    private RaidService() {}

    public static boolean start(ServerPlayer player, BlockPos pos) {
        int size = PartyService.size(player);
        if (size < Config.RAID_MIN_PARTY.get()) {
            player.displayClientMessage(Component.translatable("khaosnexus.raid.need_party", Config.RAID_MIN_PARTY.get()), false);
            return false;
        }
        if (size > Config.RAID_MAX_PARTY.get()) {
            player.displayClientMessage(Component.translatable("khaosnexus.raid.too_many", Config.RAID_MAX_PARTY.get()), false);
            return false;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        if (activeBossNear(level, pos)) {
            player.displayClientMessage(Component.translatable("khaosnexus.raid.already"), false);
            return false;
        }
        buildArena(level, pos);
        Mob boss = com.khaoskrew.khaosnexus.mob.ModEntities.RIFT_WARDEN.get().create(level);
        if (boss == null) {
            return false;
        }
        BlockPos spawn = pos.above();
        boss.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D, player.getYRot(), 0.0F);
        boss.getPersistentData().putBoolean(com.khaoskrew.khaosnexus.compat.ApothCompat.BOSS_FLAG, true);
        EventHooks.finalizeMobSpawn(boss, level, level.getCurrentDifficultyAt(spawn), MobSpawnType.EVENT, null);
        AttributeInstance health = boss.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            double scaled = health.getBaseValue() * (1.0D + Config.RAID_HEALTH_SCALE.get() * (size - 1));
            health.setBaseValue(scaled);
            boss.setHealth((float) health.getValue());
        }
        boss.setCustomName(Component.translatable("khaosnexus.raid.boss"));
        boss.setPersistenceRequired();
        boss.getPersistentData().putBoolean(BOSS, true);
        boss.getPersistentData().putLong(ARENA, pos.asLong());
        boss.restrictTo(pos, ARENA_RADIUS - 1);
        rememberParty(boss, player);
        if (!level.addFreshEntity(boss)) {
            return false;
        }
        DAMAGE.put(boss.getUUID(), new ConcurrentHashMap<>());
        for (ServerPlayer member : PartyService.onlineMembers(player)) {
            member.displayClientMessage(Component.translatable("khaosnexus.raid.started", size), false);
        }
        return true;
    }

    public static void rememberParty(Mob boss, ServerPlayer leader) {
        ListTag party = new ListTag();
        for (ServerPlayer member : PartyService.onlineMembers(leader)) {
            party.add(StringTag.valueOf(member.getUUID().toString()));
        }
        if (party.isEmpty()) {
            party.add(StringTag.valueOf(leader.getUUID().toString()));
        }
        boss.getPersistentData().put(PARTY, party);
    }

    /** Small contained arena around the altar so the raid stays in one fight space. */
    public static void buildArena(ServerLevel level, BlockPos altar) {
        BlockState floor = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        for (int x = -ARENA_RADIUS; x <= ARENA_RADIUS; x++) {
            for (int z = -ARENA_RADIUS; z <= ARENA_RADIUS; z++) {
                BlockPos ground = altar.offset(x, -1, z);
                if (level.getBlockState(ground).isAir() || level.getBlockState(ground).canBeReplaced()) {
                    level.setBlockAndUpdate(ground, floor);
                }
                boolean edge = Math.abs(x) == ARENA_RADIUS || Math.abs(z) == ARENA_RADIUS;
                if (!edge) {
                    for (int y = 0; y <= ARENA_HEIGHT; y++) {
                        BlockPos air = altar.offset(x, y, z);
                        if (!air.equals(altar) && level.getBlockState(air).canBeReplaced()) {
                            level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
                        }
                    }
                    continue;
                }
                for (int y = 0; y <= ARENA_HEIGHT; y++) {
                    BlockPos post = altar.offset(x, y, z);
                    if (post.equals(altar)) {
                        continue;
                    }
                    if (level.getBlockState(post).isAir() || level.getBlockState(post).canBeReplaced()) {
                        level.setBlockAndUpdate(post, wall);
                    }
                }
            }
        }
        BlockPos light = altar.offset(0, 3, 0);
        if (level.getBlockState(light).isAir()) {
            level.setBlockAndUpdate(altar.offset(ARENA_RADIUS, ARENA_HEIGHT, 0), Blocks.LANTERN.defaultBlockState());
            level.setBlockAndUpdate(altar.offset(-ARENA_RADIUS, ARENA_HEIGHT, 0), Blocks.LANTERN.defaultBlockState());
        }
    }

    public static boolean activeBossNear(ServerLevel level, BlockPos altar) {
        return !level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(altar).inflate(ARENA_RADIUS + 2, ARENA_HEIGHT + 2, ARENA_RADIUS + 2),
                mob -> mob.getPersistentData().getBoolean(BOSS) && mob.isAlive()).isEmpty();
    }

    /** Pull a raid boss back if it leaves the altar arena. */
    public static void contain(Mob boss) {
        if (!boss.getPersistentData().getBoolean(BOSS) || !boss.getPersistentData().contains(ARENA)) {
            return;
        }
        BlockPos altar = BlockPos.of(boss.getPersistentData().getLong(ARENA));
        double cx = altar.getX() + 0.5D;
        double cz = altar.getZ() + 0.5D;
        double dx = boss.getX() - cx;
        double dz = boss.getZ() - cz;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double max = ARENA_RADIUS - 1.25D;
        boolean outside = dist > max || boss.getY() < altar.getY() - 1.0D || boss.getY() > altar.getY() + ARENA_HEIGHT;
        if (!outside) {
            return;
        }
        boss.teleportTo(cx, altar.getY() + 1.0D, cz);
        boss.setDeltaMovement(0.0D, 0.0D, 0.0D);
        boss.restrictTo(altar, ARENA_RADIUS - 1);
    }

    public static void recordDamage(Mob boss, ServerPlayer player, float amount) {
        if (!boss.getPersistentData().getBoolean(BOSS) || amount <= 0.0F) {
            return;
        }
        DAMAGE.computeIfAbsent(boss.getUUID(), ignored -> new ConcurrentHashMap<>())
                .merge(player.getUUID(), amount, Float::sum);
    }

    public static void onBossKilled(ServerLevel level, Mob boss, ServerPlayer killer) {
        if (!boss.getPersistentData().getBoolean(BOSS)) {
            return;
        }
        Map<UUID, Float> damage = DAMAGE.remove(boss.getUUID());
        if (damage == null) {
            damage = Map.of();
        }
        Set<UUID> party = partyOf(boss, killer);
        int lockoutDays = Config.RAID_LOCKOUT_DAYS.get();
        long period = lockoutDays <= 0 ? -1L : level.getDayTime() / 24000L / lockoutDays;
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!party.isEmpty() && !party.contains(player.getUUID())) {
                continue;
            }
            boolean dealt = damage.getOrDefault(player.getUUID(), 0.0F) > 0.0F || player == killer;
            if (!dealt) {
                continue;
            }
            HunterProfile profile = HunterRanks.profile(player);
            if (lockoutDays > 0 && profile.raidWeek == period) {
                player.displayClientMessage(Component.translatable("khaosnexus.raid.lockout"), false);
                continue;
            }
            if (lockoutDays > 0) {
                profile.raidWeek = period;
            }
            HunterRanks.sync(player);
            placeLoot(level, player, boss.blockPosition());
            com.khaoskrew.khaosnexus.compat.ProgressHooks.raidBossKilled(player, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(boss.getType()).toString());
            Bounties.onRaidClear(player);
            Titles.unlock(player, Titles.RAID_VICTOR);
            player.displayClientMessage(Component.translatable("khaosnexus.raid.loot"), false);
        }
    }

    private static Set<UUID> partyOf(Mob boss, ServerPlayer killer) {
        Set<UUID> party = new HashSet<>();
        ListTag tag = boss.getPersistentData().getList(PARTY, 8);
        for (int i = 0; i < tag.size(); i++) {
            try {
                party.add(UUID.fromString(tag.getString(i)));
            } catch (IllegalArgumentException ignored) {
                // skip a bad id
            }
        }
        if (party.isEmpty() && killer != null) {
            for (ServerPlayer member : PartyService.onlineMembers(killer)) {
                party.add(member.getUUID());
            }
        }
        return party;
    }

    private static void placeLoot(ServerLevel level, ServerPlayer player, BlockPos origin) {
        BlockPos spot = lootSpot(level, player, origin);
        level.setBlockAndUpdate(spot, ModRegistries.PERSONAL_LOOT.get().defaultBlockState());
        if (level.getBlockEntity(spot) instanceof PersonalLootBlockEntity loot) {
            loot.setReward(player.getUUID(), Config.RAID_REWARD.get(), Config.RAID_REWARD_COUNT.get());
        }
    }

    /** Picks a free block so two hunters never overwrite each other's chest. */
    static BlockPos lootSpot(ServerLevel level, ServerPlayer player, BlockPos origin) {
        BlockPos[] candidates = {
                player.blockPosition().relative(player.getDirection()),
                player.blockPosition().above(),
                origin.offset(1, 0, 0),
                origin.offset(-1, 0, 0),
                origin.offset(0, 0, 1),
                origin.offset(0, 0, -1),
                origin.above()
        };
        for (BlockPos spot : candidates) {
            if (level.getBlockState(spot).isAir()) {
                return spot;
            }
        }
        for (BlockPos spot : BlockPos.betweenClosed(origin.offset(-3, 0, -3), origin.offset(3, 2, 3))) {
            if (level.getBlockState(spot).isAir()) {
                return spot.immutable();
            }
        }
        return origin.above();
    }
}
