package com.soulworld.douluo.core.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.UUID;

public record SpiritSeaSession(
        boolean active,
        ReturnAnchor returnAnchor,
        UUID cloneUuid,
        UUID ringEntityUuid,
        UUID remnantUuid,
        int arenaIndex,
        int targetAgeYears,
        Identifier targetBeastId,
        String targetBeastName,
        int targetSoulIndex,
        double overLimitRatio,
        long startGameTime,
        long lastExternalAttackTime
) {
    public record ReturnAnchor(
            ResourceKey<Level> dimension,
            double x,
            double y,
            double z,
            float yRot,
            float xRot
    ) {
        public static final Codec<ReturnAnchor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(ReturnAnchor::dimension),
                Codec.DOUBLE.fieldOf("x").forGetter(ReturnAnchor::x),
                Codec.DOUBLE.fieldOf("y").forGetter(ReturnAnchor::y),
                Codec.DOUBLE.fieldOf("z").forGetter(ReturnAnchor::z),
                Codec.FLOAT.fieldOf("y_rot").forGetter(ReturnAnchor::yRot),
                Codec.FLOAT.fieldOf("x_rot").forGetter(ReturnAnchor::xRot)
        ).apply(instance, ReturnAnchor::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, ReturnAnchor> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.DIMENSION), ReturnAnchor::dimension,
                ByteBufCodecs.DOUBLE, ReturnAnchor::x,
                ByteBufCodecs.DOUBLE, ReturnAnchor::y,
                ByteBufCodecs.DOUBLE, ReturnAnchor::z,
                ByteBufCodecs.FLOAT, ReturnAnchor::yRot,
                ByteBufCodecs.FLOAT, ReturnAnchor::xRot,
                ReturnAnchor::new
        );
    }

    public static final UUID ZERO_UUID = new UUID(0L, 0L);
    public static final Identifier EMPTY_ID = Identifier.fromNamespaceAndPath("soulworld", "none");

    public static final SpiritSeaSession INACTIVE = new SpiritSeaSession(
            false,
            new ReturnAnchor(Level.OVERWORLD, 0, 64, 0, 0f, 0f),
            ZERO_UUID, ZERO_UUID, ZERO_UUID,
            0, 0, EMPTY_ID, "", 0, 1.0, 0L, 0L
    );

    public static final Codec<SpiritSeaSession> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("active").forGetter(SpiritSeaSession::active),
            ReturnAnchor.CODEC.fieldOf("return_anchor").forGetter(SpiritSeaSession::returnAnchor),
            UUIDUtil.CODEC.fieldOf("clone_uuid").forGetter(SpiritSeaSession::cloneUuid),
            UUIDUtil.CODEC.fieldOf("ring_uuid").forGetter(SpiritSeaSession::ringEntityUuid),
            UUIDUtil.CODEC.fieldOf("remnant_uuid").forGetter(SpiritSeaSession::remnantUuid),
            Codec.INT.fieldOf("arena_index").forGetter(SpiritSeaSession::arenaIndex),
            Codec.INT.fieldOf("target_age").forGetter(SpiritSeaSession::targetAgeYears),
            Identifier.CODEC.fieldOf("target_beast").forGetter(SpiritSeaSession::targetBeastId),
            Codec.STRING.fieldOf("target_beast_name").forGetter(SpiritSeaSession::targetBeastName),
            Codec.INT.fieldOf("target_soul_index").forGetter(SpiritSeaSession::targetSoulIndex),
            Codec.DOUBLE.fieldOf("over_limit_ratio").forGetter(SpiritSeaSession::overLimitRatio),
            Codec.LONG.fieldOf("start_time").forGetter(SpiritSeaSession::startGameTime),
            Codec.LONG.fieldOf("last_external_hit").forGetter(SpiritSeaSession::lastExternalAttackTime)
    ).apply(instance, SpiritSeaSession::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SpiritSeaSession> STREAM_CODEC = StreamCodec.of(
            (buf, s) -> {
                ByteBufCodecs.BOOL.encode(buf, s.active());
                ReturnAnchor.STREAM_CODEC.encode(buf, s.returnAnchor());
                UUIDUtil.STREAM_CODEC.encode(buf, s.cloneUuid());
                UUIDUtil.STREAM_CODEC.encode(buf, s.ringEntityUuid());
                UUIDUtil.STREAM_CODEC.encode(buf, s.remnantUuid());
                ByteBufCodecs.VAR_INT.encode(buf, s.arenaIndex());
                ByteBufCodecs.VAR_INT.encode(buf, s.targetAgeYears());
                Identifier.STREAM_CODEC.encode(buf, s.targetBeastId());
                ByteBufCodecs.STRING_UTF8.encode(buf, s.targetBeastName());
                ByteBufCodecs.VAR_INT.encode(buf, s.targetSoulIndex());
                ByteBufCodecs.DOUBLE.encode(buf, s.overLimitRatio());
                ByteBufCodecs.VAR_LONG.encode(buf, s.startGameTime());
                ByteBufCodecs.VAR_LONG.encode(buf, s.lastExternalAttackTime());
            },
            buf -> new SpiritSeaSession(
                    ByteBufCodecs.BOOL.decode(buf),
                    ReturnAnchor.STREAM_CODEC.decode(buf),
                    UUIDUtil.STREAM_CODEC.decode(buf),
                    UUIDUtil.STREAM_CODEC.decode(buf),
                    UUIDUtil.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    Identifier.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.VAR_LONG.decode(buf),
                    ByteBufCodecs.VAR_LONG.decode(buf)
            )
    );

    public SpiritSeaSession withLastExternalAttackTime(long time) {
        return new SpiritSeaSession(active, returnAnchor, cloneUuid, ringEntityUuid, remnantUuid, arenaIndex,
                targetAgeYears, targetBeastId, targetBeastName, targetSoulIndex, overLimitRatio, startGameTime, time);
    }

    public SpiritSeaSession withRemnantUuid(UUID uuid) {
        return new SpiritSeaSession(active, returnAnchor, cloneUuid, ringEntityUuid, uuid, arenaIndex,
                targetAgeYears, targetBeastId, targetBeastName, targetSoulIndex, overLimitRatio, startGameTime, lastExternalAttackTime);
    }
}
