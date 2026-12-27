package com.soulworld.douluo.entity.beast;

import com.soulworld.douluo.registry.ModMobEffects;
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
import net.minecraft.world.phys.Vec3;

public class MandalaSnakeEntity extends SpiritBeastEntity {
    public MandalaSnakeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBeastAttributes(26.0, 5.0, 2.0, 0.32);
    }

    @Override public int getMinNaturalYears() { return 50; }
    @Override public int getMaxNaturalYears() { return 8_000; }
    @Override protected double getBaseHp() { return 26.0; }
    @Override protected double getBaseAttack() { return 5.0; }

    @Override
    protected void performBeastSpecial(ServerLevel level, LivingEntity target) {
        Vec3 dir = target.position().subtract(this.position()).normalize();
        this.setDeltaMovement(dir.x * 0.9, 0.35, dir.z * 0.9);
        level.playSound(null, blockPosition(), SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 1.0f, 0.65f);
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.6, getZ(), 18, 0.5, 0.4, 0.5, 0.05);
        if (this.distanceToSqr(target) < 25.0) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1));
            target.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BIND, 35, 0));
        }
    }
}
