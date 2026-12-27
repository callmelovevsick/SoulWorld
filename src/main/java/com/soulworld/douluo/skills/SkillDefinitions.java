package com.soulworld.douluo.skills;

import com.soulworld.douluo.core.model.MartialSoulType;

import java.util.EnumMap;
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
        SWORD_RAIN
    }

    public record SkillSpec(
            MartialSoulType soulType,
            int ringIndex,
            double spiritCost,
            int cooldownTicks,
            float baseDamageMultiplier,
            String palAnimation,
            Kind kind
    ) {}

    private static final Map<MartialSoulType, List<SkillSpec>> REGISTRY = new EnumMap<>(MartialSoulType.class);

    static {

        REGISTRY.put(MartialSoulType.HAOTIAN_HAMMER, List.of(
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 0, 18, 75, 2.15f, "hammer_slam", Kind.MELEE_SLAM),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 1, 24, 130, 1.05f, "tiger_roar", Kind.SHIELD_ROAR),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 2, 32, 115, 2.85f, "hammer_slam", Kind.ARMOR_BREAK_STRIKE),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 3, 40, 150, 1.85f, "sword_slash", Kind.WHIRLWIND),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 4, 52, 210, 2.60f, "hammer_slam", Kind.BUFF_COMBO),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 5, 70, 190, 3.65f, "hammer_slam", Kind.FALLING_PROJECTILE),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 6, 110, 480, 1.20f, "awaken", Kind.AVATAR),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 7, 140, 580, 1.45f, "awaken", Kind.DOMAIN),
                new SkillSpec(MartialSoulType.HAOTIAN_HAMMER, 8, 220, 700, 6.20f, "hammer_slam", Kind.ULTIMATE)
        ));

        REGISTRY.put(MartialSoulType.BLUE_SILVER_GRASS, List.of(
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 0, 15, 65, 1.15f, "vine_cast", Kind.ROOT_BIND),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 1, 22, 110, 1.30f, "vine_cast", Kind.PARASITE_DOT),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 2, 30, 140, 1.45f, "vine_cast", Kind.WEB_SNARE),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 3, 42, 170, 1.85f, "vine_cast", Kind.PRISON_CAGE),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 4, 50, 120, 2.35f, "vine_cast", Kind.PIERCING_BEAM),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 5, 65, 220, 0.0f, "awaken", Kind.CLEANSE_REGEN),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 6, 100, 480, 1.0f, "awaken", Kind.AVATAR),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 7, 130, 580, 1.1f, "awaken", Kind.DOMAIN),
                new SkillSpec(MartialSoulType.BLUE_SILVER_GRASS, 8, 200, 680, 4.10f, "vine_cast", Kind.ULTIMATE)
        ));

        REGISTRY.put(MartialSoulType.WHITE_TIGER, List.of(
                new SkillSpec(MartialSoulType.WHITE_TIGER, 0, 16, 105, 0.80f, "tiger_roar", Kind.SHIELD_ROAR),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 1, 25, 85, 1.95f, "tiger_roar", Kind.PIERCING_BEAM),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 2, 36, 210, 0.0f, "awaken", Kind.BUFF_COMBO),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 3, 48, 160, 2.25f, "tiger_roar", Kind.SWORD_RAIN),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 4, 62, 250, 0.0f, "awaken", Kind.BUFF_COMBO),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 5, 72, 140, 2.80f, "sword_slash", Kind.BLINK_SLASH),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 6, 110, 480, 1.0f, "awaken", Kind.AVATAR),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 7, 140, 580, 1.2f, "tiger_roar", Kind.DOMAIN),
                new SkillSpec(MartialSoulType.WHITE_TIGER, 8, 210, 680, 4.70f, "sword_slash", Kind.ULTIMATE)
        ));

        REGISTRY.put(MartialSoulType.SEVEN_KILL_SWORD, List.of(
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 0, 16, 60, 1.65f, "sword_slash", Kind.PIERCING_BEAM),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 1, 24, 140, 1.00f, "awaken", Kind.ORBITING_GUARD),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 2, 34, 100, 1.85f, "sword_slash", Kind.DASH_SLASH),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 3, 44, 120, 2.15f, "sword_slash", Kind.CROSS_WAVE),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 4, 56, 170, 1.40f, "vine_cast", Kind.GRAVITY_PRESSURE),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 5, 74, 190, 2.55f, "sword_slash", Kind.SWORD_RAIN),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 6, 110, 480, 1.0f, "awaken", Kind.AVATAR),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 7, 140, 580, 1.15f, "awaken", Kind.DOMAIN),
                new SkillSpec(MartialSoulType.SEVEN_KILL_SWORD, 8, 220, 700, 4.85f, "sword_slash", Kind.ULTIMATE)
        ));
    }

    public static SkillSpec get(MartialSoulType type, int ringIndex) {
        List<SkillSpec> list = REGISTRY.get(type);
        if (list == null || ringIndex < 0 || ringIndex >= list.size()) {
            return null;
        }
        return list.get(ringIndex);
    }

    private SkillDefinitions() {}
}
