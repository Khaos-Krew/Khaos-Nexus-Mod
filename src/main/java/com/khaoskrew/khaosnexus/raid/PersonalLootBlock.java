package com.khaoskrew.khaosnexus.raid;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class PersonalLootBlock extends BaseEntityBlock {
    public static final MapCodec<PersonalLootBlock> CODEC = simpleCodec(PersonalLootBlock::new);

    public PersonalLootBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<PersonalLootBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PersonalLootBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return open(level, pos, player) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.FAIL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return open(level, pos, player) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.FAIL;
    }

    private static boolean open(Level level, BlockPos pos, Player player) {
        if (level.isClientSide) {
            return true;
        }
        if (!(level.getBlockEntity(pos) instanceof PersonalLootBlockEntity loot)) {
            return false;
        }
        if (!loot.ownedBy(player)) {
            player.displayClientMessage(Component.translatable("khaosnexus.raid.not_yours"), false);
            return false;
        }
        player.openMenu(loot);
        return true;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PersonalLootBlockEntity loot) {
            loot.unpack(player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PersonalLootBlockEntity loot) {
            loot.unpack(null);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
