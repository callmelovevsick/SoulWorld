package com.soulworld.douluo.entity.projectile;

import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModMobEffects;
import com.soulworld.douluo.skills.SkillExecutor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ThrownToolSoulEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<String> DATA_SOUL_ID = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_EMBEDDED = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_DIR_X = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DIR_Y = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_DIR_Z = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_TWIST_YAW = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HIT_X = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HIT_Y = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HIT_Z = SynchedEntityData.defineId(ThrownToolSoulEntity.class, EntityDataSerializers.FLOAT);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid = new UUID(0L, 0L);
    private int soulSlotIndex = -1;
    private float impactDamage = 18.0f;
    private int embedTick = -1;
    private BlockPos embeddedBlockPos = BlockPos.ZERO;
    private final Set<Integer> flightHitIds = new HashSet<>();

    private record PartedWater(BlockPos pos, BlockState state, int restoreTick) {}
    private final Map<BlockPos, PartedWater> partedWaters = new HashMap<>();

    public ThrownToolSoulEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(ServerPlayer owner, int soulSlotIndex, MartialSoulType type, Vec3 dir, float damage) {
        Vec3 norm = dir.lengthSqr() > 1e-5 ? dir.normalize() : new Vec3(0, 0, 1);
        this.ownerUuid = owner.getUUID();
        this.soulSlotIndex = soulSlotIndex;
        this.impactDamage = damage;
        this.entityData.set(DATA_SOUL_ID, type.id());
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        this.entityData.set(DATA_EMBEDDED, false);
        this.entityData.set(DATA_DIR_X, (float) norm.x);
        this.entityData.set(DATA_DIR_Y, (float) norm.y);
        this.entityData.set(DATA_DIR_Z, (float) norm.z);
        this.entityData.set(DATA_TWIST_YAW, owner.getYRot());
        this.entityData.set(DATA_HIT_X, (float) this.getX());
        this.entityData.set(DATA_HIT_Y, (float) this.getY());
        this.entityData.set(DATA_HIT_Z, (float) this.getZ());
        this.setDeltaMovement(norm.scale(2.15));
    }

    public String getSoulId() {
        return entityData.get(DATA_SOUL_ID);
    }

    public boolean isHaotianHammer() {
        return MartialSoulType.HAOTIAN_HAMMER.id().equals(getSoulId());
    }

    public boolean isEmbedded() {
        return entityData.get(DATA_EMBEDDED);
    }

    public float getDirX() { return entityData.get(DATA_DIR_X); }
    public float getDirY() { return entityData.get(DATA_DIR_Y); }
    public float getDirZ() { return entityData.get(DATA_DIR_Z); }
    public float getTwistYaw() { return entityData.get(DATA_TWIST_YAW); }

    public Vec3 getHitPoint() {
        return new Vec3(entityData.get(DATA_HIT_X), entityData.get(DATA_HIT_Y), entityData.get(DATA_HIT_Z));
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public int getSoulSlotIndex() {
        return soulSlotIndex;
    }

    public int getThemeColor() {
        return isHaotianHammer() ? 0xFFEF4444 : 0xFF38BDF8;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_SOUL_ID, MartialSoulType.HAOTIAN_HAMMER.id());
        builder.define(DATA_OWNER_ID, -1);
        builder.define(DATA_EMBEDDED, false);
        builder.define(DATA_DIR_X, 0.0f);
        builder.define(DATA_DIR_Y, -1.0f);
        builder.define(DATA_DIR_Z, 0.0f);
        builder.define(DATA_TWIST_YAW, 0.0f);
        builder.define(DATA_HIT_X, 0.0f);
        builder.define(DATA_HIT_Y, 0.0f);
        builder.define(DATA_HIT_Z, 0.0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            spawnClientAmbientParticles();
            return;
        }

        ServerLevel serverLevel = (ServerLevel) this.level();
        processPartedWaters(serverLevel);

        if (!isEmbedded()) {
            tickInFlight(serverLevel);
        } else {
            tickEmbeddedAftermath(serverLevel);
        }
    }

    private void tickInFlight(ServerLevel level) {
        Vec3 pos = this.position();
        Vec3 vel = this.getDeltaMovement();
        if (vel.lengthSqr() < 1e-4) {
            vel = new Vec3(getDirX(), getDirY(), getDirZ()).scale(2.15);
        }

        if (this.tickCount > 18) {
            vel = vel.add(0.0, -0.012, 0.0);
        }
        Vec3 normDir = vel.normalize();
        this.entityData.set(DATA_DIR_X, (float) normDir.x);
        this.entityData.set(DATA_DIR_Y, (float) normDir.y);
        this.entityData.set(DATA_DIR_Z, (float) normDir.z);

        Vec3 next = pos.add(vel);
        partWaterAround(level, pos, isHaotianHammer() ? 1.8 : 1.35, 24, false);

        AABB sweepBox = new AABB(pos, next).inflate(1.0);
        Entity owner = level.getEntity(ownerUuid);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweepBox)) {
            if (target.getUUID().equals(ownerUuid) || !target.isAlive() || target.isSpectator()) continue;
            if (owner != null && target.isAlliedTo(owner)) continue;
            if (!flightHitIds.add(target.getId())) continue;

            DamageSource src = owner instanceof Player p
                    ? damageSources().playerAttack(p)
                    : damageSources().indirectMagic(this, owner);
            target.hurtServer(level, src, impactDamage * 0.78f);
            target.push(normDir.x * 0.95, 0.35, normDir.z * 0.95);
            target.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 25, 0));

            SkillEffectEntity spark = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            spark.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ());
            spark.configure(owner instanceof LivingEntity le ? le : target,
                    SkillEffectEntity.KIND_HIT_SPARK, getThemeColor(), 1.35f, 0.0f, 1.5f, 8, Vec3.ZERO);
            level.addFreshEntity(spark);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    14, 0.35, 0.35, 0.35, 0.14);
        }

        BlockHitResult hit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            embedIntoBlock(level, hit, normDir, owner);
            return;
        }

        this.setPos(next.x, next.y, next.z);
        this.setDeltaMovement(vel);

        if (this.tickCount >= 160) {
            embedIntoPosition(level, next, BlockPos.containing(next), normDir, owner);
        }
    }

    private void embedIntoBlock(ServerLevel level, BlockHitResult hit, Vec3 normDir, Entity owner) {
        Vec3 hitLoc = hit.getLocation();
        embedIntoPosition(level, hitLoc, hit.getBlockPos(), normDir, owner);
    }

    private void embedIntoPosition(ServerLevel level, Vec3 hitLoc, BlockPos blockPos, Vec3 normDir, Entity owner) {
        this.entityData.set(DATA_EMBEDDED, true);
        this.embedTick = this.tickCount;
        this.embeddedBlockPos = blockPos;
        this.setDeltaMovement(Vec3.ZERO);

        this.entityData.set(DATA_HIT_X, (float) hitLoc.x);
        this.entityData.set(DATA_HIT_Y, (float) hitLoc.y);
        this.entityData.set(DATA_HIT_Z, (float) hitLoc.z);

        double embedPullback = isHaotianHammer() ? 1.85 : 2.35;
        Vec3 anchorPos = hitLoc.subtract(normDir.scale(embedPullback));
        this.setPos(anchorPos.x, anchorPos.y, anchorPos.z);

        level.explode(this, hitLoc.x, hitLoc.y, hitLoc.z, 2.4f, false, Level.ExplosionInteraction.NONE);
        displaceWeakBlocks(level, hitLoc, blockPos);
        partWaterAround(level, hitLoc, isHaotianHammer() ? 4.4 : 3.2, 42, true);

        BlockState hitState = level.getBlockState(blockPos);
        if (hitState.isAir()) hitState = Blocks.STONE.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, hitState),
                hitLoc.x, hitLoc.y + 0.15, hitLoc.z, 36, 0.9, 0.5, 0.9, 0.22);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                hitLoc.x, hitLoc.y + 0.3, hitLoc.z, 34, 1.2, 0.8, 1.2, 0.25);

        LivingEntity livingOwner = owner instanceof LivingEntity le ? le : null;
        if (livingOwner != null) {
            SkillEffectEntity shatter = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            shatter.setPos(hitLoc.x, hitLoc.y, hitLoc.z);
            shatter.configure(livingOwner, SkillEffectEntity.KIND_EARTH_SHATTER, 0xFFFFFFFF,
                    isHaotianHammer() ? 1.85f : 1.40f, 0.0f, 5.5f, 36, Vec3.ZERO);
            level.addFreshEntity(shatter);

            SkillEffectEntity shockwave = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            shockwave.setPos(hitLoc.x, hitLoc.y + 0.06, hitLoc.z);
            shockwave.configure(livingOwner, SkillEffectEntity.KIND_GROUND_SHOCKWAVE, getThemeColor(),
                    isHaotianHammer() ? 1.75f : 1.45f, 0.0f, 6.2f, 20, Vec3.ZERO, isHaotianHammer() ? 1 : 0);
            level.addFreshEntity(shockwave);

            SkillEffectEntity lightning = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            lightning.setPos(hitLoc.x, hitLoc.y + 0.6, hitLoc.z);
            lightning.configure(livingOwner, SkillEffectEntity.KIND_HAKI_LIGHTNING, getThemeColor(),
                    1.85f, 0.0f, 5.5f, 24, Vec3.ZERO);
            level.addFreshEntity(lightning);
        }

        double blastRadius = isHaotianHammer() ? 6.6 : 5.4;
        AABB blastBox = new AABB(hitLoc, hitLoc).inflate(blastRadius, 4.2, blastRadius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, blastBox)) {
            if (target.getUUID().equals(ownerUuid) || !target.isAlive() || target.isSpectator()) continue;
            if (owner != null && target.isAlliedTo(owner)) continue;
            double dist = Math.hypot(target.getX() - hitLoc.x, target.getZ() - hitLoc.z);
            if (dist > blastRadius) continue;

            DamageSource src = owner instanceof Player p
                    ? damageSources().playerAttack(p)
                    : damageSources().indirectMagic(this, owner);
            target.hurtServer(level, src, impactDamage);
            double nx = dist > 0.1 ? (target.getX() - hitLoc.x) / dist : 0.0;
            double nz = dist > 0.1 ? (target.getZ() - hitLoc.z) / dist : 1.0;
            target.push(nx * 1.15, 0.52, nz * 1.15);
            target.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 40, 0));
            target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 95, 1));
        }

        level.playSound(null, hitLoc.x, hitLoc.y, hitLoc.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.3f, 0.78f);
        level.playSound(null, hitLoc.x, hitLoc.y, hitLoc.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.95f, 1.15f);
        level.playSound(null, hitLoc.x, hitLoc.y, hitLoc.z,
                isHaotianHammer() ? SoundEvents.ANVIL_LAND : SoundEvents.TRIDENT_THUNDER.value(),
                SoundSource.PLAYERS, 1.15f, 0.85f);

        if (owner instanceof ServerPlayer sp) {
            com.soulworld.douluo.network.ModNetworking.broadcastCinematic(sp, -1, 0.65f, 0.12f, 2, getThemeColor(), false);
        }
    }

    private boolean isWeakEjectableBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (pos.equals(embeddedBlockPos)) return false;
        if (level.getBlockEntity(pos) != null) return false;
        if (state.is(Blocks.BEDROCK) || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_PORTAL_FRAME)
                || state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)) {
            return false;
        }
        float speed = state.getDestroySpeed(level, pos);
        return speed >= 0.0f && speed <= 1.65f;
    }

    private void displaceWeakBlocks(ServerLevel level, Vec3 hitLoc, BlockPos centerPos) {
        int rad = isHaotianHammer() ? 3 : 2;
        double maxR = isHaotianHammer() ? 3.2 : 2.3;
        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    BlockPos p = centerPos.offset(dx, dy, dz);
                    double dist = Math.sqrt(dx * dx + dy * dy * 1.4 + dz * dz);
                    if (dist > maxR) continue;
                    BlockState state = level.getBlockState(p);
                    if (!isWeakEjectableBlock(level, p, state)) continue;
                    double chance = isHaotianHammer()
                            ? (0.78 - 0.34 * (dist / maxR))
                            : (0.50 - 0.24 * (dist / maxR));
                    if (this.random.nextDouble() <= chance) {
                        candidates.add(p);
                    }
                }
            }
        }

        int launched = 0;
        for (BlockPos p : candidates) {
            BlockState state = level.getBlockState(p);
            if (!isWeakEjectableBlock(level, p, state)) continue;
            BlockState placeState = state.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : state;
            double offX = p.getX() + 0.5 - hitLoc.x;
            double offZ = p.getZ() + 0.5 - hitLoc.z;
            double hDist = Math.hypot(offX, offZ);
            double nx = hDist > 0.05 ? offX / hDist : Math.cos(this.random.nextDouble() * Math.PI * 2.0);
            double nz = hDist > 0.05 ? offZ / hDist : Math.sin(this.random.nextDouble() * Math.PI * 2.0);

            if (launched < 14 && state.isCollisionShapeFullBlock(level, p)) {
                FallingBlockEntity fb = FallingBlockEntity.fall(level, p, placeState);
                fb.dropItem = false;
                double speed = 0.28 + this.random.nextDouble() * 0.26;
                double vy = 0.42 + this.random.nextDouble() * 0.28;
                fb.setDeltaMovement(nx * speed, vy, nz * speed);
                fb.hurtMarked = true;
                launched++;
            } else {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                placeRimDeposit(level, centerPos, nx, nz, maxR, placeState);
            }
        }
    }

    private void placeRimDeposit(ServerLevel level, BlockPos centerPos, double nx, double nz, double maxR, BlockState state) {
        double rimR = maxR + 0.8 + this.random.nextDouble() * 1.1;
        int rx = centerPos.getX() + (int) Math.round(nx * rimR);
        int rz = centerPos.getZ() + (int) Math.round(nz * rimR);
        for (int y = centerPos.getY() + 3; y >= centerPos.getY() - 2; y--) {
            BlockPos below = new BlockPos(rx, y - 1, rz);
            BlockPos target = new BlockPos(rx, y, rz);
            if (level.getBlockState(below).isSolid() && level.getBlockState(target).canBeReplaced()) {
                level.setBlock(target, state, Block.UPDATE_ALL);
                return;
            }
        }
    }

    private void partWaterAround(ServerLevel level, Vec3 center, double radius, int durationTicks, boolean spawnSplash) {
        int rCeil = (int) Math.ceil(radius);
        BlockPos cPos = BlockPos.containing(center);
        int partedCount = 0;
        for (int dx = -rCeil; dx <= rCeil; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -rCeil; dz <= rCeil; dz++) {
                    if (dx * dx + dy * dy * 1.5 + dz * dz > radius * radius) continue;
                    BlockPos p = cPos.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(p);
                    if (!st.getFluidState().is(FluidTags.WATER)) continue;

                    partedWaters.putIfAbsent(p.immutable(), new PartedWater(p.immutable(), st, this.tickCount + durationTicks));
                    if (st.hasProperty(BlockStateProperties.WATERLOGGED) && st.getValue(BlockStateProperties.WATERLOGGED)) {
                        level.setBlock(p, st.setValue(BlockStateProperties.WATERLOGGED, false), Block.UPDATE_CLIENTS);
                    } else if (st.is(Blocks.WATER)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    partedCount++;
                }
            }
        }
        if (partedCount > 0) {
            level.sendParticles(ParticleTypes.SPLASH, center.x, center.y + 0.35, center.z,
                    spawnSplash ? 42 : 12, radius * 0.48, 0.45, radius * 0.48, 0.24);
            level.sendParticles(ParticleTypes.BUBBLE_POP, center.x, center.y + 0.2, center.z,
                    spawnSplash ? 24 : 8, radius * 0.4, 0.35, radius * 0.4, 0.14);
            if (spawnSplash) {
                level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.25, center.z, 18, radius * 0.45, 0.18, radius * 0.45, 0.16);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.35f, 0.78f);
            }
        }
    }

    private void processPartedWaters(ServerLevel level) {
        if (partedWaters.isEmpty()) return;
        Iterator<Map.Entry<BlockPos, PartedWater>> it = partedWaters.entrySet().iterator();
        while (it.hasNext()) {
            PartedWater pw = it.next().getValue();
            if (this.tickCount >= pw.restoreTick()) {
                BlockState cur = level.getBlockState(pw.pos());
                if (cur.isAir() || (cur.hasProperty(BlockStateProperties.WATERLOGGED) && !cur.getValue(BlockStateProperties.WATERLOGGED))) {
                    level.setBlock(pw.pos(), pw.state(), Block.UPDATE_ALL);
                }
                it.remove();
            }
        }
    }

    private void restoreAllPartedWaters(ServerLevel level) {
        if (partedWaters.isEmpty()) return;
        for (PartedWater pw : partedWaters.values()) {
            BlockState cur = level.getBlockState(pw.pos());
            if (cur.isAir() || (cur.hasProperty(BlockStateProperties.WATERLOGGED) && !cur.getValue(BlockStateProperties.WATERLOGGED))) {
                level.setBlock(pw.pos(), pw.state(), Block.UPDATE_ALL);
            }
        }
        partedWaters.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level() instanceof ServerLevel sl) {
            restoreAllPartedWaters(sl);
        }
        super.remove(reason);
    }

    private void tickEmbeddedAftermath(ServerLevel level) {
        int embedAge = this.tickCount - embedTick;
        Vec3 hitLoc = getHitPoint();
        Entity owner = level.getEntity(ownerUuid);

        if (embedAge % 15 == 0) {
            double hazardR = 4.6;
            AABB box = new AABB(hitLoc, hitLoc).inflate(hazardR, 3.2, hazardR);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (target.getUUID().equals(ownerUuid) || !target.isAlive() || target.isSpectator()) continue;
                if (owner != null && target.isAlliedTo(owner)) continue;
                double d = target.position().distanceTo(hitLoc);
                if (d > hazardR) continue;

                DamageSource src = owner instanceof Player p
                        ? damageSources().playerAttack(p)
                        : damageSources().indirectMagic(this, owner);
                target.hurtServer(level, src, Math.max(3.0f, impactDamage * 0.24f));
                target.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 14, 0));
                double nx = d > 0.1 ? (target.getX() - hitLoc.x) / d : 0.0;
                double nz = d > 0.1 ? (target.getZ() - hitLoc.z) / d : 1.0;
                target.push(nx * 0.35, 0.18, nz * 0.35);

                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        10, 0.25, 0.25, 0.25, 0.12);
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.65f, 1.45f);
            }
        }

        if (embedAge % 34 == 10) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitLoc.x, hitLoc.y + 0.5, hitLoc.z, 18, 1.4, 0.8, 1.4, 0.18);
            level.playSound(null, hitLoc.x, hitLoc.y, hitLoc.z,
                    SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.42f, 1.35f);
        }

        if (embedAge >= 10 && owner instanceof ServerPlayer ownerPlayer && ownerPlayer.isAlive()) {
            double distSqToBody = ownerPlayer.position().distanceToSqr(this.position());
            double distSqToHit = ownerPlayer.position().distanceToSqr(hitLoc);
            if (Math.min(distSqToBody, distSqToHit) <= 2.35 * 2.35) {
                SkillExecutor.recoverThrownToolSoul(ownerPlayer, this);
            }
        }
    }

    private void spawnClientAmbientParticles() {
        if (!isEmbedded()) {
            this.level().addParticle(isHaotianHammer() ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            return;
        }
        if (this.tickCount % 3 == 0) {
            Vec3 hit = getHitPoint();
            double ang = this.random.nextDouble() * Math.PI * 2.0;
            double r = 0.6 + this.random.nextDouble() * 2.8;
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                    hit.x + Math.cos(ang) * r,
                    hit.y + 0.15 + this.random.nextDouble() * 1.1,
                    hit.z + Math.sin(ang) * r,
                    0, 0.04, 0);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer sp) || !isEmbedded()) {
            return InteractionResult.PASS;
        }
        if (sp.getUUID().equals(ownerUuid)) {
            SkillExecutor.recoverThrownToolSoul(sp, this);
            return InteractionResult.CONSUME;
        }
        sp.displayClientMessage(Component.translatable("message.soulworld.not_weapon_owner").withStyle(ChatFormatting.RED), true);
        Vec3 push = sp.position().subtract(this.position()).normalize();
        sp.push(push.x * 0.5, 0.25, push.z * 0.5);
        level().playSound(null, sp.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.8f, 1.6f);
        return InteractionResult.FAIL;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(DATA_SOUL_ID, input.getStringOr("soul_id", MartialSoulType.HAOTIAN_HAMMER.id()));
        this.entityData.set(DATA_EMBEDDED, input.getBooleanOr("embedded", false));
        this.entityData.set(DATA_DIR_X, input.getFloatOr("dx", 0.0f));
        this.entityData.set(DATA_DIR_Y, input.getFloatOr("dy", -1.0f));
        this.entityData.set(DATA_DIR_Z, input.getFloatOr("dz", 0.0f));
        this.entityData.set(DATA_TWIST_YAW, input.getFloatOr("twist", 0.0f));
        this.entityData.set(DATA_HIT_X, input.getFloatOr("hx", (float) getX()));
        this.entityData.set(DATA_HIT_Y, input.getFloatOr("hy", (float) getY()));
        this.entityData.set(DATA_HIT_Z, input.getFloatOr("hz", (float) getZ()));
        this.ownerUuid = input.read("owner", UUIDUtil.CODEC).orElse(new UUID(0L, 0L));
        this.soulSlotIndex = input.getIntOr("soul_slot", -1);
        this.impactDamage = input.getFloatOr("impact_dmg", 18.0f);
        this.embedTick = input.getIntOr("embed_tick", -1);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putString("soul_id", getSoulId());
        output.putBoolean("embedded", isEmbedded());
        output.putFloat("dx", getDirX());
        output.putFloat("dy", getDirY());
        output.putFloat("dz", getDirZ());
        output.putFloat("twist", getTwistYaw());
        output.putFloat("hx", entityData.get(DATA_HIT_X));
        output.putFloat("hy", entityData.get(DATA_HIT_Y));
        output.putFloat("hz", entityData.get(DATA_HIT_Z));
        output.store("owner", UUIDUtil.CODEC, ownerUuid);
        output.putInt("soul_slot", soulSlotIndex);
        output.putFloat("impact_dmg", impactDamage);
        output.putInt("embed_tick", embedTick);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("idle_controller", 0, state -> state.setAndContinue(IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
