package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum MartialSoulType implements StringRepresentable {

    HAOTIAN_HAMMER("haotian_hammer", Category.WEAPON, 0xFF3A3F58, 1.52f, 1.12f, 1.25f, 1.05f),
    BLUE_SILVER_GRASS("blue_silver_grass", Category.PLANT, 0xFF2FA8FF, 0.86f, 1.08f, 1.28f, 1.38f),
    WHITE_TIGER("white_tiger", Category.BEAST, 0xFFF2D16B, 1.20f, 1.34f, 1.22f, 1.05f),
    SEVEN_KILL_SWORD("seven_kill_sword", Category.WEAPON, 0xFF9CD8FF, 1.24f, 0.90f, 1.04f, 1.12f);

    public static final Codec<MartialSoulType> CODEC = StringRepresentable.fromEnum(MartialSoulType::values);
    public static final StreamCodec<ByteBuf, MartialSoulType> STREAM_CODEC = ByteBufCodecs.idMapper(
            i -> values()[Math.floorMod(i, values().length)],
            MartialSoulType::ordinal
    );

    private final String id;
    private final Category category;
    private final int themeColor;
    private final float attackScale;
    private final float defenseScale;
    private final float hpScale;
    private final float soulPowerScale;

    MartialSoulType(String id, Category category, int themeColor, float attackScale, float defenseScale, float hpScale, float soulPowerScale) {
        this.id = id;
        this.category = category;
        this.themeColor = themeColor;
        this.attackScale = attackScale;
        this.defenseScale = defenseScale;
        this.hpScale = hpScale;
        this.soulPowerScale = soulPowerScale;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String id() {
        return id;
    }

    public String shortId() {
        return switch (this) {
            case HAOTIAN_HAMMER -> "haotian";
            case BLUE_SILVER_GRASS -> "vine";
            case WHITE_TIGER -> "tiger";
            case SEVEN_KILL_SWORD -> "sword";
        };
    }

    public Category category() {
        return category;
    }

    public boolean isToolSoul() {
        return this == HAOTIAN_HAMMER || this == SEVEN_KILL_SWORD;
    }

    public int themeColor() {
        return themeColor;
    }

    public float attackScale() {
        return attackScale;
    }

    public float defenseScale() {
        return defenseScale;
    }

    public float hpScale() {
        return hpScale;
    }

    public float soulPowerScale() {
        return soulPowerScale;
    }

    public String translationKey() {
        return "martial_soul.soulworld." + id;
    }

    public String descriptionKey() {
        return "martial_soul.soulworld." + id + ".desc";
    }

    public String skillTranslationKey(int ringIndex) {
        return "skill.soulworld." + id + "." + (ringIndex + 1);
    }

    public String skillDescKey(int ringIndex) {
        return "skill.soulworld." + id + "." + (ringIndex + 1) + ".desc";
    }

    public static MartialSoulType byId(String id) {
        String norm = id.toLowerCase(Locale.ROOT);
        for (MartialSoulType type : values()) {
            if (type.id.equals(norm)) {
                return type;
            }
        }
        return null;
    }

    public enum Category {
        WEAPON,
        PLANT,
        BEAST
    }
}
