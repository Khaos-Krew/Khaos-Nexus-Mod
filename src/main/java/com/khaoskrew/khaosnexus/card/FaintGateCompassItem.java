package com.khaoskrew.khaosnexus.card;

import java.util.List;
import java.util.Optional;

import com.khaoskrew.khaosnexus.gate.NexusGateBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Early shop compass: points at the nearest loaded Nexus Gate within a short range. */
public class FaintGateCompassItem extends CompassItem {
    public static final int RANGE = 96;

    public FaintGateCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }
        NexusGateBlockEntity gate = nearest(serverLevel, server.blockPosition(), RANGE);
        if (gate == null) {
            stack.remove(DataComponents.LODESTONE_TRACKER);
            server.displayClientMessage(Component.translatable("khaosnexus.compass.none", RANGE), true);
            return InteractionResultHolder.fail(stack);
        }
        BlockPos at = gate.getBlockPos();
        stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(serverLevel.dimension(), at)), false));
        Vec3 dir = Vec3.atCenterOf(at).subtract(server.getEyePosition());
        int dist = Math.max(1, (int) Math.round(dir.length()));
        server.displayClientMessage(Component.translatable("khaosnexus.compass.found", dist, compass(dir)), true);
        return InteractionResultHolder.consume(stack);
    }

    public static NexusGateBlockEntity nearest(ServerLevel level, BlockPos from, int range) {
        NexusGateBlockEntity best = null;
        double bestD = Double.MAX_VALUE;
        int chunks = (range >> 4) + 1;
        int cx = from.getX() >> 4;
        int cz = from.getZ() >> 4;
        for (int x = cx - chunks; x <= cx + chunks; x++) {
            for (int z = cz - chunks; z <= cz + chunks; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof NexusGateBlockEntity gate) {
                        double d = gate.getBlockPos().distSqr(from);
                        if (d <= (double) range * range && d < bestD) {
                            bestD = d;
                            best = gate;
                        }
                    }
                }
            }
        }
        return best;
    }

    static String compass(Vec3 d) {
        String[] n = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        double a = Math.toDegrees(Math.atan2(-d.x, d.z));
        return n[(int) Math.floorMod(Math.round(a / 45.0D), 8)];
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.khaosnexus.faint_gate_compass.desc").withStyle(ChatFormatting.GRAY));
    }
}
