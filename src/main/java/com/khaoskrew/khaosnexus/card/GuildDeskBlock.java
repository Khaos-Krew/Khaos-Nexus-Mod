package com.khaoskrew.khaosnexus.card;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Guild Desk: job site for Guild Clerks, and a Nexus Token shop for early hunters. */
public class GuildDeskBlock extends Block {
    public static final MapCodec<GuildDeskBlock> CODEC = simpleCodec(GuildDeskBlock::new);

    public GuildDeskBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<GuildDeskBlock> codec() {
        return CODEC;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        open(level, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        open(level, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void open(Level level, Player player) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            GuildDeskShop.open(serverPlayer);
        }
    }
}
