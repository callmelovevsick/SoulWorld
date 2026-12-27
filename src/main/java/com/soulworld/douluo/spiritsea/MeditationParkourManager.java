package com.soulworld.douluo.spiritsea;

import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritSeaSession;
import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MeditationParkourManager {
    private static final Block[] PARKOUR_PALETTE = new Block[] {
            Blocks.AMETHYST_BLOCK,
            Blocks.PURPUR_BLOCK,
            Blocks.PRISMARINE_BRICKS,
            Blocks.SEA_LANTERN,
            Blocks.DIAMOND_BLOCK,
            Blocks.EMERALD_BLOCK,
            Blocks.GOLD_BLOCK,
            Blocks.WAXED_OXIDIZED_COPPER,
            Blocks.CHISELED_QUARTZ_BLOCK,
            Blocks.PEARLESCENT_FROGLIGHT
    };

    private static final int LOOKAHEAD_BLOCKS = 1;
    private static final int TRAIL_KEEP_BLOCKS = 0;

    private static int nextLaneCounter = 1;
    private static final Map<UUID, ParkourSession> PARKOUR_SESSIONS = new HashMap<>();
    private static final Map<UUID, Vec3> SIT_ANCHORS = new HashMap<>();

    private static final class ParkourSession {
        final SpiritSeaSession.ReturnAnchor anchor;
        final UUID cloneUuid;
        final List<BlockPos> baseBlocks = new ArrayList<>();
        final List<BlockPos> stepBlocks = new ArrayList<>();
        int reachedIndex = 0;
        int highestRewarded = 0;
        int climbedSteps = 0;
        BlockPos lastSafePos;
        double currentYawRad;

        ParkourSession(SpiritSeaSession.ReturnAnchor anchor, UUID cloneUuid, BlockPos startCenter, double startYawRad) {
            this.anchor = anchor;
            this.cloneUuid = cloneUuid;
            this.lastSafePos = startCenter;
            this.currentYawRad = startYawRad;
        }
    }

    public static boolean isInParkour(ServerPlayer player) {
        return PARKOUR_SESSIONS.containsKey(player.getUUID());
    }

    public static int getClimbedSteps(ServerPlayer player) {
        ParkourSession s = PARKOUR_SESSIONS.get(player.getUUID());
        return s != null ? s.climbedSteps : 0;
    }

    public static double getCultivationBonusMultiplier(ServerPlayer player) {
        int climbed = getClimbedSteps(player);
        if (climbed <= 0) return 1.0;
        return 1.0 + Math.min(1.25, 0.16 * Math.sqrt(climbed));
    }

    public static void toggleMeditation(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened() || !player.isAlive()) return;
        if (data.isInSpiritSea()) {
            player.displayClientMessage(Component.translatable("message.soulworld.meditate_busy_ring").withStyle(ChatFormatting.RED), true);
            return;
        }

        if (isInParkour(player)) {
            stopMeditationCompletely(player);
            return;
        }

        if (data.isMeditating()) {
            stopMeditationCompletely(player);
            return;
        }

        beginParkourMeditation(player);
    }

    public static void beginParkourMeditation(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        ServerLevel spiritSea = server.getLevel(SpiritSeaManager.SPIRIT_SEA_LEVEL);
        if (spiritSea == null) {
            player.displayClientMessage(Component.translatable("message.soulworld.spirit_sea_missing").withStyle(ChatFormatting.RED), true);
            return;
        }

        ServerLevel originLevel = player.level();
        SpiritSeaSession.ReturnAnchor anchor = new SpiritSeaSession.ReturnAnchor(
                originLevel.dimension(),
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot()
        );

        MeditationCloneEntity clone = new MeditationCloneEntity(ModEntities.MEDITATION_CLONE.get(), originLevel);
        clone.setPos(player.getX(), player.getY(), player.getZ());
        clone.initFromPlayer(player, 0);
        originLevel.addFreshEntity(clone);
        ChunkPos cp = clone.chunkPosition();
        SpiritSeaManager.CLONE_CHUNK_TICKET.forceChunk(originLevel, clone.getUUID(), cp.x, cp.z, true, true);

        int lane = nextLaneCounter++;
        BlockPos startCenter = new BlockPos(lane * 512, 160, 4096);
        ParkourSession session = new ParkourSession(anchor, clone.getUUID(), startCenter, Math.PI * 0.5);

        spiritSea.setBlockAndUpdate(startCenter, Blocks.AMETHYST_BLOCK.defaultBlockState());
        session.stepBlocks.add(startCenter);

        for (int i = 0; i < LOOKAHEAD_BLOCKS; i++) {
            spawnNextRandomStep(spiritSea, session, spiritSea.getRandom());
        }

        PARKOUR_SESSIONS.put(player.getUUID(), session);
        SIT_ANCHORS.remove(player.getUUID());

        PlayerSoulData data = SoulDataHelper.get(player);
        data.setMeditating(true);
        SoulDataHelper.sync(player);

        TeleportTransition tp = new TeleportTransition(
                spiritSea,
                new Vec3(startCenter.getX() + 0.5, startCenter.getY() + 1.05, startCenter.getZ() + 0.5),
                Vec3.ZERO,
                0.0f,
                5.0f,
                Set.of(),
                TeleportTransition.DO_NOTHING
        );
        player.teleport(tp);
        player.resetFallDistance();
        player.displayClientMessage(Component.translatable("message.soulworld.parkour_meditate_start").withStyle(ChatFormatting.AQUA), false);
    }

    public static void exitToSeatedOverworld(ServerPlayer player) {
        ParkourSession session = PARKOUR_SESSIONS.remove(player.getUUID());
        if (session == null) return;

        cleanupSessionBlocksAndClone(player.level().getServer(), session);
        com.soulworld.douluo.skills.SkillExecutor.reclaimSpiritSeaThrownWeapons(player);
        teleportToAnchor(player, session.anchor);

        PlayerSoulData data = SoulDataHelper.get(player);
        data.setMeditating(true);
        SIT_ANCHORS.put(player.getUUID(), new Vec3(session.anchor.x(), session.anchor.y(), session.anchor.z()));
        ModNetworking.broadcastPlayerAnimation(player, "meditate");
        SoulDataHelper.sync(player);
        player.displayClientMessage(Component.translatable("message.soulworld.parkour_to_sit").withStyle(ChatFormatting.GOLD), true);
    }

    public static void stopMeditationCompletely(ServerPlayer player) {
        ParkourSession session = PARKOUR_SESSIONS.remove(player.getUUID());
        SIT_ANCHORS.remove(player.getUUID());

        PlayerSoulData data = SoulDataHelper.get(player);
        data.setMeditating(false);

        if (session != null) {
            cleanupSessionBlocksAndClone(player.level().getServer(), session);
            com.soulworld.douluo.skills.SkillExecutor.reclaimSpiritSeaThrownWeapons(player);
            if (player.isAlive()) {
                teleportToAnchor(player, session.anchor);
            }
        }
        ModNetworking.broadcastPlayerAnimation(player, "meditate_exit");
        SoulDataHelper.sync(player);
        if (player.isAlive()) {
            player.displayClientMessage(Component.translatable("message.soulworld.meditate_end").withStyle(ChatFormatting.GRAY), true);
        }
    }

    public static void cleanupOnLogoutOrDeath(ServerPlayer player) {
        ParkourSession session = PARKOUR_SESSIONS.remove(player.getUUID());
        SIT_ANCHORS.remove(player.getUUID());
        if (session != null) {
            cleanupSessionBlocksAndClone(player.level().getServer(), session);
            com.soulworld.douluo.skills.SkillExecutor.reclaimSpiritSeaThrownWeapons(player);
            if (player.isAlive()) {
                teleportToAnchor(player, session.anchor);
            }
        }
    }

    public static void tick(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        ParkourSession session = PARKOUR_SESSIONS.get(player.getUUID());

        if (session != null) {
            if (!data.isMeditating() || !player.level().dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL)) {
                return;
            }
            player.resetFallDistance();

            ServerLevel spiritSea = player.level();

            if (player.getY() < session.lastSafePos.getY() - 6.0) {
                player.setDeltaMovement(Vec3.ZERO);
                player.teleportTo(session.lastSafePos.getX() + 0.5, session.lastSafePos.getY() + 1.05, session.lastSafePos.getZ() + 0.5);
                player.hurtMarked = true;
                spiritSea.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.8f);
                return;
            }

            if (player.onGround()) {
                BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.18, player.getZ());
                int landedIdx = -1;
                for (int i = Math.max(0, session.reachedIndex); i < session.stepBlocks.size(); i++) {
                    BlockPos step = session.stepBlocks.get(i);
                    if (step != null && under.equals(step)) {
                        landedIdx = i;
                        break;
                    }
                }
                if (landedIdx > session.reachedIndex) {
                    session.reachedIndex = landedIdx;
                    session.lastSafePos = session.stepBlocks.get(landedIdx);

                    pruneBehindSteps(spiritSea, session);
                    while (session.stepBlocks.size() - 1 < session.reachedIndex + LOOKAHEAD_BLOCKS) {
                        spawnNextRandomStep(spiritSea, session, spiritSea.getRandom());
                    }

                    if (landedIdx > session.highestRewarded) {
                        session.highestRewarded = landedIdx;
                        session.climbedSteps++;

                        double pulseExp = 1.4 + data.getLevel() * 0.08;
                        CultivationManager.addCultivationExp(player, pulseExp);
                        data.setSpiritPower(data.getSpiritPower() + 1.5);
                        int bonusPct = (int) Math.round((getCultivationBonusMultiplier(player) - 1.0) * 100.0);

                        spiritSea.sendParticles(ParticleTypes.END_ROD,
                                session.lastSafePos.getX() + 0.5, session.lastSafePos.getY() + 1.15, session.lastSafePos.getZ() + 0.5,
                                8, 0.25, 0.15, 0.25, 0.02);
                        float pitch = Math.min(2.0f, 0.85f + (session.climbedSteps % 12) * 0.09f);
                        spiritSea.playSound(null, session.lastSafePos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.75f, pitch);
                        player.displayClientMessage(Component.translatable("message.soulworld.parkour_step_hud",
                                session.climbedSteps, bonusPct).withStyle(ChatFormatting.AQUA), true);
                    }
                }
            }

            if (spiritSea.getGameTime() % 10 == 0) {
                ServerLevel originLevel = spiritSea.getServer().getLevel(session.anchor.dimension());
                if (originLevel != null) {
                    Entity cloneEnt = originLevel.getEntity(session.cloneUuid);
                    if (cloneEnt instanceof MeditationCloneEntity clone) {
                        clone.updateProgress(0f, player.getHealth());
                    }
                }
            }
            return;
        }

        if (data.isMeditating() && !data.isInSpiritSea()) {
            Vec3 sitPos = SIT_ANCHORS.computeIfAbsent(player.getUUID(), k -> player.position());
            double dx = player.getX() - sitPos.x;
            double dz = player.getZ() - sitPos.z;
            if (dx * dx + dz * dz > 0.015 || player.getDeltaMovement().horizontalDistanceSqr() > 0.0004) {
                player.setDeltaMovement(0.0, Math.min(0.0, player.getDeltaMovement().y), 0.0);
                player.teleportTo(sitPos.x, Math.min(player.getY(), sitPos.y + 0.05), sitPos.z);
                player.hurtMarked = true;
            }
        } else {
            SIT_ANCHORS.remove(player.getUUID());
        }
    }

    private static void spawnNextRandomStep(ServerLevel spiritSea, ParkourSession session, RandomSource rng) {
        BlockPos prev = session.stepBlocks.get(session.stepBlocks.size() - 1);
        BlockPos chosen = null;

        for (int attempt = 0; attempt < 20; attempt++) {

            double candYaw = rng.nextDouble() * Math.PI * 2.0;
            double dist = 2.1 + rng.nextDouble() * 1.35;
            int dx = (int) Math.round(Math.cos(candYaw) * dist);
            int dz = (int) Math.round(Math.sin(candYaw) * dist);
            if (dx == 0 && dz == 0) continue;

            int dy;
            if (prev.getY() >= 270) {
                dy = rng.nextBoolean() ? 0 : -1;
            } else if (prev.getY() <= 115) {
                dy = 1;
            } else {
                int r = rng.nextInt(4);
                dy = (r <= 1) ? 1 : (r == 2 ? 0 : -1);
            }
            if (dy == 1 && (dx * dx + dz * dz) > 10) continue;

            BlockPos candidate = prev.offset(dx, dy, dz);
            if (!isNearExistingStep(session, candidate)) {
                chosen = candidate;
                session.currentYawRad = candYaw;
                break;
            }
        }
        if (chosen == null) {
            int sx = rng.nextBoolean() ? 2 : -2;
            int sz = rng.nextIntBetweenInclusive(-1, 2);
            chosen = prev.offset(sx, prev.getY() >= 270 ? 0 : 1, sz);
        }

        Block block = PARKOUR_PALETTE[rng.nextInt(PARKOUR_PALETTE.length)];
        spiritSea.setBlockAndUpdate(chosen, block.defaultBlockState());
        session.stepBlocks.add(chosen);
    }

    private static boolean isNearExistingStep(ParkourSession session, BlockPos cand) {
        for (int i = 0; i < session.stepBlocks.size(); i++) {
            BlockPos b = session.stepBlocks.get(i);
            if (b != null && b.distSqr(cand) <= 2.2) {
                return true;
            }
        }
        return false;
    }

    private static void pruneBehindSteps(ServerLevel spiritSea, ParkourSession session) {
        int pruneBefore = session.reachedIndex - TRAIL_KEEP_BLOCKS;
        if (pruneBefore <= 0) return;

        for (int i = 0; i < pruneBefore && i < session.stepBlocks.size(); i++) {
            BlockPos old = session.stepBlocks.get(i);
            if (old != null) {
                spiritSea.setBlockAndUpdate(old, Blocks.AIR.defaultBlockState());
                session.stepBlocks.set(i, null);
            }
        }
    }

    private static void cleanupSessionBlocksAndClone(MinecraftServer server, ParkourSession session) {
        ServerLevel spiritSea = server.getLevel(SpiritSeaManager.SPIRIT_SEA_LEVEL);
        if (spiritSea != null) {
            for (BlockPos p : session.baseBlocks) {
                spiritSea.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
            for (BlockPos p : session.stepBlocks) {
                if (p != null) {
                    spiritSea.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                }
            }
        }
        ServerLevel originLevel = server.getLevel(session.anchor.dimension());
        if (originLevel != null) {
            Entity cloneEnt = originLevel.getEntity(session.cloneUuid);
            if (cloneEnt != null) {
                ChunkPos cp = cloneEnt.chunkPosition();
                SpiritSeaManager.CLONE_CHUNK_TICKET.forceChunk(originLevel, cloneEnt.getUUID(), cp.x, cp.z, false, true);
                cloneEnt.discard();
            } else {
                ChunkPos cp = new ChunkPos(BlockPos.containing(session.anchor.x(), session.anchor.y(), session.anchor.z()));
                SpiritSeaManager.CLONE_CHUNK_TICKET.forceChunk(originLevel, session.cloneUuid, cp.x, cp.z, false, true);
            }
        }
    }

    private static void teleportToAnchor(ServerPlayer player, SpiritSeaSession.ReturnAnchor anchor) {
        MinecraftServer server = player.level().getServer();
        ServerLevel targetLevel = server.getLevel(anchor.dimension());
        if (targetLevel == null) {
            targetLevel = server.overworld();
        }
        TeleportTransition transition = new TeleportTransition(
                targetLevel,
                new Vec3(anchor.x(), anchor.y(), anchor.z()),
                Vec3.ZERO,
                anchor.yRot(),
                anchor.xRot(),
                Set.of(),
                TeleportTransition.DO_NOTHING
        );
        player.teleport(transition);
    }

    public static void onCloneDamaged(MeditationCloneEntity clone, ServerLevel originLevel, DamageSource source, float amount) {
        MinecraftServer server = originLevel.getServer();
        ServerPlayer owner = server.getPlayerList().getPlayer(clone.getOwnerUuid());
        if (owner == null || !isInParkour(owner)) return;

        owner.hurtServer(owner.level(), owner.damageSources().magic(), amount);
        ModNetworking.sendSpiritSeaWarning(owner, "warning.soulworld.clone_under_attack", 1.0f);
        owner.level().playSound(null, owner.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    public static void syncCloneStatusToOwner(MeditationCloneEntity clone, ServerLevel originLevel) {
        ServerPlayer owner = originLevel.getServer().getPlayerList().getPlayer(clone.getOwnerUuid());
        if (owner == null || !isInParkour(owner)) return;
        if (clone.isOnFire() && !owner.isOnFire()) {
            owner.setRemainingFireTicks(Math.min(100, clone.getRemainingFireTicks()));
        }
        for (MobEffectInstance inst : clone.getActiveEffects()) {
            if (!inst.getEffect().value().isBeneficial()) {
                owner.addEffect(new MobEffectInstance(inst.getEffect(), Math.min(80, inst.getDuration()), inst.getAmplifier()));
            }
        }
    }

    public static void onCloneKilled(MeditationCloneEntity clone, DamageSource source) {
        MinecraftServer server = clone.level().getServer();
        if (server == null) return;
        ServerPlayer owner = server.getPlayerList().getPlayer(clone.getOwnerUuid());
        if (owner != null && isInParkour(owner)) {
            owner.sendSystemMessage(Component.translatable("message.soulworld.clone_destroyed").withStyle(ChatFormatting.DARK_RED));
            stopMeditationCompletely(owner);
            owner.hurtServer(owner.level(), owner.damageSources().genericKill(), Float.MAX_VALUE);
        }
    }

    private MeditationParkourManager() {}
}
