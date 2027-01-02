package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.item.SoulBoneItem;
import com.soulworld.douluo.item.SpiritRingCoreItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    private static final int[] RING_PRESET_YEARS = {100, 1_000, 10_000, 100_000, 1_000_000};
    private static final int[] BONE_PRESET_YEARS = {1_000, 10_000, 100_000, 1_000_000};

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SOUL_WORLD_CORE_TAB = TABS.register("soulworld_core",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.soulworld.core"))
                    .icon(() -> new ItemStack(ModItems.AWAKENING_CRYSTAL.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.DOULUO_CODEX.get());
                        output.accept(ModItems.AWAKENING_CRYSTAL.get());
                        output.accept(ModItems.SPIRIT_ESSENCE.get());
                        output.accept(essenceStack(250));
                        output.accept(essenceStack(1500));
                        output.accept(ModItems.HAOTIAN_HAMMER.get());
                        output.accept(ModItems.BLUE_SILVER_GRASS.get());
                        output.accept(ModItems.WHITE_TIGER_CLAWS.get());
                        output.accept(ModItems.SEVEN_KILL_SWORD.get());
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SOUL_WORLD_RINGS_TAB = TABS.register("soulworld_rings",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.soulworld.rings"))
                    .icon(() -> new ItemStack(ModItems.MANDALA_SNAKE_CORE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.MANDALA_SNAKE_EGG.get());
                        output.accept(ModItems.GHOST_TIGER_EGG.get());
                        output.accept(ModItems.TITAN_APE_EGG.get());
                        output.accept(ModItems.ICE_SCORPION_EGG.get());
                        output.accept(ModItems.DARK_GOLDEN_BEAR_EGG.get());
                        for (BeastAffinity affinity : BeastAffinity.values()) {
                            Item coreItem = ModItems.getRingCoreItem(affinity);
                            for (int years : RING_PRESET_YEARS) {
                                output.accept(SpiritRingCoreItem.createStack(coreItem, years));
                            }
                        }
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SOUL_WORLD_BONES_TAB = TABS.register("soulworld_bones",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.soulworld.bones"))
                    .icon(() -> new ItemStack(ModItems.EXTERNAL_SOUL_BONE.get()))
                    .displayItems((params, output) -> {
                        for (SpiritBoneSlot slot : SpiritBoneSlot.values()) {
                            Item boneItem = ModItems.getBoneItem(slot);
                            output.accept(new ItemStack(boneItem));
                            for (int years : BONE_PRESET_YEARS) {
                                output.accept(SoulBoneItem.createStack(boneItem, slot, years, "Spirit Sovereign"));
                            }
                        }
                    })
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SOUL_WORLD_SKILLS_TAB = TABS.register("soulworld_skills",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.soulworld.skills"))
                    .icon(() -> new ItemStack(ModItems.SKILL_SEALS.get("haotian_r9").get()))
                    .displayItems((params, output) -> {
                        for (var seal : ModItems.SKILL_SEALS.values()) {
                            output.accept(seal.get());
                        }
                    })
                    .build());

    private static ItemStack essenceStack(int exp) {
        ItemStack stack = new ItemStack(ModItems.SPIRIT_ESSENCE.get());
        stack.set(ModDataComponents.SPIRIT_ESSENCE_EXP.get(), exp);
        return stack;
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }

    private ModCreativeTabs() {}
}
