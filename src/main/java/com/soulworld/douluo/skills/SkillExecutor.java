package com.soulworld.douluo.skills;

import com.soulworld.douluo.core.cultivation.ElementalCombatHelper;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.cultivation.StatCalculator;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import com.soulworld.douluo.entity.projectile.ThrownToolSoulEntity;
import com.soulworld.douluo.item.MartialSoulWeaponItem;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModDataComponents;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.registry.ModMobEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SkillExecutor {
    private static final Map<UUID, ComboState> COMBO_MAP = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SOUL_IDX = new HashMap<>();

    private static final class ComboState {
        int step = 0;
        long lastTick = 0L;
    }

    public static void triggerNormalComboSlash(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof MartialSoulWeaponItem weapon)) return;
        ServerLevel level = player.level();
        long now = level.getGameTime();
        MartialSoulType soulType = weapon.getSoulType();

        int minInterval = switch (soulType) {
            case SEVEN_KILL_SWORD -> 5;
            case WHITE_TIGER -> 6;
            case BLUE_SILVER_GRASS -> 7;
            case HAOTIAN_HAMMER -> 10;
        };

        ComboState cs = COMBO_MAP.computeIfAbsent(player.getUUID(), k -> new ComboState());
        if (now - cs.lastTick < minInterval) return;
        if (now - cs.lastTick > 36) {
            cs.step = 0;
        }
        int step = cs.step % 4;
        cs.step = (cs.step + 1) % 4;
        cs.lastTick = now;

        String animPrefix = switch (soulType) {
            case HAOTIAN_HAMMER -> "haotian_combo_";
            case SEVEN_KILL_SWORD -> "sword_combo_";
            case WHITE_TIGER -> "tiger_combo_";
            case BLUE_SILVER_GRASS -> "vine_combo_";
        };
        ModNetworking.broadcastPlayerAnimation(player, animPrefix + (step + 1));

        Vec3 look = player.getLookAngle().normalize();
        Vec3 rawHoriz = new Vec3(look.x, 0.0, look.z);
        final Vec3 horizLook = rawHoriz.lengthSqr() > 0.001 ? rawHoriz.normalize() : rawHoriz;

        if (!player.isShiftKeyDown() && !player.getAbilities().flying) {
            double lunge = switch (soulType) {
                case SEVEN_KILL_SWORD -> step == 3 ? 0.92 : 0.42;
                case WHITE_TIGER -> step == 3 ? 0.85 : 0.45;
                case HAOTIAN_HAMMER -> step == 3 ? 0.62 : 0.28;
                case BLUE_SILVER_GRASS -> step == 3 ? 0.45 : 0.24;
            };
            double hopY = (step == 3 && player.onGround())
                    ? (soulType == MartialSoulType.HAOTIAN_HAMMER ? 0.46 : (soulType == MartialSoulType.WHITE_TIGER ? 0.36 : 0.26))
                    : 0.0;
            player.push(horizLook.x * lunge, hopY, horizLook.z * lunge);
            player.hurtMarked = true;
        }

        Vec3 forwardGround = player.position().add(horizLook.scale(2.85));
        Vec3 slashPos = player.getEyePosition().add(look.scale(2.05)).add(0, -0.45, 0);
        double atk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float slashDmgBase = (float) Math.max(4.0, atk);

        switch (soulType) {
            case HAOTIAN_HAMMER -> {

                int col = step >= 2 ? 0xFF38BDF8 : 0xFF67E8F9;
                SkillEffectEntity slash = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slash.setPos(slashPos.x, slashPos.y, slashPos.z);
                slash.configure(player, SkillEffectEntity.KIND_SLASH_ARC, col,
                        step == 3 ? 1.65f : (step == 2 ? 1.48f : 1.28f),
                        slashDmgBase * (step == 3 ? 1.15f : 0.92f), 3.4f, 10, look.scale(0.18), step);
                level.addFreshEntity(slash);

                if (step == 0 || step == 1) {
                    level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.78f, 0.58f + step * 0.08f);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, forwardGround.x, forwardGround.y + 0.8, forwardGround.z, 14, 1.0, 0.5, 1.0, 0.09);
                    ModNetworking.broadcastCinematic(player, -1, 0.24f, 0.03f, 0, col, false);
                } else if (step == 2) {

                    SkillEffectEntity haki = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    haki.setPos(player.getX(), player.getY() + 1.0, player.getZ());
                    haki.configure(player, SkillEffectEntity.KIND_HAKI_LIGHTNING, 0xFF38BDF8, 1.15f, 0.0f, 3.5f, 14, Vec3.ZERO);
                    level.addFreshEntity(haki);
                    level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.15f, 0.55f);
                    damageArea(level, player, player.position(), 3.8, (float) (atk * 0.78),
                            t -> t.push(horizLook.x * 0.55, 0.25, horizLook.z * 0.55));
                    ModNetworking.broadcastCinematic(player, -1, 0.34f, 0.05f, 0, col, false);
                } else {

                    Vec3 slamPos = player.position().add(horizLook.scale(3.1));
                    SkillEffectEntity shock = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    shock.setPos(slamPos.x, slamPos.y, slamPos.z);
                    shock.configure(player, SkillEffectEntity.KIND_GROUND_SHOCKWAVE, 0xFF38BDF8, 1.35f, 0.0f, 4.8f, 18, Vec3.ZERO, 1);
                    level.addFreshEntity(shock);

                    SkillEffectEntity airWave = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    airWave.setPos(slamPos.x, slamPos.y + 0.15, slamPos.z);
                    airWave.configure(player, SkillEffectEntity.KIND_AIR_SHOCK_WAVE, 0xFF7DD3FC, 1.45f,
                            (float) (atk * 0.95), 3.0f, 14, horizLook.scale(0.68));
                    level.addFreshEntity(airWave);

                    SkillEffectEntity haki = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    haki.setPos(slamPos.x, slamPos.y + 1.1, slamPos.z);
                    haki.configure(player, SkillEffectEntity.KIND_HAKI_LIGHTNING, 0xFFEF4444, 1.35f, 0.0f, 4.0f, 16, Vec3.ZERO);
                    level.addFreshEntity(haki);

                    SkillEffectEntity.spawnEarthShatter(level, player, slamPos, 1.05f);
                    level.playSound(null, slamPos.x, slamPos.y, slamPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.2f, 0.54f);
                    level.playSound(null, slamPos.x, slamPos.y, slamPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 0.72f);
                    damageArea(level, player, slamPos, 4.5, (float) (atk * 1.15), target -> {
                        target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 65, 1));
                        target.push(horizLook.x * 0.85, 0.48, horizLook.z * 0.85);
                    });
                    ModNetworking.broadcastCinematic(player, -1, 0.62f, 0.11f, 2, 0xFF38BDF8, false);
                }
            }
            case SEVEN_KILL_SWORD -> {

                int col = step >= 2 ? 0xFFE0F2FE : 0xFF38BDF8;
                int slashVariant = step == 2 ? (step | 32) : step;
                SkillEffectEntity slash = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slash.setPos(slashPos.x, slashPos.y, slashPos.z);
                slash.configure(player, SkillEffectEntity.KIND_SLASH_ARC, col,
                        step >= 2 ? 1.52f : 1.24f,
                        slashDmgBase * (step >= 2 ? 1.08f : 0.88f), 3.4f, 8, look.scale(0.28), slashVariant);
                level.addFreshEntity(slash);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                        0.82f, 1.35f + step * 0.12f);

                if (step == 2) {

                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.55f);
                    damageArea(level, player, player.position().add(horizLook.scale(3.0)), 3.5, (float) (atk * 0.82),
                            t -> t.push(horizLook.x * 0.45, 0.16, horizLook.z * 0.45));
                    ModNetworking.broadcastCinematic(player, -1, 0.22f, 0.05f, 0, col, false);
                } else if (step == 3) {

                    Vec3 cutPos = player.position().add(horizLook.scale(3.6));
                    SkillEffectEntity jcut = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    jcut.setPos(cutPos.x, cutPos.y + 0.3, cutPos.z);
                    jcut.configure(player, SkillEffectEntity.KIND_JUDGMENT_CUT, 0xFF7DD3FC, 1.35f, 0.0f, 4.5f, 14, Vec3.ZERO);
                    level.addFreshEntity(jcut);

                    level.playSound(null, cutPos.x, cutPos.y, cutPos.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.85f, 1.85f);
                    damageArea(level, player, cutPos, 4.4, (float) (atk * 1.18),
                            t -> t.push(horizLook.x * 0.55, 0.28, horizLook.z * 0.55));
                    ModNetworking.broadcastCinematic(player, -1, 0.52f, 0.12f, 3, 0xFFE0F2FE, true);
                }
            }
            case WHITE_TIGER -> {

                int col = step >= 2 ? 0xFFFDE047 : 0xFFFBBF24;
                int slashVariant = step == 3 ? (step | 32) : step;
                SkillEffectEntity slash = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slash.setPos(slashPos.x, slashPos.y, slashPos.z);
                slash.configure(player, SkillEffectEntity.KIND_SLASH_ARC, col,
                        step == 3 ? 1.58f : 1.22f,
                        slashDmgBase * (step >= 2 ? 1.04f : 0.86f), 3.1f, 8, look.scale(0.24), slashVariant);
                level.addFreshEntity(slash);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS,
                        0.85f, 1.05f + step * 0.1f);

                if (step == 2) {

                    SkillEffectEntity haki = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    haki.setPos(player.getX(), player.getY() + 1.0, player.getZ());
                    haki.configure(player, SkillEffectEntity.KIND_HAKI_LIGHTNING, 0xFFFBBF24, 1.05f, 0.0f, 3.2f, 12, Vec3.ZERO);
                    level.addFreshEntity(haki);
                    damageArea(level, player, forwardGround, 3.2, (float) (atk * 0.78), t -> {});
                } else if (step == 3) {

                    SkillEffectEntity airWave = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    airWave.setPos(forwardGround.x, forwardGround.y + 0.25, forwardGround.z);
                    airWave.configure(player, SkillEffectEntity.KIND_AIR_SHOCK_WAVE, 0xFFFDE047, 1.30f,
                            (float) (atk * 0.85), 2.8f, 13, horizLook.scale(0.74));
                    level.addFreshEntity(airWave);

                    SkillEffectEntity shock = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    shock.setPos(forwardGround.x, forwardGround.y, forwardGround.z);
                    shock.configure(player, SkillEffectEntity.KIND_GROUND_SHOCKWAVE, 0xFFFBBF24, 1.05f, 0.0f, 3.8f, 14, Vec3.ZERO, 3);
                    level.addFreshEntity(shock);

                    level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7f, 1.38f);
                    damageArea(level, player, forwardGround, 4.0, (float) (atk * 1.12),
                            t -> t.push(horizLook.x * 0.92, 0.38, horizLook.z * 0.92));
                    ModNetworking.broadcastCinematic(player, -1, 0.46f, 0.08f, 2, 0xFFFDE047, false);
                }
            }
            case BLUE_SILVER_GRASS -> {

                int col = step >= 2 ? 0xFF34D399 : 0xFF22D3EE;
                int slashVariant = step | 16;
                SkillEffectEntity slash = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slash.setPos(slashPos.x, slashPos.y, slashPos.z);
                slash.configure(player, SkillEffectEntity.KIND_SLASH_ARC, col,
                        step >= 2 ? 1.44f : 1.18f,
                        slashDmgBase * (step >= 2 ? 0.95f : 0.78f), 3.3f, 9, look.scale(0.22), slashVariant);
                level.addFreshEntity(slash);
                level.playSound(null, player.blockPosition(), SoundEvents.VINE_STEP, SoundSource.PLAYERS, 1.05f, 1.25f);
                level.sendParticles(ParticleTypes.GLOW, slashPos.x, slashPos.y, slashPos.z, 12, 0.9, 0.4, 0.9, 0.06);

                if (step == 2) {

                    SkillEffectEntity shock = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    shock.setPos(player.getX(), player.getY(), player.getZ());
                    shock.configure(player, SkillEffectEntity.KIND_GROUND_SHOCKWAVE, 0xFF22D3EE, 0.90f, 0.0f, 3.6f, 12, Vec3.ZERO, 2);
                    level.addFreshEntity(shock);
                    damageArea(level, player, player.position(), 3.6, (float) (atk * 0.72),
                            t -> t.push(horizLook.x * 0.45, 0.18, horizLook.z * 0.45));
                } else if (step == 3) {

                    SkillEffectEntity airWave = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    airWave.setPos(forwardGround.x, forwardGround.y + 0.2, forwardGround.z);
                    airWave.configure(player, SkillEffectEntity.KIND_AIR_SHOCK_WAVE, 0xFF34D399, 1.15f,
                            (float) (atk * 0.72), 2.8f, 13, horizLook.scale(0.62));
                    level.addFreshEntity(airWave);

                    SkillEffectEntity shock = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    shock.setPos(forwardGround.x, forwardGround.y, forwardGround.z);
                    shock.configure(player, SkillEffectEntity.KIND_GROUND_SHOCKWAVE, 0xFF34D399, 1.10f, 0.0f, 4.0f, 16, Vec3.ZERO, 2);
                    level.addFreshEntity(shock);
                    level.sendParticles(ParticleTypes.GLOW, forwardGround.x, forwardGround.y + 0.6, forwardGround.z, 26, 1.6, 0.6, 1.6, 0.09);
                    damageArea(level, player, forwardGround, 4.0, (float) (atk * 0.98), target -> {
                        target.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BIND, 42, 0));
                    });
                    ModNetworking.broadcastCinematic(player, -1, 0.28f, 0.06f, 0, col, false);
                }
            }
        }
    }

    public static void toggleMartialSoul(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened() || data.getMartialSouls().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.soulworld.not_awakened").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (data.getActiveSoulIndex() >= 0) {

            LAST_SOUL_IDX.put(player.getUUID(), data.getActiveSoulIndex());
            data.setActiveSoulIndex(-1);
            data.setSkillBarMode(false);
            clearBoundWeapons(player);
            player.removeEffect(ModMobEffects.TIGER_FURY);
            player.removeEffect(ModMobEffects.SOUL_AVATAR);
            player.displayClientMessage(Component.translatable("message.soulworld.soul_retracted").withStyle(ChatFormatting.GRAY), true);
        } else {
            int summonIdx = Math.clamp(LAST_SOUL_IDX.getOrDefault(player.getUUID(), 0), 0, data.getMartialSouls().size() - 1);
            activateSoulSlot(player, data, summonIdx);
        }

        StatCalculator.applyPlayerStats(player);
        SoulDataHelper.sync(player);
    }

    public static void switchActiveSoul(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened() || data.getMartialSouls().size() < 2) return;
        int cur = data.getActiveSoulIndex();
        int nextIdx = cur < 0 ? 0 : (cur + 1) % data.getMartialSouls().size();
        LAST_SOUL_IDX.put(player.getUUID(), nextIdx);
        activateSoulSlot(player, data, nextIdx);
        StatCalculator.applyPlayerStats(player);
        SoulDataHelper.sync(player);
    }

    private static void activateSoulSlot(ServerPlayer player, PlayerSoulData data, int idx) {
        data.setActiveSoulIndex(idx);
        clearBoundWeapons(player);
        MartialSoulEntry active = data.getMartialSouls().get(idx);
        if (idx != data.getThrownSoulIndex()) {
            equipBoundWeapon(player, active.type());
        } else {
            player.displayClientMessage(Component.translatable("message.soulworld.weapon_still_embedded").withStyle(ChatFormatting.GOLD), true);
        }
        player.displayClientMessage(Component.translatable("message.soulworld.soul_summoned",
                Component.translatable(active.type().translationKey())).withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.95f, 1.15f);
        spawnSummonBurst(player, active.type());
        ModNetworking.broadcastPlayerAnimation(player, "soul_unleash");
        int ringCnt = active.rings().size();
        ModNetworking.broadcastCinematic(player, -1,
                Math.min(0.65f, 0.20f + ringCnt * 0.05f),
                Math.min(0.12f, 0.04f + ringCnt * 0.008f),
                0, active.type().themeColor(), false);
        if (active.type() == MartialSoulType.WHITE_TIGER) {
            player.addEffect(new MobEffectInstance(ModMobEffects.TIGER_FURY, 200, 0, true, false));
        } else {
            player.removeEffect(ModMobEffects.TIGER_FURY);
        }
    }

    public static void spawnSummonBurst(ServerPlayer player, MartialSoulType type) {
        if (!(player.level() instanceof ServerLevel level)) return;
        var particle = switch (type) {
            case HAOTIAN_HAMMER -> ParticleTypes.ELECTRIC_SPARK;
            case BLUE_SILVER_GRASS -> ParticleTypes.GLOW;
            case WHITE_TIGER -> ParticleTypes.END_ROD;
            case SEVEN_KILL_SWORD -> ParticleTypes.SOUL_FIRE_FLAME;
        };
        for (int i = 0; i < 36; i++) {
            double angle = (Math.PI * 2.0 * i) / 36.0;
            double px = player.getX() + Math.cos(angle) * 1.45;
            double pz = player.getZ() + Math.sin(angle) * 1.45;
            level.sendParticles(particle, px, player.getY() + 0.2 + (i % 4) * 0.35, pz, 1, 0.05, 0.14, 0.05, 0.04);
        }
    }

    public static void clearBoundWeapons(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && (s.has(ModDataComponents.SOUL_OWNER_UUID.get())
                    || s.getItem() instanceof MartialSoulWeaponItem)) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    public static void equipBoundWeapon(ServerPlayer player, MartialSoulType type) {
        clearBoundWeapons(player);
        Item item = ModItems.getSoulWeaponItem(type);
        ItemStack stack = new ItemStack(item);
        stack.set(ModDataComponents.SOUL_OWNER_UUID.get(), player.getUUID().toString());
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        } else {
            player.getInventory().add(stack);
        }
    }

    public static void throwToolSoul(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.soulworld.not_awakened").withStyle(ChatFormatting.RED), true);
            return;
        }
        MartialSoulEntry active = data.getActiveSoul();
        if (active == null) {
            player.displayClientMessage(Component.translatable("message.soulworld.summon_soul_first").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!active.type().isToolSoul()) {
            player.displayClientMessage(Component.translatable("message.soulworld.not_tool_soul").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (data.getThrownSoulIndex() >= 0) {
            player.displayClientMessage(Component.translatable("message.soulworld.weapon_already_thrown").withStyle(ChatFormatting.GOLD), true);
            return;
        }

        ServerLevel level = player.level();
        long now = level.getGameTime();
        long readyAt = data.getSkillCooldowns().getOrDefault("throw_tool", 0L);
        if (now < readyAt) {
            int sec = (int) Math.ceil((readyAt - now) / 20.0);
            player.displayClientMessage(Component.translatable("message.soulworld.skill_cooldown", sec).withStyle(ChatFormatting.RED), true);
            return;
        }

        double cost = 25.0;
        if (!player.isCreative() && data.getSpiritPower() < cost) {
            player.displayClientMessage(Component.translatable("message.soulworld.low_spirit_power").withStyle(ChatFormatting.BLUE), true);
            return;
        }
        if (!player.isCreative()) {
            data.setSpiritPower(data.getSpiritPower() - cost);
        }
        data.getSkillCooldowns().put("throw_tool", now + 80);
        data.setThrownSoulIndex(data.getActiveSoulIndex());
        clearBoundWeapons(player);
        data.setMeditating(false);

        if (active.type() == MartialSoulType.SEVEN_KILL_SWORD
                && !player.isCreative() && !player.isSpectator()
                && !SoulDataHelper.hasFlightSpiritBone(data)) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }

        SoulDataHelper.sync(player);

        double baseAtk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float rankFactor = 1.0f + data.getLevel() * 0.025f;
        float supremacy = active.type() == MartialSoulType.HAOTIAN_HAMMER ? 1.25f : 1.0f;
        float impactDmg = (float) ((baseAtk + 6.0) * 2.45f * supremacy * rankFactor);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = player.getEyePosition().add(look.scale(0.65));

        ThrownToolSoulEntity proj = new ThrownToolSoulEntity(ModEntities.THROWN_TOOL_SOUL.get(), level);
        proj.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        proj.configure(player, data.getActiveSoulIndex(), active.type(), look, impactDmg);
        level.addFreshEntity(proj);

        ModNetworking.broadcastPlayerAnimation(player,
                active.type() == MartialSoulType.HAOTIAN_HAMMER ? "tool_throw_hammer" : "tool_throw_sword");
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.15f,
                active.type() == MartialSoulType.HAOTIAN_HAMMER ? 0.72f : 1.18f);
        player.displayClientMessage(Component.translatable("message.soulworld.tool_thrown",
                Component.translatable(active.type().translationKey())).withStyle(ChatFormatting.GOLD), true);
    }

    public static void recoverThrownToolSoul(ServerPlayer owner, ThrownToolSoulEntity thrown) {
        if (!owner.isAlive() || thrown.isRemoved()) return;
        PlayerSoulData data = SoulDataHelper.get(owner);
        int slotIdx = thrown.getSoulSlotIndex();
        data.setThrownSoulIndex(-1);

        MartialSoulType type = MartialSoulType.byId(thrown.getSoulId());
        if (type != null && data.getActiveSoulIndex() >= 0
                && (data.getActiveSoulIndex() == slotIdx || (data.getActiveSoul() != null && data.getActiveSoul().type() == type))) {
            equipBoundWeapon(owner, type);
        }
        SoulDataHelper.sync(owner);

        ServerLevel level = owner.level();
        level.sendParticles(ParticleTypes.END_ROD, owner.getX(), owner.getY() + 1.0, owner.getZ(), 18, 0.4, 0.5, 0.4, 0.08);
        level.playSound(null, owner.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.9f, 1.15f);
        level.playSound(null, owner.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.95f, 1.10f);
        owner.displayClientMessage(Component.translatable("message.soulworld.tool_recovered").withStyle(ChatFormatting.AQUA), true);
        thrown.discard();
    }

    public static void reclaimSpiritSeaThrownWeapons(ServerPlayer player) {
        if (player == null) return;
        ServerLevel spiritSea = player.level().getServer().getLevel(com.soulworld.douluo.spiritsea.SpiritSeaManager.SPIRIT_SEA_LEVEL);
        boolean reclaimed = false;
        if (spiritSea != null) {
            for (Entity ent : spiritSea.getAllEntities()) {
                if (ent instanceof ThrownToolSoulEntity thrown && player.getUUID().equals(thrown.getOwnerUuid())) {
                    thrown.discard();
                    reclaimed = true;
                }
            }
        }
        PlayerSoulData data = SoulDataHelper.get(player);
        if (reclaimed || (data.getThrownSoulIndex() >= 0 && player.level().dimension().equals(com.soulworld.douluo.spiritsea.SpiritSeaManager.SPIRIT_SEA_LEVEL))) {
            data.setThrownSoulIndex(-1);
            MartialSoulEntry active = data.getActiveSoul();
            if (active != null && active.type().isToolSoul()) {
                equipBoundWeapon(player, active.type());
            }
            SoulDataHelper.sync(player);
            if (player.isAlive()) {
                player.displayClientMessage(Component.translatable("message.soulworld.tool_recovered").withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    public static void handleChargeState(ServerPlayer player, boolean charging, int branch, int ringIndex) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened() || !player.isAlive()) return;
        if (!charging) {
            ModNetworking.broadcastPlayerAnimation(player, "stop_charge");
            return;
        }
        if (branch == PlayerSoulData.BRANCH_DOMAIN) {
            if (data.isDeathGodDomainUnlocked()) {
                ModNetworking.broadcastPlayerAnimation(player, "domain_charge");
            }
            return;
        }
        MartialSoulEntry active = data.getActiveSoul();
        if (active == null) return;
        String suffix = switch (active.type()) {
            case HAOTIAN_HAMMER -> "haotian";
            case SEVEN_KILL_SWORD -> "sword";
            case WHITE_TIGER -> "tiger";
            case BLUE_SILVER_GRASS -> "vine";
        };
        ModNetworking.broadcastPlayerAnimation(player, "charge_" + suffix);
    }

    public static void castSkill(ServerPlayer player, int ringIndex) {
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) return;

        MartialSoulEntry active = data.getActiveSoul();
        if (active == null) {
            player.displayClientMessage(Component.translatable("message.soulworld.summon_soul_first").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (ringIndex < 0 || ringIndex >= active.rings().size()) {
            player.displayClientMessage(Component.translatable("message.soulworld.ring_not_unlocked", ringIndex + 1).withStyle(ChatFormatting.RED), true);
            return;
        }

        SpiritRingData ring = active.rings().get(ringIndex);
        SkillDefinitions.SkillSpec spec = SkillDefinitions.resolveForRing(active.type(), ring, ringIndex);
        if (spec == null) return;

        String cooldownKey = active.type().id() + "_" + ringIndex;
        long now = player.level().getGameTime();
        long readyAt = data.getSkillCooldowns().getOrDefault(cooldownKey, 0L);
        if (now < readyAt) {
            int secs = (int) Math.ceil((readyAt - now) / 20.0);
            player.displayClientMessage(Component.translatable("message.soulworld.skill_cooldown", secs).withStyle(ChatFormatting.RED), true);
            return;
        }

        if (!player.isCreative() && data.getSpiritPower() < spec.spiritCost()) {
            player.displayClientMessage(Component.translatable("message.soulworld.low_spirit_power").withStyle(ChatFormatting.BLUE), true);
            return;
        }

        BeastAffinity affinity = spec.variantAffinity() != null ? spec.variantAffinity() : ring.affinity();
        float resonanceMult = ElementalCombatHelper.resonanceMultiplier(active, affinity);
        double ringScale = ring.powerMultiplier();
        double baseAtk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);

        double ringFactor = 0.82 + Math.sqrt(Math.max(0.5, ringScale)) * 0.42;
        double soulSupremacy = active.type() == MartialSoulType.HAOTIAN_HAMMER ? 1.15 : 1.0;
        float skillDmg = (float) ((baseAtk + 4.0) * spec.baseDamageMultiplier() * ringFactor * soulSupremacy * resonanceMult);

        if (!player.isCreative()) {
            data.setSpiritPower(data.getSpiritPower() - spec.spiritCost());
        }
        int cd = Math.max(25, (int) (spec.cooldownTicks() / Math.max(1.0, 0.8 + Math.log10(Math.max(10, ring.ageYears())) * 0.15)));
        data.getSkillCooldowns().put(cooldownKey, now + cd);
        data.setMeditating(false);
        SoulDataHelper.sync(player);

        int fxColor = spec.isBeastVariant() ? affinity.primaryColor() : ring.tier().argb();
        playSkillCastAnimation(player, active.type(), spec, ringIndex, fxColor);
        executeEffect(player, player.level(), active.type(), spec, skillDmg, affinity, fxColor);
    }

    public static void castSkillPreviewDirect(ServerPlayer player, SkillDefinitions.SkillSpec spec) {
        if (player == null || spec == null) return;
        BeastAffinity affinity = spec.variantAffinity() != null ? spec.variantAffinity() : BeastAffinity.DARK_GOLD;
        double baseAtk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float skillDmg = (float) ((baseAtk + 6.0) * spec.baseDamageMultiplier() * 1.45);
        int fxColor = spec.isBeastVariant() ? affinity.primaryColor() : spec.soulType().themeColor();
        playSkillCastAnimation(player, spec.soulType(), spec, Math.max(0, spec.ringIndex()), fxColor);
        executeEffect(player, player.level(), spec.soulType(), spec, skillDmg, affinity, fxColor);
    }

    private static void playSkillCastAnimation(ServerPlayer player, MartialSoulType soulType,
                                               SkillDefinitions.SkillSpec spec, int ringIndex, int fxColor) {
        String palAnim = switch (spec.kind()) {
            case AVATAR, DOMAIN, ULTIMATE -> "hover_cast";
            case SHIELD_ROAR -> soulType == MartialSoulType.HAOTIAN_HAMMER ? "haotian_shield_cast" : spec.palAnimation();
            case WHIRLWIND -> soulType == MartialSoulType.HAOTIAN_HAMMER ? "haotian_whirlwind" : spec.palAnimation();
            case FALLING_PROJECTILE -> "haotian_meteor_cast";
            case ORBITING_GUARD -> "sword_guard_cast";
            case SWORD_RAIN -> soulType == MartialSoulType.SEVEN_KILL_SWORD ? "sword_rain_cast" : spec.palAnimation();
            case GRAVITY_PRESSURE, TITAN_GRAVITY_SLAM -> soulType == MartialSoulType.SEVEN_KILL_SWORD ? "sword_pressure_cast" : spec.palAnimation();
            case BLINK_SLASH, PHANTOM_BLITZ -> "tiger_blink_cast";
            case PRISON_CAGE -> "vine_prison_cast";
            case PIERCING_BEAM -> soulType == MartialSoulType.BLUE_SILVER_GRASS ? "vine_spear_cast" : spec.palAnimation();
            case CLEANSE_REGEN -> "vine_wildfire_cast";
            case BUFF_COMBO -> soulType == MartialSoulType.WHITE_TIGER ? "tiger_transform_cast" : spec.palAnimation();
            default -> spec.palAnimation();
        };
        ModNetworking.broadcastPlayerAnimation(player, palAnim);

        float baseShake = switch (spec.kind()) {
            case ULTIMATE -> 0.55f;
            case AVATAR, DOMAIN, FALLING_PROJECTILE, GRAVITY_PRESSURE, TITAN_GRAVITY_SLAM -> 0.45f;
            default -> 0.25f;
        };
        float baseFov = (spec.kind() == SkillDefinitions.Kind.ULTIMATE || spec.kind() == SkillDefinitions.Kind.AVATAR) ? 0.14f : 0.06f;
        ModNetworking.broadcastCinematic(player, ringIndex, baseShake, baseFov, 0, fxColor, false);
    }

    public static void castDomainBranchSkill(ServerPlayer player, int slotIndex, int holdTicks) {
        if (slotIndex != 0) return;
        PlayerSoulData data = SoulDataHelper.get(player);
        if (!data.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.soulworld.not_awakened").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!data.isDeathGodDomainUnlocked()) {
            player.displayClientMessage(Component.translatable("message.soulworld.domain_locked").withStyle(ChatFormatting.RED), true);
            return;
        }

        ServerLevel level = player.level();

        if (player.hasEffect(ModMobEffects.DEATH_GOD_DOMAIN)) {
            player.removeEffect(ModMobEffects.DEATH_GOD_DOMAIN);
            for (SkillEffectEntity fx : level.getEntitiesOfClass(SkillEffectEntity.class, player.getBoundingBox().inflate(28.0))) {
                if (fx.getKind() == SkillEffectEntity.KIND_DEATH_GOD_DOMAIN
                        && fx.getVariant() == 1
                        && fx.getOwnerEntityId() == player.getId()) {
                    fx.discard();
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.85f, 0.9f);
            level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.7f, 0.6f);
            player.displayClientMessage(Component.translatable("message.soulworld.domain_off").withStyle(ChatFormatting.GRAY), true);
            return;
        }

        String cdKey = "branch_domain_0";
        long now = level.getGameTime();
        long readyAt = data.getSkillCooldowns().getOrDefault(cdKey, 0L);
        if (now < readyAt) {
            int sec = (int) Math.ceil((readyAt - now) / 20.0);
            player.displayClientMessage(Component.translatable("message.soulworld.skill_cooldown", sec).withStyle(ChatFormatting.RED), true);
            return;
        }

        boolean sustainMode = holdTicks >= 60;
        double spCost = sustainMode ? 80.0 : 45.0;
        if (!player.isCreative() && data.getSpiritPower() < spCost) {
            player.displayClientMessage(Component.translatable("message.soulworld.low_spirit_power").withStyle(ChatFormatting.BLUE), true);
            return;
        }

        if (!player.isCreative()) {
            data.setSpiritPower(data.getSpiritPower() - spCost);
        }
        int cd = sustainMode ? 100 : 140;
        data.getSkillCooldowns().put(cdKey, now + cd);
        data.setMeditating(false);
        SoulDataHelper.sync(player);

        double baseAtk = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float rankFactor = 1.0f + data.getLevel() * 0.025f;
        ModNetworking.broadcastPlayerAnimation(player, sustainMode ? "domain_sustain" : "domain_pulse");

        if (sustainMode) {

            player.addEffect(new MobEffectInstance(ModMobEffects.DEATH_GOD_DOMAIN, 72000, 0, true, false));
            SkillEffectEntity domain = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            domain.setPos(player.getX(), player.getY(), player.getZ());
            float tickDmg = (float) ((baseAtk + 3.0) * 0.42f * rankFactor);
            domain.configure(player, SkillEffectEntity.KIND_DEATH_GOD_DOMAIN, 0xFFDC2626, 1.15f, tickDmg, 11.5f, 720000, Vec3.ZERO, 1);
            level.addFreshEntity(domain);

            damageArea(level, player, player.position(), 10.5, tickDmg * 1.4f, target -> {
                Vec3 push = target.position().subtract(player.position());
                double len = Math.max(0.1, push.horizontalDistance());
                target.push((push.x / len) * 0.85, 0.35, (push.z / len) * 0.85);
                target.addEffect(new MobEffectInstance(ModMobEffects.STUNNED, 40, 0));
                target.addEffect(new MobEffectInstance(ModMobEffects.DOMAIN_PRESSURE, 90, 1));
            });

            level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.9f, 0.62f);
            level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.3f, 0.55f);
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 48, 2.2, 1.0, 2.2, 0.12);
            ModNetworking.broadcastCinematic(player, -1, 0.72f, 0.18f, 5, 0xFFDC2626, false);
            player.displayClientMessage(Component.translatable("message.soulworld.domain_sustain_on").withStyle(ChatFormatting.DARK_RED), true);
        } else {

            SkillEffectEntity pulse = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
            pulse.setPos(player.getX(), player.getY(), player.getZ());
            float waveDmg = (float) ((baseAtk + 5.0) * 1.55f * rankFactor);
            pulse.configure(player, SkillEffectEntity.KIND_DEATH_GOD_DOMAIN, 0xFFEF4444, 1.25f, waveDmg, 13.5f, 26, Vec3.ZERO, 0);
            level.addFreshEntity(pulse);

            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.25f, 0.72f);
            level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.15f, 0.70f);
            level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.2, player.getZ(), 3, 0.6, 0.3, 0.6, 0.0);
            ModNetworking.broadcastCinematic(player, -1, 0.62f, 0.14f, 3, 0xFFEF4444, false);
            player.displayClientMessage(Component.translatable("message.soulworld.domain_pulse").withStyle(ChatFormatting.RED), true);
        }
    }

    private static Vec3 resolveAimTargetPos(ServerPlayer player, ServerLevel level, double maxRange, double fallbackDist) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxRange));

        LivingEntity bestTarget = null;
        double bestDistSq = maxRange * maxRange;
        AABB rayBox = new AABB(eye, end).inflate(2.2);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, rayBox)) {
            if (e == player || !e.isAlive() || e.isSpectator() || e.isAlliedTo(player)) continue;
            var hit = e.getBoundingBox().inflate(0.85).clip(eye, end);
            if (hit.isPresent()) {
                double d2 = eye.distanceToSqr(hit.get());
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    bestTarget = e;
                }
            }
        }
        if (bestTarget != null) {
            return bestTarget.position();
        }

        var blockHit = level.clip(new net.minecraft.world.level.ClipContext(
                eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                player
        ));
        if (blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return blockHit.getLocation();
        }
        return player.position().add(look.scale(fallbackDist));
    }

    private static void executeEffect(ServerPlayer player, ServerLevel level, MartialSoulType soulType,
                                      SkillDefinitions.SkillSpec spec, float dmg, BeastAffinity affinity, int color) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 forwardCenter = resolveAimTargetPos(player, level, 12.0, 6.2);
        java.util.function.BiConsumer<LivingEntity, Float> onElemHit = (t, hitDmg) ->
                ElementalCombatHelper.applyElementalImpact(player, t, affinity, hitDmg, true);

        switch (spec.kind()) {
            case MELEE_SLAM, ARMOR_BREAK_STRIKE -> {
                boolean heavy = spec.kind() == SkillDefinitions.Kind.ARMOR_BREAK_STRIKE;
                Vec3 slamPos = resolveAimTargetPos(player, level, 11.0, 5.5);
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, heavy ? 0.6f : 0.75f);
                level.sendParticles(ParticleTypes.EXPLOSION, slamPos.x, slamPos.y + 0.5, slamPos.z, 6, 1.0, 0.3, 1.0, 0.03);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, slamPos.x, slamPos.y + 0.8, slamPos.z, 32, 2.2, 0.8, 2.2, 0.14);
                SkillEffectEntity.spawnEarthShatter(level, player, slamPos, heavy ? 1.85f : 1.50f);
                SkillEffectEntity slamFx = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slamFx.setPos(slamPos.x, slamPos.y, slamPos.z);
                slamFx.configure(player, SkillEffectEntity.KIND_FALLING_HAMMER, color, heavy ? 1.75f : 1.35f, 0.0f, 5.5f, 24, Vec3.ZERO);
                level.addFreshEntity(slamFx);
                damageArea(level, player, slamPos, heavy ? 6.6 : 5.8, dmg, target -> {
                    target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 95, heavy ? 1 : 0));
                    target.push(look.x * 0.95, 0.52, look.z * 0.95);
                    onElemHit.accept(target, dmg);
                });
            }
            case SHIELD_ROAR -> {
                level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.1f, 1.15f);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 2));
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1));
                SkillEffectEntity roarWave = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                roarWave.setPos(player.getX(), player.getY() + 0.5, player.getZ());
                roarWave.configure(player, SkillEffectEntity.KIND_ENERGY_WAVE, color, 2.15f, dmg * 0.50f, 5.5f, 30, look.scale(0.92));
                level.addFreshEntity(roarWave);
                SkillEffectEntity.spawnEarthShatter(level, player, player.position(), 1.40f);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.1, player.getZ(), 42, 2.6, 0.9, 2.6, 0.09);
                damageArea(level, player, player.position(), 7.2, dmg, target -> {
                    Vec3 away = target.position().subtract(player.position()).normalize();
                    target.push(away.x * 1.25, 0.45, away.z * 1.25);
                    onElemHit.accept(target, dmg);
                });
            }
            case WHIRLWIND -> {
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3f, 0.72f);
                SkillEffectEntity slash = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slash.setPos(forwardCenter.x, forwardCenter.y + 0.4, forwardCenter.z);
                slash.configure(player,
                        soulType == MartialSoulType.SEVEN_KILL_SWORD ? SkillEffectEntity.KIND_FLYING_SWORD : SkillEffectEntity.KIND_ENERGY_WAVE,
                        color, 2.35f, 0.0f, 6.2f, 26, Vec3.ZERO);
                level.addFreshEntity(slash);
                SkillEffectEntity.spawnEarthShatter(level, player, player.position(), 1.35f);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 1.0, player.getZ(), 18, 3.2, 0.4, 3.2, 0.06);
                damageArea(level, player, player.position(), 7.4, dmg, target -> {
                    Vec3 pull = player.position().subtract(target.position()).normalize().scale(0.65);
                    target.push(pull.x, 0.25, pull.z);
                    onElemHit.accept(target, dmg);
                });
            }
            case BUFF_COMBO -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.35f);
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 180, 1));
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 180, 1));
                if (soulType == MartialSoulType.WHITE_TIGER) {
                    player.addEffect(new MobEffectInstance(ModMobEffects.TIGER_FURY, 240, 1));
                }
                SkillEffectEntity aura = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                aura.setPos(player.getX(), player.getY(), player.getZ());
                aura.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, color, 0.78f, 0.0f, 5.2f, 36, Vec3.ZERO,
                        SkillEffectEntity.CIRCLE_PLAIN);
                level.addFreshEntity(aura);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 32, 1.6, 0.9, 1.6, 0.08);
                if (dmg > 0) {
                    damageArea(level, player, forwardCenter, 6.2, dmg, t -> onElemHit.accept(t, dmg));
                }
            }
            case FALLING_PROJECTILE -> {
                Vec3 dropCenter = resolveAimTargetPos(player, level, 15.0, 8.0);
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.25f);
                SkillEffectEntity circle = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                circle.setPos(dropCenter.x, dropCenter.y, dropCenter.z);
                circle.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, color, 0.95f, 0.0f, 6.8f, 36, Vec3.ZERO,
                        SkillEffectEntity.CIRCLE_PLAIN);
                level.addFreshEntity(circle);

                SkillEffectEntity proj = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                Vec3 dropStart = dropCenter.add(0, 9.5, 0);
                proj.setPos(dropStart.x, dropStart.y, dropStart.z);
                proj.configure(player, SkillEffectEntity.KIND_FALLING_HAMMER, color, 2.55f, dmg, 6.8f, 44, new Vec3(0, -0.78, 0));
                level.addFreshEntity(proj);
            }
            case ROOT_BIND -> {
                Vec3 bindPos = resolveAimTargetPos(player, level, 14.0, 7.5);
                level.playSound(null, player.blockPosition(), SoundEvents.VINE_STEP, SoundSource.PLAYERS, 1.3f, 0.8f);
                SkillEffectEntity vines = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                vines.setPos(bindPos.x, bindPos.y, bindPos.z);
                vines.configure(player, SkillEffectEntity.KIND_VINE_PRISON, color, 1.75f, dmg * 0.35f, 6.2f, 52, Vec3.ZERO);
                level.addFreshEntity(vines);
                damageArea(level, player, bindPos, 6.4, dmg, target -> {
                    target.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BIND, 110, 1));
                    onElemHit.accept(target, dmg);
                });
                level.sendParticles(ParticleTypes.GLOW, bindPos.x, bindPos.y + 0.6, bindPos.z, 36, 2.5, 0.8, 2.5, 0.06);
            }
            case PARASITE_DOT -> {
                Vec3 dotPos = resolveAimTargetPos(player, level, 14.0, 7.5);
                level.playSound(null, player.blockPosition(), SoundEvents.SPORE_BLOSSOM_BREAK, SoundSource.PLAYERS, 1.1f, 1.1f);
                SkillEffectEntity vines = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                vines.setPos(dotPos.x, dotPos.y, dotPos.z);
                vines.configure(player, SkillEffectEntity.KIND_VINE_PRISON, color, 1.55f, 0.0f, 6.0f, 38, Vec3.ZERO);
                level.addFreshEntity(vines);
                damageArea(level, player, dotPos, 6.8, dmg, target -> {
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 130, 1));
                    target.addEffect(new MobEffectInstance(ModMobEffects.SPIRIT_BIND, 55, 0));
                    player.heal(2.5f);
                    onElemHit.accept(target, dmg);
                });
            }
            case WEB_SNARE, PRISON_CAGE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.4f);
                SkillEffectEntity prison = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                Vec3 targetPos = resolveAimTargetPos(player, level, 16.0, 9.5);
                prison.setPos(targetPos.x, targetPos.y, targetPos.z);
                prison.configure(player, SkillEffectEntity.KIND_VINE_PRISON, color,
                        spec.kind() == SkillDefinitions.Kind.PRISON_CAGE ? 2.55f : 2.05f,
                        dmg, 6.8f, 105, Vec3.ZERO);
                level.addFreshEntity(prison);
            }
            case PIERCING_BEAM, CROSS_WAVE -> {
                int kind = soulType == MartialSoulType.SEVEN_KILL_SWORD ? SkillEffectEntity.KIND_FLYING_SWORD : SkillEffectEntity.KIND_ENERGY_WAVE;
                SkillEffectEntity wave = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                wave.setPos(player.getX(), player.getEyeY() - 0.25, player.getZ());
                wave.configure(player, kind, color,
                        spec.kind() == SkillDefinitions.Kind.CROSS_WAVE ? 2.45f : 2.00f,
                        dmg, 4.2f, 48, look.scale(1.45));
                level.addFreshEntity(wave);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.15f, 1.25f);
            }
            case CLEANSE_REGEN -> {
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.SLOWNESS);
                player.heal(player.getMaxHealth() * 0.35f);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 140, 2));
                SkillEffectEntity lotus = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                lotus.setPos(player.getX(), player.getY(), player.getZ());
                lotus.configure(player, SkillEffectEntity.KIND_VINE_PRISON, color, 1.45f, 0.0f, 5.0f, 32, Vec3.ZERO);
                level.addFreshEntity(lotus);
                level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 18, 0.9, 0.6, 0.9, 0.06);
            }
            case BLINK_SLASH, DASH_SLASH -> {
                Vec3 eye = player.getEyePosition();
                Vec3 wishEnd = eye.add(look.scale(11.5));
                var hit = level.clip(new net.minecraft.world.level.ClipContext(
                        eye, wishEnd,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        player
                ));
                Vec3 dest = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                        ? hit.getLocation().subtract(look.scale(0.85))
                        : player.position().add(look.scale(11.0));
                player.teleportTo(dest.x, dest.y + 0.15, dest.z);
                SkillEffectEntity dashFx = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                dashFx.setPos(dest.x, dest.y + 0.45, dest.z);
                dashFx.configure(player,
                        soulType == MartialSoulType.SEVEN_KILL_SWORD ? SkillEffectEntity.KIND_FLYING_SWORD : SkillEffectEntity.KIND_ENERGY_WAVE,
                        color, 2.15f, 0.0f, 5.0f, 22, look.scale(0.65));
                level.addFreshEntity(dashFx);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95f, 1.35f);
                damageArea(level, player, dest, 5.8, dmg, t -> {
                    t.push(look.x * 0.85, 0.35, look.z * 0.85);
                    onElemHit.accept(t, dmg);
                });
            }
            case ORBITING_GUARD -> {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 150, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 150, 1));
                SkillEffectEntity guard = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                guard.setPos(player.getX(), player.getY(), player.getZ());
                guard.configure(player, SkillEffectEntity.KIND_SWORD_RAIN, color, 1.45f, 0.0f, 6.0f, 45, Vec3.ZERO);
                level.addFreshEntity(guard);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1f, 1.2f);
                damageArea(level, player, player.position(), 6.2, dmg, t -> {
                    t.push(0, 0.4, 0);
                    onElemHit.accept(t, dmg);
                });
            }
            case GRAVITY_PRESSURE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.95f, 0.68f);
                SkillEffectEntity.spawnEarthShatter(level, player, player.position(), 2.05f);
                SkillEffectEntity field = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                field.setPos(player.getX(), player.getY(), player.getZ());
                field.configure(player, SkillEffectEntity.KIND_DOMAIN_AURA, color, 1.35f, 0.0f, 10.5f, 48, Vec3.ZERO);
                level.addFreshEntity(field);
                damageArea(level, player, player.position(), 11.0, dmg, target -> {
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 110, 3));
                    target.addEffect(new MobEffectInstance(ModMobEffects.DOMAIN_PRESSURE, 110, 1));
                    onElemHit.accept(target, dmg);
                });
            }
            case SWORD_RAIN -> {
                Vec3 zone = resolveAimTargetPos(player, level, 16.0, 10.5);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.45f);
                if (soulType == MartialSoulType.WHITE_TIGER) {
                    SkillEffectEntity circle = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    circle.setPos(zone.x, zone.y, zone.z);
                    circle.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, color, 1.35f, 0.0f, 8.2f, 46, Vec3.ZERO,
                            SkillEffectEntity.CIRCLE_ULT_TIGER);
                    level.addFreshEntity(circle);
                    for (int i = 0; i < 5; i++) {
                        SkillEffectEntity meteor = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                        double ox = (level.random.nextDouble() - 0.5) * 8.0;
                        double oz = (level.random.nextDouble() - 0.5) * 8.0;
                        meteor.setPos(zone.x + ox, zone.y + 8.5 + i * 1.1, zone.z + oz);
                        meteor.configure(player, SkillEffectEntity.KIND_METEOR_ORB, color, 1.85f, dmg * 0.55f, 4.6f, 38, new Vec3(0, -0.82, 0));
                        level.addFreshEntity(meteor);
                    }
                } else {
                    SkillEffectEntity director = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    director.setPos(zone.x, zone.y, zone.z);
                    director.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, color, 1.35f, dmg, 8.2f, 56, Vec3.ZERO,
                            SkillEffectEntity.CIRCLE_SWORD_VOLLEY);
                    level.addFreshEntity(director);
                }
            }
            case AVATAR -> {

                boolean alreadyActive = player.hasEffect(ModMobEffects.SOUL_AVATAR);
                AABB nearby = player.getBoundingBox().inflate(18.0);
                for (SkillEffectEntity existing : level.getEntitiesOfClass(SkillEffectEntity.class, nearby)) {
                    if (SkillEffectEntity.isSoulAvatarKind(existing.getKind()) && existing.getOwnerEntityId() == player.getId()) {
                        existing.discard();
                    }
                }
                if (alreadyActive) {
                    player.removeEffect(ModMobEffects.SOUL_AVATAR);
                    player.displayClientMessage(Component.translatable("message.soulworld.avatar_off").withStyle(ChatFormatting.GRAY), true);
                    level.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.7f, 1.1f);
                    break;
                }

                player.addEffect(new MobEffectInstance(ModMobEffects.SOUL_AVATAR, 72000, 0, true, false));
                player.heal(6.0f);

                if (soulType != MartialSoulType.HAOTIAN_HAMMER) {

                    SkillEffectEntity avatar = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    avatar.setPos(player.getX(), player.getY() + 0.45, player.getZ());
                    int avatarKind = SkillEffectEntity.avatarKindFor(soulType);
                    float avatarScale = switch (soulType) {
                        case WHITE_TIGER -> 1.90f;
                        case BLUE_SILVER_GRASS -> 1.95f;
                        default -> 2.00f;
                    };
                    avatar.configure(player, avatarKind, soulType.themeColor(), avatarScale, 0.0f, 6.0f, 720000, Vec3.ZERO);
                    level.addFreshEntity(avatar);
                } else {
                    SkillEffectEntity burst = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                    burst.setPos(player.getX(), player.getY(), player.getZ());
                    burst.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, 0xFFEF4444, 1.35f, 0.0f, 5.5f, 22, Vec3.ZERO,
                            SkillEffectEntity.CIRCLE_PLAIN);
                    level.addFreshEntity(burst);
                }

                SkillEffectEntity haki = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                haki.setPos(player.getX(), player.getY() + 1.0, player.getZ());
                haki.configure(player, SkillEffectEntity.KIND_HAKI_LIGHTNING,
                        soulType == MartialSoulType.HAOTIAN_HAMMER ? 0xFFEF4444 : soulType.themeColor(),
                        1.65f, 0.0f, 5.0f, 24, Vec3.ZERO);
                level.addFreshEntity(haki);

                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.75f, 1.4f);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 54, 1.2, 1.4, 1.2, 0.14);
                ModNetworking.broadcastCinematic(player, -1, 0.65f, 0.18f, 3, soulType.themeColor(), false);
                player.displayClientMessage(Component.translatable("message.soulworld.avatar_on").withStyle(ChatFormatting.GOLD), true);
            }
            case DOMAIN -> {
                SkillEffectEntity domain = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                domain.setPos(player.getX(), player.getY(), player.getZ());
                domain.configure(player, SkillEffectEntity.KIND_DOMAIN_AURA, soulType.themeColor(), 1.65f, dmg * 0.45f, 14.0f, 260, Vec3.ZERO);
                level.addFreshEntity(domain);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.25f, 0.68f);
            }
            case ULTIMATE -> {

                Vec3 center = resolveAimTargetPos(player, level, 16.0, 11.0);
                int choreoMode = switch (soulType) {
                    case HAOTIAN_HAMMER -> SkillEffectEntity.CIRCLE_ULT_HAMMER;
                    case BLUE_SILVER_GRASS -> SkillEffectEntity.CIRCLE_ULT_VINE;
                    case WHITE_TIGER -> SkillEffectEntity.CIRCLE_ULT_TIGER;
                    case SEVEN_KILL_SWORD -> SkillEffectEntity.CIRCLE_ULT_SWORD;
                };
                SkillEffectEntity director = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                director.setPos(center.x, center.y, center.z);
                director.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, color, 1.65f, dmg, 11.0f, 62, Vec3.ZERO, choreoMode);
                level.addFreshEntity(director);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.35f, 0.65f);
            }
            case VENOM_ERUPTION -> {
                Vec3 venomZone = resolveAimTargetPos(player, level, 15.0, 8.5);
                level.playSound(null, player.blockPosition(), SoundEvents.SPORE_BLOSSOM_BREAK, SoundSource.PLAYERS, 1.25f, 0.75f);
                SkillEffectEntity circle = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                circle.setPos(venomZone.x, venomZone.y, venomZone.z);
                circle.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, BeastAffinity.VENOM.primaryColor(),
                        1.15f, 0.0f, 6.5f, 36, Vec3.ZERO, SkillEffectEntity.CIRCLE_PLAIN);
                level.addFreshEntity(circle);
                int fxKind = switch (soulType) {
                    case HAOTIAN_HAMMER -> SkillEffectEntity.KIND_FALLING_HAMMER;
                    case SEVEN_KILL_SWORD -> SkillEffectEntity.KIND_FLYING_SWORD;
                    case WHITE_TIGER -> SkillEffectEntity.KIND_ENERGY_WAVE;
                    case BLUE_SILVER_GRASS -> SkillEffectEntity.KIND_VINE_PRISON;
                };
                SkillEffectEntity burst = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                burst.setPos(venomZone.x, venomZone.y + 0.5, venomZone.z);
                burst.configure(player, fxKind, BeastAffinity.VENOM.primaryColor(), 1.85f, 0.0f, 6.0f, 34, Vec3.ZERO);
                level.addFreshEntity(burst);
                level.sendParticles(ParticleTypes.WITCH, venomZone.x, venomZone.y + 0.9, venomZone.z, 46, 2.4, 0.9, 2.4, 0.08);
                damageArea(level, player, venomZone, 6.8, dmg, target -> {
                    target.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 2));
                    target.addEffect(new MobEffectInstance(ModMobEffects.VENOM_CORROSION, 140, 1));
                    onElemHit.accept(target, dmg);
                });
            }
            case PHANTOM_BLITZ -> {
                Vec3 eye = player.getEyePosition();
                Vec3 wishEnd = eye.add(look.scale(13.0));
                var hit = level.clip(new net.minecraft.world.level.ClipContext(
                        eye, wishEnd,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        player
                ));
                Vec3 dest = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                        ? hit.getLocation().subtract(look.scale(0.85))
                        : player.position().add(look.scale(12.0));
                Vec3 startPos = player.position();
                player.teleportTo(dest.x, dest.y + 0.15, dest.z);
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1));

                SkillEffectEntity ghostArc = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                ghostArc.setPos(dest.x, dest.y + 0.5, dest.z);
                ghostArc.configure(player,
                        soulType == MartialSoulType.SEVEN_KILL_SWORD ? SkillEffectEntity.KIND_FLYING_SWORD : SkillEffectEntity.KIND_ENERGY_WAVE,
                        BeastAffinity.SHADOW.primaryColor(), 2.35f, 0.0f, 5.8f, 24, look.scale(0.65));
                level.addFreshEntity(ghostArc);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, dest.x, dest.y + 1.0, dest.z, 34, 1.4, 0.7, 1.4, 0.06);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.05f, 1.4f);

                damageArea(level, player, startPos.lerp(dest, 0.5), 5.6, dmg * 0.52f, target -> onElemHit.accept(target, dmg * 0.52f));
                damageArea(level, player, dest, 6.2, dmg * 0.85f, target -> {
                    target.push(look.x * 0.75, 0.35, look.z * 0.75);
                    onElemHit.accept(target, dmg * 0.85f);
                });
            }
            case TITAN_GRAVITY_SLAM -> {
                Vec3 slamCenter = resolveAimTargetPos(player, level, 14.0, 7.5);
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.15f, 0.62f);
                SkillEffectEntity.spawnEarthShatter(level, player, slamCenter, 2.15f);
                SkillEffectEntity slamFx = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                slamFx.setPos(slamCenter.x, slamCenter.y, slamCenter.z);
                slamFx.configure(player,
                        soulType == MartialSoulType.BLUE_SILVER_GRASS ? SkillEffectEntity.KIND_VINE_PRISON : SkillEffectEntity.KIND_FALLING_HAMMER,
                        BeastAffinity.GRAVITY.primaryColor(), 2.25f, 0.0f, 8.0f, 36, Vec3.ZERO);
                level.addFreshEntity(slamFx);
                SkillEffectEntity circle = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                circle.setPos(slamCenter.x, slamCenter.y, slamCenter.z);
                circle.configure(player, SkillEffectEntity.KIND_MAGIC_CIRCLE, BeastAffinity.GRAVITY.primaryColor(),
                        1.28f, 0.0f, 8.5f, 38, Vec3.ZERO, SkillEffectEntity.CIRCLE_PLAIN);
                level.addFreshEntity(circle);
                damageArea(level, player, slamCenter, 8.4, dmg, target -> {
                    Vec3 pull = slamCenter.subtract(target.position());
                    double len = Math.max(0.25, pull.length());
                    target.push(pull.x / len * 0.85, 0.25, pull.z / len * 0.85);
                    target.addEffect(new MobEffectInstance(ModMobEffects.GRAVITY_CRUSH, 120, 1));
                    target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 90, 0));
                    onElemHit.accept(target, dmg);
                });
            }
            case FROST_SPIKE_BURST -> {
                Vec3 frostCenter = resolveAimTargetPos(player, level, 15.0, 8.0);
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 1.25f);
                SkillEffectEntity spikeFx = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                spikeFx.setPos(frostCenter.x, frostCenter.y + 0.35, frostCenter.z);
                spikeFx.configure(player,
                        soulType == MartialSoulType.SEVEN_KILL_SWORD ? SkillEffectEntity.KIND_SWORD_RAIN : SkillEffectEntity.KIND_DOMAIN_AURA,
                        BeastAffinity.FROST.primaryColor(), 1.55f, 0.0f, 7.2f, 36, Vec3.ZERO);
                level.addFreshEntity(spikeFx);
                level.sendParticles(ParticleTypes.SNOWFLAKE, frostCenter.x, frostCenter.y + 1.0, frostCenter.z, 64, 3.0, 1.0, 3.0, 0.09);
                damageArea(level, player, frostCenter, 7.4, dmg, target -> {
                    target.setTicksFrozen(Math.min(300, target.getTicksFrozen() + 180));
                    target.addEffect(new MobEffectInstance(ModMobEffects.FROST_SHACKLE, 130, 1));
                    onElemHit.accept(target, dmg);
                });
            }
            case DARK_GOLD_REND -> {
                Vec3 rendPos = resolveAimTargetPos(player, level, 11.5, 5.5);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.3f, 0.78f);
                SkillEffectEntity rendFx = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
                rendFx.setPos(rendPos.x, rendPos.y + 0.5, rendPos.z);
                rendFx.configure(player,
                        soulType == MartialSoulType.HAOTIAN_HAMMER ? SkillEffectEntity.KIND_FALLING_HAMMER : SkillEffectEntity.KIND_FLYING_SWORD,
                        BeastAffinity.DARK_GOLD.primaryColor(), 2.15f, 0.0f, 6.2f, 28, look.scale(0.45));
                level.addFreshEntity(rendFx);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, rendPos.x, rendPos.y + 1.0, rendPos.z, 44, 2.2, 0.8, 2.2, 0.16);
                damageArea(level, player, rendPos, 6.8, dmg, target -> {
                    target.addEffect(new MobEffectInstance(ModMobEffects.HAMMER_SHOCK, 120, 2));
                    player.heal(Math.min(6.0f, dmg * 0.14f));
                    onElemHit.accept(target, dmg);
                });
            }
        }
    }

    private static void damageArea(ServerLevel level, ServerPlayer caster, Vec3 center, double radius, float dmg,
                                   java.util.function.Consumer<LivingEntity> onHit) {
        AABB box = new AABB(center, center).inflate(radius, 3.8, radius);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box);
        for (LivingEntity target : targets) {
            if (target == caster || !target.isAlive() || target.isSpectator() || target.isAlliedTo(caster)) {
                continue;
            }
            target.hurtServer(level, caster.damageSources().playerAttack(caster), dmg);
            onHit.accept(target);
        }
    }

    private SkillExecutor() {}
}
