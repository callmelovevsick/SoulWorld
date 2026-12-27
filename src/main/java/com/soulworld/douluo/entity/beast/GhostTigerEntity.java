package com.soulworld.douluo.entity.beast;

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

public class GhostTigerEntity extends SpiritBeastEntity {
    public GhostTigerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBeastAttributes(34.0, 6.5, 3.0, 0.36);
    }

    @Override public int getMinNaturalYears() { return 300; }
    @Override public int getMaxNaturalYears() { return 35_000; }
    @Override protected double getBaseHp() { return 34.0; }
    @Override protected double getBaseAttack() { return 6.5; }

    @Override
    protected void performBeastSpecial(ServerLevel level, LivingEntity target) {

        Vec3 behind = target.position().add(target.getLookAngle().scale(-1.6));
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.7, getZ(), 16, 0.4, 0.4, 0.4, 0.04);
        this.teleportTo(behind.x, target.getY() + 0.2, behind.z);
        level.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.9f, 0.75f);
        if (this.distanceToSqr(target) < 12.0) {
            target.hurtServer(level, damageSources().mobAttack(this), (float) getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 1.25f);
        }
    }
}
