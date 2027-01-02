package com.soulworld.douluo.registry;

import com.mojang.serialization.Codec;
import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.SpiritBoneData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SpiritBoneData>> SOUL_BONE_DATA =
            DATA_COMPONENTS.registerComponentType("soul_bone_data", builder -> builder
                    .persistent(SpiritBoneData.CODEC)
                    .networkSynchronized(SpiritBoneData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SOUL_OWNER_UUID =
            DATA_COMPONENTS.registerComponentType("soul_owner_uuid", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SPIRIT_ESSENCE_EXP =
            DATA_COMPONENTS.registerComponentType("spirit_essence_exp", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RING_AGE_YEARS =
            DATA_COMPONENTS.registerComponentType("ring_age_years", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static void register(IEventBus modBus) {
        DATA_COMPONENTS.register(modBus);
    }

    private ModDataComponents() {}
}
