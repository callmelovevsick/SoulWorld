package com.soulworld.douluo.core.cultivation;

import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBoneData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModDataComponents;
import com.soulworld.douluo.skills.SkillDefinitions;
import com.soulworld.douluo.skills.SkillExecutor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

public final class CultivationManager {
    private static final int[] BASE_RING_LIMITS = {
            423, 764, 1760, 5000, 12000, 20000, 50000, 80000, 100000
    };

    public static double getExpRequiredForLevel(int level) {
        if (level >= 100) return 1_000_000.0;
        return 60.0 + level * 25.0 + (level * level) * 1.8;
    }

    public static int getMaxReachableLevel(PlayerSoulData data) {
        if (!data.isAwakened()) return 0;
        int maxRings = 0;
        for (MartialSoulEntry entry : data.getMartialSouls()) {
            maxRings = Math.max(maxRings, entry.rings().size());
        }
        if (maxRings >= 9) return 100;
        return Math.min(100, (maxRings + 1) * 10);
    }

    public static boolean isBottlenecked(PlayerSoulData data) {
        if (!data.isAwakened() || data.getLevel() >= 100) return false;
        int cap = getMaxReachableLevel(data);
        return data.getLevel() >= cap && cap < 100;
    }

    public static String getRealmTranslationKey(int level) {
        if (level <= 0) return "rank.soulworld.0";
        if (level <= 10) return "rank.soulworld.1";
        if (level <= 20) return "rank.soulworld.2";
        if (level <= 30) return "rank.soulworld.3";
        if (level <= 40) return "rank.soulworld.4";
        if (level <= 50) return "rank.soulworld.5";
        if (level <= 60) return "rank.soulworld.6";
        if (level <= 70) return "rank.soulworld.7";
        if (level <= 80) return "rank.soulworld.8";
        if (level <= 90) return "rank.soulworld.9";
        if (level <= 99) return "rank.soulworld.10";
        return "rank.soulworld.11";
    }

    public static double getSafeRingYearLimit(PlayerSoulData data, int targetRingIndex) {
        int clamped = Math.clamp(targetRingIndex, 0, BASE_RING_LIMITS.length - 1);
        double base = BASE_RING_LIMITS[clamped];
        double mentalBonus = Math.max(0.0, data.getMaxMentalPower() - 100.0) * 12.0;
        double boneBonus = 0.0;
        for (ItemStack boneStack : data.getSoulBones()) {
            if (!boneStack.isEmpty()) {
                SpiritBoneData bone = boneStack.get(ModDataComponents.SOUL_BONE_DATA.get());
                if (bone != null) {
                    boneBonus += bone.ageYears() * 0.10;
                }
            }
        }
        double levelFactor = 1.0 + (data.getLevel() * 0.012);
        return (base + mentalBonus + boneBonus) * levelFactor;
    }

    public static boolean awaken(ServerPlayer player, MartialSoulType forcedType, int forcedInnate, boolean grantDualChance) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (data.isAwakened() && forcedType == null) {
            player.displayClientMessage(Component.translatable("message.soulworld.already_awakened").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        RandomSource rng = player.getRandom();
        MartialSoulType primary = forcedType != null ? forcedType : MartialSoulType.values()[rng.nextInt(MartialSoulType.values().length)];
        int innate = forcedInnate > 0 ? Math.clamp(forcedInnate, 1, 10) : rollInnatePower(rng);

        if (!data.isAwakened()) {
            data.setAwakened(true);
            data.setInnateSpiritPower(innate);
            data.setLevel(innate);
            data.setCultivationExp(0);
            data.getMartialSouls().clear();
            data.getMartialSouls().add(new MartialSoulEntry(primary));
            data.setActiveSoulIndex(0);

            boolean dual = grantDualChance && (innate >= 9 ? rng.nextFloat() < 0.25f : rng.nextFloat() < 0.07f);
            if (dual) {
                MartialSoulType secondary = pickDifferentSoul(primary, rng);
                data.getMartialSouls().add(new MartialSoulEntry(secondary));
                player.sendSystemMessage(Component.translatable(
                        "message.soulworld.awaken_dual_success",
                        Component.translatable(primary.translationKey()),
                        Component.translatable(secondary.translationKey()),
                        innate
                ).withStyle(ChatFormatting.GOLD));
            } else {
                player.sendSystemMessage(Component.translatable(
                        "message.soulworld.awaken_success",
                        Component.translatable(primary.translationKey()),
                        innate
                ).withStyle(ChatFormatting.AQUA));
            }
        } else {
            boolean alreadyHas = data.getMartialSouls().stream().anyMatch(e -> e.type() == primary);
            if (alreadyHas) {
                player.displayClientMessage(Component.translatable("message.soulworld.already_has_soul").withStyle(ChatFormatting.RED), true);
                return false;
            }
            data.getMartialSouls().add(new MartialSoulEntry(primary));
            data.setActiveSoulIndex(data.getMartialSouls().size() - 1);
            player.sendSystemMessage(Component.translatable(
                    "message.soulworld.soul_added",
                    Component.translatable(primary.translationKey())
            ).withStyle(ChatFormatting.GOLD));
        }

        StatCalculator.applyPlayerStats(player);
        data.setSpiritPower(data.getMaxSpiritPower());
        data.setMentalPower(data.getMaxMentalPower());
        SkillExecutor.equipBoundWeapon(player, primary);
        SkillExecutor.spawnSummonBurst(player, primary);
        ModNetworking.broadcastPlayerAnimation(player, "awaken");
        SoulDataHelper.sync(player);
        return true;
    }

    private static int rollInnatePower(RandomSource rng) {
        int roll = rng.nextInt(100);
        if (roll < 8) return 10;
        if (roll < 20) return 8 + rng.nextInt(2);
        if (roll < 55) return 5 + rng.nextInt(3);
        return 2 + rng.nextInt(3);
    }

    private static MartialSoulType pickDifferentSoul(MartialSoulType exclude, RandomSource rng) {
        MartialSoulType[] all = MartialSoulType.values();
        MartialSoulType pick;
        do {
            pick = all[rng.nextInt(all.length)];
        } while (pick == exclude);
        return pick;
    }

    public static void addCultivationExp(ServerPlayer player, double amount) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened() || data.getLevel() >= 100 || amount <= 0) return;

