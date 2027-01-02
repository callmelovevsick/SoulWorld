package com.soulworld.douluo.core.cultivation;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritBeastData;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.entity.beast.SpiritBeastEntity;
import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import com.soulworld.douluo.entity.projectile.ThrownToolSoulEntity;
import com.soulworld.douluo.entity.ring.SpiritRingEntity;
import com.soulworld.douluo.item.MartialSoulWeaponItem;
import com.soulworld.douluo.item.SoulBoneItem;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModAttributes;
import com.soulworld.douluo.registry.ModDataComponents;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.registry.ModMobEffects;
import com.soulworld.douluo.skills.SkillExecutor;
import com.soulworld.douluo.spiritsea.MeditationParkourManager;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import com.soulworld.douluo.worldgen.SpiritBeastForestZone;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = SoulWorldMod.MOD_ID)
public final class CombatEventHandler {
    public static final TagKey<EntityType<?>> TAG_SPIRIT_RING_BEARERS = TagKey.create(
            Registries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "spirit_ring_bearers")
    );

    private static final String TAG_STARTER_GIVEN = "soulworld:starter_given";
    private static final String TAG_FLIGHT_GRANTED = "soulworld:flight_granted";

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.getTags().contains(TAG_STARTER_GIVEN)) {
            player.addTag(TAG_STARTER_GIVEN);
            player.getInventory().add(new ItemStack(ModItems.DOULUO_CODEX.get()));
            player.getInventory().add(new ItemStack(ModItems.AWAKENING_CRYSTAL.get()));
            player.sendSystemMessage(Component.translatable("message.soulworld.welcome_guide"));
        }
        StatCalculator.applyPlayerStats(player);
        SoulDataHelper.sync(player);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerSoulData data = SoulDataHelper.get(player);
            if (data.isInSpiritSea()) {
                SpiritSeaManager.abortSession(player, true, true);
            }
            MeditationParkourManager.cleanupOnLogoutOrDeath(player);
            if (data.isMeditating()) {
                data.setMeditating(false);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerSoulData data = SoulDataHelper.get(player);
        ServerLevel level = player.level();

        if (data.isInSpiritSea()) {
            SpiritSeaManager.tickSpiritSeaSession(player);
        }

        if (!data.isAwakened()) return;

        MeditationParkourManager.tick(player);
        VineGrappleManager.tick(player);

        var activeSoul = data.getActiveSoul();
        boolean isSwordFlightReady = activeSoul != null
                && activeSoul.type() == com.soulworld.douluo.core.model.MartialSoulType.SEVEN_KILL_SWORD
                && !data.isActiveSoulThrown()
                && (player.hasEffect(ModMobEffects.SOUL_AVATAR) || data.getLevel() >= 70);
        boolean hasFlightBone = SoulDataHelper.hasFlightSpiritBone(data);
        boolean canSoulFly = isSwordFlightReady || hasFlightBone;
        if (!player.isCreative() && !player.isSpectator()) {
            boolean wasGranted = player.getTags().contains(TAG_FLIGHT_GRANTED);
            if (canSoulFly && !player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.addTag(TAG_FLIGHT_GRANTED);
                player.onUpdateAbilities();
            } else if (!canSoulFly && (wasGranted || player.getAbilities().mayfly)) {
                player.removeTag(TAG_FLIGHT_GRANTED);
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }

        if (level.getGameTime() % 20 == 0) {
            boolean avatarActive = player.hasEffect(ModMobEffects.SOUL_AVATAR);
            boolean deathDomainActive = player.hasEffect(ModMobEffects.DEATH_GOD_DOMAIN);
            if (avatarActive) {
                double upkeep = 5.0 + data.getLevel() * 0.28;
                boolean outOfSp = !player.isCreative() && data.getSpiritPower() < upkeep;
                boolean badlyWounded = player.getHealth() <= player.getMaxHealth() * 0.22f;
                if (data.getActiveSoulIndex() < 0 || outOfSp || badlyWounded) {
                    shatterSoulAvatar(player, badlyWounded ? "message.soulworld.avatar_injured" : "message.soulworld.avatar_empty");
                } else {
                    if (!player.isCreative()) {
                        data.setSpiritPower(data.getSpiritPower() - upkeep);
                    }
                    player.addEffect(new MobEffectInstance(ModMobEffects.SOUL_AVATAR, 120, 0, true, false));
                }
            }
            if (deathDomainActive) {
                double domainUpkeep = 4.5 + data.getLevel() * 0.22;
                boolean outOfSp = !player.isCreative() && data.getSpiritPower() < domainUpkeep;
                boolean badlyWounded = player.getHealth() <= player.getMaxHealth() * 0.22f;
                if (!data.isDeathGodDomainUnlocked() || outOfSp || badlyWounded) {
                    shatterDeathGodDomain(player, badlyWounded ? "message.soulworld.domain_injured" : "message.soulworld.domain_empty");
                } else {
                    if (!player.isCreative()) {
                        data.setSpiritPower(data.getSpiritPower() - domainUpkeep);
                    }
                    player.addEffect(new MobEffectInstance(ModMobEffects.DEATH_GOD_DOMAIN, 120, 0, true, false));
                }
            }

            boolean meditating = data.isMeditating();
            double soulRegen = (avatarActive || deathDomainActive) ? 0.0 : (3.5 + data.getLevel() * 0.25) * (meditating ? 4.0 : 1.0);
            double mentalRegen = (2.0 + data.getLevel() * 0.15) * (meditating ? 3.5 : 1.0);

            if (!avatarActive && data.getActiveSoulIndex() >= 0 && player.getAbilities().flying) {
                soulRegen -= 4.0;
            }
            data.setSpiritPower(data.getSpiritPower() + soulRegen);
            if (!data.isInSpiritSea() || data.getSpiritSeaSession().overLimitRatio() <= 1.05) {
                data.setMentalPower(data.getMentalPower() + mentalRegen);
            }

            if (meditating) {
                double forestBoost = isSpiritForest(level.getBiome(player.blockPosition())) ? 1.6 : 1.0;
                double parkourBoost = MeditationParkourManager.getCultivationBonusMultiplier(player);
                double medExp = (4.5 + data.getLevel() * 0.45) * forestBoost * parkourBoost;
                CultivationManager.addCultivationExp(player, medExp);
                player.heal(1.0f);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        player.getX(), player.getY() + 0.7, player.getZ(),
                        6, 0.55, 0.3, 0.55, 0.01);
            } else {
                SoulDataHelper.sync(player);
            }
        }
    }

    private static void shatterSoulAvatar(ServerPlayer player, String msgKey) {
        player.removeEffect(ModMobEffects.SOUL_AVATAR);
        ServerLevel srvLevel = player.level();
        for (SkillEffectEntity fx : srvLevel.getEntitiesOfClass(SkillEffectEntity.class, player.getBoundingBox().inflate(24.0))) {
            if (SkillEffectEntity.isSoulAvatarKind(fx.getKind()) && fx.getOwnerEntityId() == player.getId()) {
                fx.discard();
            }
        }
        srvLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 28, 0.9, 0.9, 0.9, 0.09);
        srvLevel.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.GLASS_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 0.72f);
        player.displayClientMessage(Component.translatable(msgKey).withStyle(net.minecraft.ChatFormatting.DARK_RED), true);
    }

    private static void shatterDeathGodDomain(ServerPlayer player, String msgKey) {
        player.removeEffect(ModMobEffects.DEATH_GOD_DOMAIN);
        ServerLevel srvLevel = player.level();
        for (SkillEffectEntity fx : srvLevel.getEntitiesOfClass(SkillEffectEntity.class, player.getBoundingBox().inflate(28.0))) {
            if (fx.getKind() == SkillEffectEntity.KIND_DEATH_GOD_DOMAIN
                    && fx.getVariant() == 1
                    && fx.getOwnerEntityId() == player.getId()) {
                fx.discard();
            }
        }
        srvLevel.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 32, 1.4, 0.8, 1.4, 0.10);
        srvLevel.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.GLASS_BREAK,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.1f, 0.58f);
        player.displayClientMessage(Component.translatable(msgKey).withStyle(net.minecraft.ChatFormatting.DARK_RED), true);
    }

    private static boolean isSpiritForest(Holder<Biome> biome) {
        return biome.is(SpiritBeastForestZone.STAR_DOU_OUTER)
                || biome.is(SpiritBeastForestZone.STAR_DOU_INNER)
                || biome.is(SpiritBeastForestZone.STAR_DOU_CORE)
                || biome.is(SpiritBeastForestZone.EXTREME_NORTH);
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity entity = event.getEntity();
        if (entity instanceof Mob mob && !(mob instanceof SpiritBeastEntity) && mob.getType().is(TAG_SPIRIT_RING_BEARERS)) {
            SpiritBeastData beastData = SoulDataHelper.getBeast(mob);
            if (!beastData.hasSpiritRing() && !beastData.isSoulRemnant()) {
                int age = SpiritBeastForestZone.rollAgeForLocation(mob.level(), mob.blockPosition(), mob.getRandom(), 200, 120_000);
                if (mob.getMaxHealth() >= 100.0f) {
                    age = Math.max(age, 100_000);
                }
                beastData.setHasSpiritRing(true);
                beastData.setAgeYears(age);
                SoulDataHelper.syncBeast(mob);
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;

        if (victim instanceof ServerPlayer parkourVictim
                && (MeditationParkourManager.isInParkour(parkourVictim) || VineGrappleManager.hasSafeFall(parkourVictim))
                && event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
            return;
        }

        Entity rawAttacker = event.getSource().getEntity();
        if (rawAttacker instanceof LivingEntity stunnedAttacker && stunnedAttacker.hasEffect(ModMobEffects.STUNNED)) {
            event.setCanceled(true);
            return;
        }

        if (victim instanceof ServerPlayer victimPlayer && !(victim instanceof MeditationCloneEntity)) {
            double dodge = victimPlayer.getAttributeValue(ModAttributes.DODGE_CHANCE);
            if (dodge > 0 && victimPlayer.getRandom().nextDouble() * 100.0 < dodge) {
                event.setCanceled(true);
                victimPlayer.level().sendParticles(ParticleTypes.CLOUD,
                        victimPlayer.getX(), victimPlayer.getY() + 1.0, victimPlayer.getZ(),
                        8, 0.3, 0.4, 0.3, 0.05);
                return;
            }

            float postHp = victimPlayer.getHealth() - event.getAmount();
            boolean massiveHit = event.getAmount() >= victimPlayer.getMaxHealth() * 0.36f;
            boolean criticalInjury = postHp <= victimPlayer.getMaxHealth() * 0.22f || massiveHit;
            if (criticalInjury && victimPlayer.hasEffect(ModMobEffects.SOUL_AVATAR)) {
                shatterSoulAvatar(victimPlayer, "message.soulworld.avatar_injured");
            }
            if (criticalInjury && victimPlayer.hasEffect(ModMobEffects.DEATH_GOD_DOMAIN)) {
                shatterDeathGodDomain(victimPlayer, "message.soulworld.domain_injured");
            }
        }

        Entity attackerEntity = event.getSource().getEntity();
        if (attackerEntity instanceof ServerPlayer attacker) {
            PlayerSoulData data = SoulDataHelper.get(attacker);
            if (!data.isAwakened()) return;

            float dmg = event.getAmount();
            double critChance = attacker.getAttributeValue(ModAttributes.CRIT_CHANCE);
            double critMult = attacker.getAttributeValue(ModAttributes.CRIT_DAMAGE) / 100.0;
            double armorPen = attacker.getAttributeValue(ModAttributes.ARMOR_PENETRATION);
            double trueDmg = attacker.getAttributeValue(ModAttributes.TRUE_DAMAGE);
            double lifesteal = attacker.getAttributeValue(ModAttributes.LIFESTEAL);

            if (attacker.getRandom().nextDouble() * 100.0 < critChance) {
                dmg *= (float) critMult;
                attacker.level().sendParticles(ParticleTypes.CRIT,
                        victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(),
                        12, 0.3, 0.3, 0.3, 0.12);
            }

            double victimArmor = victim.getAttributeValue(Attributes.ARMOR);
            if (armorPen > 0 && victimArmor > 0) {
                dmg *= (float) (1.0 + Math.min(0.65, (armorPen / 100.0) * (victimArmor / 30.0)));
            }
            dmg += (float) trueDmg;
            event.setAmount(dmg);

            if (lifesteal > 0 && attacker.isAlive()) {
                attacker.heal((float) (dmg * (lifesteal / 100.0)));
            }

            if (attacker.getMainHandItem().getItem() instanceof MartialSoulWeaponItem weapon
                    && victim.level() instanceof ServerLevel sLevel) {
                var dominant = ElementalCombatHelper.dominantAffinity(data.getActiveSoul());
                int sparkColor = dominant != null ? dominant.primaryColor() : weapon.getSoulType().themeColor();
                SkillEffectEntity spark = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), sLevel);
                spark.setPos(victim.getX(), victim.getY() + victim.getBbHeight() * 0.55, victim.getZ());
                spark.configure(attacker, SkillEffectEntity.KIND_HIT_SPARK,
                        sparkColor, 1.15f, 0.0f, 1.0f, 7, net.minecraft.world.phys.Vec3.ZERO);
                sLevel.addFreshEntity(spark);

                if (dominant != null) {
                    ElementalCombatHelper.applyElementalImpact(attacker, victim, dominant, dmg, false);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) return;

        event.getDrops().removeIf(itemEntity -> {
            ItemStack st = itemEntity.getItem();
            return st.has(ModDataComponents.SOUL_OWNER_UUID.get()) || st.getItem() instanceof MartialSoulWeaponItem;
        });
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer newPlayer)) return;
        if (!event.isWasDeath()) return;
        resetActiveMartialSoulState(newPlayer);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        resetActiveMartialSoulState(player);
    }

    private static void resetActiveMartialSoulState(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        data.setActiveSoulIndex(-1);
        data.setSkillBarMode(false);
        data.setSkillBranch(PlayerSoulData.BRANCH_SOUL);
        data.setThrownSoulIndex(-1);
        data.setMeditating(false);
        VineGrappleManager.cleanup(player);
        SkillExecutor.clearBoundWeapons(player);
        player.removeEffect(ModMobEffects.TIGER_FURY);
        player.removeEffect(ModMobEffects.SOUL_AVATAR);
        player.removeEffect(ModMobEffects.DEATH_GOD_DOMAIN);
        StatCalculator.applyPlayerStats(player);
        ModNetworking.broadcastPlayerAnimation(player, "stop");
        SoulDataHelper.sync(player);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        if (entity instanceof ServerPlayer deadPlayer) {
            MeditationParkourManager.cleanupOnLogoutOrDeath(deadPlayer);
            resetActiveMartialSoulState(deadPlayer);

            ServerLevel srvLevel = deadPlayer.level();
            for (SkillEffectEntity fx : srvLevel.getEntitiesOfClass(SkillEffectEntity.class, deadPlayer.getBoundingBox().inflate(32.0))) {
                if ((SkillEffectEntity.isSoulAvatarKind(fx.getKind())
                        || fx.getKind() == SkillEffectEntity.KIND_DOMAIN_AURA
                        || fx.getKind() == SkillEffectEntity.KIND_DEATH_GOD_DOMAIN)
                        && fx.getOwnerEntityId() == deadPlayer.getId()) {
                    fx.discard();
                }
            }
            for (ThrownToolSoulEntity thrown : srvLevel.getEntitiesOfClass(ThrownToolSoulEntity.class, deadPlayer.getBoundingBox().inflate(96.0))) {
                if (deadPlayer.getUUID().equals(thrown.getOwnerUuid())) {
                    thrown.discard();
                }
            }
        }

        if (entity.level().dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL)) {
            if (entity instanceof ServerPlayer deadPlayer) {
                SpiritSeaManager.abortSession(deadPlayer, false, false);
            } else {
                SpiritSeaManager.onRemnantKilled(entity);
            }
            return;
        }

        Entity killer = event.getSource().getEntity();
        if (!(killer instanceof ServerPlayer killerPlayer)) return;

        SpiritBeastData beastData = SoulDataHelper.getBeast(entity);
        boolean isCustomBeast = entity instanceof SpiritBeastEntity sb && !sb.isSoulRemnant();
        boolean isTaggedBearer = beastData.hasSpiritRing() && !beastData.isSoulRemnant();

        if (!isCustomBeast && !isTaggedBearer) return;

        int ageYears = entity instanceof SpiritBeastEntity sb ? sb.getAgeYears() : beastData.getAgeYears();
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        String beastName = entity.getType().getDescription().getString();

        SpiritRingEntity.spawnFromKill(entity.level(), entity.position(), ageYears, typeId, beastName, killerPlayer.getUUID());
        CultivationManager.addCultivationExp(killerPlayer, 15.0 + Math.log10(Math.max(10, ageYears)) * 18.0);

        ItemStack essence = new ItemStack(ModItems.SPIRIT_ESSENCE.get());
        essence.set(ModDataComponents.SPIRIT_ESSENCE_EXP.get(), (int) (35 + Math.log10(Math.max(10, ageYears)) * 45));
        entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.4, entity.getZ(), essence));

        double boneChance = ageYears >= 100_000 ? 0.85 : (ageYears >= 10_000 ? 0.22 : (ageYears >= 1_000 ? 0.06 : 0.015));
        if (entity.getRandom().nextDouble() < boneChance) {
            SpiritBoneSlot[] slots = SpiritBoneSlot.values();
            SpiritBoneSlot slot = slots[entity.getRandom().nextInt(slots.length)];
            ItemStack bone = SoulBoneItem.createStack(ModItems.getBoneItem(slot), slot, ageYears, beastName);
            entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY() + 0.5, entity.getZ(), bone));
            killerPlayer.sendSystemMessage(Component.translatable("message.soulworld.bone_dropped",
                    SpiritRingTier.fromYears(ageYears).chatCode() + ageYears + " năm").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }

    private CombatEventHandler() {}
}
