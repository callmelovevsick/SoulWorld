package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> SPIRIT_BIND = MOB_EFFECTS.register("spirit_bind",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x2F9CFF)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "spirit_bind_slow"),
                            -0.95, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> TIGER_FURY = MOB_EFFECTS.register("tiger_fury",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xF2C94C)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "tiger_fury_atk"),
                            0.35, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .addAttributeModifier(Attributes.ARMOR,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "tiger_fury_armor"),
                            6.0, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "tiger_fury_speed"),
                            0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    public static final DeferredHolder<MobEffect, MobEffect> HAMMER_SHOCK = MOB_EFFECTS.register("hammer_shock",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x7A44E0)
                    .addAttributeModifier(Attributes.ARMOR,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "hammer_shock_armor"),
                            -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "hammer_shock_slow"),
                            -0.40, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> DOMAIN_PRESSURE = MOB_EFFECTS.register("domain_pressure",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0xAA1F3A)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "domain_pressure_weaken"),
                            -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "domain_pressure_slow"),
                            -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> SOUL_AVATAR = MOB_EFFECTS.register("soul_avatar",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xFFD966)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_avatar_atk"),
                            0.55, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .addAttributeModifier(Attributes.MAX_HEALTH,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_avatar_hp"),
                            16.0, AttributeModifier.Operation.ADD_VALUE));

    public static final DeferredHolder<MobEffect, MobEffect> SPIRIT_BACKLASH = MOB_EFFECTS.register("spirit_backlash",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x5E1717)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "spirit_backlash_atk"),
                            -0.30, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "spirit_backlash_spd"),
                            -0.30, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> DEATH_GOD_DOMAIN = MOB_EFFECTS.register("death_god_domain",
            () -> new SimpleEffect(MobEffectCategory.BENEFICIAL, 0xB91C1C)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "death_god_domain_atk"),
                            0.30, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "death_god_domain_spd"),
                            0.18, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    public static final DeferredHolder<MobEffect, MobEffect> STUNNED = MOB_EFFECTS.register("stunned",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x7F1D1D)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "stunned_freeze"),
                            -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "stunned_no_jump"),
                            -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> VENOM_CORROSION = MOB_EFFECTS.register("venom_corrosion",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x9333EA)
                    .addAttributeModifier(Attributes.ARMOR,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "venom_corrosion_armor"),
                            -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "venom_corrosion_slow"),
                            -0.18, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> FROST_SHACKLE = MOB_EFFECTS.register("frost_shackle",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0x22D3EE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "frost_shackle_slow"),
                            -0.55, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "frost_shackle_weaken"),
                            -0.20, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static final DeferredHolder<MobEffect, MobEffect> GRAVITY_CRUSH = MOB_EFFECTS.register("gravity_crush",
            () -> new SimpleEffect(MobEffectCategory.HARMFUL, 0xD97706)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "gravity_crush_slow"),
                            -0.45, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH,
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "gravity_crush_jump"),
                            -0.65, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    public static void register(IEventBus modBus) {
        MOB_EFFECTS.register(modBus);
    }

    private static class SimpleEffect extends MobEffect {
        protected SimpleEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    private ModMobEffects() {}
}
