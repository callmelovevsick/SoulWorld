package com.soulworld.douluo.entity.beast;

import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.SpiritBeastData;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.worldgen.SpiritBeastForestZone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class SpiritBeastEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> DATA_AGE_YEARS = SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SOUL_REMNANT = SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_ANIM_TICKS = SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HURT_ANIM_TICKS = SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SPECIAL_ANIM_TICKS = SynchedEntityData.defineId(SpiritBeastEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation SPECIAL_ANIM = RawAnimation.begin().thenPlay("special");
    private static final RawAnimation HURT_ANIM = RawAnimation.begin().thenPlay("hurt");
    private static final RawAnimation DEATH_ANIM = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    protected int skillCooldown = 60;
    private double remnantScale = 1.0;

    protected SpiritBeastEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public abstract int getMinNaturalYears();
    public abstract int getMaxNaturalYears();
    protected abstract double getBaseHp();
    protected abstract double getBaseAttack();
    protected abstract void performBeastSpecial(ServerLevel level, LivingEntity target);

    public static AttributeSupplier.Builder createBaseBeastAttributes(double hp, double attack, double armor, double speed) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, hp)
                .add(Attributes.ATTACK_DAMAGE, attack)
                .add(Attributes.ARMOR, armor)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AGE_YEARS, 100);
        builder.define(DATA_SOUL_REMNANT, false);
        builder.define(DATA_ATTACK_ANIM_TICKS, 0);
        builder.define(DATA_HURT_ANIM_TICKS, 0);
        builder.define(DATA_SPECIAL_ANIM_TICKS, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                (entity, level) -> isSoulRemnant() || getAgeYears() >= 1000 || this.distanceToSqr(entity) < 64.0));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor levelAccessor, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData spawnData) {
        SpawnGroupData data = super.finalizeSpawn(levelAccessor, difficulty, reason, spawnData);
        if (!level().isClientSide()) {
            int age = SpiritBeastForestZone.rollAgeForLocation(level(), blockPosition(), random, getMinNaturalYears(), getMaxNaturalYears());
            configureForAge(age, false, 1.0);
        }
        return data;
    }

    public void configureForAge(int ageYears, boolean soulRemnant, double scaleFactor) {
        this.entityData.set(DATA_AGE_YEARS, Math.max(10, ageYears));
        this.entityData.set(DATA_SOUL_REMNANT, soulRemnant);
        this.remnantScale = scaleFactor;

        SpiritBeastData beastData = SoulDataHelper.getBeast(this);
        beastData.setHasSpiritRing(!soulRemnant);
        beastData.setAgeYears(ageYears);
        beastData.setSoulRemnant(soulRemnant);
        beastData.setRemnantScale(scaleFactor);
        SoulDataHelper.syncBeast(this);

        double ageFactor = 0.85 + Math.log10(Math.max(10, ageYears)) * 0.85;
        double hp = getBaseHp() * ageFactor * (soulRemnant ? 0.56 * scaleFactor : 1.0);
        double atk = getBaseAttack() * (0.72 + Math.log10(Math.max(10, ageYears)) * 0.42) * (soulRemnant ? 0.58 * scaleFactor : 1.0);
        double armor = Math.min(22.0, Math.log10(Math.max(10, ageYears)) * 3.2) * (soulRemnant ? 0.5 : 1.0);

        setBaseAttr(Attributes.MAX_HEALTH, Math.max(16.0, hp));
        setBaseAttr(Attributes.ATTACK_DAMAGE, Math.max(2.0, atk));
        setBaseAttr(Attributes.ARMOR, Math.max(0.0, armor));
        this.setHealth(this.getMaxHealth());

        SpiritRingTier tier = SpiritRingTier.fromYears(ageYears);
        if (soulRemnant) {
            this.setCustomName(Component.translatable("entity.soulworld.remnant_prefix", this.getType().getDescription(), ageYears)
                    .withStyle(ChatFormatting.AQUA));
        } else {
            ChatFormatting fmt = switch (tier) {
                case WHITE -> ChatFormatting.WHITE;
                case YELLOW -> ChatFormatting.YELLOW;
                case PURPLE -> ChatFormatting.LIGHT_PURPLE;
                case BLACK -> ChatFormatting.DARK_PURPLE;
                case RED -> ChatFormatting.RED;
                case GOLD -> ChatFormatting.GOLD;
            };
            this.setCustomName(Component.empty()
                    .append(this.getType().getDescription())
                    .append(Component.literal(" [" + ageYears + "y]"))
                    .withStyle(fmt));
        }
        this.setCustomNameVisible(true);
    }

    private void setBaseAttr(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double val) {
        AttributeInstance inst = getAttribute(attr);
        if (inst != null) {
            inst.setBaseValue(val);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            int atkTicks = entityData.get(DATA_ATTACK_ANIM_TICKS);
            if (atkTicks > 0 && isSoulRemnant()) {
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.0, getZ(), 0, 0.03, 0);
            } else if (isSoulRemnant() && tickCount % 4 == 0) {
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        getX() + (random.nextDouble() - 0.5) * getBbWidth(),
                        getY() + random.nextDouble() * getBbHeight(),
                        getZ() + (random.nextDouble() - 0.5) * getBbWidth(),
                        0, 0.02, 0);
            }
            return;
        }

        int atkTicks = entityData.get(DATA_ATTACK_ANIM_TICKS);
        if (atkTicks > 0) {
            entityData.set(DATA_ATTACK_ANIM_TICKS, atkTicks - 1);
        }
        int hurtTicks = entityData.get(DATA_HURT_ANIM_TICKS);
        if (hurtTicks > 0) {
            entityData.set(DATA_HURT_ANIM_TICKS, hurtTicks - 1);
        }
        int specialTicks = entityData.get(DATA_SPECIAL_ANIM_TICKS);
        if (specialTicks > 0) {
            entityData.set(DATA_SPECIAL_ANIM_TICKS, specialTicks - 1);
        }

        if (skillCooldown > 0) {
            skillCooldown--;
        } else if (getTarget() != null && getTarget().isAlive() && distanceToSqr(getTarget()) < 144.0) {
            performBeastSpecial((ServerLevel) level(), getTarget());
            triggerSpecialAnim();
            skillCooldown = isSoulRemnant() ? 90 : 75;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit && this.isAlive()) {
            triggerHurtAnim();
        }
        return hit;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        triggerAttackAnim();
        return super.doHurtTarget(level, target);
    }

    protected void triggerAttackAnim() {
        entityData.set(DATA_ATTACK_ANIM_TICKS, 16);
    }

    protected void triggerHurtAnim() {
        entityData.set(DATA_HURT_ANIM_TICKS, 10);
    }

    protected void triggerSpecialAnim() {
        entityData.set(DATA_SPECIAL_ANIM_TICKS, 22);
    }

    public int getAgeYears() {
        return entityData.get(DATA_AGE_YEARS);
    }

    public boolean isSoulRemnant() {
        return entityData.get(DATA_SOUL_REMNANT);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !isSoulRemnant() && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("age_years", getAgeYears());
        output.putBoolean("soul_remnant", isSoulRemnant());
        output.putDouble("remnant_scale", remnantScale);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        int age = input.getIntOr("age_years", 100);
        boolean rem = input.getBooleanOr("soul_remnant", false);
        double scale = input.getDoubleOr("remnant_scale", 1.0);
        this.entityData.set(DATA_AGE_YEARS, age);
        this.entityData.set(DATA_SOUL_REMNANT, rem);
        this.remnantScale = scale;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("move_controller", 3, state -> {
            if (this.isDeadOrDying() || this.getHealth() <= 0.0f) {
                return state.setAndContinue(DEATH_ANIM);
            }
            if (entityData.get(DATA_HURT_ANIM_TICKS) > 0) {
                return state.setAndContinue(HURT_ANIM);
            }
            if (entityData.get(DATA_SPECIAL_ANIM_TICKS) > 0) {
                return state.setAndContinue(SPECIAL_ANIM);
            }
            if (entityData.get(DATA_ATTACK_ANIM_TICKS) > 0) {
                return state.setAndContinue(ATTACK_ANIM);
            }
            if (state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
