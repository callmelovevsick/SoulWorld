package com.soulworld.douluo.client.pal;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.soulworld.douluo.item.MartialSoulWeaponItem;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class PlayerAnimationHandler {
    public static final Identifier LOCOMOTION_LAYER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_locomotion_layer");
    public static final Identifier ACTION_LAYER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_anim_layer");

    private static final Map<Integer, String> LAST_LOCO_KEY = new HashMap<>();

    public static void init() {

        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LOCOMOTION_LAYER, 40, avatar -> {
            PlayerAnimationController ctrl = new PlayerAnimationController(avatar, (controller, data, setter) -> PlayState.STOP);
            ctrl.setOverrideEasingType(EasingType.CATMULLROM);
            ctrl.setFirstPersonFollowsCamera(false);
            ctrl.setFirstPersonTransitionLength(0);

            ctrl.setFirstPersonModeHandler(c -> FirstPersonMode.VANILLA);
            ctrl.setFirstPersonConfiguration(new FirstPersonConfiguration(false, false, false, false, false));
            return ctrl;
        });

        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER, 55, avatar -> {
            PlayerAnimationController ctrl = new PlayerAnimationController(avatar, (controller, data, setter) -> PlayState.STOP);
            ctrl.setOverrideEasingType(EasingType.CATMULLROM);
            ctrl.setFirstPersonFollowsCamera(false);
            ctrl.setFirstPersonTransitionLength(0);
            ctrl.setFirstPersonModeHandler(c -> FirstPersonMode.VANILLA);
            ctrl.setFirstPersonConfiguration(new FirstPersonConfiguration(false, false, false, false, false));
            return ctrl;
        });
    }

    public static void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LAST_LOCO_KEY.clear();
            return;
        }
        if (mc.isPaused()) return;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Avatar avatar)) continue;
            updateLocomotionForAvatar(avatar, entity == mc.player);
        }
    }

    private static void updateLocomotionForAvatar(Avatar avatar, boolean isLocalPlayer) {
        var layer = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, LOCOMOTION_LAYER);
        if (!(layer instanceof PlayerAnimationController controller)) return;

        String desired = resolveLocomotionKey(avatar, isLocalPlayer);
        String prev = LAST_LOCO_KEY.get(avatar.getId());

        if (Objects.equals(prev, desired)) {
            if (desired != null && !controller.isActive()) {
                Animation anim = PlayerAnimResources.getAnimation(animId(desired));
                if (anim != null) {
                    controller.replaceAnimationWithFade(
                            AbstractFadeModifier.standardFadeIn(3, EasingType.EASE_IN_OUT_SINE),
                            RawAnimation.begin().thenLoop(anim), true);
                }
            }
            return;
        }

        if ("meditate".equals(desired) && !"meditate".equals(prev)) {
            playOnEntity(avatar.getId(), "meditate_enter");
        } else if ("meditate".equals(prev) && desired == null) {
            playOnEntity(avatar.getId(), "meditate_exit");
        }

        if (desired == null) {
            LAST_LOCO_KEY.remove(avatar.getId());
            controller.stopTriggeredAnimation();
            controller.stop();
            return;
        }

        Animation anim = PlayerAnimResources.getAnimation(animId(desired));
        if (anim == null) return;

        LAST_LOCO_KEY.put(avatar.getId(), desired);
        int fadeTicks = "meditate".equals(desired) ? 9 : (prev == null ? 5 : (desired.contains("sneak") ? 3 : 4));
        controller.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(fadeTicks, EasingType.EASE_IN_OUT_SINE),
                RawAnimation.begin().thenLoop(anim), true);
    }

    private static String resolveLocomotionKey(Avatar avatar, boolean isLocalPlayer) {
        if (avatar instanceof MeditationCloneEntity) {
            return "meditate";
        }
        if (!(avatar instanceof Player player)) {
            return null;
        }
        var pData = SoulDataHelper.get(player);
        if (pData.isMeditating()
                && !player.level().dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL)) {
            return "meditate";
        }
        var active = pData.getActiveSoul();
        if (active != null && active.type() == com.soulworld.douluo.core.model.MartialSoulType.SEVEN_KILL_SWORD
                && (player.getAbilities().flying || player.isFallFlying())) {
            return "sword_flight";
        }
        if (!(player.getMainHandItem().getItem() instanceof MartialSoulWeaponItem weapon)) {
            return null;
        }

        String soulSuffix = switch (weapon.getSoulType()) {
            case HAOTIAN_HAMMER -> "haotian";
            case SEVEN_KILL_SWORD -> "sword";
            case WHITE_TIGER -> "tiger";
            case BLUE_SILVER_GRASS -> "vine";
        };

        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        double horizSpeedSq = dx * dx + dz * dz;
        double deltaHorizSq = isLocalPlayer ? player.getDeltaMovement().horizontalDistanceSqr() : 0.0;
        boolean moving = horizSpeedSq > 0.0003 || deltaHorizSq > 0.0008;

        if (player.isCrouching()) {
            return (moving ? "combat_sneak_walk_" : "combat_sneak_") + soulSuffix;
        }
        if (moving) {
            if (player.isSprinting() || horizSpeedSq > 0.052) {
                return "combat_run_" + soulSuffix;
            }
            return "combat_walk_" + soulSuffix;
        }
        return "combat_idle_" + soulSuffix;
    }

    public static void playOnEntity(int entityId, String animName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(entityId);
        if (!(entity instanceof Avatar avatar)) return;

        var layer = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, ACTION_LAYER);
        if (!(layer instanceof PlayerAnimationController controller)) return;

        if ("stop".equals(animName)) {
            controller.stopTriggeredAnimation();
            controller.stop();
            return;
        }
        Identifier id = animId(animName);
        if (PlayerAnimResources.hasAnimation(id)) {

            controller.replaceAnimationWithFade(
                    AbstractFadeModifier.standardFadeIn(3, EasingType.EASE_OUT_SINE), id, true);
        }
    }

    private static Identifier animId(String name) {
        return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, name);
    }

    private PlayerAnimationHandler() {}
}
