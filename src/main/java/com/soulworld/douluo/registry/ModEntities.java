package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.entity.beast.DarkGoldenBearEntity;
import com.soulworld.douluo.entity.beast.GhostTigerEntity;
import com.soulworld.douluo.entity.beast.IceScorpionEntity;
import com.soulworld.douluo.entity.beast.MandalaSnakeEntity;
import com.soulworld.douluo.entity.beast.TitanApeEntity;
import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import com.soulworld.douluo.entity.projectile.ThrownToolSoulEntity;
import com.soulworld.douluo.entity.ring.SpiritCoreEntity;
import com.soulworld.douluo.entity.ring.SpiritRingEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(SoulWorldMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SpiritRingEntity>> SPIRIT_RING =
            ENTITY_TYPES.registerEntityType("spirit_ring", SpiritRingEntity::new, MobCategory.MISC,
                    b -> b.sized(1.1f, 1.1f).clientTrackingRange(12).updateInterval(5));

    public static final DeferredHolder<EntityType<?>, EntityType<SpiritCoreEntity>> SPIRIT_CORE =
            ENTITY_TYPES.registerEntityType("spirit_core", SpiritCoreEntity::new, MobCategory.MISC,
                    b -> b.sized(0.7f, 0.7f).clientTrackingRange(8).updateInterval(5));

    public static final DeferredHolder<EntityType<?>, EntityType<MeditationCloneEntity>> MEDITATION_CLONE =
            ENTITY_TYPES.registerEntityType("meditation_clone", MeditationCloneEntity::new, MobCategory.MISC,
                    b -> b.sized(0.6f, 1.35f).clientTrackingRange(16).updateInterval(2));

    public static final DeferredHolder<EntityType<?>, EntityType<SkillEffectEntity>> SKILL_EFFECT =
            ENTITY_TYPES.registerEntityType("skill_effect", SkillEffectEntity::new, MobCategory.MISC,
                    b -> b.sized(1.2f, 1.2f).clientTrackingRange(16).updateInterval(2));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownToolSoulEntity>> THROWN_TOOL_SOUL =
            ENTITY_TYPES.registerEntityType("thrown_tool_soul", ThrownToolSoulEntity::new, MobCategory.MISC,
                    b -> b.sized(0.85f, 0.85f).clientTrackingRange(24).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<MandalaSnakeEntity>> MANDALA_SNAKE =
            ENTITY_TYPES.registerEntityType("mandala_snake", MandalaSnakeEntity::new, MobCategory.MONSTER,
                    b -> b.sized(1.1f, 0.9f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<GhostTigerEntity>> GHOST_TIGER =
            ENTITY_TYPES.registerEntityType("ghost_tiger", GhostTigerEntity::new, MobCategory.MONSTER,
                    b -> b.sized(1.25f, 1.1f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<TitanApeEntity>> TITAN_APE =
            ENTITY_TYPES.registerEntityType("titan_ape", TitanApeEntity::new, MobCategory.MONSTER,
                    b -> b.sized(1.8f, 2.7f).clientTrackingRange(12));

    public static final DeferredHolder<EntityType<?>, EntityType<IceScorpionEntity>> ICE_SCORPION =
            ENTITY_TYPES.registerEntityType("ice_scorpion", IceScorpionEntity::new, MobCategory.MONSTER,
                    b -> b.sized(1.3f, 1.0f).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<DarkGoldenBearEntity>> DARK_GOLDEN_BEAR =
            ENTITY_TYPES.registerEntityType("dark_golden_bear", DarkGoldenBearEntity::new, MobCategory.MONSTER,
                    b -> b.sized(1.6f, 2.1f).clientTrackingRange(12));

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(ModEntities::onCreateAttributes);
        modBus.addListener(ModEntities::onRegisterSpawnPlacements);
    }

    private static void onCreateAttributes(EntityAttributeCreationEvent event) {
        event.put(MEDITATION_CLONE.get(), MeditationCloneEntity.createAttributes().build());
        event.put(MANDALA_SNAKE.get(), MandalaSnakeEntity.createAttributes().build());
        event.put(GHOST_TIGER.get(), GhostTigerEntity.createAttributes().build());
        event.put(TITAN_APE.get(), TitanApeEntity.createAttributes().build());
        event.put(ICE_SCORPION.get(), IceScorpionEntity.createAttributes().build());
        event.put(DARK_GOLDEN_BEAR.get(), DarkGoldenBearEntity.createAttributes().build());
    }

    private static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        registerBeastSpawn(event, MANDALA_SNAKE.get());
        registerBeastSpawn(event, GHOST_TIGER.get());
        registerBeastSpawn(event, TITAN_APE.get());
        registerBeastSpawn(event, ICE_SCORPION.get());
        registerBeastSpawn(event, DARK_GOLDEN_BEAR.get());
    }

    private static <T extends net.minecraft.world.entity.Mob> void registerBeastSpawn(
            RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entityType, level, reason, pos, random) ->
                        level.getDifficulty() != Difficulty.PEACEFUL
                                && !level.getBlockState(pos.below()).isAir(),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private ModEntities() {}
}
