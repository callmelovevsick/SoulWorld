package com.soulworld.douluo.entity.ring;

import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class SpiritRingEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_AGE_YEARS = SynchedEntityData.defineId(SpiritRingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_BEAST_ID = SynchedEntityData.defineId(SpiritRingEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_BEAST_NAME = SynchedEntityData.defineId(SpiritRingEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_LOCKED = SynchedEntityData.defineId(SpiritRingEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID killerUuid = new UUID(0L, 0L);
    private int remainingTicks = 3600;

    public SpiritRingEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static SpiritRingEntity spawnFromKill(Level level, Vec3 pos, int ageYears, Identifier beastTypeId, String beastDisplayName, UUID killerUuid) {
        SpiritRingEntity ring = new SpiritRingEntity(ModEntities.SPIRIT_RING.get(), level);
        ring.setPos(pos.x, pos.y + 1.0, pos.z);
        ring.configure(ageYears, beastTypeId, beastDisplayName, killerUuid);
        level.addFreshEntity(ring);
        return ring;
    }

    public void configure(int ageYears, Identifier beastTypeId, String beastDisplayName, UUID killerUuid) {
        this.entityData.set(DATA_AGE_YEARS, Math.max(10, ageYears));
        this.entityData.set(DATA_BEAST_ID, beastTypeId.toString());
        this.entityData.set(DATA_BEAST_NAME, beastDisplayName);
        this.killerUuid = killerUuid;
        SpiritRingTier tier = SpiritRingTier.fromYears(ageYears);
        this.setCustomName(Component.literal(tier.chatCode() + "◈ Hồn Hoàn " + ageYears + " năm (" + beastDisplayName + ")"));
        this.setCustomNameVisible(true);
    }

    public int getAgeYears() {
        return entityData.get(DATA_AGE_YEARS);
    }

    public Identifier getBeastTypeId() {
        Identifier parsed = Identifier.tryParse(entityData.get(DATA_BEAST_ID));
        return parsed != null ? parsed : Identifier.fromNamespaceAndPath("soulworld", "mandala_snake");
    }

    public String getBeastDisplayName() {
        return entityData.get(DATA_BEAST_NAME);
    }

    public boolean isLocked() {
        return entityData.get(DATA_LOCKED);
    }

    public void setLocked(boolean locked) {
        entityData.set(DATA_LOCKED, locked);
    }

    public SpiritRingTier getTier() {
        return SpiritRingTier.fromYears(getAgeYears());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_AGE_YEARS, 100);
        builder.define(DATA_BEAST_ID, "soulworld:mandala_snake");
        builder.define(DATA_BEAST_NAME, "Mandala Snake");
        builder.define(DATA_LOCKED, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tickCount % 3 == 0) {
                level().addParticle(ParticleTypes.END_ROD,
                        getX() + (random.nextDouble() - 0.5) * 1.4,
                        getY() + 0.3 + random.nextDouble() * 0.6,
                        getZ() + (random.nextDouble() - 0.5) * 1.4,
                        0, 0.02, 0);
            }
            return;
        }
        if (!isLocked()) {
            remainingTicks--;
            if (remainingTicks <= 0) {
                SpiritCoreEntity.spawn(level(), position(), getAgeYears());
                discard();
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (isLocked()) {
                serverPlayer.displayClientMessage(Component.translatable("message.soulworld.ring_locked").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            SpiritCoreEntity.spawn(level(), position(), getAgeYears());
            discard();
            return InteractionResult.CONSUME;
        }
        if (isLocked()) {
            serverPlayer.displayClientMessage(Component.translatable("message.soulworld.ring_in_use").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        return SpiritSeaManager.beginAbsorption(serverPlayer, this)
                ? InteractionResult.CONSUME
                : InteractionResult.FAIL;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!isLocked() && source.getEntity() instanceof Player) {
            this.remainingTicks -= 300;
            if (this.remainingTicks <= 0) {
                SpiritCoreEntity.spawn(level, position(), getAgeYears());
                discard();
            }
        }
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        int age = input.getIntOr("age_years", 100);
        String beastIdStr = input.getStringOr("beast_id", "soulworld:mandala_snake");
        String beastName = input.getStringOr("beast_name", "Mandala Snake");
        this.killerUuid = input.read("killer", UUIDUtil.CODEC).orElse(new UUID(0L, 0L));
        this.remainingTicks = input.getIntOr("remaining_ticks", 3600);
        setLocked(input.getBooleanOr("locked", false));
        Identifier parsed = Identifier.tryParse(beastIdStr);
        configure(age, parsed != null ? parsed : Identifier.fromNamespaceAndPath("soulworld", "mandala_snake"), beastName, killerUuid);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("age_years", getAgeYears());
        output.putString("beast_id", entityData.get(DATA_BEAST_ID));
        output.putString("beast_name", getBeastDisplayName());
        output.store("killer", UUIDUtil.CODEC, killerUuid);
        output.putInt("remaining_ticks", remainingTicks);
        output.putBoolean("locked", isLocked());
    }
}
