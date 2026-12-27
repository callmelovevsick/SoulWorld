package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class SpiritBeastData {
    private boolean hasSpiritRing;
    private int ageYears;
    private boolean soulRemnant;
    private double remnantScale;

    public SpiritBeastData() {
        this(false, 0, false, 1.0);
    }

    public SpiritBeastData(boolean hasSpiritRing, int ageYears, boolean soulRemnant, double remnantScale) {
        this.hasSpiritRing = hasSpiritRing;
        this.ageYears = ageYears;
        this.soulRemnant = soulRemnant;
        this.remnantScale = remnantScale;
    }

    public static final Codec<SpiritBeastData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("has_ring").forGetter(SpiritBeastData::hasSpiritRing),
            Codec.INT.fieldOf("age_years").forGetter(SpiritBeastData::getAgeYears),
            Codec.BOOL.fieldOf("soul_remnant").forGetter(SpiritBeastData::isSoulRemnant),
            Codec.DOUBLE.fieldOf("remnant_scale").forGetter(SpiritBeastData::getRemnantScale)
    ).apply(instance, SpiritBeastData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritBeastData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SpiritBeastData::hasSpiritRing,
            ByteBufCodecs.VAR_INT, SpiritBeastData::getAgeYears,
            ByteBufCodecs.BOOL, SpiritBeastData::isSoulRemnant,
            ByteBufCodecs.DOUBLE, SpiritBeastData::getRemnantScale,
            SpiritBeastData::new
    );

    public boolean hasSpiritRing() { return hasSpiritRing; }
    public void setHasSpiritRing(boolean hasSpiritRing) { this.hasSpiritRing = hasSpiritRing; }

    public int getAgeYears() { return ageYears; }
    public void setAgeYears(int ageYears) { this.ageYears = Math.max(0, ageYears); }

    public boolean isSoulRemnant() { return soulRemnant; }
    public void setSoulRemnant(boolean soulRemnant) { this.soulRemnant = soulRemnant; }

    public double getRemnantScale() { return remnantScale; }
    public void setRemnantScale(double remnantScale) { this.remnantScale = remnantScale; }

    public SpiritRingTier tier() {
        return SpiritRingTier.fromYears(ageYears);
    }
}
