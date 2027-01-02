package com.soulworld.douluo.skills;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.SpiritRingData;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SkillDefinitions {
    public enum Kind {
        MELEE_SLAM,
        SHIELD_ROAR,
        ARMOR_BREAK_STRIKE,
        WHIRLWIND,
        BUFF_COMBO,
        FALLING_PROJECTILE,
        AVATAR,
        DOMAIN,
        ULTIMATE,
        ROOT_BIND,
        PARASITE_DOT,
        WEB_SNARE,
        PRISON_CAGE,
        PIERCING_BEAM,
        CLEANSE_REGEN,
        BLINK_SLASH,
        ORBITING_GUARD,
        DASH_SLASH,
        CROSS_WAVE,
        GRAVITY_PRESSURE,
        SWORD_RAIN,
        VENOM_ERUPTION,
        PHANTOM_BLITZ,
        TITAN_GRAVITY_SLAM,
        FROST_SPIKE_BURST,
        DARK_GOLD_REND
    }

    public record SkillSpec(
            String skillId,
            MartialSoulType soulType,
            int ringIndex,
            BeastAffinity variantAffinity,
            double spiritCost,
            int cooldownTicks,
            float baseDamageMultiplier,
            String palAnimation,
            Kind kind
    ) {
        public Identifier iconTexture() {
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/item/skill_" + skillId + ".png");
        }

        public String translationKey() {
            if (variantAffinity != null) {
                return "skill.soulworld." + skillId;
            }
            return soulType.skillTranslationKey(ringIndex);
        }

        public String descriptionKey() {
            if (variantAffinity != null) {
                return "skill.soulworld." + skillId + ".desc";
            }
            return soulType.skillDescKey(ringIndex);
        }

        public boolean isBeastVariant() {
            return variantAffinity != null;
        }
    }

    private static final Map<MartialSoulType, List<SkillSpec>> BASE_REGISTRY = new EnumMap<>(MartialSoulType.class);
    private static final Map<MartialSoulType, Map<BeastAffinity, SkillSpec>> VARIANT_REGISTRY = new EnumMap<>(MartialSoulType.class);
    private static final Map<String, SkillSpec> BY_ID = new LinkedHashMap<>();
    private static final List<SkillSpec> ALL_SKILLS = new ArrayList<>();

    static {
        registerBase(MartialSoulType.HAOTIAN_HAMMER, List.of(
                new SkillSpec("haotian_r1", MartialSoulType.HAOTIAN_HAMMER, 0, null, 18, 70, 2.20f, "hammer_slam", Kind.MELEE_SLAM),
                new SkillSpec("haotian_r2", MartialSoulType.HAOTIAN_HAMMER, 1, null, 24, 125, 1.15f, "tiger_roar", Kind.SHIELD_ROAR),
                new SkillSpec("haotian_r3", MartialSoulType.HAOTIAN_HAMMER, 2, null, 32, 110, 2.90f, "hammer_slam", Kind.ARMOR_BREAK_STRIKE),
                new SkillSpec("haotian_r4", MartialSoulType.HAOTIAN_HAMMER, 3, null, 40, 145, 1.95f, "sword_slash", Kind.WHIRLWIND),
                new SkillSpec("haotian_r5", MartialSoulType.HAOTIAN_HAMMER, 4, null, 52, 200, 2.65f, "hammer_slam", Kind.BUFF_COMBO),
                new SkillSpec("haotian_r6", MartialSoulType.HAOTIAN_HAMMER, 5, null, 70, 185, 3.70f, "hammer_slam", Kind.FALLING_PROJECTILE),
                new SkillSpec("haotian_r7", MartialSoulType.HAOTIAN_HAMMER, 6, null, 110, 460, 1.25f, "awaken", Kind.AVATAR),
                new SkillSpec("haotian_r8", MartialSoulType.HAOTIAN_HAMMER, 7, null, 140, 560, 1.50f, "awaken", Kind.DOMAIN),
                new SkillSpec("haotian_r9", MartialSoulType.HAOTIAN_HAMMER, 8, null, 220, 680, 6.40f, "hammer_slam", Kind.ULTIMATE)
        ));
        registerVariants(MartialSoulType.HAOTIAN_HAMMER, List.of(
                new SkillSpec("haotian_mandala", MartialSoulType.HAOTIAN_HAMMER, -1, BeastAffinity.VENOM, 28, 95, 2.55f, "hammer_slam", Kind.VENOM_ERUPTION),
                new SkillSpec("haotian_ghost", MartialSoulType.HAOTIAN_HAMMER, -1, BeastAffinity.SHADOW, 34, 90, 2.65f, "tiger_blink_cast", Kind.PHANTOM_BLITZ),
                new SkillSpec("haotian_titan", MartialSoulType.HAOTIAN_HAMMER, -1, BeastAffinity.GRAVITY, 46, 130, 3.45f, "hammer_slam", Kind.TITAN_GRAVITY_SLAM),
                new SkillSpec("haotian_ice", MartialSoulType.HAOTIAN_HAMMER, -1, BeastAffinity.FROST, 38, 115, 2.95f, "hammer_slam", Kind.FROST_SPIKE_BURST),
                new SkillSpec("haotian_bear", MartialSoulType.HAOTIAN_HAMMER, -1, BeastAffinity.DARK_GOLD, 48, 120, 3.55f, "hammer_slam", Kind.DARK_GOLD_REND)
        ));

        registerBase(MartialSoulType.BLUE_SILVER_GRASS, List.of(
                new SkillSpec("vine_r1", MartialSoulType.BLUE_SILVER_GRASS, 0, null, 15, 60, 1.25f, "vine_cast", Kind.ROOT_BIND),
                new SkillSpec("vine_r2", MartialSoulType.BLUE_SILVER_GRASS, 1, null, 22, 105, 1.40f, "vine_cast", Kind.PARASITE_DOT),
                new SkillSpec("vine_r3", MartialSoulType.BLUE_SILVER_GRASS, 2, null, 30, 135, 1.55f, "vine_cast", Kind.WEB_SNARE),
                new SkillSpec("vine_r4", MartialSoulType.BLUE_SILVER_GRASS, 3, null, 42, 165, 1.95f, "vine_cast", Kind.PRISON_CAGE),
                new SkillSpec("vine_r5", MartialSoulType.BLUE_SILVER_GRASS, 4, null, 50, 115, 2.45f, "vine_cast", Kind.PIERCING_BEAM),
                new SkillSpec("vine_r6", MartialSoulType.BLUE_SILVER_GRASS, 5, null, 65, 210, 0.0f, "awaken", Kind.CLEANSE_REGEN),
                new SkillSpec("vine_r7", MartialSoulType.BLUE_SILVER_GRASS, 6, null, 100, 460, 1.05f, "awaken", Kind.AVATAR),
                new SkillSpec("vine_r8", MartialSoulType.BLUE_SILVER_GRASS, 7, null, 130, 560, 1.15f, "awaken", Kind.DOMAIN),
                new SkillSpec("vine_r9", MartialSoulType.BLUE_SILVER_GRASS, 8, null, 200, 660, 4.30f, "vine_cast", Kind.ULTIMATE)
        ));
        registerVariants(MartialSoulType.BLUE_SILVER_GRASS, List.of(
                new SkillSpec("vine_mandala", MartialSoulType.BLUE_SILVER_GRASS, -1, BeastAffinity.VENOM, 24, 90, 1.85f, "vine_cast", Kind.VENOM_ERUPTION),
                new SkillSpec("vine_ghost", MartialSoulType.BLUE_SILVER_GRASS, -1, BeastAffinity.SHADOW, 28, 85, 2.05f, "vine_cast", Kind.PHANTOM_BLITZ),
                new SkillSpec("vine_titan", MartialSoulType.BLUE_SILVER_GRASS, -1, BeastAffinity.GRAVITY, 40, 125, 2.35f, "vine_prison_cast", Kind.TITAN_GRAVITY_SLAM),
                new SkillSpec("vine_ice", MartialSoulType.BLUE_SILVER_GRASS, -1, BeastAffinity.FROST, 34, 110, 2.15f, "vine_spear_cast", Kind.FROST_SPIKE_BURST),
                new SkillSpec("vine_bear", MartialSoulType.BLUE_SILVER_GRASS, -1, BeastAffinity.DARK_GOLD, 44, 115, 2.55f, "vine_spear_cast", Kind.DARK_GOLD_REND)
        ));

        registerBase(MartialSoulType.WHITE_TIGER, List.of(
                new SkillSpec("tiger_r1", MartialSoulType.WHITE_TIGER, 0, null, 16, 100, 0.90f, "tiger_roar", Kind.SHIELD_ROAR),
                new SkillSpec("tiger_r2", MartialSoulType.WHITE_TIGER, 1, null, 25, 80, 2.05f, "tiger_roar", Kind.PIERCING_BEAM),
                new SkillSpec("tiger_r3", MartialSoulType.WHITE_TIGER, 2, null, 36, 200, 0.0f, "awaken", Kind.BUFF_COMBO),
                new SkillSpec("tiger_r4", MartialSoulType.WHITE_TIGER, 3, null, 48, 155, 2.35f, "tiger_roar", Kind.SWORD_RAIN),
                new SkillSpec("tiger_r5", MartialSoulType.WHITE_TIGER, 4, null, 62, 240, 0.0f, "awaken", Kind.BUFF_COMBO),
                new SkillSpec("tiger_r6", MartialSoulType.WHITE_TIGER, 5, null, 72, 135, 2.90f, "sword_slash", Kind.BLINK_SLASH),
                new SkillSpec("tiger_r7", MartialSoulType.WHITE_TIGER, 6, null, 110, 460, 1.05f, "awaken", Kind.AVATAR),
                new SkillSpec("tiger_r8", MartialSoulType.WHITE_TIGER, 7, null, 140, 560, 1.25f, "tiger_roar", Kind.DOMAIN),
                new SkillSpec("tiger_r9", MartialSoulType.WHITE_TIGER, 8, null, 210, 660, 4.90f, "sword_slash", Kind.ULTIMATE)
        ));
        registerVariants(MartialSoulType.WHITE_TIGER, List.of(
                new SkillSpec("tiger_mandala", MartialSoulType.WHITE_TIGER, -1, BeastAffinity.VENOM, 28, 90, 2.15f, "sword_slash", Kind.VENOM_ERUPTION),
                new SkillSpec("tiger_ghost", MartialSoulType.WHITE_TIGER, -1, BeastAffinity.SHADOW, 32, 85, 2.55f, "tiger_blink_cast", Kind.PHANTOM_BLITZ),
                new SkillSpec("tiger_titan", MartialSoulType.WHITE_TIGER, -1, BeastAffinity.GRAVITY, 44, 125, 2.75f, "hammer_slam", Kind.TITAN_GRAVITY_SLAM),
                new SkillSpec("tiger_ice", MartialSoulType.WHITE_TIGER, -1, BeastAffinity.FROST, 36, 105, 2.45f, "sword_slash", Kind.FROST_SPIKE_BURST),
                new SkillSpec("tiger_bear", MartialSoulType.WHITE_TIGER, -1, BeastAffinity.DARK_GOLD, 48, 110, 3.05f, "sword_slash", Kind.DARK_GOLD_REND)
        ));

        registerBase(MartialSoulType.SEVEN_KILL_SWORD, List.of(
                new SkillSpec("sword_r1", MartialSoulType.SEVEN_KILL_SWORD, 0, null, 16, 58, 1.75f, "sword_slash", Kind.PIERCING_BEAM),
                new SkillSpec("sword_r2", MartialSoulType.SEVEN_KILL_SWORD, 1, null, 24, 135, 1.10f, "awaken", Kind.ORBITING_GUARD),
                new SkillSpec("sword_r3", MartialSoulType.SEVEN_KILL_SWORD, 2, null, 34, 95, 1.95f, "sword_slash", Kind.DASH_SLASH),
                new SkillSpec("sword_r4", MartialSoulType.SEVEN_KILL_SWORD, 3, null, 44, 115, 2.25f, "sword_slash", Kind.CROSS_WAVE),
                new SkillSpec("sword_r5", MartialSoulType.SEVEN_KILL_SWORD, 4, null, 56, 165, 1.55f, "vine_cast", Kind.GRAVITY_PRESSURE),
                new SkillSpec("sword_r6", MartialSoulType.SEVEN_KILL_SWORD, 5, null, 74, 185, 2.65f, "sword_slash", Kind.SWORD_RAIN),
                new SkillSpec("sword_r7", MartialSoulType.SEVEN_KILL_SWORD, 6, null, 110, 460, 1.05f, "awaken", Kind.AVATAR),
                new SkillSpec("sword_r8", MartialSoulType.SEVEN_KILL_SWORD, 7, null, 140, 560, 1.25f, "awaken", Kind.DOMAIN),
                new SkillSpec("sword_r9", MartialSoulType.SEVEN_KILL_SWORD, 8, null, 220, 680, 5.10f, "sword_slash", Kind.ULTIMATE)
        ));
        registerVariants(MartialSoulType.SEVEN_KILL_SWORD, List.of(
                new SkillSpec("sword_mandala", MartialSoulType.SEVEN_KILL_SWORD, -1, BeastAffinity.VENOM, 28, 85, 2.10f, "sword_slash", Kind.VENOM_ERUPTION),
                new SkillSpec("sword_ghost", MartialSoulType.SEVEN_KILL_SWORD, -1, BeastAffinity.SHADOW, 34, 80, 2.50f, "tiger_blink_cast", Kind.PHANTOM_BLITZ),
                new SkillSpec("sword_titan", MartialSoulType.SEVEN_KILL_SWORD, -1, BeastAffinity.GRAVITY, 46, 120, 2.85f, "sword_pressure_cast", Kind.TITAN_GRAVITY_SLAM),
                new SkillSpec("sword_ice", MartialSoulType.SEVEN_KILL_SWORD, -1, BeastAffinity.FROST, 36, 100, 2.45f, "sword_slash", Kind.FROST_SPIKE_BURST),
                new SkillSpec("sword_bear", MartialSoulType.SEVEN_KILL_SWORD, -1, BeastAffinity.DARK_GOLD, 48, 105, 3.10f, "sword_slash", Kind.DARK_GOLD_REND)
        ));
    }

    private static void registerBase(MartialSoulType type, List<SkillSpec> specs) {
        BASE_REGISTRY.put(type, specs);
        for (SkillSpec s : specs) {
            BY_ID.put(s.skillId(), s);
            ALL_SKILLS.add(s);
        }
    }

    private static void registerVariants(MartialSoulType type, List<SkillSpec> specs) {
        Map<BeastAffinity, SkillSpec> map = new EnumMap<>(BeastAffinity.class);
        for (SkillSpec s : specs) {
            map.put(s.variantAffinity(), s);
            BY_ID.put(s.skillId(), s);
            ALL_SKILLS.add(s);
        }
        VARIANT_REGISTRY.put(type, map);
    }

    public static SkillSpec get(MartialSoulType type, int ringIndex) {
        List<SkillSpec> list = BASE_REGISTRY.get(type);
        if (list == null || ringIndex < 0 || ringIndex >= list.size()) {
            return null;
        }
        return list.get(ringIndex);
    }

    public static SkillSpec getVariant(MartialSoulType type, BeastAffinity affinity) {
        if (type == null || affinity == null) return null;
        Map<BeastAffinity, SkillSpec> map = VARIANT_REGISTRY.get(type);
        return map != null ? map.get(affinity) : null;
    }

    public static SkillSpec getById(String skillId) {
        if (skillId == null || skillId.isEmpty()) return null;
        return BY_ID.get(skillId);
    }

    public static SkillSpec resolveForRing(MartialSoulType type, SpiritRingData ring, int slotIndex) {
        if (ring != null && ring.hasBeastVariantSkill()) {
            SkillSpec custom = BY_ID.get(ring.customSkillId());
            if (custom != null) {
                return custom;
            }
        }
        return get(type, slotIndex);
    }

    public static String pickCustomSkillForAbsorption(MartialSoulEntry entry, BeastAffinity affinity, int slotIndex) {
        if (slotIndex < 0 || slotIndex > 5 || entry == null || affinity == null) {
            return "";
        }
        SkillSpec variant = getVariant(entry.type(), affinity);
        if (variant == null) {
            return "";
        }
        for (SpiritRingData existing : entry.rings()) {
            if (variant.skillId().equals(existing.customSkillId())) {
                return "";
            }
        }
        return variant.skillId();
    }

    public static List<SkillSpec> allSkills() {
        return Collections.unmodifiableList(ALL_SKILLS);
    }

    private SkillDefinitions() {}
}
