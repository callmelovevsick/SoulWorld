package com.soulworld.douluo.core.cultivation;

import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBeastData;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.registry.ModAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SoulDataHelper {
    public static boolean hasFlightSpiritBone(PlayerSoulData data) {
        if (data == null || data.getSoulBones().size() <= SpiritBoneSlot.EXTERNAL.containerIndex()) {
            return false;
        }
        ItemStack ext = data.getSoulBones().get(SpiritBoneSlot.EXTERNAL.containerIndex());
        return ext != null && !ext.isEmpty();
    }
    public static PlayerSoulData get(Player player) {
        return player.getData(ModAttachments.SOUL_DATA);
    }

    public static void sync(ServerPlayer player) {
        player.syncData(ModAttachments.SOUL_DATA);
    }

    public static void saveAndSync(ServerPlayer player, PlayerSoulData data) {
        player.setData(ModAttachments.SOUL_DATA, data);
        player.syncData(ModAttachments.SOUL_DATA);
    }

    public static SpiritBeastData getBeast(LivingEntity entity) {
        return entity.getData(ModAttachments.BEAST_DATA);
    }

    public static void syncBeast(LivingEntity entity) {
        entity.syncData(ModAttachments.BEAST_DATA);
    }

    private SoulDataHelper() {}
}
