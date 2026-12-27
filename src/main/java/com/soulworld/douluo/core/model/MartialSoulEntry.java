package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

public record MartialSoulEntry(
        MartialSoulType type,
        List<SpiritRingData> rings
) {
    public static final Codec<MartialSoulEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MartialSoulType.CODEC.fieldOf("type").forGetter(MartialSoulEntry::type),
            SpiritRingData.CODEC.listOf().fieldOf("rings").forGetter(MartialSoulEntry::rings)
    ).apply(instance, (type, rings) -> new MartialSoulEntry(type, new ArrayList<>(rings))));

    public static final StreamCodec<RegistryFriendlyByteBuf, MartialSoulEntry> STREAM_CODEC = StreamCodec.composite(
            MartialSoulType.STREAM_CODEC, MartialSoulEntry::type,
            SpiritRingData.STREAM_CODEC.apply(ByteBufCodecs.list()), MartialSoulEntry::rings,
            (type, rings) -> new MartialSoulEntry(type, new ArrayList<>(rings))
    );

    public MartialSoulEntry(MartialSoulType type) {
        this(type, new ArrayList<>());
    }

    public MartialSoulEntry copy() {
        return new MartialSoulEntry(type, new ArrayList<>(rings));
    }
}
