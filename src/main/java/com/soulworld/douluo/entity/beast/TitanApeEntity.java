package com.soulworld.douluo.entity.beast;

import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import com.soulworld.douluo.registry.ModMobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class TitanApeEntity extends SpiritBeastEntity {
    public TitanApeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBeastAttributes(65.0, 9.5, 8.0, 0.26);
    }

    @Override public int getMinNaturalYears() { return 10_000; }
    @Override public int getMaxNaturalYears() { return 120_000; }
    @Override protected double getBaseHp() { return 65.0; }
    @Override protected double getBaseAttack() { return 9.5; }

    @Override
    protected void performBeastSpecial(ServerLevel level, LivingEntity target) {

        level.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.4f, 0.55f);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 5, 1.5, 0.2, 1.5, 0.05);
        SkillEffectEntity.spawnEarthShatter(level, this, this.position(), 1.45f);
        AABB box = getBoundingBox().inflate(5.5);
        float dmg = (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 1.1f;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e != this && !(e instanceof SpiritBeastEntity)) {
                e.hurtServer(level, damageSources().mobAttack(this), dmg);
                e.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 60, 0));
                e.push(0, 0.55, 0);
            }
        }
    }
}
