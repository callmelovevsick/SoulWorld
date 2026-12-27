package com.soulworld.douluo.spiritsea;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBeastData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.core.model.SpiritSeaSession;
import com.soulworld.douluo.entity.beast.SpiritBeastEntity;
import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.soulworld.douluo.entity.ring.SpiritCoreEntity;
import com.soulworld.douluo.entity.ring.SpiritRingEntity;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModMobEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class SpiritSeaManager {
    public static final ResourceKey<Level> SPIRIT_SEA_LEVEL = ResourceKey.create(
            Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "spirit_sea")
    );

    public static final TicketController CLONE_CHUNK_TICKET = new TicketController(
            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "meditation_clone")
    );

    private static int nextArenaCounter = 1;

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterTicketControllersEvent event) -> event.register(CLONE_CHUNK_TICKET));
    }

    public static boolean beginAbsorption(ServerPlayer player, SpiritRingEntity ringEntity) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.soulworld.not_awakened").withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (data.isInSpiritSea()) {
            return false;
        }

        int soulIndex = data.getActiveSoulIndex();
        if (soulIndex < 0 || soulIndex >= data.getMartialSouls().size()) {
            soulIndex = 0;
            data.setActiveSoulIndex(0);
        }
        MartialSoulEntry activeSoul = data.getMartialSouls().get(soulIndex);
        int currentRings = activeSoul.rings().size();

        if (currentRings >= 9) {
            player.displayClientMessage(Component.translatable("message.soulworld.rings_full").withStyle(ChatFormatting.RED), true);
            return false;
        }
        int requiredLevel = currentRings == 0 ? 10 : (currentRings + 1) * 10;
        if (data.getLevel() < currentRings * 10) {
            player.displayClientMessage(Component.translatable("message.soulworld.level_too_low_for_ring", currentRings * 10).withStyle(ChatFormatting.RED), true);
            return false;
        }

        if (data.getLevel() < requiredLevel) {
            player.displayClientMessage(Component.translatable("message.soulworld.level_too_low_for_ring", requiredLevel).withStyle(ChatFormatting.RED), true);
            return false;
        }

        ServerLevel spiritSea = player.level().getServer().getLevel(SPIRIT_SEA_LEVEL);
        if (spiritSea == null) {
            player.displayClientMessage(Component.translatable("message.soulworld.spirit_sea_missing").withStyle(ChatFormatting.RED), true);
            return false;
        }

        int targetAge = ringEntity.getAgeYears();
        double safeLimit = CultivationManager.getSafeRingYearLimit(data, currentRings);
        double overLimitRatio = Math.max(1.0, targetAge / Math.max(100.0, safeLimit));

        ringEntity.setLocked(true);
        ServerLevel originLevel = player.level();
        MeditationCloneEntity clone = new MeditationCloneEntity(ModEntities.MEDITATION_CLONE.get(), originLevel);
        clone.setPos(player.getX(), player.getY(), player.getZ());
        clone.initFromPlayer(player, targetAge);
        originLevel.addFreshEntity(clone);

        ChunkPos cloneChunk = clone.chunkPosition();
        CLONE_CHUNK_TICKET.forceChunk(originLevel, clone.getUUID(), cloneChunk.x, cloneChunk.z, true, true);

        int arenaIndex = nextArenaCounter++;
        BlockPos arenaCenter = getArenaCenter(arenaIndex);
        buildArenaPlatform(spiritSea, arenaCenter);

        LivingEntity remnant = spawnSoulRemnant(spiritSea, arenaCenter.offset(0, 1, -10),
                ringEntity.getBeastTypeId(), targetAge, overLimitRatio);

        SpiritSeaSession.ReturnAnchor anchor = new SpiritSeaSession.ReturnAnchor(
                originLevel.dimension(),
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot()
        );
        SpiritSeaSession session = new SpiritSeaSession(
                true, anchor,
                clone.getUUID(),
                ringEntity.getUUID(),
                remnant != null ? remnant.getUUID() : SpiritSeaSession.ZERO_UUID,
                arenaIndex, targetAge,
                ringEntity.getBeastTypeId(),
                ringEntity.getBeastDisplayName(),
                soulIndex, overLimitRatio,
                spiritSea.getGameTime(), 0L
        );
        data.setMeditating(false);
        data.setSpiritSeaSession(session);
        SoulDataHelper.sync(player);

        TeleportTransition transition = new TeleportTransition(
                spiritSea,
                new Vec3(arenaCenter.getX() + 0.5, arenaCenter.getY() + 1.1, arenaCenter.getZ() + 9.5),
                Vec3.ZERO,
                180.0f, 0.0f,
                Set.of(),
                TeleportTransition.DO_NOTHING
        );
        player.teleport(transition);

        if (overLimitRatio > 1.05) {
            player.sendSystemMessage(Component.translatable("message.soulworld.enter_spirit_sea_overlimit",
                    targetAge, String.format("%.1f", overLimitRatio)).withStyle(ChatFormatting.RED));
        } else {
            player.sendSystemMessage(Component.translatable("message.soulworld.enter_spirit_sea",
                    ringEntity.getBeastDisplayName(), targetAge).withStyle(ChatFormatting.AQUA));
        }
        spiritSea.playSound(null, arenaCenter, SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 0.7f, 1.3f);
        return true;
    }

    public static BlockPos getArenaCenter(int arenaIndex) {
        return new BlockPos(arenaIndex * 512, 64, 0);
    }

    private static void buildArenaPlatform(ServerLevel level, BlockPos center) {
        int r = 16;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist <= r + 0.3) {
                    BlockPos pos = center.offset(dx, 0, dz);
                    if (dist >= r - 1.2) {
                        level.setBlockAndUpdate(pos, Blocks.CRYING_OBSIDIAN.defaultBlockState());
                    } else if (((dx * dx + dz * dz) % 17) == 0) {
                        level.setBlockAndUpdate(pos, Blocks.SEA_LANTERN.defaultBlockState());
                    } else {
                        level.setBlockAndUpdate(pos, Blocks.DEEPSLATE_TILES.defaultBlockState());
                    }

                    for (int dy = 1; dy <= 7; dy++) {
                        BlockPos airPos = pos.above(dy);
                        if (!level.isEmptyBlock(airPos)) {
                            level.setBlockAndUpdate(airPos, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        for (int i = 0; i < 8; i++) {
            double angle = i * (Math.PI / 4.0);
            int px = (int) Math.round(Math.cos(angle) * (r - 2));
            int pz = (int) Math.round(Math.sin(angle) * (r - 2));
            BlockPos base = center.offset(px, 1, pz);
            for (int h = 0; h < 4; h++) {
                level.setBlockAndUpdate(base.above(h), h == 3 ? Blocks.SOUL_LANTERN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState());
            }
        }
    }

    private static LivingEntity spawnSoulRemnant(ServerLevel spiritSea, BlockPos spawnPos, Identifier beastTypeId, int ageYears, double overLimitRatio) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(beastTypeId);
        Entity created = type.create(spiritSea, EntitySpawnReason.EVENT);
        LivingEntity living;
        if (created instanceof LivingEntity l) {
            living = l;
        } else {
            Entity fallbackCreated = ModEntities.MANDALA_SNAKE.get().create(spiritSea, EntitySpawnReason.EVENT);
            if (!(fallbackCreated instanceof LivingEntity fallback)) return null;
            living = fallback;
        }
        living.setPos(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
        double difficultyScale = overLimitRatio > 1.0 ? Math.min(2.6, 1.0 + (overLimitRatio - 1.0) * 1.15) : 1.0;

        if (living instanceof SpiritBeastEntity beast) {
            beast.configureForAge(ageYears, true, difficultyScale);
        } else {

            SpiritBeastData beastData = SoulDataHelper.getBeast(living);
            beastData.setHasSpiritRing(false);
            beastData.setAgeYears(ageYears);
            beastData.setSoulRemnant(true);
            beastData.setRemnantScale(difficultyScale);
            SoulDataHelper.syncBeast(living);

            AttributeInstance hp = living.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
                hp.setBaseValue(Math.max(20.0, hp.getBaseValue() * 0.52 * difficultyScale));
                living.setHealth(living.getMaxHealth());
            }
            AttributeInstance atk = living.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null) {
                atk.setBaseValue(Math.max(2.0, atk.getBaseValue() * 0.55 * difficultyScale));
            }
            living.setCustomName(Component.translatable("entity.soulworld.remnant_prefix", living.getType().getDescription(), ageYears)
                    .withStyle(ChatFormatting.AQUA));
            living.setCustomNameVisible(true);
        }
        spiritSea.addFreshEntity(living);
        return living;
    }

    public static void tickSpiritSeaSession(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        SpiritSeaSession session = data.getSpiritSeaSession();
        if (!session.active()) return;

        if (!player.level().dimension().equals(SPIRIT_SEA_LEVEL)) {
            abortSession(player, false, false);
            return;
        }

        ServerLevel spiritSea = player.level();
        MinecraftServer server = spiritSea.getServer();
        ServerLevel originLevel = server.getLevel(session.returnAnchor().dimension());

        BlockPos center = getArenaCenter(session.arenaIndex());
        double dist = Math.hypot(player.getX() - (center.getX() + 0.5), player.getZ() - (center.getZ() + 0.5));
        if (dist > 17.5 || player.getY() < center.getY() - 3) {
            player.teleportTo(center.getX() + 0.5, center.getY() + 1.2, center.getZ() + 0.5);
        }

        if (session.overLimitRatio() > 1.05 && spiritSea.getGameTime() % 20 == 0) {
            double drain = (session.overLimitRatio() - 1.0) * 3.5;
            data.setMentalPower(data.getMentalPower() - drain);
            if (data.getMentalPower() <= 0.5) {
                player.sendSystemMessage(Component.translatable("message.soulworld.mental_collapse").withStyle(ChatFormatting.DARK_RED));
                abortSession(player, false, true);
                return;
            }
            SoulDataHelper.sync(player);
        }

        Entity remnantEnt = spiritSea.getEntity(session.remnantUuid());
        if (!(remnantEnt instanceof LivingEntity remnant) || !remnant.isAlive()) {
            completeSuccess(player);
            return;
        }

        float progress = 1.0f - (remnant.getHealth() / Math.max(1.0f, remnant.getMaxHealth()));
        if (originLevel != null) {
            Entity cloneEnt = originLevel.getEntity(session.cloneUuid());
            if (cloneEnt instanceof MeditationCloneEntity clone) {
                if (!clone.isAlive()) {
                    abortSession(player, false, true);
                    return;
                }
                clone.updateProgress(progress, player.getHealth());
            } else {

                abortSession(player, false, false);
            }
        }
    }

    public static void onRemnantKilled(LivingEntity remnant) {
        if (!(remnant.level() instanceof ServerLevel spiritSea) || !spiritSea.dimension().equals(SPIRIT_SEA_LEVEL)) {
            return;
        }
        for (ServerPlayer player : spiritSea.players()) {
            PlayerSoulData data = SoulDataHelper.get(player);
            if (data.isInSpiritSea() && data.getSpiritSeaSession().remnantUuid().equals(remnant.getUUID())) {
                completeSuccess(player);
                return;
            }
        }
    }

    public static void onCloneDamaged(MeditationCloneEntity clone, ServerLevel originLevel, DamageSource source, float amount) {
        MinecraftServer server = originLevel.getServer();
        ServerPlayer owner = server.getPlayerList().getPlayer(clone.getOwnerUuid());
        if (owner == null) return;

        PlayerSoulData data = SoulDataHelper.get(owner);
        if (!data.isInSpiritSea()) return;

        owner.hurtServer(owner.level(), owner.damageSources().magic(), amount);
        data.setSpiritSeaSession(data.getSpiritSeaSession().withLastExternalAttackTime(owner.level().getGameTime()));
        SoulDataHelper.sync(owner);
        ModNetworking.sendSpiritSeaWarning(owner, "warning.soulworld.clone_under_attack", 1.0f);
        owner.level().playSound(null, owner.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    public static void syncCloneStatusToOwner(MeditationCloneEntity clone, ServerLevel originLevel) {
        ServerPlayer owner = originLevel.getServer().getPlayerList().getPlayer(clone.getOwnerUuid());
        if (owner == null) return;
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
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("message.soulworld.clone_destroyed").withStyle(ChatFormatting.DARK_RED));
            abortSession(owner, false, true);
            owner.hurtServer(owner.level(), owner.damageSources().genericKill(), Float.MAX_VALUE);
        }
    }

    public static void completeSuccess(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        SpiritSeaSession session = data.getSpiritSeaSession();
        if (!session.active()) return;

        SpiritRingData ringData = new SpiritRingData(
                session.targetAgeYears(),
                session.targetBeastId(),
                session.targetBeastName(),
                0
        );

        MinecraftServer server = player.level().getServer();
        ServerLevel originLevel = server.getLevel(session.returnAnchor().dimension());
        if (originLevel != null) {
            Entity ringEnt = originLevel.getEntity(session.ringEntityUuid());
            if (ringEnt != null) {
                ringEnt.discard();
            }
        }

        com.soulworld.douluo.skills.SkillExecutor.reclaimSpiritSeaThrownWeapons(player);
        cleanupArenaAndClone(server, session);
        data.setSpiritSeaSession(SpiritSeaSession.INACTIVE);
        teleportBack(player, session.returnAnchor());
        CultivationManager.attachSpiritRing(player, session.targetSoulIndex(), ringData);
        player.setHealth(player.getMaxHealth());

        if (originLevel != null) {
            originLevel.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.1f);
        }
    }

    public static void abortSession(ServerPlayer player, boolean fromDisconnect, boolean applyBacklash) {
        PlayerSoulData data = SoulDataHelper.get(player);
        SpiritSeaSession session = data.getSpiritSeaSession();
        if (!session.active()) return;

        MinecraftServer server = player.level().getServer();
        ServerLevel originLevel = server.getLevel(session.returnAnchor().dimension());
        if (originLevel != null) {
            Entity ringEnt = originLevel.getEntity(session.ringEntityUuid());
            if (ringEnt instanceof SpiritRingEntity ring) {
                ring.setLocked(false);
                if (applyBacklash && fromDisconnect) {
                    SpiritCoreEntity.spawn(originLevel, ring.position(), ring.getAgeYears());
                    ring.discard();
                }
            }
        }

        com.soulworld.douluo.skills.SkillExecutor.reclaimSpiritSeaThrownWeapons(player);
        cleanupArenaAndClone(server, session);
        data.setSpiritSeaSession(SpiritSeaSession.INACTIVE);
        SoulDataHelper.sync(player);

        teleportBack(player, session.returnAnchor());
        if (applyBacklash && player.isAlive()) {
            player.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BACKLASH, 300, 0));
            player.hurtServer(player.level(), player.damageSources().magic(), 6.0f);
        }
    }

    private static void cleanupArenaAndClone(MinecraftServer server, SpiritSeaSession session) {
        ServerLevel originLevel = server.getLevel(session.returnAnchor().dimension());
        if (originLevel != null) {
            Entity cloneEnt = originLevel.getEntity(session.cloneUuid());
            if (cloneEnt != null) {
                ChunkPos cp = cloneEnt.chunkPosition();
                CLONE_CHUNK_TICKET.forceChunk(originLevel, cloneEnt.getUUID(), cp.x, cp.z, false, true);
                cloneEnt.discard();
            } else {
                ChunkPos cp = new ChunkPos(BlockPos.containing(session.returnAnchor().x(), session.returnAnchor().y(), session.returnAnchor().z()));
                CLONE_CHUNK_TICKET.forceChunk(originLevel, session.cloneUuid(), cp.x, cp.z, false, true);
            }
        }

        ServerLevel spiritSea = server.getLevel(SPIRIT_SEA_LEVEL);
        if (spiritSea != null) {
            BlockPos center = getArenaCenter(session.arenaIndex());
            AABB arenaBox = new AABB(center).inflate(22.0, 12.0, 22.0);
            List<Entity> leftovers = spiritSea.getEntities((Entity) null, arenaBox, e -> !(e instanceof ServerPlayer));
            for (Entity e : leftovers) {
                e.discard();
            }
        }
    }

    private static void teleportBack(ServerPlayer player, SpiritSeaSession.ReturnAnchor anchor) {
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

    private SpiritSeaManager() {}
}
