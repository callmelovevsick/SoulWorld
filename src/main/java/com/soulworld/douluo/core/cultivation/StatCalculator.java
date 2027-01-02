package com.soulworld.douluo.core.cultivation;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBoneData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.registry.ModAttributes;
import com.soulworld.douluo.registry.ModDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class StatCalculator {
    private static final Identifier MOD_CULTIVATION_HP = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "cultivation_hp");
    private static final Identifier MOD_CULTIVATION_ATK = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "cultivation_atk");
    private static final Identifier MOD_CULTIVATION_ARMOR = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "cultivation_armor");
    private static final Identifier MOD_CULTIVATION_SPEED = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "cultivation_speed");
    private static final Identifier MOD_ACTIVE_SOUL_ATK = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "active_soul_atk");
    private static final Identifier MOD_ACTIVE_SOUL_ARMOR = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "active_soul_armor");
    private static final Identifier MOD_ACTIVE_SOUL_SPEED = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "active_soul_speed");
    private static final Identifier MOD_SOUL_POWER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_power_bonus");
    private static final Identifier MOD_MENTAL_POWER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "mental_power_bonus");
    private static final Identifier MOD_CRIT_CHANCE = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "crit_chance_bonus");
    private static final Identifier MOD_CRIT_DAMAGE = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "crit_damage_bonus");
    private static final Identifier MOD_ARMOR_PEN = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "armor_pen_bonus");
    private static final Identifier MOD_TRUE_DMG = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "true_dmg_bonus");
    private static final Identifier MOD_LIFESTEAL = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "lifesteal_bonus");
    private static final Identifier MOD_DODGE = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "dodge_bonus");

    public static void applyPlayerStats(Player player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) {
            clearAll(player);
            return;
        }

        int level = data.getLevel();
        int totalRings = 0;
        double totalRingPower = 0.0;
        double elemHpBonus = 0.0;
        double elemAtkBonus = 0.0;
        double elemArmorBonus = 0.0;
        double elemSpeedBonus = 0.0;
        double elemSpBonus = 0.0;
        double elemCritChance = 0.0;
        double elemCritDmg = 0.0;
        double elemArmorPen = 0.0;
        double elemTrueDmg = 0.0;
        double elemLifesteal = 0.0;
        double elemDodge = 0.0;

        for (MartialSoulEntry entry : data.getMartialSouls()) {
            totalRings += entry.rings().size();
            boolean isActiveEntry = (entry == data.getActiveSoul());
            double soulWeight = isActiveEntry ? 1.0 : 0.40;
            for (SpiritRingData ring : entry.rings()) {
                double rp = ring.powerMultiplier();
                totalRingPower += rp;
                double w = rp * soulWeight;
                switch (ring.affinity()) {
                    case VENOM -> {
                        elemCritChance += 2.2 * w;
                        elemArmorPen += 2.4 * w;
                    }
                    case SHADOW -> {
                        elemDodge += 1.8 * w;
                        elemCritDmg += 7.5 * w;
                        elemSpeedBonus += 0.012 * w;
                    }
                    case GRAVITY -> {
                        elemHpBonus += 2.2 * w;
                        elemAtkBonus += 0.75 * w;
                        elemTrueDmg += 0.45 * w;
                    }
                    case FROST -> {
                        elemArmorBonus += 1.25 * w;
                        elemSpBonus += 32.0 * w;
                        elemArmorPen += 2.0 * w;
                    }
                    case DARK_GOLD -> {
                        elemAtkBonus += 0.90 * w;
                        elemLifesteal += 1.35 * w;
                        elemTrueDmg += 0.55 * w;
                    }
                }
            }
        }

        double boneHp = 0, boneAtk = 0, boneArmor = 0, boneSoul = 0, boneMental = 0, boneCrit = 0;
        for (ItemStack boneStack : data.getSoulBones()) {
            if (!boneStack.isEmpty()) {
                SpiritBoneData bone = boneStack.get(ModDataComponents.SOUL_BONE_DATA.get());
                if (bone != null) {
                    boneHp += bone.maxHpBonus();
                    boneAtk += bone.attackBonus();
                    boneArmor += bone.armorBonus();
                    boneSoul += bone.soulPowerBonus();
                    boneMental += bone.mentalBonus();
                    boneCrit += bone.critBonus();
                }
            }
        }

        double baseHpBonus = level * 0.45 + totalRings * 2.0 + boneHp + elemHpBonus;
        double baseAtkBonus = level * 0.12 + totalRingPower * 0.36 + boneAtk + elemAtkBonus;
        double baseArmorBonus = level * 0.10 + totalRings * 0.7 + boneArmor + elemArmorBonus;
        double baseSpeedBonus = Math.min(0.55, level * 0.0025 + totalRings * 0.015 + elemSpeedBonus);

        double maxSoulPower = 100.0 + level * 18.0 + data.getInnateSpiritPower() * 15.0 + totalRingPower * 35.0 + boneSoul + elemSpBonus;
        double maxMentalPower = 100.0 + level * 10.0 + totalRingPower * 25.0 + boneMental;

        MartialSoulEntry active = data.getActiveSoul();
        double activeAtk = 0.0, activeArmor = 0.0, activeSpeed = 0.0;
        double critChance = 5.0 + level * 0.22 + boneCrit + elemCritChance;
        double critDmg = 150.0 + level * 0.7 + totalRings * 5.0 + elemCritDmg;
        double armorPen = level * 0.18 + totalRings * 1.4 + elemArmorPen;
        double trueDmg = totalRingPower * 0.25 + elemTrueDmg;
        double lifesteal = boneCrit * 0.35 + elemLifesteal;
        double dodge = level * 0.12 + elemDodge;

        if (active != null) {
            MartialSoulType type = active.type();
            double ringFactor = 1.0 + active.rings().size() * 0.20;
            maxSoulPower *= type.soulPowerScale();
            baseHpBonus *= type.hpScale();

            activeAtk = (2.0 + level * 0.11) * type.attackScale() * ringFactor;
            activeArmor = (1.5 + level * 0.08) * type.defenseScale() * ringFactor;
            activeSpeed = type == MartialSoulType.WHITE_TIGER ? 0.18 : (type == MartialSoulType.SEVEN_KILL_SWORD ? 0.14 : 0.06);

            switch (type) {
                case HAOTIAN_HAMMER -> {

                    armorPen += 14.0 + active.rings().size() * 3.0;
                    critDmg += 35.0;
                    trueDmg += 1.8 + active.rings().size() * 0.55;
                }
                case SEVEN_KILL_SWORD -> {

                    critChance += 8.0 + active.rings().size() * 1.6;
                    trueDmg += 0.8 + active.rings().size() * 0.35;
                }
                case WHITE_TIGER -> {
                    lifesteal += 3.5 + active.rings().size() * 1.1;
                    dodge += 5.0;
                }
                case BLUE_SILVER_GRASS -> {
                    dodge += 6.0 + active.rings().size() * 1.5;
                    maxMentalPower *= 1.22;
                }
            }
        }

        data.setMaxSpiritPower(maxSoulPower);
        data.setMaxMentalPower(maxMentalPower);

        setTransient(player, Attributes.MAX_HEALTH, MOD_CULTIVATION_HP, baseHpBonus, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, Attributes.ATTACK_DAMAGE, MOD_CULTIVATION_ATK, baseAtkBonus, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, Attributes.ARMOR, MOD_CULTIVATION_ARMOR, baseArmorBonus, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, Attributes.MOVEMENT_SPEED, MOD_CULTIVATION_SPEED, baseSpeedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        setTransient(player, Attributes.ATTACK_DAMAGE, MOD_ACTIVE_SOUL_ATK, activeAtk, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, Attributes.ARMOR, MOD_ACTIVE_SOUL_ARMOR, activeArmor, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, Attributes.MOVEMENT_SPEED, MOD_ACTIVE_SOUL_SPEED, activeSpeed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        setTransient(player, ModAttributes.MAX_SOUL_POWER, MOD_SOUL_POWER, maxSoulPower - 100.0, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.MAX_MENTAL_POWER, MOD_MENTAL_POWER, maxMentalPower - 100.0, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.CRIT_CHANCE, MOD_CRIT_CHANCE, Math.min(85.0, critChance - 5.0), AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.CRIT_DAMAGE, MOD_CRIT_DAMAGE, critDmg - 150.0, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.ARMOR_PENETRATION, MOD_ARMOR_PEN, Math.min(85.0, armorPen), AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.TRUE_DAMAGE, MOD_TRUE_DMG, trueDmg, AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.LIFESTEAL, MOD_LIFESTEAL, Math.min(50.0, lifesteal), AttributeModifier.Operation.ADD_VALUE);
        setTransient(player, ModAttributes.DODGE_CHANCE, MOD_DODGE, Math.min(45.0, dodge), AttributeModifier.Operation.ADD_VALUE);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void clearAll(Player player) {
        remove(player, Attributes.MAX_HEALTH, MOD_CULTIVATION_HP);
        remove(player, Attributes.ATTACK_DAMAGE, MOD_CULTIVATION_ATK);
        remove(player, Attributes.ARMOR, MOD_CULTIVATION_ARMOR);
        remove(player, Attributes.MOVEMENT_SPEED, MOD_CULTIVATION_SPEED);
        remove(player, Attributes.ATTACK_DAMAGE, MOD_ACTIVE_SOUL_ATK);
        remove(player, Attributes.ARMOR, MOD_ACTIVE_SOUL_ARMOR);
        remove(player, Attributes.MOVEMENT_SPEED, MOD_ACTIVE_SOUL_SPEED);
    }

    private static void setTransient(Player player, Holder<Attribute> attr, Identifier id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst == null) return;
        if (Math.abs(amount) < 1e-5) {
            inst.removeModifier(id);
        } else {
            inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, op));
        }
    }

    private static void remove(Player player, Holder<Attribute> attr, Identifier id) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst != null) {
            inst.removeModifier(id);
        }
    }

    private StatCalculator() {}
}
