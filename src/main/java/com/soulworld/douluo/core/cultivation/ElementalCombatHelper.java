package com.soulworld.douluo.core.cultivation;

import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModMobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ElementalCombatHelper {
    private static final Map<UUID, ElementalMark> TARGET_MARKS = new HashMap<>();
    private static final ThreadLocal<Boolean> IN_ELEMENTAL_PROC = ThreadLocal.withInitial(() -> false);

    private record ElementalMark(BeastAffinity affinity, UUID attackerUuid, long expiresAtTick) {}

    public static Map<BeastAffinity, Integer> countAffinities(MartialSoulEntry entry) {
        Map<BeastAffinity, Integer> counts = new EnumMap<>(BeastAffinity.class);
        if (entry == null) return counts;
        for (SpiritRingData ring : entry.rings()) {
            counts.merge(ring.affinity(), 1, Integer::sum);
        }
        return counts;
    }

    public static BeastAffinity dominantAffinity(MartialSoulEntry entry) {
        if (entry == null || entry.rings().isEmpty()) return null;
        Map<BeastAffinity, Double> weights = new EnumMap<>(BeastAffinity.class);
        for (SpiritRingData ring : entry.rings()) {
            weights.merge(ring.affinity(), ring.powerMultiplier(), Double::sum);
        }
        BeastAffinity best = null;
        double bestWeight = -1.0;
        for (var e : weights.entrySet()) {
            if (e.getValue() > bestWeight) {
                bestWeight = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    public static int resonanceTier(MartialSoulEntry entry, BeastAffinity affinity) {
        if (entry == null || affinity == null) return 0;
        int count = 0;
        for (SpiritRingData ring : entry.rings()) {
            if (ring.affinity() == affinity) {
                count++;
            }
        }
        if (count >= 6) return 3;
        if (count >= 4) return 2;
        if (count >= 2) return 1;
        return 0;
    }

    public static float resonanceMultiplier(MartialSoulEntry entry, BeastAffinity affinity) {
        return switch (resonanceTier(entry, affinity)) {
            case 3 -> 1.55f;
            case 2 -> 1.35f;
            case 1 -> 1.18f;
            default -> 1.0f;
        };
    }

    public static void applyElementalImpact(ServerPlayer attacker, LivingEntity target, BeastAffinity affinity,
                                            float sourceDamage, boolean isSkill) {
        if (attacker == null || target == null || affinity == null || !target.isAlive() || IN_ELEMENTAL_PROC.get()) {
            return;
        }
        if (!(target.level() instanceof ServerLevel level)) return;

        IN_ELEMENTAL_PROC.set(true);
        try {
            PlayerSoulData data = SoulDataHelper.get(attacker);
            MartialSoulEntry active = data.getActiveSoul();
            float resMult = resonanceMultiplier(active, affinity);
            long now = level.getGameTime();

            switch (affinity) {
                case VENOM -> {
                    int dur = isSkill ? 140 : 80;
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, dur, isSkill ? 1 : 0));
                    target.addEffect(new MobEffectInstance(ModMobEffects.VENOM_CORROSION, dur, isSkill ? 1 : 0));
                    level.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 0.9, target.getZ(),
                            isSkill ? 12 : 4, 0.4, 0.4, 0.4, 0.04);
                }
                case SHADOW -> {
                    attacker.addEffect(new MobEffectInstance(MobEffects.SPEED, isSkill ? 90 : 45, 0, true, false));
                    if (isSkill || attacker.getRandom().nextFloat() < 0.35f) {
                        float echo = Math.max(1.0f, sourceDamage * 0.16f * resMult);
                        target.hurtServer(level, attacker.damageSources().magic(), echo);
                        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 0.8, target.getZ(),
                                isSkill ? 14 : 6, 0.4, 0.4, 0.4, 0.04);
                    }
                }
                case GRAVITY -> {
                    target.addEffect(new MobEffectInstance(ModMobEffects.GRAVITY_CRUSH, isSkill ? 110 : 60, isSkill ? 1 : 0));
                    if (isSkill) {
                        target.push(0, -0.35, 0);
                        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, target.getX(), target.getY() + 0.25, target.getZ(),
                                10, 0.6, 0.15, 0.6, 0.02);
                    }
                }
                case FROST -> {
                    target.addEffect(new MobEffectInstance(ModMobEffects.FROST_SHACKLE, isSkill ? 110 : 65, isSkill ? 1 : 0));
                    target.setTicksFrozen(Math.min(260, target.getTicksFrozen() + (isSkill ? 120 : 60)));
                    level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 0.9, target.getZ(),
                            isSkill ? 16 : 6, 0.45, 0.45, 0.45, 0.04);
                }
                case DARK_GOLD -> {
                    target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, isSkill ? 95 : 55, isSkill ? 1 : 0));
                    float shredBonus = Math.max(0.8f, sourceDamage * 0.14f * resMult);
                    target.hurtServer(level, attacker.damageSources().magic(), shredBonus);
                    attacker.heal(Math.min(4.0f, shredBonus * 0.35f));
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 0.9, target.getZ(),
                            isSkill ? 12 : 5, 0.4, 0.4, 0.4, 0.08);
                }
            }

            UUID tid = target.getUUID();
            ElementalMark prev = TARGET_MARKS.get(tid);
            if (prev != null && prev.expiresAtTick() >= now && prev.affinity() != affinity) {
                BeastAffinity.Reaction reaction = BeastAffinity.resolveReaction(prev.affinity(), affinity);
                if (reaction != null) {
                    TARGET_MARKS.remove(tid);
                    triggerElementalReaction(attacker, target, level, reaction, sourceDamage, resMult);
                    return;
                }
            }
            if (isSkill || prev == null || prev.expiresAtTick() < now) {
                TARGET_MARKS.put(tid, new ElementalMark(affinity, attacker.getUUID(), now + 160L));
                if (TARGET_MARKS.size() > 512) {
                    TARGET_MARKS.entrySet().removeIf(e -> e.getValue().expiresAtTick() < now);
                }
            }
        } finally {
            IN_ELEMENTAL_PROC.set(false);
        }
    }

    private static void triggerElementalReaction(ServerPlayer attacker, LivingEntity target, ServerLevel level,
                                                 BeastAffinity.Reaction reaction, float sourceDamage, float resMult) {
        Vec3 pos = target.position();
        float reactionDmg = Math.max(3.5f, sourceDamage * 0.45f * resMult);
        int col = reaction.colorArgb();

        switch (reaction) {
            case GLACIAL_SHATTER -> {
                target.setTicksFrozen(Math.min(300, target.getTicksFrozen() + 140));
                target.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 30, 0));
                aoeReactionBurst(level, attacker, pos, 4.2, reactionDmg * 1.15f);
                SkillEffectEntity.spawnEarthShatter(level, attacker, pos, 1.35f);
                level.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y + 0.9, pos.z, 36, 1.5, 0.8, 1.5, 0.12);
                level.playSound(null, target.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.1f, 0.85f);
            }
            case SOULROT_PHANTOM -> {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                target.addEffect(new MobEffectInstance(ModMobEffects.VENOM_CORROSION, 120, 1));
                target.hurtServer(level, attacker.damageSources().magic(), reactionDmg * 1.25f);
                PlayerSoulData data = SoulDataHelper.get(attacker);
                data.setSpiritPower(data.getSpiritPower() + 14.0);
                SoulDataHelper.sync(attacker);
                level.sendParticles(ParticleTypes.WITCH, pos.x, pos.y + 1.0, pos.z, 32, 0.9, 0.8, 0.9, 0.08);
                level.playSound(null, target.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 1.05f, 0.9f);
            }
            case CORROSIVE_GOLD -> {
                target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 120, 2));
                target.addEffect(new MobEffectInstance(ModMobEffects.VENOM_CORROSION, 120, 1));
                target.hurtServer(level, attacker.damageSources().magic(), reactionDmg * 1.10f);
                attacker.heal(Math.min(6.0f, reactionDmg * 0.45f));
                level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y + 1.0, pos.z, 26, 0.8, 0.7, 0.8, 0.15);
                level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.1f, 0.78f);
            }
            case CRYO_CLEAVE -> {
                target.addEffect(new MobEffectInstance(ModMobEffects.FROST_SHACKLE, 110, 1));
                target.hurtServer(level, attacker.damageSources().magic(), reactionDmg * 1.35f);
                SkillEffectEntity slash = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slash.setPos(pos.x, pos.y + 0.6, pos.z);
                slash.configure(attacker, SkillEffectEntity.KIND_FLYING_SWORD, col, 1.65f, 0.0f, 3.0f, 14, Vec3.ZERO);
                level.addFreshEntity(slash);
                level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.85f, 1.55f);
            }
            case ABYSSAL_CRUSH -> {
                AABB pullBox = new AABB(pos, pos).inflate(6.0, 3.0, 6.0);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, pullBox)) {
                    if (near == attacker || !near.isAlive() || near.isSpectator() || near.isAlliedTo(attacker)) continue;
                    Vec3 pull = pos.subtract(near.position());
                    double len = Math.max(0.25, pull.length());
                    near.push(pull.x / len * 0.8, 0.22, pull.z / len * 0.8);
                    near.addEffect(new MobEffectInstance(ModMobEffects.GRAVITY_CRUSH, 90, 1));
                    near.hurtServer(level, attacker.damageSources().magic(), reactionDmg);
                }
                level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y + 0.8, pos.z, 36, 1.4, 0.6, 1.4, 0.15);
                level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8f, 1.25f);
            }
            case SOUL_FLUX -> {
                aoeReactionBurst(level, attacker, pos, 3.6, reactionDmg * 0.90f);
                PlayerSoulData data = SoulDataHelper.get(attacker);
                Map<String, Long> cds = data.getSkillCooldowns();
                for (var entry : cds.entrySet()) {
                    entry.setValue(Math.max(0L, entry.getValue() - 12L));
                }
                SoulDataHelper.sync(attacker);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0, pos.z, 26, 0.9, 0.7, 0.9, 0.12);
                level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1f, 1.35f);
            }
        }

        attacker.displayClientMessage(
                Component.translatable("message.soulworld.elemental_reaction",
                                Component.translatable(reaction.translationKey()))
                        .withStyle(Style.EMPTY.withColor(col & 0x00FFFFFF).withBold(true)),
                true
        );
    }

    private static void aoeReactionBurst(ServerLevel level, ServerPlayer attacker, Vec3 center, double radius, float dmg) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 3.0, radius));
        for (LivingEntity e : targets) {
            if (e == attacker || !e.isAlive() || e.isSpectator() || e.isAlliedTo(attacker)) continue;
            e.hurtServer(level, attacker.damageSources().magic(), dmg);
        }
    }

    private ElementalCombatHelper() {}
}
