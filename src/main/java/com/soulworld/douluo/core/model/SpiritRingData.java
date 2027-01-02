package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record SpiritRingData(
        int ageYears,
        Identifier beastTypeId,
        String beastDisplayName,
        int slotIndex,
        String customSkillId
) {
    public SpiritRingData(int ageYears, Identifier beastTypeId, String beastDisplayName, int slotIndex) {
        this(ageYears, beastTypeId, beastDisplayName, slotIndex, "");
    }

    public static final Codec<SpiritRingData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("age_years").forGetter(SpiritRingData::ageYears),
            Identifier.CODEC.fieldOf("beast_type").forGetter(SpiritRingData::beastTypeId),
            Codec.STRING.fieldOf("beast_name").forGetter(SpiritRingData::beastDisplayName),
            Codec.INT.fieldOf("slot_index").forGetter(SpiritRingData::slotIndex),
            Codec.STRING.optionalFieldOf("custom_skill_id", "").forGetter(SpiritRingData::customSkillId)
    ).apply(instance, SpiritRingData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritRingData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpiritRingData::ageYears,
            Identifier.STREAM_CODEC, SpiritRingData::beastTypeId,
            ByteBufCodecs.STRING_UTF8, SpiritRingData::beastDisplayName,
            ByteBufCodecs.VAR_INT, SpiritRingData::slotIndex,
            ByteBufCodecs.STRING_UTF8, SpiritRingData::customSkillId,
            SpiritRingData::new
    );

    public SpiritRingTier tier() {
        return SpiritRingTier.fromYears(ageYears);
    }

    public BeastAffinity affinity() {
        return BeastAffinity.fromBeastId(beastTypeId);
    }

    public boolean hasBeastVariantSkill() {
        return customSkillId != null && !customSkillId.isEmpty();
    }

    public double powerMultiplier() {
        return 1.0 + Math.log10(Math.max(10, ageYears)) * 0.45;
    }
}
