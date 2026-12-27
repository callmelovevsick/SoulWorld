package com.soulworld.douluo.entity.clone;

import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.spiritsea.MeditationParkourManager;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.UUID;

public class MeditationCloneEntity extends Avatar {
    private static final EntityDataAccessor<ResolvableProfile> DATA_PROFILE =
            SynchedEntityData.defineId(MeditationCloneEntity.class, EntityDataSerializers.RESOLVABLE_PROFILE);
    private static final EntityDataAccessor<String> DATA_OWNER_NAME =
            SynchedEntityData.defineId(MeditationCloneEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_RING_AGE =
            SynchedEntityData.defineId(MeditationCloneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PROGRESS =
            SynchedEntityData.defineId(MeditationCloneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> DATA_RINGS_CSV =
            SynchedEntityData.defineId(MeditationCloneEntity.class, EntityDataSerializers.STRING);

    private UUID ownerUuid = new UUID(0L, 0L);

    public MeditationCloneEntity(EntityType<? extends Avatar> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.90)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    public void initFromPlayer(ServerPlayer player, int ringAge) {
        this.ownerUuid = player.getUUID();
        this.entityData.set(DATA_PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
        this.entityData.set(DATA_OWNER_NAME, player.getName().getString());
        this.entityData.set(DATA_RING_AGE, ringAge);
        this.entityData.set(DATA_PROGRESS, 0.0f);
        this.entityData.set(DATA_RINGS_CSV, serializeOwnerRings(player));

        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(player.getMaxHealth());
        this.setHealth(player.getHealth());
        this.getAttribute(Attributes.ARMOR).setBaseValue(player.getAttributeValue(Attributes.ARMOR));

        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.setItemSlot(slot, player.getItemBySlot(slot).copy());
        }
        this.setMainArm(player.getMainArm());
        this.setYRot(player.getYRot());
        this.setYHeadRot(player.getYHeadRot());
        this.setYBodyRot(player.getYRot());
        updateOverheadLabel();
    }

    public void updateProgress(float progress, float syncedHealth) {
        this.entityData.set(DATA_PROGRESS, Math.clamp(progress, 0.0f, 1.0f));
        if (syncedHealth > 0f && syncedHealth <= getMaxHealth()) {
            this.setHealth(syncedHealth);
        }
        updateOverheadLabel();
    }

    private void updateOverheadLabel() {
        int age = getRingAge();
        if (age <= 0) {
            this.setCustomName(Component.literal("§b" + getOwnerName() + " §7[Tọa Thiền Tinh Thần Hải]"));
        } else {
            int pct = Math.round(getProgress() * 100f);
            SpiritRingTier tier = SpiritRingTier.fromYears(age);
            this.setCustomName(Component.literal(tier.chatCode() + getOwnerName() + " §7[Tọa Thiền Hấp Thu " + pct + "%]"));
        }
        this.setCustomNameVisible(true);
    }

    private static String serializeOwnerRings(ServerPlayer player) {
        PlayerSoulData data = SoulDataHelper.get(player);
        MartialSoulEntry soul = data.getActiveSoul() != null ? data.getActiveSoul() : data.getPrimarySoul();
        if (soul == null || soul.rings().isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < soul.rings().size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(soul.rings().get(i).tier().name());
        }
        return sb.toString();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PROFILE, Mannequin.DEFAULT_PROFILE);
        builder.define(DATA_OWNER_NAME, "SoulMaster");
        builder.define(DATA_RING_AGE, 100);
        builder.define(DATA_PROGRESS, 0.0f);
        builder.define(DATA_RINGS_CSV, "");
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.scalable(0.6f, 1.35f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 3 == 0) {
                double angle = tickCount * 0.25;
                level().addParticle(ParticleTypes.END_ROD,
                        getX() + Math.cos(angle) * 0.9,
                        getY() + 0.4 + Math.sin(tickCount * 0.1) * 0.2,
                        getZ() + Math.sin(angle) * 0.9,
                        0, 0.02, 0);
            }
            return;
        }

        if (tickCount == 5) {
            ModNetworking.broadcastAvatarAnimation(this, "meditate");
        }

        ServerLevel serverLevel = (ServerLevel) level();
        if (tickCount % 10 == 0) {

            AABB aggroBox = getBoundingBox().inflate(10.0);
            for (Mob mob : serverLevel.getEntitiesOfClass(Mob.class, aggroBox)) {
                if (mob instanceof Enemy && mob.getTarget() == null && mob.hasLineOfSight(this)) {
                    mob.setTarget(this);
                }
            }

            if (!getActiveEffects().isEmpty() || isOnFire()) {
                if (getRingAge() <= 0) {
                    MeditationParkourManager.syncCloneStatusToOwner(this, serverLevel);
                } else {
                    SpiritSeaManager.syncCloneStatusToOwner(this, serverLevel);
                }
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean damaged = super.hurtServer(level, source, amount);
        if (damaged && amount > 0f) {
            if (getRingAge() <= 0) {
                MeditationParkourManager.onCloneDamaged(this, level, source, amount);
            } else {
                SpiritSeaManager.onCloneDamaged(this, level, source, amount);
            }
        }
        return damaged;
    }

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (!level().isClientSide()) {
            if (getRingAge() <= 0) {
                MeditationParkourManager.onCloneKilled(this, damageSource);
            } else {
                SpiritSeaManager.onCloneKilled(this, damageSource);
            }
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    public ResolvableProfile getCloneProfile() {
        return entityData.get(DATA_PROFILE);
    }

    public String getOwnerName() {
        return entityData.get(DATA_OWNER_NAME);
    }

    public int getRingAge() {
        return entityData.get(DATA_RING_AGE);
    }

    public float getProgress() {
        return entityData.get(DATA_PROGRESS);
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public List<SpiritRingTier> getRingTiers() {
        String csv = entityData.get(DATA_RINGS_CSV);
        List<SpiritRingTier> list = new ArrayList<>();
        if (csv == null || csv.isBlank()) return list;
        for (String token : csv.split(",")) {
            if (token.isBlank()) continue;
            try {
                list.add(SpiritRingTier.valueOf(token.trim()));
            } catch (IllegalArgumentException ignored) {}
        }
        return list;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.ownerUuid = input.read("owner_uuid", UUIDUtil.CODEC).orElse(new UUID(0L, 0L));
        this.entityData.set(DATA_OWNER_NAME, input.getStringOr("owner_name", "SoulMaster"));
        this.entityData.set(DATA_RING_AGE, input.getIntOr("ring_age", 100));
        this.entityData.set(DATA_PROGRESS, input.getFloatOr("progress", 0.0f));
        this.entityData.set(DATA_RINGS_CSV, input.getStringOr("rings_csv", ""));
        input.read("profile", ResolvableProfile.CODEC).ifPresent(p -> entityData.set(DATA_PROFILE, p));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("owner_uuid", UUIDUtil.CODEC, ownerUuid);
        output.putString("owner_name", getOwnerName());
        output.putInt("ring_age", getRingAge());
        output.putFloat("progress", getProgress());
        output.putString("rings_csv", entityData.get(DATA_RINGS_CSV));
        output.store("profile", ResolvableProfile.CODEC, getCloneProfile());
    }
}
