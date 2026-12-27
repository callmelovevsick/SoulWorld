package com.soulworld.douluo.core.cultivation;

import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.network.ModNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class VineGrappleManager {
    private static final class GrappleSession {
        final Vec3 anchor;
        int activeTicks;

        GrappleSession(Vec3 anchor) {
            this.anchor = anchor;
        }
    }

    private static final Map<UUID, GrappleSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, Integer> SAFE_FALL_TICKS = new HashMap<>();

    public static void handleControl(ServerPlayer player, boolean start) {
        if (!start) {
            stopGrapple(player, true);
            return;
        }
        PlayerSoulData data = SoulDataHelper.get(player);
        MartialSoulEntry active = data.getActiveSoul();
        if (!data.isAwakened() || active == null || active.type() != MartialSoulType.BLUE_SILVER_GRASS) {
            return;
        }
        if (data.getSpiritPower() < 10.0 && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.soulworld.low_spirit_power").withStyle(ChatFormatting.BLUE), true);
            return;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(38.0));
        ServerLevel level = player.level();
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.45f, 1.65f);
            player.displayClientMessage(Component.translatable("message.soulworld.vine_no_anchor").withStyle(ChatFormatting.AQUA), true);
            return;
        }

        Vec3 anchor = hit.getLocation();
        if (!player.isCreative()) {
            data.setSpiritPower(data.getSpiritPower() - 10.0);
            SoulDataHelper.sync(player);
        }
        SESSIONS.put(player.getUUID(), new GrappleSession(anchor));
        SAFE_FALL_TICKS.put(player.getUUID(), 80);

        level.sendParticles(ParticleTypes.GLOW, anchor.x, anchor.y, anchor.z, 18, 0.25, 0.25, 0.25, 0.05);
        level.playSound(null, player.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 1.0f, 1.25f);
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 1.45f);
        ModNetworking.broadcastVineGrapple(player, true, anchor.x, anchor.y, anchor.z);
    }

    public static void stopGrapple(ServerPlayer player, boolean grantLandingCushion) {
        UUID id = player.getUUID();
        GrappleSession removed = SESSIONS.remove(id);
        if (removed != null) {
            if (grantLandingCushion) {
                SAFE_FALL_TICKS.put(id, 65);
            } else {
                SAFE_FALL_TICKS.remove(id);
            }
            ModNetworking.broadcastVineGrapple(player, false, 0, 0, 0);
        }
    }

    public static void tick(ServerPlayer player) {
        UUID id = player.getUUID();
        int safe = SAFE_FALL_TICKS.getOrDefault(id, 0);
        if (safe > 0) {
            if (safe == 1) SAFE_FALL_TICKS.remove(id);
            else SAFE_FALL_TICKS.put(id, safe - 1);
        }

        GrappleSession session = SESSIONS.get(id);
        if (session == null) return;

        PlayerSoulData data = SoulDataHelper.get(player);
        MartialSoulEntry active = data.getActiveSoul();
        if (!player.isAlive() || data.isInSpiritSea() || data.isMeditating()
                || active == null || active.type() != MartialSoulType.BLUE_SILVER_GRASS) {
            stopGrapple(player, false);
            return;
        }

        session.activeTicks++;
        Vec3 anchor = session.anchor;
        Vec3 eye = player.getEyePosition();
        Vec3 toAnchor = anchor.subtract(eye);
        double dist = toAnchor.length();
        if (dist > 44.0 || dist < 1.15 || session.activeTicks > 240) {
            stopGrapple(player, true);
            return;
        }

        SAFE_FALL_TICKS.put(id, 65);
        player.resetFallDistance();

        Vec3 dir = toAnchor.normalize();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 curVel = player.getDeltaMovement();

        double pullStrength = dist > 5.0 ? 0.165 : 0.105;
        Vec3 nextVel = curVel.scale(0.90)
                .add(dir.scale(pullStrength))
                .add(look.scale(0.055))
                .add(0.0, 0.048, 0.0);
        double maxSpeed = 1.48;
        if (nextVel.length() > maxSpeed) {
            nextVel = nextVel.normalize().scale(maxSpeed);
        }
        player.setDeltaMovement(nextVel);
        player.hurtMarked = true;

        if (session.activeTicks % 20 == 0 && !player.isCreative()) {
            if (data.getSpiritPower() < 3.0) {
                stopGrapple(player, true);
                return;
            }
            data.setSpiritPower(data.getSpiritPower() - 3.0);
            SoulDataHelper.sync(player);
        }
    }

    public static boolean hasSafeFall(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID()) || SAFE_FALL_TICKS.getOrDefault(player.getUUID(), 0) > 0;
    }

    public static void cleanup(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
        SAFE_FALL_TICKS.remove(player.getUUID());
        ModNetworking.broadcastVineGrapple(player, false, 0, 0, 0);
    }

    private VineGrappleManager() {}
}
