package com.soulworld.douluo.item;

import com.soulworld.douluo.core.cultivation.CultivationManager;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.network.ModNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

public class AwakeningCrystalItem extends Item {
    public AwakeningCrystalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PlayerSoulData data = SoulDataHelper.get(serverPlayer);
            if (data.isAwakened()) {
                serverPlayer.displayClientMessage(Component.translatable("message.soulworld.already_awakened"), true);
                return InteractionResult.FAIL;
            }
            if (CultivationManager.awaken(serverPlayer, null, 0, true)) {
                ServerLevel serverLevel = serverPlayer.level();
                serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 0.9f);
                serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.3f);
                for (int i = 0; i < 48; i++) {
                    double angle = i * (Math.PI * 2.0 / 24.0);
                    double radius = 1.1;
                    double py = serverPlayer.getY() + 0.2 + (i / 48.0) * 2.2;
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            serverPlayer.getX() + Math.cos(angle) * radius, py,
                            serverPlayer.getZ() + Math.sin(angle) * radius,
                            1, 0.02, 0.05, 0.02, 0.02);
                }
                ModNetworking.broadcastPlayerAnimation(serverPlayer, "awaken");
                if (!serverPlayer.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.soulworld.awakening_crystal"));
    }
}
