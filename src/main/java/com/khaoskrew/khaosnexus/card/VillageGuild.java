package com.khaoskrew.khaosnexus.card;

import com.khaoskrew.khaosnexus.KhaosNexus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Guild Clerks never appear in vanilla villages because those villages have no Guild Desk.
 * When a hunter walks into a village, place a desk if needed and staff it with a clerk.
 */
@EventBusSubscriber(modid = KhaosNexus.MODID)
public final class VillageGuild {
    private VillageGuild() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) {
            return;
        }
        ensureNear(level, player.blockPosition());
    }

    public static boolean ensureNear(ServerLevel level, BlockPos around) {
        BlockPos meeting = level.getPoiManager().findClosest(
                holder -> holder.is(PoiTypes.MEETING), around, 64, PoiManager.Occupancy.ANY).orElse(null);
        if (meeting == null) {
            return false;
        }
        AABB village = new AABB(meeting).inflate(48.0D);
        if (!level.getEntitiesOfClass(Villager.class, village, v -> v.getVillagerData().getProfession() == HunterCard.GUILD_CLERK.get()).isEmpty()) {
            return true;
        }
        BlockPos desk = findDesk(level, meeting);
        if (desk == null) {
            desk = placeDesk(level, meeting);
        }
        if (desk == null) {
            return false;
        }
        Villager clerk = level.getEntitiesOfClass(Villager.class, village,
                v -> v.getVillagerData().getProfession() == VillagerProfession.NONE).stream().findFirst().orElse(null);
        if (clerk == null) {
            clerk = EntityType.VILLAGER.create(level);
            if (clerk == null) {
                return false;
            }
            clerk.moveTo(desk.getX() + 0.5D, desk.getY(), desk.getZ() + 1.5D, 0.0F, 0.0F);
            level.addFreshEntity(clerk);
        }
        clerk.setVillagerData(clerk.getVillagerData().setProfession(HunterCard.GUILD_CLERK.get()).setLevel(1));
        clerk.refreshBrain(level);
        return true;
    }

    private static BlockPos findDesk(ServerLevel level, BlockPos meeting) {
        for (BlockPos pos : BlockPos.betweenClosed(meeting.offset(-24, -4, -24), meeting.offset(24, 4, 24))) {
            if (level.getBlockState(pos).is(HunterCard.GUILD_DESK.get())) {
                return pos.immutable();
            }
        }
        return null;
    }

    private static BlockPos placeDesk(ServerLevel level, BlockPos meeting) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos stand = meeting.relative(dir, 3);
            BlockPos ground = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, stand).below();
            BlockPos desk = ground.above();
            if (level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)
                    && level.getBlockState(desk).isAir()
                    && level.getBlockState(desk.above()).isAir()
                    && !level.getBlockState(ground).is(Blocks.WATER)) {
                level.setBlockAndUpdate(desk, HunterCard.GUILD_DESK.get().defaultBlockState());
                return desk;
            }
        }
        return null;
    }
}
