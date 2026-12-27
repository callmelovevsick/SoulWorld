package com.soulworld.douluo.item;

import com.soulworld.douluo.core.model.SpiritBoneData;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class SoulBoneItem extends Item {
    private final SpiritBoneSlot slot;

    public SoulBoneItem(SpiritBoneSlot slot, Properties properties) {
        super(properties);
        this.slot = slot;
    }

    public SpiritBoneSlot getBoneSlot() {
        return slot;
    }

    public static ItemStack createStack(Item item, SpiritBoneSlot slot, int ageYears, String beastName) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModDataComponents.SOUL_BONE_DATA.get(), SpiritBoneData.rollFor(slot, ageYears, beastName));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        SpiritBoneData data = stack.get(ModDataComponents.SOUL_BONE_DATA.get());
        tooltip.accept(Component.translatable("tooltip.soulworld.bone_slot", Component.translatable(slot.translationKey())).withStyle(ChatFormatting.GOLD));
        if (data != null) {
            tooltip.accept(Component.translatable("tooltip.soulworld.bone_age", data.ageYears(), data.beastName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.accept(Component.translatable("tooltip.soulworld.bone_stats",
                    String.format("%.1f", data.attackBonus()),
                    String.format("%.1f", data.armorBonus()),
                    String.format("%.1f", data.maxHpBonus()),
                    String.format("%.0f", data.soulPowerBonus())).withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.accept(Component.translatable("tooltip.soulworld.bone_unappraised").withStyle(ChatFormatting.GRAY));
        }
        if (slot == SpiritBoneSlot.EXTERNAL) {
            tooltip.accept(Component.translatable("tooltip.soulworld.external_flight").withStyle(ChatFormatting.AQUA));
        }
        tooltip.accept(Component.translatable("tooltip.soulworld.bone_equip_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
