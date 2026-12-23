package com.khaoskrew.khaosnexus.card;

import com.khaoskrew.khaosnexus.forge.HunterForge;
import com.khaoskrew.khaosnexus.registry.ModRegistries;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * Guild Desk shop. Uses the vanilla merchant screen so Java and Bedrock players can buy the same early goods.
 * Prices stay at or below the first gate bounty (4 tokens).
 */
public final class GuildDeskShop implements Merchant {
    public static final int ESSENCE_COST = 2;
    public static final int COMPASS_COST = 3;
    public static final int CARD_COST = 3;

    private Player tradingPlayer;
    private final MerchantOffers offers = stock();

    public static MerchantOffers stock() {
        MerchantOffers offers = new MerchantOffers();
        offers.add(offer(ESSENCE_COST, new ItemStack(HunterForge.RIFT_ESSENCE.get(), 2)));
        offers.add(offer(COMPASS_COST, new ItemStack(HunterCard.FAINT_GATE_COMPASS.get())));
        offers.add(offer(CARD_COST, new ItemStack(HunterCard.CARD.get())));
        return offers;
    }

    static MerchantOffer offer(int cost, ItemStack result) {
        return new MerchantOffer(new ItemCost(ModRegistries.NEXUS_TOKEN.get(), cost), result, 64, 1, 0.0F);
    }

    public static void open(ServerPlayer player) {
        GuildDeskShop shop = new GuildDeskShop();
        shop.setTradingPlayer(player);
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new MerchantMenu(id, inv, shop),
                Component.translatable("khaosnexus.guild.shop_title")));
        if (player.containerMenu instanceof MerchantMenu menu) {
            player.sendMerchantOffers(menu.containerId, shop.getOffers(), 1, 0, false, false);
        }
        player.displayClientMessage(Component.translatable("khaosnexus.guild.shop_help"), true);
        com.khaoskrew.khaosnexus.compat.ProgressHooks.guildDesk(player);
    }

    /** Direct purchase used by tests and as a fallback if the trade screen cannot open. */
    public static boolean buy(ServerPlayer player, ItemStack goods, int cost) {
        if (player.getInventory().countItem(ModRegistries.NEXUS_TOKEN.get()) < cost) {
            player.displayClientMessage(Component.translatable("khaosnexus.guild.need_tokens", cost, goods.getHoverName()), false);
            return false;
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
        ItemStack given = goods.copy();
        if (given.is(HunterCard.CARD.get())) {
            HunterCardItem.bind(given, player);
        }
        if (!player.getInventory().add(given)) {
            player.drop(given, false);
        }
        player.displayClientMessage(Component.translatable("khaosnexus.guild.bought", cost, goods.getHoverName()), false);
        return true;
    }

    @Override
    public void setTradingPlayer(Player player) {
        this.tradingPlayer = player;
    }

    @Override
    public Player getTradingPlayer() {
        return this.tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        return this.offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        if (this.tradingPlayer instanceof ServerPlayer player) {
            ItemStack result = offer.getResult();
            if (result.is(HunterCard.CARD.get())) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.is(HunterCard.CARD.get()) && HunterCardItem.owner(stack) == null) {
                        HunterCardItem.bind(stack, player);
                    }
                }
                HunterCard.unlock(player);
            }
        }
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return this.tradingPlayer != null && this.tradingPlayer.level().isClientSide;
    }
}
