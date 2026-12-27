package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SOUL_WORLD_TAB = TABS.register("soulworld_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.soulworld"))
                    .icon(() -> new ItemStack(ModItems.AWAKENING_CRYSTAL.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.DOULUO_CODEX.get());
                        output.accept(ModItems.AWAKENING_CRYSTAL.get());
                        output.accept(ModItems.SPIRIT_ESSENCE.get());
                        output.accept(ModItems.HAOTIAN_HAMMER.get());
                        output.accept(ModItems.BLUE_SILVER_GRASS.get());
                        output.accept(ModItems.WHITE_TIGER_CLAWS.get());
                        output.accept(ModItems.SEVEN_KILL_SWORD.get());
                        output.accept(ModItems.HEAD_SOUL_BONE.get());
                        output.accept(ModItems.TORSO_SOUL_BONE.get());
                        output.accept(ModItems.LEFT_ARM_SOUL_BONE.get());
                        output.accept(ModItems.RIGHT_ARM_SOUL_BONE.get());
                        output.accept(ModItems.LEFT_LEG_SOUL_BONE.get());
                        output.accept(ModItems.RIGHT_LEG_SOUL_BONE.get());
                        output.accept(ModItems.EXTERNAL_SOUL_BONE.get());
                        output.accept(ModItems.MANDALA_SNAKE_EGG.get());
                        output.accept(ModItems.GHOST_TIGER_EGG.get());
                        output.accept(ModItems.TITAN_APE_EGG.get());
                        output.accept(ModItems.ICE_SCORPION_EGG.get());
                        output.accept(ModItems.DARK_GOLDEN_BEAR_EGG.get());
                    })
                    .build());

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }

    private ModCreativeTabs() {}
}
