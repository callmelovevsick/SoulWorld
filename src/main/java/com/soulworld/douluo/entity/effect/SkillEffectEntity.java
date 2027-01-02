package com.soulworld.douluo.entity.effect;

import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModMobEffects;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SkillEffectEntity extends Entity implements GeoEntity {
    public static final int KIND_FALLING_HAMMER = 0;
    public static final int KIND_ENERGY_WAVE = 1;
    public static final int KIND_VINE_PRISON = 2;
    public static final int KIND_FLYING_SWORD = 3;
    public static final int KIND_DOMAIN_AURA = 4;
    public static final int KIND_METEOR_ORB = 5;
    public static final int KIND_EARTH_SHATTER = 6;
    public static final int KIND_SWORD_RAIN = 7;

    public static final int KIND_AVATAR_HAOTIAN = 8;
    public static final int KIND_AVATAR_BLUE_SILVER = 9;
    public static final int KIND_AVATAR_WHITE_TIGER = 10;
    public static final int KIND_AVATAR_SEVEN_KILL = 11;

    public static final int KIND_SLASH_ARC = 12;
    public static final int KIND_MAGIC_CIRCLE = 13;
    public static final int KIND_GROUND_SHOCKWAVE = 14;
    public static final int KIND_AIR_SHOCK_WAVE = 15;
    public static final int KIND_HAKI_LIGHTNING = 16;
    public static final int KIND_HIT_SPARK = 17;
    public static final int KIND_JUDGMENT_CUT = 18;
    public static final int KIND_DEATH_GOD_DOMAIN = 19;

    public static final int CIRCLE_PLAIN = 0;
    public static final int CIRCLE_ULT_HAMMER = 1;
    public static final int CIRCLE_ULT_VINE = 2;
    public static final int CIRCLE_ULT_TIGER = 3;
    public static final int CIRCLE_ULT_SWORD = 4;
    public static final int CIRCLE_SWORD_VOLLEY = 5;

    public static boolean isSoulAvatarKind(int kind) {
        return kind >= KIND_AVATAR_HAOTIAN && kind <= KIND_AVATAR_SEVEN_KILL;
    }

    public static int avatarKindFor(MartialSoulType soulType) {
        return switch (soulType) {
            case HAOTIAN_HAMMER -> KIND_AVATAR_HAOTIAN;
            case BLUE_SILVER_GRASS -> KIND_AVATAR_BLUE_SILVER;
            case WHITE_TIGER -> KIND_AVATAR_WHITE_TIGER;
            case SEVEN_KILL_SWORD -> KIND_AVATAR_SEVEN_KILL;
        };
    }

    public static void spawnEarthShatter(ServerLevel level, LivingEntity owner, Vec3 pos, float scale) {
        SkillEffectEntity shatter = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
        shatter.setPos(pos.x, pos.y, pos.z);
        shatter.configure(owner, KIND_EARTH_SHATTER, 0xFFFFFFFF, scale, 0.0f, 4.5f * scale, 34, Vec3.ZERO);
        level.addFreshEntity(shatter);
    }

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SkillEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLOR = SynchedEntityData.defineId(SkillEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE = SynchedEntityData.defineId(SkillEffectEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(SkillEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE = SynchedEntityData.defineId(SkillEffectEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(SkillEffectEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation SPIN_ANIM = RawAnimation.begin().thenLoop("spin");
    private static final RawAnimation VFX_SPAWN_ANIM = RawAnimation.begin().thenPlay("spawn").thenLoop("spin");
    private static final RawAnimation VFX_END_ANIM = RawAnimation.begin().thenPlayAndHold("end");
    private static final RawAnimation DEATH_GOD_PULSE = RawAnimation.begin().thenPlay("pulse");
    private static final RawAnimation DEATH_GOD_SUSTAIN = RawAnimation.begin().thenPlay("spawn").thenLoop("sustain");
    private static final RawAnimation AVATAR_SPAWN = RawAnimation.begin().thenPlay("spawn").thenLoop("idle");
    private static final RawAnimation AVATAR_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation AVATAR_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation AVATAR_ATTACK = RawAnimation.begin().thenPlay("attack");

    public static java.util.function.IntPredicate clientActionCheck = id -> false;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID ownerUuid = new UUID(0L, 0L);
    private float damage = 10.0f;
    private float radius = 3.0f;
    private int lifeTicks = 60;
    private boolean exploded = false;
    private final Set<Integer> slashHitIds = new HashSet<>();

    public SkillEffectEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(LivingEntity owner, int kind, int color, float scale, float damage, float radius, int lifeTicks, Vec3 velocity) {
        configure(owner, kind, color, scale, damage, radius, lifeTicks, velocity, 0);
    }

    public void configure(LivingEntity owner, int kind, int color, float scale, float damage, float radius, int lifeTicks, Vec3 velocity, int variant) {
        this.ownerUuid = owner.getUUID();
        this.entityData.set(DATA_KIND, kind);
        this.entityData.set(DATA_COLOR, color);
        this.entityData.set(DATA_SCALE, scale);
        this.entityData.set(DATA_VARIANT, variant);
        this.entityData.set(DATA_LIFE, lifeTicks);
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        this.damage = damage;
        this.radius = radius;
        this.lifeTicks = lifeTicks;
        this.setDeltaMovement(velocity);
        this.setYRot(owner.getYRot());
        this.setXRot(owner.getXRot());
    }

    public int getOwnerEntityId() {
        return entityData.get(DATA_OWNER_ID);
    }

    public int getKind() {
        return entityData.get(DATA_KIND);
    }

    public int getEffectColor() {
        return entityData.get(DATA_COLOR);
    }

    public float getEffectScale() {
        return entityData.get(DATA_SCALE);
    }

    public int getVariant() {
        return entityData.get(DATA_VARIANT);
    }

    public int getMaxLifeTicks() {
        return Math.max(1, entityData.get(DATA_LIFE));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, KIND_ENERGY_WAVE);
        builder.define(DATA_COLOR, 0xFF3FA9FF);
        builder.define(DATA_SCALE, 1.0f);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_LIFE, 60);
        builder.define(DATA_OWNER_ID, -1);
    }

    @Override
    public void tick() {
        super.tick();
        int kind = getKind();
        if (this.level().isClientSide()) {

            if (isSoulAvatarKind(kind)) {
                Entity owner = this.level().getEntity(getOwnerEntityId());
                if (owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
                    float bodyYawRad = (float) Math.toRadians(livingOwner.yBodyRot);
                    double distBack = (kind == KIND_AVATAR_HAOTIAN) ? 1.45 : 2.35;
                    double yLift = (kind == KIND_AVATAR_HAOTIAN) ? 0.55 : 0.35;
                    double backX = Math.sin(bodyYawRad) * distBack;
                    double backZ = -Math.cos(bodyYawRad) * distBack;
                    this.setPos(livingOwner.getX() + backX, livingOwner.getY() + yLift, livingOwner.getZ() + backZ);
                    this.setYRot(livingOwner.yBodyRot);
                }
            } else if ((kind == KIND_DEATH_GOD_DOMAIN && getVariant() == 1) || kind == KIND_DOMAIN_AURA) {
                Entity owner = this.level().getEntity(getOwnerEntityId());
                if (owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
                    this.setPos(livingOwner.getX(), livingOwner.getY(), livingOwner.getZ());
                }
            }
            spawnClientParticles();
            return;
        }

        ServerLevel serverLevel = (ServerLevel) this.level();
        Entity owner = serverLevel.getEntity(ownerUuid);

        if (isSoulAvatarKind(kind)) {
            if (owner instanceof LivingEntity livingOwner && livingOwner.isAlive()
                    && livingOwner.hasEffect(ModMobEffects.SOUL_AVATAR)) {
                float bodyYawRad = (float) Math.toRadians(livingOwner.yBodyRot);
                double distBack = (kind == KIND_AVATAR_HAOTIAN) ? 1.45 : 2.35;
                double yLift = (kind == KIND_AVATAR_HAOTIAN) ? 0.55 : 0.35;
                double backX = Math.sin(bodyYawRad) * distBack;
                double backZ = -Math.cos(bodyYawRad) * distBack;
                this.setPos(livingOwner.getX() + backX, livingOwner.getY() + yLift, livingOwner.getZ() + backZ);
                this.setYRot(livingOwner.yBodyRot);
            } else {
                this.discard();
                return;
            }
        } else if (kind == KIND_GROUND_SHOCKWAVE || kind == KIND_HAKI_LIGHTNING || kind == KIND_HIT_SPARK || kind == KIND_JUDGMENT_CUT) {

            if (kind == KIND_HAKI_LIGHTNING && owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
                this.setPos(livingOwner.getX(), livingOwner.getY() + 1.0, livingOwner.getZ());
            }
        } else if (kind == KIND_AIR_SHOCK_WAVE) {

            Vec3 vel = this.getDeltaMovement();
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            if (damage > 0 && this.tickCount % 2 == 1) {
                AABB area = this.getBoundingBox().inflate(radius, 2.2, radius);
                for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (isValidTarget(owner, target)) {
                        DamageSource src = owner instanceof Player p
                                ? damageSources().playerAttack(p)
                                : damageSources().indirectMagic(this, owner);
                        target.hurtServer(serverLevel, src, damage * 0.45f);
                        target.push(vel.x * 0.65, 0.32, vel.z * 0.65);
                    }
                }
            }
        } else if (kind == KIND_SLASH_ARC) {

            Vec3 vel = this.getDeltaMovement();
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
            if (damage > 0 && this.tickCount <= 5 && owner instanceof Player ownerPlayer) {
                AABB area = this.getBoundingBox().inflate(Math.max(1.8, radius * 0.72), 1.9, Math.max(1.8, radius * 0.72));
                Vec3 fwd = vel.lengthSqr() > 1e-5 ? vel.normalize() : Vec3.directionFromRotation(0.0f, owner.getYRot());
                for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (!isValidTarget(owner, target) || !slashHitIds.add(target.getId())) continue;

                    if (target.invulnerableTime > 15 && target.getLastHurtByMob() == ownerPlayer) {
                        continue;
                    }
                    Vec3 toTarget = target.position().add(0, target.getBbHeight() * 0.45, 0).subtract(ownerPlayer.position().add(0, 0.9, 0));
                    if (toTarget.horizontalDistanceSqr() > 0.25 && toTarget.normalize().dot(fwd) < -0.15) {
                        continue;
                    }
                    target.hurtServer(serverLevel, damageSources().playerAttack(ownerPlayer), damage);
                    target.push(fwd.x * 0.36, 0.14, fwd.z * 0.36);

                    SkillEffectEntity spark = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), serverLevel);
                    spark.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ());
                    spark.configure(ownerPlayer, KIND_HIT_SPARK, getEffectColor(), 1.1f, 0.0f, 1.0f, 7, Vec3.ZERO);
                    serverLevel.addFreshEntity(spark);
                }
            }
        } else if (kind == KIND_MAGIC_CIRCLE) {
            tickMultiStageChoreography(serverLevel, owner);
        } else if (kind == KIND_DOMAIN_AURA) {
            if (owner instanceof LivingEntity livingOwner && livingOwner.isAlive()) {
                this.setPos(livingOwner.getX(), livingOwner.getY(), livingOwner.getZ());
                if (this.tickCount % 10 == 0 && damage > 0) {
                    applyDomainPulse(serverLevel, livingOwner);
                }
            } else {
                this.discard();
                return;
            }
        } else if (kind == KIND_DEATH_GOD_DOMAIN) {
            if (getVariant() == 1) {

                if (owner instanceof LivingEntity livingOwner && livingOwner.isAlive()
                        && livingOwner.hasEffect(ModMobEffects.DEATH_GOD_DOMAIN)) {
                    this.setPos(livingOwner.getX(), livingOwner.getY(), livingOwner.getZ());
                    if (this.tickCount % 15 == 0) {
                        applyDeathGodSustainPulse(serverLevel, livingOwner);
                    }
                } else {
                    this.discard();
                    return;
                }
            } else {

                float prog = Math.min(1.0f, this.tickCount / 22.0f);
                double waveRadius = 2.0 + prog * Math.max(11.5, radius);
                if (this.tickCount <= 20 && this.tickCount % 3 == 1 && owner instanceof LivingEntity livingOwner) {
                    AABB waveBox = this.getBoundingBox().inflate(waveRadius, 4.2, waveRadius);
                    for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, waveBox)) {
                        if (!isValidTarget(owner, target)) continue;
                        double dHoriz = Math.hypot(target.getX() - this.getX(), target.getZ() - this.getZ());
                        if (dHoriz <= waveRadius && slashHitIds.add(target.getId())) {
                            DamageSource src = livingOwner instanceof Player p
                                    ? damageSources().playerAttack(p)
                                    : damageSources().indirectMagic(this, owner);
                            if (damage > 0) {
                                target.hurtServer(serverLevel, src, damage);
                            }
                            double nx = dHoriz > 0.1 ? (target.getX() - this.getX()) / dHoriz : 0.0;
                            double nz = dHoriz > 0.1 ? (target.getZ() - this.getZ()) / dHoriz : 1.0;
                            target.push(nx * 1.15, 0.42, nz * 1.15);
                            target.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 55, 0));
                            target.addEffect(new MobEffectInstance(ModMobEffects.DOMAIN_PRESSURE, 90, 1));
                            serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                                    6, 0.25, 0.25, 0.25, 0.04);
                        }
                    }
                }
            }
        } else if (kind == KIND_EARTH_SHATTER) {
            if (this.tickCount == 1) {
                serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 0.62f);
            }
        } else if (kind == KIND_VINE_PRISON) {
            if (this.tickCount % 15 == 0 && damage > 0) {
                AABB area = this.getBoundingBox().inflate(radius, 2.8, radius);
                for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
                    if (isValidTarget(owner, target)) {
                        target.hurtServer(serverLevel, damageSources().indirectMagic(this, owner), damage * 0.45f);
                        target.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BIND, 45, 1));
                    }
                }
            }
        } else {
            Vec3 vel = this.getDeltaMovement();
            Vec3 next = this.position().add(vel);
            this.setPos(next.x, next.y, next.z);

            if (damage > 0) {
                AABB hitBox = this.getBoundingBox().inflate(Math.max(1.1, radius * 0.52));
                List<LivingEntity> hits = serverLevel.getEntitiesOfClass(LivingEntity.class, hitBox);
                boolean hitSomething = false;
                for (LivingEntity target : hits) {
                    if (isValidTarget(owner, target)) {
                        impactAt(serverLevel, owner, target.position());
                        hitSomething = true;
                        if (kind != KIND_FLYING_SWORD && kind != KIND_ENERGY_WAVE) {
                            break;
                        }
                    }
                }
                if (!hitSomething && !serverLevel.isEmptyBlock(this.blockPosition()) && !exploded && this.tickCount > 2) {
                    impactAt(serverLevel, owner, this.position());
                    exploded = true;
                    this.discard();
                    return;
                }
            }
        }

        if (this.tickCount >= lifeTicks) {
            this.discard();
        }
    }

    private void tickMultiStageChoreography(ServerLevel level, Entity owner) {
        if (!(owner instanceof LivingEntity livingOwner)) return;
        int mode = getVariant();
        int col = getEffectColor();

        switch (mode) {
            case CIRCLE_ULT_SWORD, CIRCLE_SWORD_VOLLEY -> {
                boolean isUlt = (mode == CIRCLE_ULT_SWORD);

                if (this.tickCount >= 5 && this.tickCount <= 21 && (this.tickCount - 5) % 2 == 0) {
                    int idx = (this.tickCount - 5) / 2;
                    double ang = (Math.PI * 2.0 * idx) / 9.0;
                    double r = isUlt ? 6.2 : 4.4;
                    double sx = this.getX() + Math.cos(ang) * r;
                    double sz = this.getZ() + Math.sin(ang) * r;
                    SkillEffectEntity sword = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    sword.setPos(sx, this.getY() + 9.0, sz);
                    sword.configure(livingOwner, KIND_SWORD_RAIN, col, isUlt ? 1.15f : 0.95f,
                            damage * 0.22f, 2.6f, 34, new Vec3(0, -0.95, 0));
                    level.addFreshEntity(sword);
                    level.playSound(null, sx, this.getY(), sz, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.35f + idx * 0.04f);
                }

                if (this.tickCount == 25) {
                    SkillEffectEntity giantSword = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    giantSword.setPos(this.getX(), this.getY() + 13.0, this.getZ());
                    giantSword.configure(livingOwner, KIND_SWORD_RAIN, col, isUlt ? 3.25f : 2.2f,
                            0.0f, radius, 34, new Vec3(0, -1.15, 0));
                    level.addFreshEntity(giantSword);
                    level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.1f, 1.3f);
                }
                if (this.tickCount == 34) {
                    detonateChoreography(level, livingOwner, isUlt, 0xFF7DD3FC, true);
                }
            }
            case CIRCLE_ULT_HAMMER -> {

                if (this.tickCount == 12) {
                    SkillEffectEntity hammer = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    hammer.setPos(this.getX(), this.getY() + 14.0, this.getZ());
                    hammer.configure(livingOwner, KIND_FALLING_HAMMER, col, 3.2f, 0.0f, radius, 36, new Vec3(0, -1.12, 0));
                    level.addFreshEntity(hammer);
                    level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.3f, 0.75f);
                }
                if (this.tickCount == 24) {
                    detonateChoreography(level, livingOwner, true, 0xFF38BDF8, true);
                }
            }
            case CIRCLE_ULT_VINE -> {

                if (this.tickCount == 8) {
                    for (int i = 0; i < 4; i++) {
                        double a = i * (Math.PI * 0.5);
                        SkillEffectEntity subCage = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                        subCage.setPos(this.getX() + Math.cos(a) * 4.8, this.getY(), this.getZ() + Math.sin(a) * 4.8);
                        subCage.configure(livingOwner, KIND_VINE_PRISON, col, 1.45f, damage * 0.25f, 3.4f, 44, Vec3.ZERO);
                        level.addFreshEntity(subCage);
                    }
                }
                if (this.tickCount == 16) {
                    SkillEffectEntity megaCage = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    megaCage.setPos(this.getX(), this.getY(), this.getZ());
                    megaCage.configure(livingOwner, KIND_VINE_PRISON, col, 2.75f, damage * 0.55f, radius, 54, Vec3.ZERO);
                    level.addFreshEntity(megaCage);
                    detonateChoreography(level, livingOwner, true, 0xFF34D399, false);
                }
            }
            case CIRCLE_ULT_TIGER -> {

                if (this.tickCount >= 4 && this.tickCount <= 14 && this.tickCount % 2 == 0) {
                    int idx = (this.tickCount - 4) / 2;
                    double a = (Math.PI * 2.0 * idx) / 6.0;
                    SkillEffectEntity met = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    met.setPos(this.getX() + Math.cos(a) * 5.2, this.getY() + 10.5, this.getZ() + Math.sin(a) * 5.2);
                    met.configure(livingOwner, KIND_METEOR_ORB, col, 1.55f, damage * 0.28f, 3.2f, 32, new Vec3(0, -0.95, 0));
                    level.addFreshEntity(met);
                }
                if (this.tickCount == 19) {
                    SkillEffectEntity clawStorm = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    clawStorm.setPos(this.getX(), this.getY() + 0.6, this.getZ());
                    clawStorm.configure(livingOwner, KIND_ENERGY_WAVE, col, 3.1f, 0.0f, radius, 28, Vec3.ZERO);
                    clawStorm.setYRot(this.getYRot());
                    level.addFreshEntity(clawStorm);
                    detonateChoreography(level, livingOwner, true, 0xFFFBBF24, true);
                }
            }
            default -> {
            }
        }
    }

    private void detonateChoreography(ServerLevel level, LivingEntity livingOwner, boolean isUlt, int flashColor, boolean monochrome) {
        Vec3 center = this.position();
        AABB area = new AABB(center, center).inflate(radius, 4.5, radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (isValidTarget(livingOwner, target)) {
                DamageSource src = livingOwner instanceof Player p
                        ? damageSources().playerAttack(p)
                        : damageSources().indirectMagic(this, livingOwner);
                target.hurtServer(level, src, damage);
                target.push(0, 0.65, 0);
                if (getVariant() == CIRCLE_ULT_VINE) {
                    target.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BIND, 100, 2));
                } else {
                    target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 90, 1));
                }
            }
        }
        spawnEarthShatter(level, livingOwner, center, isUlt ? 2.15f : 1.5f);
        if (getVariant() == CIRCLE_ULT_SWORD) {
            SkillEffectEntity jcut = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            jcut.setPos(center.x, center.y + 0.6, center.z);
            jcut.configure(livingOwner, KIND_JUDGMENT_CUT, 0xFF7DD3FC, 2.35f, 0.0f, radius, 18, Vec3.ZERO);
            level.addFreshEntity(jcut);
        } else if (isUlt) {
            SkillEffectEntity haki = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            haki.setPos(center.x, center.y + 1.2, center.z);
            haki.configure(livingOwner, KIND_HAKI_LIGHTNING, flashColor, 2.15f, 0.0f, radius, 20, Vec3.ZERO);
            level.addFreshEntity(haki);
        }
        level.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 1.5, center.z, isUlt ? 4 : 2, 1.2, 0.6, 1.2, 0.0);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 2, 0.8, 0.4, 0.8, 0.0);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4f, 0.78f);
        if (livingOwner instanceof ServerPlayer sp) {
            ModNetworking.broadcastCinematic(sp, -1, isUlt ? 0.95f : 0.65f, isUlt ? 0.22f : 0.14f,
                    isUlt ? 4 : 2, flashColor, monochrome && isUlt);
        }
    }

    private void applyDomainPulse(ServerLevel level, LivingEntity owner) {
        AABB area = this.getBoundingBox().inflate(radius, 4.5, radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (entity == owner) {
                entity.heal(1.5f);
                continue;
            }
            if (isValidTarget(owner, entity)) {
                entity.addEffect(new MobEffectInstance(ModMobEffects.DOMAIN_PRESSURE, 35, 0));
                if (damage > 0) {
                    entity.hurtServer(level, damageSources().indirectMagic(this, owner), damage * 0.35f);
                }
            }
        }
    }

    private void applyDeathGodSustainPulse(ServerLevel level, LivingEntity owner) {
        double r = Math.max(10.5, radius);
        AABB area = this.getBoundingBox().inflate(r, 4.5, r);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!isValidTarget(owner, entity)) continue;
            double d = Math.hypot(entity.getX() - this.getX(), entity.getZ() - this.getZ());
            if (d > r) continue;
            entity.addEffect(new MobEffectInstance(ModMobEffects.DOMAIN_PRESSURE, 40, 1));
            if (slashHitIds.add(entity.getId())) {

                entity.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 30, 0));
                entity.push((entity.getX() - this.getX()) * 0.12, 0.25, (entity.getZ() - this.getZ()) * 0.12);
            }
            if (damage > 0) {
                DamageSource src = owner instanceof Player p
                        ? damageSources().playerAttack(p)
                        : damageSources().indirectMagic(this, owner);
                entity.hurtServer(level, src, damage);
            }
        }
    }

    private void impactAt(ServerLevel level, Entity owner, Vec3 center) {
        AABB area = new AABB(center, center).inflate(radius, Math.max(2.4, radius * 0.65), radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (isValidTarget(owner, target)) {
                DamageSource src = owner instanceof Player p
                        ? damageSources().playerAttack(p)
                        : damageSources().indirectMagic(this, owner);
                target.hurtServer(level, src, damage);
                if (getKind() == KIND_FALLING_HAMMER) {
                    target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 80, 1));
                    target.push(0, 0.55, 0);
                }
            }
        }
        int kind = getKind();
        level.playSound(null, center.x, center.y, center.z,
                (kind == KIND_FALLING_HAMMER || kind == KIND_METEOR_ORB)
                        ? SoundEvents.GENERIC_EXPLODE.value()
                        : SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 1.15f, 0.85f);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.6, center.z, 4, 0.6, 0.3, 0.6, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.7, center.z, 26, radius * 0.4, 0.5, radius * 0.4, 0.09);
        if ((kind == KIND_FALLING_HAMMER || kind == KIND_METEOR_ORB || kind == KIND_SWORD_RAIN)
                && owner instanceof LivingEntity livingOwner) {
            spawnEarthShatter(level, livingOwner, center, Math.max(1.05f, getEffectScale() * 0.72f));
            if (owner instanceof ServerPlayer sp && getEffectScale() >= 1.5f) {
                ModNetworking.broadcastCinematic(sp, -1, 0.55f, 0.09f, 0, 0xFFFFFFFF, false);
            }
        }
    }

    private boolean isValidTarget(Entity owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || target.isSpectator()) return false;
        if (owner != null && target.isAlliedTo(owner)) return false;
        return true;
    }

    private void spawnClientParticles() {
        int kind = getKind();
        float s = Math.max(0.8f, getEffectScale());
        var rng = this.level().random;

        if (kind == KIND_GROUND_SHOCKWAVE) {
            if (this.tickCount <= 8) {
                ParticleOptions stoneBreak = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
                double r = 0.6 + (this.tickCount / 8.0) * 3.8 * s;
                for (int i = 0; i < 8; i++) {
                    double a = (Math.PI * 2.0 * i) / 8.0 + this.tickCount * 0.25;
                    this.level().addParticle(i % 2 == 0 ? stoneBreak : ParticleTypes.ELECTRIC_SPARK,
                            this.getX() + Math.cos(a) * r, this.getY() + 0.18, this.getZ() + Math.sin(a) * r,
                            Math.cos(a) * 0.14, 0.22, Math.sin(a) * 0.14);
                }
            }
            return;
        }
        if (kind == KIND_AIR_SHOCK_WAVE) {
            ParticleOptions stoneBreak = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS_BLOCK.defaultBlockState());
            for (int i = 0; i < 6; i++) {
                double spread = (rng.nextDouble() - 0.5) * 2.4 * s;
                this.level().addParticle(i % 2 == 0 ? ParticleTypes.CLOUD : stoneBreak,
                        this.getX() + spread, this.getY() + 0.25 + rng.nextDouble() * 0.7, this.getZ() + spread,
                        (rng.nextDouble() - 0.5) * 0.14, 0.18, (rng.nextDouble() - 0.5) * 0.14);
            }
            return;
        }
        if (kind == KIND_HAKI_LIGHTNING) {
            for (int i = 0; i < 5; i++) {
                double a = rng.nextDouble() * Math.PI * 2.0;
                double r = 0.8 + rng.nextDouble() * 2.2 * s;
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + Math.cos(a) * r, this.getY() + (rng.nextDouble() - 0.5) * 2.0, this.getZ() + Math.sin(a) * r,
                        Math.cos(a) * 0.16, 0.08, Math.sin(a) * 0.16);
            }
            return;
        }
        if (kind == KIND_HIT_SPARK) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(ParticleTypes.CRIT,
                        this.getX(), this.getY(), this.getZ(),
                        (rng.nextDouble() - 0.5) * 0.45, (rng.nextDouble() - 0.5) * 0.45, (rng.nextDouble() - 0.5) * 0.45);
            }
            return;
        }
        if (kind == KIND_JUDGMENT_CUT) {
            for (int i = 0; i < 8; i++) {
                double ox = (rng.nextDouble() - 0.5) * 4.5 * s;
                double oy = (rng.nextDouble() - 0.5) * 3.0 * s;
                double oz = (rng.nextDouble() - 0.5) * 4.5 * s;
                this.level().addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + ox, this.getY() + oy, this.getZ() + oz, 0, 0.02, 0);
            }
            return;
        }
        if (kind == KIND_SLASH_ARC) {

            for (int i = 0; i < 6; i++) {
                double a = rng.nextDouble() * Math.PI * 2.0;
                double r = (0.9 + rng.nextDouble() * 1.4) * s;
                this.level().addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + Math.cos(a) * r,
                        this.getY() + (rng.nextDouble() - 0.5) * 0.9,
                        this.getZ() + Math.sin(a) * r,
                        Math.cos(a) * 0.12, 0.06, Math.sin(a) * 0.12);
            }
            return;
        }
        if (isSoulAvatarKind(kind)) {
            if (this.tickCount % 3 == 0) {
                ParticleOptions p = switch (kind) {
                    case KIND_AVATAR_HAOTIAN -> ParticleTypes.ELECTRIC_SPARK;
                    case KIND_AVATAR_BLUE_SILVER -> ParticleTypes.GLOW;
                    case KIND_AVATAR_WHITE_TIGER -> ParticleTypes.END_ROD;
                    default -> ParticleTypes.SOUL_FIRE_FLAME;
                };
                for (int i = 0; i < 3; i++) {
                    double a = this.tickCount * 0.2 + i * 2.09;
                    this.level().addParticle(p,
                            this.getX() + Math.cos(a) * 1.8,
                            this.getY() + 1.0 + rng.nextDouble() * 2.5,
                            this.getZ() + Math.sin(a) * 1.8,
                            0, 0.06, 0);
                }
            }
            return;
        }
        if (kind == KIND_MAGIC_CIRCLE) {
            for (int i = 0; i < 6; i++) {
                double a = (this.tickCount * 0.24) + i * (Math.PI / 3.0);
                double r = Math.min(8.5, s * 2.8);
                this.level().addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + Math.cos(a) * r,
                        this.getY() + 0.25 + rng.nextDouble() * 2.4,
                        this.getZ() + Math.sin(a) * r,
                        0, 0.14, 0);
            }
            return;
        }

        switch (kind) {
            case KIND_EARTH_SHATTER -> {
                if (this.tickCount <= 16) {
                    ParticleOptions stoneBreak = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());
                    ParticleOptions dirtBreak = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRASS_BLOCK.defaultBlockState());
                    for (int i = 0; i < 6; i++) {
                        double a = rng.nextDouble() * Math.PI * 2.0;
                        double r = 0.7 + rng.nextDouble() * 2.4 * s;
                        this.level().addParticle(i % 2 == 0 ? stoneBreak : dirtBreak,
                                this.getX() + Math.cos(a) * r, this.getY() + 0.35, this.getZ() + Math.sin(a) * r,
                                Math.cos(a) * 0.22, 0.32 + rng.nextDouble() * 0.2, Math.sin(a) * 0.22);
                    }
                    for (int i = 0; i < 4; i++) {
                        double a = rng.nextDouble() * Math.PI * 2.0;
                        double r = 0.5 + rng.nextDouble() * 1.9 * s;
                        this.level().addParticle(ParticleTypes.FLAME,
                                this.getX() + Math.cos(a) * r, this.getY() + 0.2, this.getZ() + Math.sin(a) * r,
                                Math.cos(a) * 0.1, 0.16, Math.sin(a) * 0.1);
                    }
                } else if (this.tickCount % 2 == 0) {
                    this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            this.getX() + (rng.nextDouble() - 0.5) * 2.8 * s,
                            this.getY() + 0.25,
                            this.getZ() + (rng.nextDouble() - 0.5) * 2.8 * s,
                            0, 0.05, 0);
                }
            }
            case KIND_FALLING_HAMMER -> {
                for (int i = 0; i < 5; i++) {
                    double a = this.tickCount * 0.45 + i * (Math.PI * 2.0 / 5.0);
                    double r = 1.4 * s;
                    this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                            this.getX() + Math.cos(a) * r, this.getY() + 0.8, this.getZ() + Math.sin(a) * r,
                            0, 0.12, 0);
                    if (i % 2 == 0) {
                        this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                                this.getX() + Math.cos(a) * r * 0.7, this.getY() + 0.5, this.getZ() + Math.sin(a) * r * 0.7,
                                0, 0.08, 0);
                    }
                }
            }
            case KIND_VINE_PRISON -> {
                for (int i = 0; i < 5; i++) {
                    double a = this.tickCount * 0.22 + i * (Math.PI * 2.0 / 5.0);
                    double r = 1.45 * s;
                    this.level().addParticle(i % 2 == 0 ? ParticleTypes.GLOW : ParticleTypes.END_ROD,
                            this.getX() + Math.cos(a) * r,
                            this.getY() + 0.4 + rng.nextDouble() * 1.8 * s,
                            this.getZ() + Math.sin(a) * r,
                            0, 0.06, 0);
                }
            }
            case KIND_FLYING_SWORD -> {
                for (int i = 0; i < 5; i++) {
                    double spread = (rng.nextDouble() - 0.5) * 2.4 * s;
                    this.level().addParticle(i % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                            this.getX() + spread, this.getY() + 0.4 + (rng.nextDouble() - 0.5) * 0.6, this.getZ() + spread,
                            0, 0.03, 0);
                }
            }
            case KIND_ENERGY_WAVE -> {
                for (int i = 0; i < 6; i++) {
                    double ox = (rng.nextDouble() - 0.5) * 2.6 * s;
                    double oy = (rng.nextDouble() - 0.5) * 1.6 * s;
                    double oz = (rng.nextDouble() - 0.5) * 2.6 * s;
                    this.level().addParticle(i % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : (i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.FLAME),
                            this.getX() + ox, this.getY() + 0.8 + oy, this.getZ() + oz,
                            0, 0.04, 0);
                }
            }
            case KIND_DOMAIN_AURA -> {
                for (int i = 0; i < 8; i++) {
                    double a = (this.tickCount * 0.14) + i * (Math.PI / 4.0);
                    double r = Math.max(2.2, radius * 0.65);
                    this.level().addParticle(i % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
                            this.getX() + Math.cos(a) * r,
                            this.getY() + 0.25 + (i % 3) * 0.55,
                            this.getZ() + Math.sin(a) * r,
                            0, 0.07, 0);
                }
            }
            case KIND_DEATH_GOD_DOMAIN -> {
                if (getVariant() == 0) {
                    float prog = Math.min(1.0f, this.tickCount / 22.0f);
                    double ringR = 1.8 + prog * 11.5;
                    for (int i = 0; i < 12; i++) {
                        double a = i * (Math.PI / 6.0) + this.tickCount * 0.18;
                        this.level().addParticle(i % 3 == 0 ? ParticleTypes.ASH : ParticleTypes.CRIMSON_SPORE,
                                this.getX() + Math.cos(a) * ringR,
                                this.getY() + 0.35 + rng.nextDouble() * 0.65,
                                this.getZ() + Math.sin(a) * ringR,
                                Math.cos(a) * 0.18, 0.06, Math.sin(a) * 0.18);
                    }
                } else {
                    for (int i = 0; i < 8; i++) {
                        double a = (this.tickCount * 0.12) + i * (Math.PI / 4.0);
                        double r = 5.5 + rng.nextDouble() * 4.5;
                        this.level().addParticle(i % 2 == 0 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.SMOKE,
                                this.getX() + Math.cos(a) * r,
                                this.getY() + 0.2 + rng.nextDouble() * 1.6,
                                this.getZ() + Math.sin(a) * r,
                                0, 0.045, 0);
                    }
                }
            }
            case KIND_METEOR_ORB -> {
                for (int i = 0; i < 7; i++) {
                    double ox = (rng.nextDouble() - 0.5) * 1.6 * s;
                    double oz = (rng.nextDouble() - 0.5) * 1.6 * s;
                    this.level().addParticle(i % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME,
                            this.getX() + ox, this.getY() + 0.8 + rng.nextDouble() * 1.4, this.getZ() + oz,
                            0, 0.12, 0);
                }
            }
            case KIND_SWORD_RAIN -> {
                for (int i = 0; i < 6; i++) {
                    double a = rng.nextDouble() * Math.PI * 2.0;
                    double r = rng.nextDouble() * 1.8 * s;
                    this.level().addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                            this.getX() + Math.cos(a) * r,
                            this.getY() + 0.5 + rng.nextDouble() * 2.2 * s,
                            this.getZ() + Math.sin(a) * r,
                            0, -0.14, 0);
                }
            }
            default -> this.level().addParticle(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.4, this.getZ(), 0, 0.03, 0);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.entityData.set(DATA_KIND, input.getIntOr("kind", KIND_ENERGY_WAVE));
        this.entityData.set(DATA_COLOR, input.getIntOr("color", 0xFF3FA9FF));
        this.entityData.set(DATA_SCALE, input.getFloatOr("scale", 1.0f));
        this.entityData.set(DATA_VARIANT, input.getIntOr("variant", 0));
        this.entityData.set(DATA_LIFE, input.getIntOr("life_ticks", 60));
        this.ownerUuid = input.read("owner", UUIDUtil.CODEC).orElse(new UUID(0L, 0L));
        this.damage = input.getFloatOr("damage", 10.0f);
        this.radius = input.getFloatOr("radius", 3.0f);
        this.lifeTicks = input.getIntOr("life_ticks", 60);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("kind", getKind());
        output.putInt("color", getEffectColor());
        output.putFloat("scale", getEffectScale());
        output.putInt("variant", getVariant());
        output.store("owner", UUIDUtil.CODEC, ownerUuid);
        output.putFloat("damage", damage);
        output.putFloat("radius", radius);
        output.putInt("life_ticks", lifeTicks);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("spin_controller", 3, state -> {
            int kind = getKind();
            if (kind == KIND_DEATH_GOD_DOMAIN) {
                return state.setAndContinue(getVariant() == 1 ? DEATH_GOD_SUSTAIN : DEATH_GOD_PULSE);
            }
            if (isSoulAvatarKind(kind) && this.level().isClientSide()) {
                if (this.tickCount < 10) {
                    return state.setAndContinue(AVATAR_SPAWN);
                }
                Entity owner = this.level().getEntity(getOwnerEntityId());
                if (owner instanceof LivingEntity living) {
                    if (living.swinging || living.attackAnim > 0.08f || clientActionCheck.test(living.getId())) {
                        return state.setAndContinue(AVATAR_ATTACK);
                    }
                    double dx = living.getX() - living.xo;
                    double dz = living.getZ() - living.zo;
                    if (dx * dx + dz * dz > 0.0005 || living.getDeltaMovement().horizontalDistanceSqr() > 0.0009) {
                        return state.setAndContinue(AVATAR_WALK);
                    }
                    return state.setAndContinue(AVATAR_IDLE);
                }
                return state.setAndContinue(AVATAR_IDLE);
            }
            int maxLife = getMaxLifeTicks();
            if (maxLife >= 14 && (maxLife - this.tickCount) <= 6) {
                return state.setAndContinue(VFX_END_ANIM);
            }
            if (this.tickCount < 8) {
                return state.setAndContinue(VFX_SPAWN_ANIM);
            }
            return state.setAndContinue(SPIN_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
