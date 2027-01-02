package com.soulworld.douluo.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.datafixers.util.Pair;
import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.cultivation.StatCalculator;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.entity.beast.SpiritBeastEntity;
import com.soulworld.douluo.item.SoulBoneItem;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import com.soulworld.douluo.worldgen.SpiritBeastForestZone;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = SoulWorldMod.MOD_ID)
public final class SoulWorldCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("soulworld")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("awaken")
                        .then(Commands.argument("soul", StringArgumentType.word())
                                .executes(ctx -> awaken(ctx.getSource(), StringArgumentType.getString(ctx, "soul"), 10))
                                .then(Commands.argument("innate", IntegerArgumentType.integer(1, 10))
                                        .executes(ctx -> awaken(ctx.getSource(), StringArgumentType.getString(ctx, "soul"),
                                                IntegerArgumentType.getInteger(ctx, "innate"))))))
                .then(Commands.literal("setlevel")
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 100))
                                .executes(ctx -> setLevel(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "level")))))
                .then(Commands.literal("addring")
                        .then(Commands.argument("years", IntegerArgumentType.integer(10, 1_500_000))
                                .executes(ctx -> addRing(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "years"), "mandala_snake"))
                                .then(Commands.argument("beast", StringArgumentType.word())
                                        .executes(ctx -> addRing(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "years"),
                                                StringArgumentType.getString(ctx, "beast"))))))
                .then(Commands.literal("givebone")
                        .then(Commands.argument("slot", StringArgumentType.word())
                                .then(Commands.argument("years", IntegerArgumentType.integer(100, 1_000_000))
                                        .executes(ctx -> giveBone(ctx.getSource(), StringArgumentType.getString(ctx, "slot"),
                                                IntegerArgumentType.getInteger(ctx, "years"))))))
                .then(Commands.literal("summonbeast")
                        .then(Commands.argument("beast", StringArgumentType.word())
                                .then(Commands.argument("years", IntegerArgumentType.integer(10, 1_500_000))
                                        .executes(ctx -> summonBeast(ctx.getSource(), StringArgumentType.getString(ctx, "beast"),
                                                IntegerArgumentType.getInteger(ctx, "years"))))))
                .then(Commands.literal("locateforest")
                        .then(Commands.argument("zone", StringArgumentType.word())
                                .executes(ctx -> locateForest(ctx.getSource(), StringArgumentType.getString(ctx, "zone")))))
                .then(Commands.literal("exitspiritsea")
                        .executes(ctx -> exitSpiritSea(ctx.getSource())))
                .then(Commands.literal("meditate")
                        .executes(ctx -> toggleMeditate(ctx.getSource())))
                .then(Commands.literal("domain")
                        .then(Commands.literal("unlock")
                                .executes(ctx -> setDeathGodDomain(ctx.getSource(), true))
                                .then(Commands.literal("death_god")
                                        .executes(ctx -> setDeathGodDomain(ctx.getSource(), true))))
                        .then(Commands.literal("revoke")
                                .executes(ctx -> setDeathGodDomain(ctx.getSource(), false))
                                .then(Commands.literal("death_god")
                                        .executes(ctx -> setDeathGodDomain(ctx.getSource(), false))))
                        .then(Commands.literal("status")
                                .executes(ctx -> statusDeathGodDomain(ctx.getSource()))))
        );
    }

    private static int awaken(CommandSourceStack src, String soulName, int innate) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        MartialSoulType type = MartialSoulType.byId(soulName);
        if (type == null) {
            src.sendFailure(Component.literal("Unknown soul: " + soulName + " (haotian_hammer, blue_silver_grass, white_tiger, seven_kill_sword)"));
            return 0;
        }
        CultivationManager.awaken(player, type, innate, false);
        return 1;
    }

    private static int setLevel(CommandSourceStack src, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        PlayerSoulData data = SoulDataHelper.get(player);
        data.setLevel(level);
        StatCalculator.applyPlayerStats(player);
        data.setSpiritPower(data.getMaxSpiritPower());
        data.setMentalPower(data.getMaxMentalPower());
        SoulDataHelper.sync(player);
        src.sendSuccess(() -> Component.literal("Set Soul Rank to Lv." + level), true);
        return 1;
    }

    private static int addRing(CommandSourceStack src, int years, String beastStr) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        PlayerSoulData data = SoulDataHelper.get(player);
        int soulIdx = Math.max(0, data.getActiveSoulIndex());
        com.soulworld.douluo.core.model.BeastAffinity affinity = com.soulworld.douluo.core.model.BeastAffinity.fromBeastId(beastStr);
        String beastName = Component.translatable(affinity.beastTranslationKey()).getString();
        SpiritRingData ring = new SpiritRingData(years, affinity.beastEntityId(), beastName, 0);
        return CultivationManager.attachSpiritRing(player, soulIdx, ring) ? 1 : 0;
    }

    private static int giveBone(CommandSourceStack src, String slotStr, int years) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        SpiritBoneSlot slot;
        try {
            slot = SpiritBoneSlot.valueOf(slotStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            src.sendFailure(Component.literal("Invalid slot. Use HEAD, TORSO, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG, EXTERNAL"));
            return 0;
        }
        ItemStack stack = SoulBoneItem.createStack(ModItems.getBoneItem(slot), slot, years, "Ancient Beast");
        player.getInventory().add(stack);
        return 1;
    }

    private static int summonBeast(CommandSourceStack src, String beastStr, int years) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        EntityType<? extends SpiritBeastEntity> type = switch (beastStr.toLowerCase()) {
            case "ghost_tiger" -> ModEntities.GHOST_TIGER.get();
            case "titan_ape" -> ModEntities.TITAN_APE.get();
            case "ice_scorpion" -> ModEntities.ICE_SCORPION.get();
            case "dark_golden_bear" -> ModEntities.DARK_GOLDEN_BEAR.get();
            default -> ModEntities.MANDALA_SNAKE.get();
        };
        SpiritBeastEntity beast = type.create(player.level(), EntitySpawnReason.COMMAND);
        if (beast != null) {
            beast.setPos(player.getX() + 2, player.getY(), player.getZ() + 2);
            beast.configureForAge(years, false, 1.0);
            player.level().addFreshEntity(beast);
        }
        return 1;
    }

    private static int locateForest(CommandSourceStack src, String zone) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ResourceKey<Biome> key = switch (zone.toLowerCase()) {
            case "inner" -> SpiritBeastForestZone.STAR_DOU_INNER;
            case "core" -> SpiritBeastForestZone.STAR_DOU_CORE;
            case "ice", "north" -> SpiritBeastForestZone.EXTREME_NORTH;
            default -> SpiritBeastForestZone.STAR_DOU_OUTER;
        };
        ServerLevel level = player.level();
        Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(b -> b.is(key), player.blockPosition(), 6400, 32, 64);
        if (found != null) {
            BlockPos pos = found.getFirst();
            src.sendSuccess(() -> Component.literal("Found " + key.identifier() + " at [" + pos.getX() + ", " + pos.getZ() + "]"), false);
            return 1;
        }
        src.sendFailure(Component.literal("Biome not found nearby (use Douluo Continent World Type for guaranteed Spirit Forests!)."));
        return 0;
    }

    private static int exitSpiritSea(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        SpiritSeaManager.abortSession(player, false, false);
        com.soulworld.douluo.spiritsea.MeditationParkourManager.stopMeditationCompletely(player);
        return 1;
    }

    private static int toggleMeditate(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        com.soulworld.douluo.spiritsea.MeditationParkourManager.toggleMeditation(player);
        return 1;
    }

    private static int setDeathGodDomain(CommandSourceStack src, boolean unlocked) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) {
            src.sendFailure(Component.translatable("message.soulworld.not_awakened"));
            return 0;
        }
        data.setDeathGodDomainUnlocked(unlocked);
        if (!unlocked) {
            data.setSkillBranch(PlayerSoulData.BRANCH_SOUL);
            player.removeEffect(com.soulworld.douluo.registry.ModMobEffects.DEATH_GOD_DOMAIN);
        }
        SoulDataHelper.sync(player);
        src.sendSuccess(() -> Component.translatable(unlocked
                ? "message.soulworld.domain_command_unlocked"
                : "message.soulworld.domain_command_revoked"), true);
        return 1;
    }

    private static int statusDeathGodDomain(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        PlayerSoulData data = SoulDataHelper.get(player);
        src.sendSuccess(() -> Component.literal("Death God Domain: " + (data.isDeathGodDomainUnlocked() ? "UNLOCKED" : "LOCKED")), false);
        return 1;
    }

    private SoulWorldCommand() {}
}
