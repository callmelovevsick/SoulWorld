package com.soulworld.douluo.client;

import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.HashMap;
import java.util.Map;

public final class DouluoCinematicEffects {
    private static float shakeTrauma = 0.0f;
    private static float fovKick = 0.0f;
    private static int impactFlashTicks = 0;
    private static int impactFlashMax = 1;
    private static int impactFlashColor = 0xFFFFFFFF;
    private static boolean impactMonochrome = false;
    private static float clientTime = 0.0f;

    private static final Map<Integer, RingFlash> RING_FLASHES = new HashMap<>();

    public record RingFlash(int ringIndex, int ticksRemaining, int maxTicks) {}

    public static void trigger(int casterEntityId, int ringIndex, float shake, float fov, int flashTicks, int flashColor, boolean monochrome) {
        if (ringIndex >= 0) {
            RING_FLASHES.put(casterEntityId, new RingFlash(ringIndex, 28, 28));
        }

        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null) {
            boolean isSelf = mc.player.getId() == casterEntityId;
            float distScale = 1.0f;
            if (!isSelf && mc.level != null) {
                var e = mc.level.getEntity(casterEntityId);
                if (e != null) {
                    double d = mc.player.distanceTo(e);
                    if (d > 24.0) return;
                    distScale = (float) Math.max(0.25, 1.0 - d / 24.0);
                } else {
                    return;
                }
            }
            shakeTrauma = Math.min(1.0f, Math.max(shakeTrauma, shake * distScale));
            if (isSelf) {
                fovKick = Math.max(fovKick, fov);
            }
            if (flashTicks > 0 && (isSelf || distScale > 0.55f)) {
                impactFlashTicks = Math.max(impactFlashTicks, flashTicks);
                impactFlashMax = Math.max(1, flashTicks);
                impactFlashColor = flashColor;
                impactMonochrome = monochrome;
            }
        }
    }

    public static void tickClient() {
        clientTime += 1.0f;
        if (shakeTrauma > 0.0f) {
            shakeTrauma = Math.max(0.0f, shakeTrauma - 0.055f);
        }
        if (fovKick > 0.0f) {
            fovKick = Math.max(0.0f, fovKick - 0.018f);
        }
        if (impactFlashTicks > 0) {
            impactFlashTicks--;
        }
        if (!RING_FLASHES.isEmpty()) {
            var it = RING_FLASHES.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                int next = entry.getValue().ticksRemaining() - 1;
                if (next <= 0) {
                    it.remove();
                } else {
                    entry.setValue(new RingFlash(entry.getValue().ringIndex(), next, entry.getValue().maxTicks()));
                }
            }
        }
    }

    public static float getRingFlashIntensity(int entityId, int ringIndex) {
        RingFlash rf = RING_FLASHES.get(entityId);
        if (rf == null || rf.ringIndex() != ringIndex) return 0.0f;
        return (float) rf.ticksRemaining() / (float) Math.max(1, rf.maxTicks());
    }

    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTrauma <= 0.001f) return;
        float strength = shakeTrauma * shakeTrauma;
        float t = clientTime + (float) event.getPartialTick();
        float yawOff = (float) Math.sin(t * 2.9f) * 3.2f * strength;
        float pitchOff = (float) Math.cos(t * 3.4f) * 2.6f * strength;
        float rollOff = (float) Math.sin(t * 4.1f) * 4.2f * strength;
        event.setYaw(event.getYaw() + yawOff);
        event.setPitch(event.getPitch() + pitchOff);
        event.setRoll(event.getRoll() + rollOff);
    }

    public static void onComputeFovModifier(ComputeFovModifierEvent event) {
        if (fovKick <= 0.001f) return;
        event.setNewFovModifier(event.getNewFovModifier() + fovKick);
    }

    public static void renderImpactFlash(GuiGraphics gg, int sw, int sh) {
        if (impactFlashTicks <= 0) return;
        float progress = (float) impactFlashTicks / (float) Math.max(1, impactFlashMax);
        if (impactMonochrome && impactFlashTicks == impactFlashMax) {

            gg.fill(0, 0, sw, sh, 0xCC060810);
            gg.fill(0, sh / 2 - 4, sw, sh / 2 + 4, 0xEEFFFFFF);
        } else {
            int alpha = Math.clamp(Math.round(progress * 150f), 0, 175);
            int argb = (alpha << 24) | (impactFlashColor & 0x00FFFFFF);
            gg.fill(0, 0, sw, sh, argb);
        }
    }

    private DouluoCinematicEffects() {}
}
