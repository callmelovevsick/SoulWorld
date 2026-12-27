package com.soulworld.douluo.item;

import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public class SpiritEssenceItem extends Item {
    public SpiritEssenceItem(Properties properties) {
        super(properties);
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
            int exp = stack.getOrDefault(ModDataComponents.SPIRIT_ESSENCE_EXP.get(), 45);
            CultivationManager.addCultivationExp(serverPlayer, exp);
            data.setSpiritPower(data.getSpiritPower() + exp * 0.8);
            data.setMentalPower(data.getMentalPower() + exp * 0.3);
            SoulDataHelper.sync(serverPlayer);

            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            serverPlayer.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ(), 18, 0.4, 0.5, 0.4, 0.03);
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        int exp = stack.getOrDefault(ModDataComponents.SPIRIT_ESSENCE_EXP.get(), 45);
        tooltip.accept(Component.translatable("tooltip.soulworld.spirit_essence", exp).withStyle(ChatFormatting.AQUA));
    }
}