        int maxLevel = getMaxReachableLevel(data);
        double newExp = data.getCultivationExp() + amount;
        boolean leveledUp = false;

        while (data.getLevel() < maxLevel) {
            double req = getExpRequiredForLevel(data.getLevel());
            if (newExp >= req) {
                newExp -= req;
                data.setLevel(data.getLevel() + 1);
                leveledUp = true;
            } else {
                break;
            }
        }

        if (data.getLevel() >= maxLevel && maxLevel < 100) {
            double req = getExpRequiredForLevel(data.getLevel());
            if (newExp > req) {
                newExp = req;
                if (player.level().getGameTime() % 100 == 0) {
                    player.displayClientMessage(Component.translatable("message.soulworld.bottleneck", maxLevel)
                            .withStyle(ChatFormatting.YELLOW), true);
                }
            }
        }

        data.setCultivationExp(newExp);
        if (leveledUp) {
            StatCalculator.applyPlayerStats(player);
            data.setSpiritPower(data.getMaxSpiritPower());
            player.sendSystemMessage(Component.translatable(
                    "message.soulworld.level_up",
                    data.getLevel(),
                    Component.translatable(getRealmTranslationKey(data.getLevel()))
            ).withStyle(ChatFormatting.GREEN));
        }
        SoulDataHelper.sync(player);
    }

    public static boolean attachSpiritRing(ServerPlayer player, int soulIndex, SpiritRingData ringData) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) return false;
        if (soulIndex < 0 || soulIndex >= data.getMartialSouls().size()) {
            soulIndex = Math.max(0, data.getActiveSoulIndex());
        }
        if (soulIndex < 0 || soulIndex >= data.getMartialSouls().size()) return false;

        MartialSoulEntry entry = data.getMartialSouls().get(soulIndex);
        if (entry.rings().size() >= 9) return false;

        int nextSlot = entry.rings().size();
        BeastAffinity affinity = BeastAffinity.fromBeastId(ringData.beastTypeId());
        String customSkillId = ringData.hasBeastVariantSkill()
                ? ringData.customSkillId()
                : SkillDefinitions.pickCustomSkillForAbsorption(entry, affinity, nextSlot);
        SpiritRingData indexedRing = new SpiritRingData(ringData.ageYears(), ringData.beastTypeId(), ringData.beastDisplayName(), nextSlot, customSkillId);
        entry.rings().add(indexedRing);

        int requiredMinLevel = (nextSlot + 1) * 10;
        if (data.getLevel() >= nextSlot * 10 && data.getLevel() <= requiredMinLevel && nextSlot < 9) {
            int bonusLevels = 1 + (int) Math.min(3, Math.log10(Math.max(10, indexedRing.ageYears())));
            data.setLevel(Math.min(100, Math.max(data.getLevel(), nextSlot * 10) + bonusLevels));
        }

        if (data.getActiveSoulIndex() < 0) {
            data.setActiveSoulIndex(soulIndex);
            SkillExecutor.equipBoundWeapon(player, entry.type());
        }
        StatCalculator.applyPlayerStats(player);
        data.setSpiritPower(data.getMaxSpiritPower());
        data.setMentalPower(data.getMaxMentalPower());
        SkillExecutor.spawnSummonBurst(player, entry.type());
        SoulDataHelper.sync(player);

        SkillDefinitions.SkillSpec spec = SkillDefinitions.resolveForRing(entry.type(), indexedRing, nextSlot);
        String skillKey = spec != null ? spec.translationKey() : entry.type().skillTranslationKey(nextSlot);
        player.sendSystemMessage(Component.translatable(
                "message.soulworld.ring_absorbed_elem",
                indexedRing.ageYears(),
                Component.translatable(skillKey),
                Component.translatable(affinity.elementTranslationKey())
        ).withStyle(ChatFormatting.GOLD));
        return true;
    }

    private CultivationManager() {}
}
