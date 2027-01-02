package com.soulworld.douluo.item;

import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class SpiritRingCoreItem extends Item {
    private final BeastAffinity affinity;

    public SpiritRingCoreItem(BeastAffinity affinity, Properties properties) {
        super(properties);
        this.affinity = affinity;
    }

    public BeastAffinity getAffinity() {
        return affinity;
    }

    public static ItemStack createStack(Item item, int ageYears) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModDataComponents.RING_AGE_YEARS.get(), Math.max(10, ageYears));
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        int years = stack.getOrDefault(ModDataComponents.RING_AGE_YEARS.get(), 1000);
        SpiritRingTier tier = SpiritRingTier.fromYears(years);
        return Component.translatable("item.soulworld." + affinity.beastId() + "_core")
                .append(Component.literal(" [" + years + "y]")
                        .withStyle(Style.EMPTY.withColor(tier.argb() & 0x00FFFFFF)));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PlayerSoulData data = SoulDataHelper.get(serverPlayer);
            if (!data.isAwakened()) {
                serverPlayer.displayClientMessage(Component.translatable("message.soulworld.not_awakened").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            int soulIdx = data.getActiveSoulIndex();
            if (soulIdx < 0 || soulIdx >= data.getMartialSouls().size()) {
                soulIdx = 0;
                data.setActiveSoulIndex(0);
            }
            MartialSoulEntry entry = data.getMartialSouls().get(soulIdx);
            if (entry.rings().size() >= 9) {
                serverPlayer.displayClientMessage(Component.translatable("message.soulworld.rings_full").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            int years = stack.getOrDefault(ModDataComponents.RING_AGE_YEARS.get(), 1000);
            String beastName = Component.translatable(affinity.beastTranslationKey()).getString();
            boolean attached = CultivationManager.attachSpiritRing(
                    serverPlayer,
                    soulIdx,
                    new SpiritRingData(years, affinity.beastEntityId(), beastName, entry.rings().size())
            );
            if (attached && !serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return attached ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        int years = stack.getOrDefault(ModDataComponents.RING_AGE_YEARS.get(), 1000);
        SpiritRingTier tier = SpiritRingTier.fromYears(years);
        tooltip.accept(Component.translatable("tooltip.soulworld.ring_core_beast",
                        Component.translatable(affinity.beastTranslationKey()), years)
                .withStyle(Style.EMPTY.withColor(tier.argb() & 0x00FFFFFF)));
        tooltip.accept(Component.translatable("tooltip.soulworld.ring_core_element",
                        Component.translatable(affinity.elementTranslationKey()))
                .withStyle(Style.EMPTY.withColor(affinity.primaryColor() & 0x00FFFFFF)));
        tooltip.accept(Component.translatable(affinity.bonusSummaryKey()).withStyle(ChatFormatting.GREEN));
        tooltip.accept(Component.translatable("tooltip.soulworld.ring_core_use").withStyle(ChatFormatting.GRAY));
    }
}
