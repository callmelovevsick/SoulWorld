package com.soulworld.douluo.item;

import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.cultivation.StatCalculator;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.skills.SkillDefinitions;
import com.soulworld.douluo.skills.SkillExecutor;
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

public class SkillSealItem extends Item {
    private final String skillId;

    public SkillSealItem(String skillId, Properties properties) {
        super(properties);
        this.skillId = skillId;
    }

    public String getSkillId() {
        return skillId;
    }

    @Override
    public Component getName(ItemStack stack) {
        SkillDefinitions.SkillSpec spec = SkillDefinitions.getById(skillId);
        if (spec == null) {
            return super.getName(stack);
        }
        int col = spec.isBeastVariant() ? spec.variantAffinity().primaryColor() : spec.soulType().themeColor();
        return Component.translatable(spec.translationKey())
                .withStyle(Style.EMPTY.withColor(col & 0x00FFFFFF));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            SkillDefinitions.SkillSpec spec = SkillDefinitions.getById(skillId);
            if (spec == null) return InteractionResult.FAIL;

            if (serverPlayer.isCreative() && serverPlayer.isShiftKeyDown()) {
                PlayerSoulData data = SoulDataHelper.get(serverPlayer);
                if (!data.isAwakened() || data.getActiveSoul() == null || data.getActiveSoul().type() != spec.soulType()) {
                    CultivationManager.awaken(serverPlayer, spec.soulType(), 10, false);
                    data = SoulDataHelper.get(serverPlayer);
                }
                int activeIdx = Math.max(0, data.getActiveSoulIndex());
                MartialSoulEntry active = data.getMartialSouls().get(activeIdx);
                BeastAffinity affinity = spec.variantAffinity() != null ? spec.variantAffinity() : BeastAffinity.DARK_GOLD;
                String beastName = Component.translatable(affinity.beastTranslationKey()).getString();

                if (spec.isBeastVariant() && active.rings().size() < 9) {
                    SpiritRingData customRing = new SpiritRingData(10_000, affinity.beastEntityId(), beastName, active.rings().size(), spec.skillId());
                    CultivationManager.attachSpiritRing(serverPlayer, activeIdx, customRing);
                } else {
                    int targetSlot = spec.isBeastVariant() ? active.rings().size() - 1 : spec.ringIndex();
                    while (active.rings().size() <= targetSlot && active.rings().size() < 9) {
                        int s = active.rings().size();
                        active.rings().add(new SpiritRingData(10_000, affinity.beastEntityId(), beastName, s, ""));
                    }
                    if (targetSlot >= 0 && targetSlot < active.rings().size()) {
                        SpiritRingData old = active.rings().get(targetSlot);
                        active.rings().set(targetSlot, new SpiritRingData(
                                old.ageYears(), affinity.beastEntityId(), beastName, targetSlot,
                                spec.isBeastVariant() ? spec.skillId() : ""
                        ));
                        StatCalculator.applyPlayerStats(serverPlayer);
                        SoulDataHelper.sync(serverPlayer);
                    }
                }
                serverPlayer.displayClientMessage(Component.translatable("message.soulworld.skill_seal_bound",
                        Component.translatable(spec.translationKey())).withStyle(ChatFormatting.GOLD), true);
                return InteractionResult.SUCCESS;
            }

            if (serverPlayer.isCreative()) {
                SkillExecutor.castSkillPreviewDirect(serverPlayer, spec);
                return InteractionResult.SUCCESS;
            }
            serverPlayer.displayClientMessage(Component.translatable("message.soulworld.skill_seal_creative_only").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        SkillDefinitions.SkillSpec spec = SkillDefinitions.getById(skillId);
        if (spec == null) return;

        tooltip.accept(Component.translatable("tooltip.soulworld.seal_soul",
                        Component.translatable(spec.soulType().translationKey()))
                .withStyle(Style.EMPTY.withColor(spec.soulType().themeColor() & 0x00FFFFFF)));

        if (spec.isBeastVariant()) {
            BeastAffinity aff = spec.variantAffinity();
            tooltip.accept(Component.translatable("tooltip.soulworld.seal_variant",
                            Component.translatable(aff.beastTranslationKey()),
                            Component.translatable(aff.elementTranslationKey()))
                    .withStyle(Style.EMPTY.withColor(aff.primaryColor() & 0x00FFFFFF)));
        } else {
            tooltip.accept(Component.translatable("tooltip.soulworld.seal_ring_slot", spec.ringIndex() + 1)
                    .withStyle(ChatFormatting.GOLD));
        }

        tooltip.accept(Component.translatable("tooltip.soulworld.seal_stats",
                        String.format("%.2fx", spec.baseDamageMultiplier()),
                        (int) spec.spiritCost(),
                        String.format("%.1fs", spec.cooldownTicks() / 20.0))
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable(spec.descriptionKey()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.soulworld.seal_usage").withStyle(ChatFormatting.DARK_GRAY));
    }
}
