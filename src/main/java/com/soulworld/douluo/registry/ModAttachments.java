package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBeastData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerSoulData>> SOUL_DATA =
            ATTACHMENTS.register("soul_data", () -> AttachmentType.builder(PlayerSoulData::new)
                    .serialize(PlayerSoulData.CODEC.fieldOf("soul_data"))
                    .copyOnDeath()
                    .sync(PlayerSoulData.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpiritBeastData>> BEAST_DATA =
            ATTACHMENTS.register("beast_data", () -> AttachmentType.builder(SpiritBeastData::new)
                    .serialize(SpiritBeastData.CODEC.fieldOf("beast_data"))
                    .sync(SpiritBeastData.STREAM_CODEC)
                    .build());

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    private ModAttachments() {}
}
