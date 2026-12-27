package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record SpiritBoneData(
        SpiritBoneSlot slot,
        int ageYears,
        String beastName,
        float attackBonus,
        float armorBonus,
        float maxHpBonus,
        float soulPowerBonus,
        float critBonus,
        float mentalBonus
) {
    public static final Codec<SpiritBoneData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SpiritBoneSlot.CODEC.fieldOf("slot").forGetter(SpiritBoneData::slot),
            Codec.INT.fieldOf("age_years").forGetter(SpiritBoneData::ageYears),
            Codec.STRING.fieldOf("beast_name").forGetter(SpiritBoneData::beastName),
            Codec.FLOAT.fieldOf("attack_bonus").forGetter(SpiritBoneData::attackBonus),
            Codec.FLOAT.fieldOf("armor_bonus").forGetter(SpiritBoneData::armorBonus),
            Codec.FLOAT.fieldOf("max_hp_bonus").forGetter(SpiritBoneData::maxHpBonus),
            Codec.FLOAT.fieldOf("soul_power_bonus").forGetter(SpiritBoneData::soulPowerBonus),
            Codec.FLOAT.fieldOf("crit_bonus").forGetter(SpiritBoneData::critBonus),
            Codec.FLOAT.fieldOf("mental_bonus").forGetter(SpiritBoneData::mentalBonus)
    ).apply(instance, SpiritBoneData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritBoneData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                SpiritBoneSlot.STREAM_CODEC.encode(buf, data.slot());
                ByteBufCodecs.VAR_INT.encode(buf, data.ageYears());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.beastName());
                ByteBufCodecs.FLOAT.encode(buf, data.attackBonus());
                ByteBufCodecs.FLOAT.encode(buf, data.armorBonus());
                ByteBufCodecs.FLOAT.encode(buf, data.maxHpBonus());
                ByteBufCodecs.FLOAT.encode(buf, data.soulPowerBonus());
                ByteBufCodecs.FLOAT.encode(buf, data.critBonus());
                ByteBufCodecs.FLOAT.encode(buf, data.mentalBonus());
            },
            buf -> new SpiritBoneData(
                    SpiritBoneSlot.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf)
            )
    );

    public static SpiritBoneData rollFor(SpiritBoneSlot slot, int ageYears, String beastName) {
        float factor = (float) (0.8 + Math.log10(Math.max(100, ageYears)) * 0.75);
        return switch (slot) {
            case HEAD -> new SpiritBoneData(slot, ageYears, beastName, 1.0f * factor, 1.0f * factor, 2.0f * factor, 40f * factor, 2.5f * factor, 60f * factor);
            case TORSO -> new SpiritBoneData(slot, ageYears, beastName, 1.5f * factor, 3.0f * factor, 6.0f * factor, 50f * factor, 1.5f * factor, 20f * factor);
            case LEFT_ARM, RIGHT_ARM -> new SpiritBoneData(slot, ageYears, beastName, 3.0f * factor, 1.0f * factor, 2.0f * factor, 25f * factor, 4.0f * factor, 15f * factor);
            case LEFT_LEG, RIGHT_LEG -> new SpiritBoneData(slot, ageYears, beastName, 1.5f * factor, 1.5f * factor, 3.0f * factor, 30f * factor, 2.0f * factor, 15f * factor);
            case EXTERNAL -> new SpiritBoneData(slot, ageYears, beastName, 4.0f * factor, 2.5f * factor, 5.0f * factor, 70f * factor, 5.0f * factor, 50f * factor);
        };
    }

    public SpiritRingTier tier() {
        return SpiritRingTier.fromYears(ageYears);
    }
}
