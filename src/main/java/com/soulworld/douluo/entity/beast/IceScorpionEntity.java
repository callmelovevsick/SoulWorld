package com.soulworld.douluo.entity.beast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class IceScorpionEntity extends SpiritBeastEntity {
    public IceScorpionEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBeastAttributes(44.0, 7.5, 6.0, 0.30);
    }

    @Override public int getMinNaturalYears() { return 1_000; }
    @Override public int getMaxNaturalYears() { return 105_000; }
    @Override protected double getBaseHp() { return 44.0; }
    @Override protected double getBaseAttack() { return 7.5; }

    @Override
    protected void performBeastSpecial(ServerLevel level, LivingEntity target) {
        level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.1f, 1.4f);
        level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.8, getZ(), 28, 2.2, 0.8, 2.2, 0.05);
        AABB box = getBoundingBox().inflate(4.5);
        float dmg = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.9f;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e != this && !(e instanceof SpiritBeastEntity)) {
                e.hurtServer(level, damageSources().freeze(), dmg);
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 90, 2));
                e.setTicksFrozen(Math.min(200, e.getTicksFrozen() + 100));
            }
        }
    }
}
