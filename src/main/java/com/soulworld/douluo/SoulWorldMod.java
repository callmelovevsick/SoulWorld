package com.soulworld.douluo;

import com.mojang.logging.LogUtils;
import com.soulworld.douluo.client.SoulWorldClient;
import com.soulworld.douluo.registry.ModAttachments;
import com.soulworld.douluo.registry.ModAttributes;
import com.soulworld.douluo.registry.ModCreativeTabs;
import com.soulworld.douluo.registry.ModDataComponents;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.registry.ModMenus;
import com.soulworld.douluo.registry.ModMobEffects;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(SoulWorldMod.MOD_ID)
public class SoulWorldMod {
    public static final String MOD_ID = "soulworld";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SoulWorldMod(IEventBus modEventBus, ModContainer modContainer) {
        ModAttributes.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModNetworking.register(modEventBus);
        SpiritSeaManager.register(modEventBus);

        if (FMLEnvironment.getDist().isClient()) {
            SoulWorldClient.init(modEventBus);
        }

        LOGGER.info("Soul World (Douluo Dalu) initialized on NeoForge 1.21.11");
    }
}
