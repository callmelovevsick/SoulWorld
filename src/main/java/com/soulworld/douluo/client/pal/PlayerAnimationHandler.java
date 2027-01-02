package com.soulworld.douluo.client.pal;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.MartialSoulType;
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
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class PlayerAnimationHandler {
    public static final Identifier LOCOMOTION_LAYER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_locomotion_layer");
    public static final Identifier UPPER_ACTION_LAYER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_upper_layer");
    public static final Identifier ACTION_LAYER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soul_anim_layer");

    private static final Map<Integer, String> LAST_LOCO_KEY = new HashMap<>();
    private static final Map<Integer, String> LAST_ACTION_KEY = new HashMap<>();
    private static final Map<Integer, Integer> AIR_TICKS = new HashMap<>();
    private static final Set<Integer> VINE_GRAPPLE_ACTIVE = new HashSet<>();

    private static final Set<String> FORCE_FULLBODY = Set.of(
            "meditate_enter", "meditate_exit", "awaken", "soul_unleash", "hover_cast",
            "domain_pulse", "domain_sustain"
    );

    private static final FirstPersonConfiguration VANILLA_FP_CONFIG =
            new FirstPersonConfiguration(false, false, false, false, false);

    public static void init() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LOCOMOTION_LAYER, 40, avatar -> {
            PlayerAnimationController ctrl = new PlayerAnimationController(avatar, (controller, data, setter) -> PlayState.STOP);
            ctrl.setFirstPersonFollowsCamera(false);
            ctrl.setFirstPersonTransitionLength(0);
            ctrl.setFirstPersonModeHandler(c -> FirstPersonMode.VANILLA);
            ctrl.setFirstPersonConfiguration(VANILLA_FP_CONFIG);
            return ctrl;
        });

        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(UPPER_ACTION_LAYER, 55, avatar -> {
            PlayerAnimationController ctrl = new PlayerAnimationController(avatar, (controller, data, setter) -> PlayState.STOP);
            ctrl.setFirstPersonFollowsCamera(false);
            ctrl.setFirstPersonTransitionLength(0);
            ctrl.setFirstPersonModeHandler(c -> FirstPersonMode.VANILLA);
            ctrl.setFirstPersonConfiguration(VANILLA_FP_CONFIG);
            return ctrl;
        });

        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER, 65, avatar -> {
            PlayerAnimationController ctrl = new PlayerAnimationController(avatar, (controller, data, setter) -> PlayState.STOP);
            ctrl.setFirstPersonFollowsCamera(false);
            ctrl.setFirstPersonTransitionLength(0);
            ctrl.setFirstPersonModeHandler(c -> FirstPersonMode.VANILLA);
            ctrl.setFirstPersonConfiguration(VANILLA_FP_CONFIG);
            return ctrl;
        });
    }

    public static void setVineGrappleActive(int entityId, boolean active) {
        if (active) {
            VINE_GRAPPLE_ACTIVE.add(entityId);
        } else {
            VINE_GRAPPLE_ACTIVE.remove(entityId);
        }
    }

    public static boolean isActionPlaying(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        Entity entity = mc.level.getEntity(entityId);
        if (!(entity instanceof Avatar avatar)) return false;
        var upper = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, UPPER_ACTION_LAYER);
        var full = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, ACTION_LAYER);
        return (upper instanceof PlayerAnimationController u && u.isActive())
                || (full instanceof PlayerAnimationController f && f.isActive());
    }

    public static void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            LAST_LOCO_KEY.clear();
            LAST_ACTION_KEY.clear();
            AIR_TICKS.clear();
            VINE_GRAPPLE_ACTIVE.clear();
            return;
        }
        if (mc.isPaused()) return;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Avatar avatar)) continue;
            updateLocomotionForAvatar(avatar, entity == mc.player);
        }
    }

    private static boolean isMovingOrAirborne(Avatar avatar, boolean isLocalPlayer) {
        if (!avatar.onGround() && !avatar.isInWater()) return true;
        double dx = avatar.getX() - avatar.xo;
        double dz = avatar.getZ() - avatar.zo;
        double horizSpeedSq = dx * dx + dz * dz;
        double deltaHorizSq = isLocalPlayer ? avatar.getDeltaMovement().horizontalDistanceSqr() : 0.0;
        return horizSpeedSq > 0.0003 || deltaHorizSq > 0.0008;
    }

    private static void updateLocomotionForAvatar(Avatar avatar, boolean isLocalPlayer) {
        var layer = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, LOCOMOTION_LAYER);
        if (!(layer instanceof PlayerAnimationController controller)) return;

        int id = avatar.getId();
        boolean holdingSoulWeapon = avatar instanceof Player p && p.getMainHandItem().getItem() instanceof MartialSoulWeaponItem;
        if (!avatar.onGround() && !avatar.isInWater() && holdingSoulWeapon) {
            AIR_TICKS.put(id, AIR_TICKS.getOrDefault(id, 0) + 1);
        } else {
            int air = AIR_TICKS.getOrDefault(id, 0);
            if (air >= 6 && avatar.onGround() && holdingSoulWeapon && !isActionPlaying(id)) {
                String suffix = soulSuffixFor((Player) avatar);
                if (suffix != null) {
                    playOnEntity(id, "land_" + suffix);
                }
            }
            AIR_TICKS.put(id, 0);
        }

        String desired = resolveLocomotionKey(avatar, isLocalPlayer);
        String prev = LAST_LOCO_KEY.get(id);

        if (Objects.equals(prev, desired)) {
            if (desired != null && !controller.isActive()) {
                Animation anim = PlayerAnimResources.getAnimation(animId(desired));
                if (anim != null) {
                    controller.replaceAnimationWithFade(
                            AbstractFadeModifier.standardFadeIn(4, EasingType.EASE_IN_OUT_SINE),
                            RawAnimation.begin().thenLoop(anim), true);
                }
            }
            return;
        }

        if ("meditate".equals(desired) && !"meditate".equals(prev)) {
            playOnEntity(id, "meditate_enter");
        } else if ("meditate".equals(prev) && desired == null) {
            playOnEntity(id, "meditate_exit");
        } else if ("combat_idle_haotian".equals(prev)
                && ("combat_walk_haotian".equals(desired) || "combat_run_haotian".equals(desired))
                && !isActionPlaying(id)) {
            playOnEntity(id, "haotian_to_drag_upper");
        } else if (("combat_walk_haotian".equals(prev) || "combat_run_haotian".equals(prev))
                && "combat_idle_haotian".equals(desired)
                && !isActionPlaying(id)) {
            playOnEntity(id, "haotian_to_shoulder_upper");
        }

        if (desired == null) {
            LAST_LOCO_KEY.remove(id);
            controller.stopTriggeredAnimation();
            controller.stop();
            return;
        }

        Animation anim = PlayerAnimResources.getAnimation(animId(desired));
        if (anim == null) return;

        LAST_LOCO_KEY.put(id, desired);
        int fadeTicks = "meditate".equals(desired) ? 9
                : (desired.startsWith("jump_up_") || desired.startsWith("fall_loop_") ? 3
                : (prev == null ? 6 : (desired.contains("sneak") ? 5 : 6)));
        controller.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(fadeTicks, EasingType.EASE_IN_OUT_SINE),
                RawAnimation.begin().thenLoop(anim), true);
    }

    private static String soulSuffixFor(Player player) {
        if (!(player.getMainHandItem().getItem() instanceof MartialSoulWeaponItem weapon)) {
            return null;
        }
        return switch (weapon.getSoulType()) {
            case HAOTIAN_HAMMER -> "haotian";
            case SEVEN_KILL_SWORD -> "sword";
            case WHITE_TIGER -> "tiger";
            case BLUE_SILVER_GRASS -> "vine";
        };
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
        if (VINE_GRAPPLE_ACTIVE.contains(player.getId())) {
            return "vine_swing_hold";
        }
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        double horizSpeedSq = dx * dx + dz * dz;
        double deltaHorizSq = isLocalPlayer ? player.getDeltaMovement().horizontalDistanceSqr() : 0.0;
        boolean moving = horizSpeedSq > 0.0003 || deltaHorizSq > 0.0008;

        var active = pData.getActiveSoul();
        if (active != null && active.type() == MartialSoulType.SEVEN_KILL_SWORD
                && !pData.isActiveSoulThrown()
                && (player.getAbilities().flying || player.isFallFlying())) {
            return (horizSpeedSq > 0.09 || player.isSprinting()) ? "sword_flight_fast" : "sword_flight";
        }

        String soulSuffix = soulSuffixFor(player);
        if (soulSuffix == null) {
            return null;
        }

        if (!player.onGround() && !player.isInWater() && !player.getAbilities().flying) {
            double vy = player.getDeltaMovement().y;
            return vy > 0.06 ? ("jump_up_" + soulSuffix) : ("fall_loop_" + soulSuffix);
        }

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

    private static void stopLayer(PlayerAnimationController controller) {
        if (controller != null && controller.isActive()) {
            controller.stopTriggeredAnimation();
            controller.stop();
        }
    }

    public static void playOnEntity(int entityId, String animName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(entityId);
        if (!(entity instanceof Avatar avatar)) return;

        var upperLayer = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, UPPER_ACTION_LAYER);
        var fullLayer = PlayerAnimationAccess.getPlayerAnimationLayer(avatar, ACTION_LAYER);
        PlayerAnimationController upperCtrl = upperLayer instanceof PlayerAnimationController c ? c : null;
        PlayerAnimationController fullCtrl = fullLayer instanceof PlayerAnimationController c ? c : null;

        if ("stop".equals(animName)) {
            LAST_ACTION_KEY.remove(entityId);
            stopLayer(upperCtrl);
            stopLayer(fullCtrl);
            return;
        }

        if ("stop_charge".equals(animName)) {
            String cur = LAST_ACTION_KEY.getOrDefault(entityId, "");
            if (cur.startsWith("charge_") || "domain_charge".equals(cur)) {
                LAST_ACTION_KEY.remove(entityId);
                stopLayer(upperCtrl);
                stopLayer(fullCtrl);
            }
            return;
        }

        boolean isLocal = entity == mc.player;
        boolean movingOrAir = isMovingOrAirborne(avatar, isLocal);
        boolean isLooping = animName.startsWith("charge_") || "domain_charge".equals(animName);
        boolean forceFull = FORCE_FULLBODY.contains(animName);

        String upperCandidate = animName.endsWith("_upper") ? animName : animName + "_upper";
        boolean forceUpper = animName.endsWith("_upper");
        boolean useUpper = !forceFull && (forceUpper || movingOrAir) && upperCtrl != null && PlayerAnimResources.hasAnimation(animId(upperCandidate));

        PlayerAnimationController targetCtrl = useUpper ? upperCtrl : fullCtrl;
        if (targetCtrl == null) return;

        String resolvedName = useUpper ? upperCandidate : animName;
        Identifier id = animId(resolvedName);
        if (!PlayerAnimResources.hasAnimation(id)) {
            id = animId(animName);
            resolvedName = animName;
            if (!PlayerAnimResources.hasAnimation(id)) return;
        }

        if (useUpper) {
            stopLayer(fullCtrl);
        } else {
            stopLayer(upperCtrl);
        }

        String prevAction = LAST_ACTION_KEY.get(entityId);
        boolean chainingCombo = prevAction != null && prevAction.contains("_combo_") && animName.contains("_combo_");
        LAST_ACTION_KEY.put(entityId, animName);

        int fadeTicks = chainingCombo ? 2 : ((animName.startsWith("sword_combo_") || animName.startsWith("tiger_combo_")) ? 2 : 3);

        if (isLooping) {
            Animation anim = PlayerAnimResources.getAnimation(id);
            if (anim != null) {
                targetCtrl.replaceAnimationWithFade(
                        AbstractFadeModifier.standardFadeIn(3, EasingType.EASE_IN_OUT_SINE),
                        RawAnimation.begin().thenLoop(anim), true);
            }
        } else {
            targetCtrl.replaceAnimationWithFade(
                    AbstractFadeModifier.standardFadeIn(fadeTicks, EasingType.EASE_IN_OUT_SINE), id, true);
        }
    }

    private static Identifier animId(String name) {
        return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, name);
    }

    private PlayerAnimationHandler() {}
}
