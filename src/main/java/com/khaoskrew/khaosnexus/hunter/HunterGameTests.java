package com.khaoskrew.khaosnexus.hunter;

import com.khaoskrew.khaosnexus.Config;
import com.khaoskrew.khaosnexus.KhaosNexus;
import com.khaoskrew.khaosnexus.bounty.Bounties;
import com.khaoskrew.khaosnexus.gate.GateRank;
import com.khaoskrew.khaosnexus.gate.NexusGateBlock;
import com.khaoskrew.khaosnexus.gate.NexusGateBlockEntity;
import com.khaoskrew.khaosnexus.registry.ModRegistries;

import com.khaoskrew.khaosnexus.raid.RaidService;
import com.khaoskrew.khaosnexus.spire.SpireService;


import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KhaosNexus.MODID)
@PrefixGameTestTemplate(false)
public class HunterGameTests {
    private static final BlockPos GATE = new BlockPos(7, 1, 7);

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 40)
    public static void hunterRankFollowsXp(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        HunterRanks.setXp(player, 0);
        if (HunterRanks.rankOf(player) != GateRank.E) {
            helper.fail("zero XP should be hunter rank E");
        }
        HunterRanks.setXp(player, HunterRanks.threshold(GateRank.D));
        if (HunterRanks.rankOf(player) != GateRank.D) {
            helper.fail("the D threshold should set hunter rank D, was " + HunterRanks.rankOf(player));
        }
        HunterRanks.setXp(player, HunterRanks.threshold(GateRank.S));
        if (HunterRanks.rankOf(player) != GateRank.S) {
            helper.fail("the S threshold should set hunter rank S");
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 40)
    public static void oneClassAtATime(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        if (!ClassService.equip(player, "tank")) {
            helper.fail("tank did not equip");
        }
        AttributeInstance armor = player.getAttribute(HunterClass.TANK.attribute());
        if (armor == null || !armor.hasModifier(HunterClass.MODIFIER_ID)) {
            helper.fail("tank passive is missing");
        }
        HunterRanks.profile(player).swapReady = 0L;
        if (!ClassService.equip(player, "assassin")) {
            helper.fail("assassin did not equip");
        }
        if (armor.hasModifier(HunterClass.MODIFIER_ID)) {
            helper.fail("tank passive stayed on after the swap");
        }
        AttributeInstance speed = player.getAttribute(HunterClass.ASSASSIN.attribute());
        if (speed == null || !speed.hasModifier(HunterClass.MODIFIER_ID)) {
            helper.fail("assassin passive is missing");
        }
        if (ClassService.equipped(player) != HunterClass.ASSASSIN) {
            helper.fail("two classes were equipped");
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 40)
    public static void higherGatesNeedRankOrParty(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        HunterRanks.setXp(player, 0);
        helper.setBlock(GATE, ModRegistries.NEXUS_GATE.get());
        NexusGateBlockEntity gate = helper.getBlockEntity(GATE);
        gate.setRank(GateRank.S);
        helper.useBlock(GATE, player);
        if (gate.isActive()) {
            helper.fail("an E-rank hunter opened an S gate alone");
        }
        helper.setBlock(GATE, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(GATE, ModRegistries.NEXUS_GATE.get());
        gate = helper.getBlockEntity(GATE);
        gate.setRank(GateRank.E);
        helper.useBlock(GATE, player);
        if (!gate.isActive()) {
            helper.fail("an E-rank hunter could not open an E gate alone");
        }
        helper.setBlock(GATE, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(GATE, ModRegistries.NEXUS_GATE.get());
        gate = helper.getBlockEntity(GATE);
        gate.setRank(GateRank.D);
        helper.useBlock(GATE, player);
        if (!gate.isActive()) {
            helper.fail("an E-rank hunter could not open a D gate alone");
        }
        helper.setBlock(GATE, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(GATE, ModRegistries.NEXUS_GATE.get());
        gate = helper.getBlockEntity(GATE);
        gate.setRank(GateRank.C);
        helper.useBlock(GATE, player);
        if (gate.isActive()) {
            helper.fail("an E-rank hunter opened a C gate alone");
        }
        helper.setBlock(GATE, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(GATE, ModRegistries.NEXUS_GATE.get());
        gate = helper.getBlockEntity(GATE);
        gate.setRank(GateRank.S);
        HunterRanks.setXp(player, HunterRanks.threshold(GateRank.S));
        helper.useBlock(GATE, player);
        if (!gate.isActive()) {
            helper.fail("an S-rank hunter could not open an S gate");
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void earlyNaturalGatesStaySoloable(GameTestHelper helper) {
        var random = helper.getLevel().getRandom();
        for (int i = 0; i < 200; i++) {
            GateRank rolled = GateRank.roll(random, GateRank.E);
            helper.assertTrue(rolled == GateRank.E || rolled == GateRank.D, "early natural gates stay E or D, got " + rolled);
        }
        ServerPlayer hunter = helper.makeMockServerPlayerInLevel();
        hunter.setGameMode(GameType.SURVIVAL);
        HunterRanks.setXp(hunter, 0);
        helper.assertTrue(HunterAccess.canOpen(hunter, GateRank.E), "solo E hunter opens an E gate");
        helper.assertTrue(HunterAccess.canOpen(hunter, GateRank.D), "solo E hunter opens a D gate");
        helper.assertFalse(HunterAccess.canOpen(hunter, GateRank.C), "solo E hunter still needs a party for C");
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 40)
    public static void dailyGateBountyPaysTokens(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Bounties.refresh(player);
        int need = Config.BOUNTY_GATES.get();
        for (int i = 0; i < need; i++) {
            Bounties.onGateClear(player);
        }
        if (player.getInventory().countItem(ModRegistries.NEXUS_TOKEN.get()) < Config.BOUNTY_GATE_TOKENS.get()) {
            helper.fail("the gate bounty did not pay Nexus Tokens");
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 80)
    public static void raidBossLeavesPersonalLoot(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        HunterRanks.profile(player).raidWeek = -1L;
        BlockPos pos = helper.absolutePos(GATE);
        player.teleportTo(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        if (!RaidService.start(player, pos)) {
            helper.fail("raid did not start");
        }
        var bosses = helper.getLevel().getEntitiesOfClass(com.khaoskrew.khaosnexus.mob.RiftBoss.class, new AABB(pos).inflate(6.0D));
        if (bosses.isEmpty()) {
            helper.fail("raid boss did not spawn");
        }
        helper.assertTrue(helper.getLevel().getBlockState(pos.offset(5, 1, 0)).is(net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS),
                "raid arena wall");
        var boss = bosses.get(0);
        boss.teleportTo(pos.getX() + 12.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
        com.khaoskrew.khaosnexus.raid.RaidService.contain(boss);
        helper.assertTrue(boss.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D) < 36.0D, "raid boss stays in the arena");
        helper.assertFalse(RaidService.start(player, pos), "a second raid cannot start while the first boss lives");
        boss.hurt(player.damageSources().playerAttack(player), 10000.0F);
        BlockPos origin = player.blockPosition();
        boolean found = false;
        for (BlockPos check : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, 3, 3))) {
            if (helper.getLevel().getBlockState(check).is(ModRegistries.PERSONAL_LOOT.get())) {
                found = true;
            }
        }
        if (!found) {
            helper.fail("the raid did not leave a personal loot chest");
        }
        for (BlockPos check : BlockPos.betweenClosed(origin.offset(-3, -1, -3), origin.offset(3, 3, 3))) {
            if (helper.getLevel().getBlockEntity(check) instanceof com.khaoskrew.khaosnexus.raid.PersonalLootBlockEntity loot) {
                helper.assertTrue(loot.ownedBy(player), "personal loot belongs to the raider");
                helper.assertTrue(!loot.isEmpty(), "personal loot chest holds the reward");
            }
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void personalLootStaysWithOwner(GameTestHelper helper) {
        ServerPlayer owner = helper.makeMockServerPlayerInLevel();
        ServerPlayer other = helper.makeMockServerPlayerInLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlockAndUpdate(pos, ModRegistries.PERSONAL_LOOT.get().defaultBlockState());
        var loot = (com.khaoskrew.khaosnexus.raid.PersonalLootBlockEntity) helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(loot != null, "personal loot chest placed");
        loot.setReward(owner.getUUID(), "minecraft:diamond", 2);
        helper.assertTrue(loot.ownedBy(owner), "owner can claim the chest");
        helper.assertFalse(loot.ownedBy(other), "another hunter cannot claim the chest");
        helper.assertFalse(loot.canTakeItemThroughFace(0, loot.getItem(0), net.minecraft.core.Direction.UP),
                "hoppers cannot pull personal loot");
        helper.useBlock(new BlockPos(3, 1, 3), other);
        helper.assertTrue(other.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 0, "the other hunter gets nothing");
        helper.assertTrue(!loot.isEmpty(), "the reward stays in the chest");

        CompoundTag saved = loot.saveWithFullMetadata(helper.getLevel().registryAccess());
        loot.removeItem(0, 2);
        helper.assertTrue(loot.isEmpty() && loot.alreadyGiven(), "taking the reward empties the chest");
        var reloaded = new com.khaoskrew.khaosnexus.raid.PersonalLootBlockEntity(pos, ModRegistries.PERSONAL_LOOT.get().defaultBlockState());
        reloaded.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertTrue(reloaded.ownedBy(owner) && reloaded.getItem(0).is(net.minecraft.world.item.Items.DIAMOND)
                && reloaded.getItem(0).getCount() == 2, "reload keeps the owner's reward");
        CompoundTag emptied = loot.saveWithFullMetadata(helper.getLevel().registryAccess());
        var emptyReload = new com.khaoskrew.khaosnexus.raid.PersonalLootBlockEntity(pos, ModRegistries.PERSONAL_LOOT.get().defaultBlockState());
        emptyReload.loadWithComponents(emptied, helper.getLevel().registryAccess());
        helper.assertTrue(emptyReload.isEmpty(), "reload after taking loot does not refill the chest");

        loot.setReward(owner.getUUID(), "minecraft:diamond", 2);
        helper.getLevel().destroyBlock(pos, true, owner);
        helper.assertTrue(owner.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) >= 2, "breaking the chest gives the owner the reward");
        helper.assertTrue(other.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 0, "breaking the chest does not pay another hunter");
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 80)
    public static void spireFloorAdvancesOnAClear(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        HunterProfile profile = HunterRanks.profile(player);
        SpireService.migrate(profile);
        profile.spireFloor = 1;
        profile.endgame.putInt(SpireService.LEVEL_KEY, SpireService.levels());
        BlockPos pos = helper.absolutePos(new BlockPos(0, 4, 0));
        player.teleportTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        var boss = SpireService.generate(helper.getLevel(), 1, SpireService.levels(), 1);
        if (boss == null) {
            helper.fail("level guardian did not spawn");
        }
        player.teleportTo(boss.getX(), boss.getY(), boss.getZ() + 2);
        boss.hurt(player.damageSources().playerAttack(player), 1.0E7F);
        if (boss.isAlive()) {
            boss.hurt(player.damageSources().playerAttack(player), 1.0E7F);
        }
        if (profile.spireFloor < 2 || profile.spireBest < 1) {
            helper.fail("clearing the last level of floor 1 did not open floor 2");
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 400)
    public static void clearingAGateGrantsHunterXp(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        HunterRanks.setXp(player, 0);
        helper.setBlock(GATE, ModRegistries.NEXUS_GATE.get());
        NexusGateBlockEntity gate = helper.getBlockEntity(GATE);
        gate.setRank(GateRank.E);
        helper.useBlock(GATE, player);
        helper.succeedWhen(() -> {
            BlockPos absolute = helper.absolutePos(GATE);
            if (!helper.getLevel().getBlockState(absolute).getValue(NexusGateBlock.CLOSED)) {
                NexusGateBlockEntity live = helper.getBlockEntity(GATE);
                if (live.isActive()) {
                    helper.killAllEntitiesOfClass(Mob.class);
                }
                throw new GameTestAssertException("waiting for the gate to close");
            }
            if (HunterRanks.profile(player).xp <= 0) {
                helper.fail("clearing the gate did not grant hunter XP");
            }
            if (HunterRanks.profile(player).gatesCleared < 1) {
                helper.fail("the clear was not counted");
            }
        });
    }
}
