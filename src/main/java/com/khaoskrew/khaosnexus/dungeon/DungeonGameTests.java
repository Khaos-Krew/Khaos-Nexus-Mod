package com.khaoskrew.khaosnexus.dungeon;

import com.khaoskrew.khaosnexus.KhaosNexus;
import com.khaoskrew.khaosnexus.gate.GateRank;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KhaosNexus.MODID)
@PrefixGameTestTemplate(false)
public class DungeonGameTests {
    /** A finished instance is wiped (blocks and mobs) and its region is handed to the next dungeon. */
    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 2400)
    public static void finishedInstanceIsWipedAndReused(GameTestHelper helper) {
        // The game test server only loads the preset's levels, so fall back to the test level; the instance
        // bookkeeping is the same in any level.
        ServerLevel found = DungeonService.level(helper.getLevel().getServer());
        ServerLevel dungeon = found != null ? found : helper.getLevel();
        DungeonInstances instances = DungeonInstances.get(dungeon);
        DungeonInstances.Lease lease = DungeonService.allocate(dungeon);
        DungeonService.Layout layout = DungeonService.build(dungeon, GateRank.E, lease.origin(), dungeon.getRandom());
        if (layout == null) {
            helper.fail("E dungeon failed to build");
            return;
        }
        DungeonService.populate(dungeon, GateRank.E, layout, dungeon.getRandom(), lease);
        AABB area = AABB.of(layout.box());
        if (dungeon.getEntitiesOfClass(Mob.class, area).isEmpty()) {
            helper.fail("dungeon spawned no mobs");
        }
        DungeonService.release(dungeon, lease, layout.box());
        if (instances.isLive(lease.slot(), lease.gen())) {
            helper.fail("released lease still live");
        }
        BlockPos probe = layout.spawn().below();
        helper.succeedWhen(() -> {
            if (!instances.isFree(lease.slot())) {
                instances.tick(dungeon);
                helper.assertTrue(false, "wiping");
            }
            helper.assertTrue(dungeon.getBlockState(probe).isAir(), "entrance floor survived the wipe");
            helper.assertTrue(dungeon.getEntitiesOfClass(Mob.class, area.inflate(16.0D)).isEmpty(), "old mobs survived the wipe");
            DungeonInstances.Lease again = DungeonService.allocate(dungeon);
            DungeonService.release(dungeon, again, layout.box());
            // The lowest free slot is handed out first, so a wiped region is reused before a new one is opened.
            helper.assertTrue(again.slot() <= lease.slot(), "freed slot was not reused");
        });
    }

    /** Themes load from data, Create's theme stays out without Create, and a themed build is reskinned. */
    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 2400)
    public static void themesLoadPickAndReskin(GameTestHelper helper) {
        var ids = DungeonThemes.all().stream().map(t -> t.id().getPath()).toList();
        helper.assertTrue(ids.contains("rift_bastion") && ids.contains("frostbound_crypt") && ids.contains("overgrown_ruin"), "themes missing: " + ids);
        DungeonThemes.Theme subway = DungeonThemes.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "create_subway"));
        helper.assertTrue(subway == null || !subway.available(), "Create theme offered without Create");
        DungeonThemes.Theme forge = DungeonThemes.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "wroughtnaut_forge"));
        helper.assertTrue(forge == null || !forge.available(), "Wroughtnaut theme offered without Mowzie's Mobs");
        DungeonThemes.Theme frostmaw = DungeonThemes.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "frostmaw_den"));
        helper.assertTrue(frostmaw == null || !frostmaw.available(), "Frostmaw theme offered without Mowzie's Mobs");
        ServerLevel level = helper.getLevel();
        for (int i = 0; i < 40; i++) {
            var picked = DungeonThemes.pick(level, helper.absolutePos(BlockPos.ZERO), GateRank.C, level.getRandom());
            helper.assertTrue(!picked.getPath().equals("create_subway"), "rolled the Create theme");
        }
        ServerLevel found = DungeonService.level(level.getServer());
        ServerLevel dungeon = found != null ? found : level;
        DungeonInstances.Lease lease = DungeonService.allocate(dungeon);
        var frost = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "frostbound_crypt");
        DungeonService.Layout layout = DungeonService.build(dungeon, GateRank.E, lease.origin(), dungeon.getRandom(), frost);
        helper.assertTrue(layout != null && layout.boss() != null, "frostbound build failed");
        int ice = 0;
        int old = 0;
        for (BlockPos p : BlockPos.betweenClosed(layout.box().minX(), layout.box().minY(), layout.box().minZ(),
                layout.box().maxX(), layout.box().maxY(), layout.box().maxZ())) {
            var b = dungeon.getBlockState(p);
            if (b.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)) ice++;
            if (b.is(net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE_BRICKS)) old++;
        }
        DungeonService.release(dungeon, lease, layout.box());
        helper.assertTrue(ice > 50 && old == 0, "palette not applied: ice=" + ice + " blackstone=" + old);
        DungeonInstances.Lease later = DungeonService.allocate(dungeon);
        var bastion = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "rift_bastion");
        DungeonService.Layout branched = DungeonService.build(dungeon, GateRank.C, later.origin(), dungeon.getRandom(), bastion);
        helper.assertTrue(branched != null && branched.boss() != null && branched.spawn() != null, "C-rank branching build failed");
        helper.assertTrue(branched.pieces() >= DungeonService.minPieces(GateRank.C), "C-rank dungeon too small: " + branched.pieces());
        DungeonService.release(dungeon, later, branched.box());
        helper.succeed();
    }

    /** E and D layouts must have floors, a walkable path to the boss, and a leave that returns to the overworld. */
    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform", timeoutTicks = 2400)
    public static void earlyDungeonsAreWalkableAndReturnHome(GameTestHelper helper) {
        ServerLevel found = DungeonService.level(helper.getLevel().getServer());
        ServerLevel dungeon = found != null ? found : helper.getLevel();
        var themes = java.util.List.of(
                "rift_bastion", "frostbound_crypt", "overgrown_ruin", "sunken_temple",
                "void_sanctum", "sculk_hollow", "corrupted_cathedral", "crystal_cavern");
        int chests = 0;
        for (GateRank rank : new GateRank[] {GateRank.E, GateRank.D}) {
            for (String theme : themes) {
                DungeonInstances.Lease lease = DungeonService.allocate(dungeon);
                var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, theme);
                DungeonService.Layout layout = DungeonService.build(dungeon, rank, lease.origin(), dungeon.getRandom(), id);
                helper.assertTrue(layout != null && layout.spawn() != null && layout.boss() != null,
                        rank + " " + theme + " failed to build a spawn and boss");
                helper.assertTrue(solidFloor(dungeon, layout.spawn()), rank + " " + theme + " spawn has no floor");
                helper.assertTrue(solidFloor(dungeon, layout.boss()), rank + " " + theme + " boss room has no floor");
                helper.assertTrue(reachable(dungeon, layout.spawn(), layout.boss()),
                        rank + " " + theme + " boss room cannot be reached from the entrance");
                chests += layout.loot().size();
                for (BlockPos loot : layout.loot()) {
                    helper.assertTrue(reachable(dungeon, layout.spawn(), loot) || reachable(dungeon, layout.spawn(), loot.above()),
                            rank + " " + theme + " loot room cannot be reached");
                }
                DungeonService.release(dungeon, lease, layout.box());
            }
        }
        helper.assertTrue(chests > 0, "early dungeons placed no loot chests");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos gate = helper.absolutePos(new BlockPos(7, 1, 7));
        DungeonInstances.Lease lease = DungeonService.allocate(dungeon);
        DungeonService.Layout layout = DungeonService.build(dungeon, GateRank.E, lease.origin(), dungeon.getRandom(),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "rift_bastion"));
        helper.assertTrue(layout != null, "leave test dungeon failed to build");
        net.minecraft.nbt.CompoundTag back = new net.minecraft.nbt.CompoundTag();
        back.putString("Dim", "minecraft:overworld");
        back.putLong("Pos", gate.asLong());
        player.getPersistentData().put(DungeonService.RETURN, back);
        player.teleportTo(layout.spawn().getX() + 0.5D, layout.spawn().getY(), layout.spawn().getZ() + 0.5D);
        helper.assertTrue(DungeonService.sendBack(player), "leave found a return point");
        helper.assertTrue(player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD,
                "leaving a dungeon returns the hunter to the overworld");
        helper.assertTrue(player.blockPosition().closerThan(gate, 8.0D), "leave returns the hunter to the gate");
        DungeonService.release(dungeon, lease, layout.box());
        helper.succeed();
    }

    private static boolean solidFloor(ServerLevel level, BlockPos feet) {
        return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                || level.getBlockState(feet).isFaceSturdy(level, feet, net.minecraft.core.Direction.UP);
    }

    private static boolean reachable(ServerLevel level, BlockPos start, BlockPos goal) {
        java.util.ArrayDeque<BlockPos> queue = new java.util.ArrayDeque<>();
        java.util.HashSet<BlockPos> seen = new java.util.HashSet<>();
        queue.add(start);
        seen.add(start);
        int steps = 0;
        while (!queue.isEmpty() && steps++ < 20000) {
            BlockPos at = queue.removeFirst();
            if (at.closerThan(goal, 2.5D)) {
                return true;
            }
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos next = at.relative(dir).above(dy);
                    if (!seen.add(next) || !walkable(level, next)) {
                        continue;
                    }
                    queue.add(next);
                }
            }
        }
        return false;
    }

    private static boolean walkable(ServerLevel level, BlockPos feet) {
        var below = level.getBlockState(feet.below());
        var here = level.getBlockState(feet);
        var head = level.getBlockState(feet.above());
        boolean floor = sturdy(level, feet.below(), below) || sturdy(level, feet, here) || step(here)
                || !below.getCollisionShape(level, feet.below()).isEmpty();
        return floor && passable(level, feet, here) && passable(level, feet.above(), head);
    }

    private static boolean sturdy(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        return state.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP);
    }

    private static boolean step(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(net.minecraft.world.level.block.Blocks.SNOW)
                || state.is(net.minecraft.tags.BlockTags.WOOL_CARPETS)
                || state.is(net.minecraft.world.level.block.Blocks.MOSS_CARPET);
    }

    private static boolean passable(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        return state.getCollisionShape(level, pos).isEmpty() || step(state)
                || state.is(net.minecraft.world.level.block.Blocks.SOUL_LANTERN)
                || state.is(net.minecraft.world.level.block.Blocks.LANTERN)
                || state.is(net.minecraft.tags.BlockTags.CANDLES)
                || state.is(net.minecraft.world.level.block.Blocks.SNOW);
    }
}
