package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

public enum SpiritBoneSlot implements StringRepresentable {
    HEAD("head", 0),
    TORSO("torso", 1),
    LEFT_ARM("left_arm", 2),
    RIGHT_ARM("right_arm", 3),
    LEFT_LEG("left_leg", 4),
    RIGHT_LEG("right_leg", 5),
    EXTERNAL("external", 6);

    public static final Codec<SpiritBoneSlot> CODEC = StringRepresentable.fromEnum(SpiritBoneSlot::values);
    public static final StreamCodec<ByteBuf, SpiritBoneSlot> STREAM_CODEC = ByteBufCodecs.idMapper(
            i -> values()[Math.floorMod(i, values().length)],
            SpiritBoneSlot::ordinal
    );

    private final String id;
    private final int containerIndex;

    SpiritBoneSlot(String id, int containerIndex) {
        this.id = id;
        this.containerIndex = containerIndex;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String id() {
        return id;
    }

    public int containerIndex() {
        return containerIndex;
    }

    public String translationKey() {
        return "bone_slot.soulworld." + id;
    }
}
