package com.khaoskrew.khaosnexus.card;

import com.khaoskrew.khaosnexus.forge.HunterForge;
import com.khaoskrew.khaosnexus.registry.ModRegistries;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Guild Desk: job site for Guild Clerks, and a small Nexus Token shop for early hunters. */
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown()) {
            return buy(serverPlayer, 6, new ItemStack(HunterForge.RIFT_CORE.get()), "khaosnexus.guild.bought_core");
        }
        return buy(serverPlayer, 3, new ItemStack(HunterForge.RIFT_ESSENCE.get(), 2), "khaosnexus.guild.bought_essence");
    }

    private static InteractionResult buy(ServerPlayer player, int cost, ItemStack goods, String okKey) {
        int have = player.getInventory().countItem(ModRegistries.NEXUS_TOKEN.get());
        if (have < cost) {
            player.displayClientMessage(Component.translatable("khaosnexus.guild.shop", cost, goods.getHoverName()), false);
            player.displayClientMessage(Component.translatable("khaosnexus.guild.shop_help"), false);
            return InteractionResult.FAIL;
        }
        int left = cost;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModRegistries.NEXUS_TOKEN.get())) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
        if (!player.getInventory().add(goods.copy())) {
            player.drop(goods.copy(), false);
        }
        player.displayClientMessage(Component.translatable(okKey), false);
        return InteractionResult.CONSUME;
    }
}
