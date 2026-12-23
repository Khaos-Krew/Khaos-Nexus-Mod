package com.khaoskrew.khaosnexus.raid;

import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.khaoskrew.khaosnexus.registry.ModRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Personal raid chest: only the owner can open it, and each hunter gets their own loot. */
public class PersonalLootBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    private static final int[] NO_SLOTS = new int[0];
    @Nullable
    private UUID owner;
    private String itemId = "minecraft:diamond";
    private int count = 1;
    private boolean given;
    private final NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

    public PersonalLootBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.PERSONAL_LOOT_ENTITY.get(), pos, state);
    }

    public void setReward(UUID owner, String itemId, int count) {
        this.owner = owner;
        this.itemId = itemId;
        this.count = count;
        this.given = false;
        this.items.clear();
        Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(itemId)).orElse(Items.DIAMOND);
        this.items.set(0, new ItemStack(item, Math.max(1, count)));
        this.setChanged();
    }

    public boolean ownedBy(Player player) {
        return this.owner != null && this.owner.equals(player.getUUID());
    }

    public boolean alreadyGiven() {
        return this.given;
    }

    public void give(Player player) {
        unpack(player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
    }

    /** Hands remaining loot to the owner so a break, explosion, or close cannot delete it. */
    public void unpack(@Nullable ServerPlayer preferred) {
        if (isEmpty()) {
            this.given = true;
            this.setChanged();
            return;
        }
        ServerPlayer ownerPlayer = preferred != null && ownedBy(preferred) ? preferred : findOwner();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack give = stack.copy();
            items.set(i, ItemStack.EMPTY);
            if (ownerPlayer != null) {
                if (!ownerPlayer.getInventory().add(give)) {
                    ownerPlayer.drop(give, false);
                }
            } else if (this.level != null) {
                net.minecraft.world.level.block.Block.popResource(this.level, this.worldPosition, give);
            }
        }
        this.given = true;
        this.setChanged();
    }

    @Nullable
    private ServerPlayer findOwner() {
        if (this.owner == null || this.level == null || this.level.getServer() == null) {
            return null;
        }
        return this.level.getServer().getPlayerList().getPlayer(this.owner);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.khaosnexus.personal_loot");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            this.given = true;
            this.setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return ownedBy(player) && Container.stillValidBlockEntity(this, player);
    }

    @Override
    public boolean canTakeItem(Container target, int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return NO_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return false;
    }

    @Override
    public void clearContent() {
        items.clear();
        this.setChanged();
    }

    @Override
    public void stopOpen(Player player) {
        if (isEmpty() && this.level != null && !this.level.isClientSide) {
            this.level.removeBlock(this.worldPosition, false);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.owner != null) {
            tag.putString("Owner", this.owner.toString());
        }
        tag.putString("Item", this.itemId);
        tag.putInt("Count", this.count);
        tag.putBoolean("Given", this.given);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Owner")) {
            try {
                this.owner = UUID.fromString(tag.getString("Owner"));
            } catch (IllegalArgumentException ignored) {
                this.owner = null;
            }
        }
        this.itemId = tag.getString("Item");
        this.count = tag.getInt("Count");
        this.given = tag.getBoolean("Given");
        this.items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        // Older chests stored only the reward id. Never refill a chest the owner already emptied.
        if (isEmpty() && !given && !tag.contains("Items") && itemId != null && !itemId.isEmpty()) {
            Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(itemId)).orElse(Items.DIAMOND);
            items.set(0, new ItemStack(item, Math.max(1, count)));
        }
    }
}
