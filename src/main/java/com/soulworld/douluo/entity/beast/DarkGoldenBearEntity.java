package com.soulworld.douluo.entity.beast;

import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class DarkGoldenBearEntity extends SpiritBeastEntity {
    public DarkGoldenBearEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBeastAttributes(52.0, 9.0, 7.0, 0.28);
    }

    @Override public int getMinNaturalYears() { return 2_000; }
    @Override public int getMaxNaturalYears() { return 110_000; }
    @Override protected double getBaseHp() { return 52.0; }
    @Override protected double getBaseAttack() { return 9.0; }

    @Override
    protected void performBeastSpecial(ServerLevel level, LivingEntity target) {
        level.playSound(null, blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.HOSTILE, 1.3f, 0.65f);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.6, 0.6, 0.6, 0.15);
        SkillEffectEntity.spawnEarthShatter(level, this, target.position(), 0.95f);
        if (this.distanceToSqr(target) < 20.0) {
            float dmg = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 1.45f;
            target.hurtServer(level, damageSources().mobAttack(this), dmg);
            Vec3 knock = target.position().subtract(this.position()).normalize().scale(0.8);
            target.push(knock.x, 0.35, knock.z);
        }
    }
}
