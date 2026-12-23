package com.khaoskrew.khaosnexus.card;

import com.khaoskrew.khaosnexus.Config;
import com.khaoskrew.khaosnexus.KhaosNexus;
import com.khaoskrew.khaosnexus.hunter.HunterProfile;
import com.khaoskrew.khaosnexus.hunter.ModAttachments;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(KhaosNexus.MODID)
@PrefixGameTestTemplate(false)
public class CardGameTests {
    @SuppressWarnings("removal")
    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void cardUnlocksAndSticks(GameTestHelper helper) {
        boolean required = Config.HUNTER_CARD_REQUIRED.get();
        boolean starter = Config.STARTER_CARD.get();
        try {
            Config.HUNTER_CARD_REQUIRED.set(true);
            Config.STARTER_CARD.set(false);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            helper.assertFalse(HunterCard.isUnlocked(player), "a new player starts locked");
            ItemStack card = new ItemStack(HunterCard.CARD.get());
            HunterCardItem.bind(card, player);
            helper.assertTrue(player.getUUID().equals(HunterCardItem.owner(card)), "card binds to its holder");
            HunterCard.unlock(player);
            helper.assertTrue(HunterCard.isUnlocked(player), "card unlocks the hunter UI");
            card.setCount(0);
            helper.assertTrue(HunterCard.isUnlocked(player), "losing the card keeps the unlock");
            HunterProfile old = new HunterProfile();
            CompoundTag legacy = new CompoundTag();
            legacy.putInt("Xp", 50);
            old.deserializeNBT(player.registryAccess(), legacy);
            helper.assertTrue(old.cardUnlocked, "existing hunter progress unlocks automatically");
            player.getData(ModAttachments.HUNTER).cardUnlocked = false;
            Config.HUNTER_CARD_REQUIRED.set(false);
            helper.assertTrue(HunterCard.isUnlocked(player), "config off removes the card requirement");
        } finally {
            Config.HUNTER_CARD_REQUIRED.set(required);
            Config.STARTER_CARD.set(starter);
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void starterCardOnce(GameTestHelper helper) {
        boolean required = Config.HUNTER_CARD_REQUIRED.get();
        boolean starter = Config.STARTER_CARD.get();
        try {
            Config.HUNTER_CARD_REQUIRED.set(true);
            Config.STARTER_CARD.set(true);
            ServerPlayer player = helper.makeMockServerPlayerInLevel(); // joining runs the login handler
            HunterCard.welcome(player);
            helper.assertTrue(player.getInventory().countItem(HunterCard.CARD.get()) == 1, "first join gives one card");
            helper.assertTrue(HunterCard.isUnlocked(player), "starter card unlocks the hunter UI immediately");
            HunterCard.welcome(player);
            helper.assertTrue(player.getInventory().countItem(HunterCard.CARD.get()) == 1, "second join gives nothing");
            for (var id : HunterCard.RECIPES) {
                helper.assertTrue(player.getRecipeBook().contains(id), "recipe unlocked: " + id);
                helper.assertTrue(player.server.getRecipeManager().byKey(id).isPresent(), "recipe exists: " + id);
            }
            Config.STARTER_CARD.set(false);
            ServerPlayer other = helper.makeMockServerPlayerInLevel();
            HunterCard.welcome(other);
            helper.assertTrue(other.getInventory().countItem(HunterCard.CARD.get()) == 0, "config off: no starter card");
        } finally {
            Config.HUNTER_CARD_REQUIRED.set(required);
            Config.STARTER_CARD.set(starter);
        }
        helper.succeed();
    }

    @SuppressWarnings("removal")
    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void guildButtonsAreSafePlayerCommands(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        var dispatcher = player.server.getCommands().getDispatcher();
        var source = player.createCommandSourceStack().withPermission(0);
        for (var e : GuildActions.COMMANDS.entrySet()) {
            String cmd = e.getValue();
            helper.assertFalse(cmd.contains(" set") || cmd.contains("newseason") || cmd.contains(" reset"), "no admin/reset commands: " + cmd);
            var parse = dispatcher.parse(cmd, source);
            helper.assertFalse(parse.getReader().canRead(), "registered and usable at permission 0: " + cmd);
            helper.assertTrue(parse.getContext().getCommand() != null, "runnable as typed: " + cmd);
        }
        boolean required = Config.HUNTER_CARD_REQUIRED.get();
        try {
            Config.HUNTER_CARD_REQUIRED.set(true);
            helper.assertFalse(GuildActions.run(player, "../op"), "unknown ids are ignored");
            player.getData(ModAttachments.HUNTER).cardUnlocked = false;
            helper.assertFalse(GuildActions.run(player, "bounty"), "a locked card cannot use the Guild tab");
            HunterCard.unlock(player);
            helper.assertTrue(GuildActions.run(player, "bounty"), "an unlocked hunter can");
        } finally {
            Config.HUNTER_CARD_REQUIRED.set(required);
        }
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void guildDeskSpendsTokens(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.setBlock(new net.minecraft.core.BlockPos(3, 1, 3), HunterCard.GUILD_DESK.get());
        player.getInventory().add(new net.minecraft.world.item.ItemStack(com.khaoskrew.khaosnexus.registry.ModRegistries.NEXUS_TOKEN.get(), 3));
        helper.useBlock(new net.minecraft.core.BlockPos(3, 1, 3), player);
        helper.assertTrue(player.getInventory().countItem(com.khaoskrew.khaosnexus.forge.HunterForge.RIFT_ESSENCE.get()) >= 2, "desk sold essence for tokens");
        helper.assertTrue(player.getInventory().countItem(com.khaoskrew.khaosnexus.registry.ModRegistries.NEXUS_TOKEN.get()) == 0, "tokens were spent");
        helper.succeed();
    }

    @GameTest(templateNamespace = KhaosNexus.MODID, template = "gate_platform")
    public static void earlyThemePoolsExist(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL);
        for (String theme : new String[] {"rift_bastion", "frostbound_crypt", "overgrown_ruin", "scorched_forge", "sunken_temple", "void_sanctum", "sculk_hollow", "corrupted_cathedral", "crystal_cavern", "frostmaw_den", "create_subway", "wroughtnaut_forge"}) {
            var linear = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "dungeon/" + theme + "/linear/start");
            var branching = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KhaosNexus.MODID, "dungeon/" + theme + "/branching/start");
            helper.assertTrue(registry.containsKey(linear), "missing linear start pool for " + theme);
            helper.assertTrue(registry.containsKey(branching), "missing branching start pool for " + theme);
        }
        helper.succeed();
    }
}
