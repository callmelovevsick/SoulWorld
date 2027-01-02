package com.soulworld.douluo.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class SoulWorldKeybinds {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "soulworld")
    );

    public static final KeyMapping OPEN_STATUS = new KeyMapping(
            "key.soulworld.open_status", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyMapping TOGGLE_SOUL = new KeyMapping(
            "key.soulworld.toggle_soul", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyMapping TOGGLE_SKILL_MODE = new KeyMapping(
            "key.soulworld.toggle_skill_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping TOGGLE_DOMAIN_BRANCH = new KeyMapping(
            "key.soulworld.toggle_domain_branch", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    public static final KeyMapping SWITCH_SOUL = new KeyMapping(
            "key.soulworld.switch_soul", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping TOGGLE_MEDITATE = new KeyMapping(
            "key.soulworld.meditate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping EXIT_SPIRIT_SEA_SIT = new KeyMapping(
            "key.soulworld.exit_spirit_sea_sit", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyMapping SOUL_ACTION = new KeyMapping(
            "key.soulworld.soul_action", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);

    private static int selectedSkillSlot = 0;
    private static int holdingSkillSlot = -1;
    private static int holdingKeyCode = -1;
    private static int holdingTicks = 0;
    private static boolean prevSkillMode = false;
    private static int lockedHotbarSlot = -1;
    private static boolean vineGrappling = false;

    public static int getSelectedSkillSlot() {
        return selectedSkillSlot;
    }

    public static int getHoldingSkillSlot() {
        return holdingSkillSlot;
    }

    public static int getHoldingTicks() {
        return holdingTicks;
    }

    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_STATUS);
        event.register(TOGGLE_SOUL);
        event.register(TOGGLE_SKILL_MODE);
        event.register(TOGGLE_DOMAIN_BRANCH);
        event.register(SWITCH_SOUL);
        event.register(TOGGLE_MEDITATE);
        event.register(EXIT_SPIRIT_SEA_SIT);
        event.register(SOUL_ACTION);
    }

    private static void drainHotbarKeys(Minecraft mc) {
        for (KeyMapping slotKey : mc.options.keyHotbarSlots) {
            slotKey.setDown(false);
            while (slotKey.consumeClick()) {

            }
        }
    }

    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            prevSkillMode = false;
            lockedHotbarSlot = -1;
            selectedSkillSlot = 0;
            holdingSkillSlot = -1;
            holdingKeyCode = -1;
            holdingTicks = 0;
            vineGrappling = false;
            return;
        }
        if (!mc.player.isAlive() || mc.player.isDeadOrDying()) {
            if (holdingSkillSlot >= 0) {
                ClientPacketDistributor.sendToServer(new ModNetworking.SkillChargePayload(false, 0, -1));
            }
            prevSkillMode = false;
            lockedHotbarSlot = -1;
            selectedSkillSlot = 0;
            holdingSkillSlot = -1;
            holdingKeyCode = -1;
            holdingTicks = 0;
            if (vineGrappling) {
                vineGrappling = false;
                ClientPacketDistributor.sendToServer(new ModNetworking.VineGrappleControlPayload(false));
            }
            return;
        }
        if (vineGrappling && (!SOUL_ACTION.isDown() || mc.screen != null)) {
            vineGrappling = false;
            ClientPacketDistributor.sendToServer(new ModNetworking.VineGrappleControlPayload(false));
        }

        PlayerSoulData data = SoulDataHelper.get(mc.player);
        boolean seatedOutside = data.isAwakened() && data.isMeditating() && !data.isInSpiritSea()
                && mc.level != null && !mc.level.dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL);
        if (seatedOutside) {
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(false);
            mc.options.keyLeft.setDown(false);
            mc.options.keyRight.setDown(false);
            mc.options.keyJump.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.player.setDeltaMovement(0.0, Math.min(0.0, mc.player.getDeltaMovement().y), 0.0);
        }

        boolean skillMode = data.isAwakened() && data.isSkillBarMode() && mc.screen == null;
        if (skillMode) {
            if (!prevSkillMode) {
                selectedSkillSlot = 0;
                lockedHotbarSlot = mc.player.getInventory().getSelectedSlot();
            }
            drainHotbarKeys(mc);
            if (lockedHotbarSlot >= 0 && lockedHotbarSlot < 9) {
                mc.player.getInventory().setSelectedSlot(lockedHotbarSlot);
            }
            if (holdingSkillSlot >= 0) {
                if (holdingKeyCode >= 0 && GLFW.glfwGetKey(mc.getWindow().handle(), holdingKeyCode) == GLFW.GLFW_PRESS) {
                    holdingTicks++;
                    if (holdingTicks == 60 && data.getSkillBranch() == PlayerSoulData.BRANCH_DOMAIN) {
                        mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.85f, 1.45f);
                    }
                } else {

                    ClientPacketDistributor.sendToServer(new ModNetworking.CastSkillPayload(holdingSkillSlot, holdingTicks));
                    holdingSkillSlot = -1;
                    holdingKeyCode = -1;
                    holdingTicks = 0;
                }
            }
        } else {
            if (holdingSkillSlot >= 0) {
                ClientPacketDistributor.sendToServer(new ModNetworking.SkillChargePayload(false, 0, -1));
            }
            lockedHotbarSlot = -1;
            holdingSkillSlot = -1;
            holdingKeyCode = -1;
            holdingTicks = 0;
        }
        prevSkillMode = skillMode;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;

        while (OPEN_STATUS.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ModNetworking.OpenStatusPayload());
        }
        while (TOGGLE_SOUL.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ModNetworking.ToggleSoulPayload());
        }
        while (TOGGLE_SKILL_MODE.consumeClick()) {
            selectedSkillSlot = 0;
            lockedHotbarSlot = mc.player.getInventory().getSelectedSlot();
            ClientPacketDistributor.sendToServer(new ModNetworking.ToggleSkillModePayload());
        }
        while (TOGGLE_DOMAIN_BRANCH.consumeClick()) {
            selectedSkillSlot = 0;
            lockedHotbarSlot = mc.player.getInventory().getSelectedSlot();
            ClientPacketDistributor.sendToServer(new ModNetworking.ToggleDomainBranchPayload());
        }
        while (SWITCH_SOUL.consumeClick()) {
            selectedSkillSlot = 0;
            ClientPacketDistributor.sendToServer(new ModNetworking.SwitchSoulPayload());
        }
        while (TOGGLE_MEDITATE.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ModNetworking.ToggleMeditatePayload());
        }
        while (EXIT_SPIRIT_SEA_SIT.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ModNetworking.ExitToSitPayload());
        }
        while (SOUL_ACTION.consumeClick()) {
            PlayerSoulData actData = SoulDataHelper.get(mc.player);
            MartialSoulEntry activeSoul = actData.getActiveSoul();
            if (activeSoul != null && activeSoul.type() == com.soulworld.douluo.core.model.MartialSoulType.BLUE_SILVER_GRASS) {
                vineGrappling = true;
                ClientPacketDistributor.sendToServer(new ModNetworking.VineGrappleControlPayload(true));
            } else {
                ClientPacketDistributor.sendToServer(new ModNetworking.ThrowToolSoulPayload());
            }
        }

        PlayerSoulData data = SoulDataHelper.get(mc.player);
        if (mc.player.isAlive() && data.isAwakened() && data.isSkillBarMode()
                && lockedHotbarSlot >= 0 && lockedHotbarSlot < 9) {
            drainHotbarKeys(mc);
            mc.player.getInventory().setSelectedSlot(lockedHotbarSlot);
        }
    }

    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.player.isAlive()) return;
        PlayerSoulData data = SoulDataHelper.get(mc.player);
        if (data.isAwakened() && data.isSkillBarMode()) {

            event.setCanceled(true);
        }
    }

    public static void onKeyInput(InputEvent.Key event) {
        int action = event.getAction();
        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_REPEAT && action != GLFW.GLFW_RELEASE) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !mc.player.isAlive() || mc.player.isDeadOrDying()) {
            holdingSkillSlot = -1;
            holdingKeyCode = -1;
            holdingTicks = 0;
            return;
        }

        PlayerSoulData data = SoulDataHelper.get(mc.player);
        if (!data.isAwakened() || !data.isSkillBarMode()) {
            holdingSkillSlot = -1;
            holdingKeyCode = -1;
            holdingTicks = 0;
            return;
        }

        int key = event.getKey();
        int matchedSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (key == GLFW.GLFW_KEY_1 + i || mc.options.keyHotbarSlots[i].matches(event.getKeyEvent())) {
                matchedSlot = i;
                mc.options.keyHotbarSlots[i].setDown(false);
                while (mc.options.keyHotbarSlots[i].consumeClick()) {}
            }
        }

        if (action == GLFW.GLFW_RELEASE) {
            if (holdingSkillSlot >= 0 && (key == holdingKeyCode || matchedSlot == holdingSkillSlot)) {
                ClientPacketDistributor.sendToServer(new ModNetworking.CastSkillPayload(holdingSkillSlot, holdingTicks));
                holdingSkillSlot = -1;
                holdingKeyCode = -1;
                holdingTicks = 0;
            }
            return;
        }

        if (action != GLFW.GLFW_PRESS) return;

        if (matchedSlot >= 0) {
            int unlockedCount;
            if (data.getSkillBranch() == PlayerSoulData.BRANCH_DOMAIN) {
                unlockedCount = data.isDeathGodDomainUnlocked() ? 1 : 0;
            } else {
                MartialSoulEntry active = data.getActiveSoul();
                unlockedCount = active != null ? active.rings().size() : 0;
            }
            if (matchedSlot < unlockedCount) {
                boolean freshPress = holdingSkillSlot != matchedSlot;
                selectedSkillSlot = matchedSlot;
                holdingSkillSlot = matchedSlot;
                holdingKeyCode = key;
                holdingTicks = 0;
                if (freshPress) {
                    ClientPacketDistributor.sendToServer(new ModNetworking.SkillChargePayload(true, data.getSkillBranch(), matchedSlot));
                }
            }
        }
    }

    private SoulWorldKeybinds() {}
}
