package com.soulworld.douluo.entity.ring;

import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class SpiritCoreEntity extends Entity {
    private static final EntityDataAccessor<Float> DATA_EXP_VALUE = SynchedEntityData.defineId(SpiritCoreEntity.class, EntityDataSerializers.FLOAT);
    private int lifeTicks = 0;

    public SpiritCoreEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static void spawn(Level level, Vec3 pos, int ageYears) {
        SpiritCoreEntity core = new SpiritCoreEntity(ModEntities.SPIRIT_CORE.get(), level);
        core.setPos(pos.x, pos.y + 0.5, pos.z);
        double log = Math.log10(Math.max(10, ageYears));
        core.setExpValue((float) (25.0 + log * log * 35.0));
        level.addFreshEntity(core);
    }

    public float getExpValue() {
        return entityData.get(DATA_EXP_VALUE);
    }

    public void setExpValue(float value) {
        entityData.set(DATA_EXP_VALUE, Math.max(10.0f, value));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_EXP_VALUE, 30.0f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.35, getZ(), 0, 0.02, 0);
            }
            return;
        }
        double hover = Math.sin(tickCount * 0.1) * 0.012;
        setDeltaMovement(0, hover, 0);
        move(MoverType.SELF, getDeltaMovement());

        lifeTicks++;
        if (lifeTicks > 2400) {
            discard();
        }
    }

    @Override
    public void playerTouch(Player player) {
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer && tickCount > 15) {
            absorbBy(serverPlayer);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            absorbBy(serverPlayer);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    private void absorbBy(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) return;
        float exp = getExpValue();
        CultivationManager.addCultivationExp(player, exp);
        data.setSpiritPower(data.getSpiritPower() + exp * 1.2);
        SoulDataHelper.sync(player);
        level().playSound(null, blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        discard();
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
        setExpValue(input.getFloatOr("exp_value", 30.0f));
        this.lifeTicks = input.getIntOr("life_ticks", 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("exp_value", getExpValue());
        output.putInt("life_ticks", lifeTicks);
    }
}
