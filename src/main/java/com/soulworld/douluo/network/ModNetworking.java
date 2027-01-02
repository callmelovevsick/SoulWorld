package com.soulworld.douluo.network;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.cultivation.VineGrappleManager;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.skills.SkillExecutor;
import com.soulworld.douluo.spiritsea.MeditationParkourManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class ModNetworking {
    @FunctionalInterface
    public interface CinematicClientHandler {
        void accept(int casterId, int ringIndex, float shake, float fov, int flashTicks, int flashColor, boolean monochrome);
    }

    @FunctionalInterface
    public interface VineGrappleClientHandler {
        void accept(int entityId, boolean active, double x, double y, double z);
    }

    public static Consumer<ServerPlayer> openStatusMenuHandler = player -> {};
    public static BiConsumer<Integer, String> clientPlayAnimHandler = (entityId, anim) -> {};
    public static BiConsumer<String, Float> clientSpiritWarningHandler = (msgKey, intensity) -> {};
    public static CinematicClientHandler clientCinematicHandler = (id, ring, shake, fov, ft, fc, mono) -> {};
    public static VineGrappleClientHandler clientVineGrappleHandler = (id, active, x, y, z) -> {};

    public static void register(IEventBus modBus) {
        modBus.addListener(ModNetworking::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(SoulWorldMod.MOD_ID).versioned("4");

        registrar.playToServer(ToggleSoulPayload.TYPE, ToggleSoulPayload.STREAM_CODEC, ModNetworking::handleToggleSoul);
        registrar.playToServer(SwitchSoulPayload.TYPE, SwitchSoulPayload.STREAM_CODEC, ModNetworking::handleSwitchSoul);
        registrar.playToServer(CastSkillPayload.TYPE, CastSkillPayload.STREAM_CODEC, ModNetworking::handleCastSkill);
        registrar.playToServer(ToggleMeditatePayload.TYPE, ToggleMeditatePayload.STREAM_CODEC, ModNetworking::handleToggleMeditate);
        registrar.playToServer(ExitToSitPayload.TYPE, ExitToSitPayload.STREAM_CODEC, ModNetworking::handleExitToSit);
        registrar.playToServer(OpenStatusPayload.TYPE, OpenStatusPayload.STREAM_CODEC, ModNetworking::handleOpenStatus);
        registrar.playToServer(ToggleSkillModePayload.TYPE, ToggleSkillModePayload.STREAM_CODEC, ModNetworking::handleToggleSkillMode);
        registrar.playToServer(ToggleDomainBranchPayload.TYPE, ToggleDomainBranchPayload.STREAM_CODEC, ModNetworking::handleToggleDomainBranch);
        registrar.playToServer(ThrowToolSoulPayload.TYPE, ThrowToolSoulPayload.STREAM_CODEC, ModNetworking::handleThrowToolSoul);
        registrar.playToServer(VineGrappleControlPayload.TYPE, VineGrappleControlPayload.STREAM_CODEC, ModNetworking::handleVineGrappleControl);
        registrar.playToServer(NormalAttackSlashPayload.TYPE, NormalAttackSlashPayload.STREAM_CODEC, ModNetworking::handleNormalSlash);
        registrar.playToServer(SkillChargePayload.TYPE, SkillChargePayload.STREAM_CODEC, ModNetworking::handleSkillCharge);

        registrar.playToClient(PlayPlayerAnimPayload.TYPE, PlayPlayerAnimPayload.STREAM_CODEC, ModNetworking::handleClientPlayAnim);
        registrar.playToClient(SpiritSeaWarningPayload.TYPE, SpiritSeaWarningPayload.STREAM_CODEC, ModNetworking::handleClientWarning);
        registrar.playToClient(CinematicFeedbackPayload.TYPE, CinematicFeedbackPayload.STREAM_CODEC, ModNetworking::handleClientCinematic);
        registrar.playToClient(VineGrappleSyncPayload.TYPE, VineGrappleSyncPayload.STREAM_CODEC, ModNetworking::handleClientVineGrapple);
    }

    public static void broadcastVineGrapple(ServerPlayer player, boolean active, double x, double y, double z) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new VineGrappleSyncPayload(player.getId(), active, x, y, z));
    }

    public static void broadcastPlayerAnimation(ServerPlayer player, String animId) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PlayPlayerAnimPayload(player.getId(), animId));
    }

    public static void broadcastAvatarAnimation(net.minecraft.world.entity.Avatar avatar, String animId) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(avatar, new PlayPlayerAnimPayload(avatar.getId(), animId));
    }

    public static void broadcastCinematic(ServerPlayer caster, int ringIndex, float shake, float fovKick,
                                          int flashTicks, int flashColor, boolean monochrome) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(caster,
                new CinematicFeedbackPayload(caster.getId(), ringIndex, shake, fovKick, flashTicks, flashColor, monochrome));
    }

    public static void sendSpiritSeaWarning(ServerPlayer player, String msgKey, float intensity) {
        PacketDistributor.sendToPlayer(player, new SpiritSeaWarningPayload(msgKey, intensity));
    }

    private static void handleToggleSoul(ToggleSoulPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                SkillExecutor.toggleMartialSoul(player);
            }
        });
    }

    private static void handleSwitchSoul(SwitchSoulPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                SkillExecutor.switchActiveSoul(player);
            }
        });
    }

    private static void handleCastSkill(CastSkillPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                PlayerSoulData data = SoulDataHelper.get(player);
                if (data.getSkillBranch() == PlayerSoulData.BRANCH_DOMAIN) {
                    SkillExecutor.castDomainBranchSkill(player, payload.ringIndex(), payload.holdTicks());
                } else {
                    SkillExecutor.castSkill(player, payload.ringIndex());
                }
            }
        });
    }

    private static void handleToggleMeditate(ToggleMeditatePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                MeditationParkourManager.toggleMeditation(player);
            }
        });
    }

    private static void handleExitToSit(ExitToSitPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                MeditationParkourManager.exitToSeatedOverworld(player);
            }
        });
    }

    private static void handleOpenStatus(OpenStatusPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                openStatusMenuHandler.accept(player);
            }
        });
    }

    private static void handleToggleSkillMode(ToggleSkillModePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                PlayerSoulData data = SoulDataHelper.get(player);
                if (!data.isAwakened() || !player.isAlive()) return;
                boolean switchingBranch = data.isSkillBarMode() && data.getSkillBranch() != PlayerSoulData.BRANCH_SOUL;
                boolean next = switchingBranch || !data.isSkillBarMode();
                data.setSkillBranch(PlayerSoulData.BRANCH_SOUL);
                if (next && data.getActiveSoul() == null && !data.getMartialSouls().isEmpty()) {
                    SkillExecutor.toggleMartialSoul(player);
                }
                data.setSkillBarMode(next);
                SoulDataHelper.sync(player);
            }
        });
    }

    private static void handleToggleDomainBranch(ToggleDomainBranchPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                PlayerSoulData data = SoulDataHelper.get(player);
                if (!data.isAwakened() || !player.isAlive()) return;
                if (!data.isDeathGodDomainUnlocked()) {
                    player.displayClientMessage(Component.translatable("message.soulworld.domain_locked")
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
                boolean alreadyDomain = data.isSkillBarMode() && data.getSkillBranch() == PlayerSoulData.BRANCH_DOMAIN;
                if (alreadyDomain) {
                    data.setSkillBarMode(false);
                    data.setSkillBranch(PlayerSoulData.BRANCH_SOUL);
                } else {
                    data.setSkillBranch(PlayerSoulData.BRANCH_DOMAIN);
                    data.setSkillBarMode(true);
                }
                SoulDataHelper.sync(player);
            }
        });
    }

    private static void handleNormalSlash(NormalAttackSlashPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                SkillExecutor.triggerNormalComboSlash(player);
            }
        });
    }

    private static void handleSkillCharge(SkillChargePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                SkillExecutor.handleChargeState(player, payload.charging(), payload.branch(), payload.ringIndex());
            }
        });
    }

    private static void handleThrowToolSoul(ThrowToolSoulPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                SkillExecutor.throwToolSoul(player);
            }
        });
    }

    private static void handleVineGrappleControl(VineGrappleControlPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                VineGrappleManager.handleControl(player, payload.start());
            }
        });
    }

    private static void handleClientPlayAnim(PlayPlayerAnimPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> clientPlayAnimHandler.accept(payload.entityId(), payload.animId()));
    }

    private static void handleClientVineGrapple(VineGrappleSyncPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> clientVineGrappleHandler.accept(payload.entityId(), payload.active(), payload.x(), payload.y(), payload.z()));
    }

    private static void handleClientWarning(SpiritSeaWarningPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> clientSpiritWarningHandler.accept(payload.messageKey(), payload.intensity()));
    }

    private static void handleClientCinematic(CinematicFeedbackPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> clientCinematicHandler.accept(
                payload.casterEntityId(), payload.ringIndex(), payload.shake(),
                payload.fovKick(), payload.flashTicks(), payload.flashColor(), payload.monochrome()));
    }

    public record ToggleSoulPayload() implements CustomPacketPayload {
        public static final Type<ToggleSoulPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "toggle_soul"));
        public static final StreamCodec<ByteBuf, ToggleSoulPayload> STREAM_CODEC = StreamCodec.unit(new ToggleSoulPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SwitchSoulPayload() implements CustomPacketPayload {
        public static final Type<SwitchSoulPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "switch_soul"));
        public static final StreamCodec<ByteBuf, SwitchSoulPayload> STREAM_CODEC = StreamCodec.unit(new SwitchSoulPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CastSkillPayload(int ringIndex, int holdTicks) implements CustomPacketPayload {
        public CastSkillPayload(int ringIndex) {
            this(ringIndex, 0);
        }
        public static final Type<CastSkillPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "cast_skill"));
        public static final StreamCodec<ByteBuf, CastSkillPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CastSkillPayload::ringIndex,
                ByteBufCodecs.VAR_INT, CastSkillPayload::holdTicks,
                CastSkillPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ToggleMeditatePayload() implements CustomPacketPayload {
        public static final Type<ToggleMeditatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "toggle_meditate"));
        public static final StreamCodec<ByteBuf, ToggleMeditatePayload> STREAM_CODEC = StreamCodec.unit(new ToggleMeditatePayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ExitToSitPayload() implements CustomPacketPayload {
        public static final Type<ExitToSitPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "exit_to_sit"));
        public static final StreamCodec<ByteBuf, ExitToSitPayload> STREAM_CODEC = StreamCodec.unit(new ExitToSitPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record OpenStatusPayload() implements CustomPacketPayload {
        public static final Type<OpenStatusPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "open_status"));
        public static final StreamCodec<ByteBuf, OpenStatusPayload> STREAM_CODEC = StreamCodec.unit(new OpenStatusPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ToggleSkillModePayload() implements CustomPacketPayload {
        public static final Type<ToggleSkillModePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "toggle_skill_mode"));
        public static final StreamCodec<ByteBuf, ToggleSkillModePayload> STREAM_CODEC = StreamCodec.unit(new ToggleSkillModePayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ToggleDomainBranchPayload() implements CustomPacketPayload {
        public static final Type<ToggleDomainBranchPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "toggle_domain_branch"));
        public static final StreamCodec<ByteBuf, ToggleDomainBranchPayload> STREAM_CODEC = StreamCodec.unit(new ToggleDomainBranchPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record NormalAttackSlashPayload() implements CustomPacketPayload {
        public static final Type<NormalAttackSlashPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "normal_attack_slash"));
        public static final StreamCodec<ByteBuf, NormalAttackSlashPayload> STREAM_CODEC = StreamCodec.unit(new NormalAttackSlashPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SkillChargePayload(boolean charging, int branch, int ringIndex) implements CustomPacketPayload {
        public static final Type<SkillChargePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "skill_charge"));
        public static final StreamCodec<ByteBuf, SkillChargePayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, SkillChargePayload::charging,
                ByteBufCodecs.VAR_INT, SkillChargePayload::branch,
                ByteBufCodecs.VAR_INT, SkillChargePayload::ringIndex,
                SkillChargePayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ThrowToolSoulPayload() implements CustomPacketPayload {
        public static final Type<ThrowToolSoulPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "throw_tool_soul"));
        public static final StreamCodec<ByteBuf, ThrowToolSoulPayload> STREAM_CODEC = StreamCodec.unit(new ThrowToolSoulPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record VineGrappleControlPayload(boolean start) implements CustomPacketPayload {
        public static final Type<VineGrappleControlPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "vine_grapple_control"));
        public static final StreamCodec<ByteBuf, VineGrappleControlPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, VineGrappleControlPayload::start, VineGrappleControlPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record VineGrappleSyncPayload(int entityId, boolean active, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<VineGrappleSyncPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "vine_grapple_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, VineGrappleSyncPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.entityId);
                    buf.writeBoolean(p.active);
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                },
                buf -> new VineGrappleSyncPayload(buf.readVarInt(), buf.readBoolean(), buf.readDouble(), buf.readDouble(), buf.readDouble())
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record PlayPlayerAnimPayload(int entityId, String animId) implements CustomPacketPayload {
        public static final Type<PlayPlayerAnimPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "play_player_anim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PlayPlayerAnimPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, PlayPlayerAnimPayload::entityId,
                ByteBufCodecs.STRING_UTF8, PlayPlayerAnimPayload::animId,
                PlayPlayerAnimPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record SpiritSeaWarningPayload(String messageKey, float intensity) implements CustomPacketPayload {
        public static final Type<SpiritSeaWarningPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "spirit_sea_warning"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SpiritSeaWarningPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, SpiritSeaWarningPayload::messageKey,
                ByteBufCodecs.FLOAT, SpiritSeaWarningPayload::intensity,
                SpiritSeaWarningPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record CinematicFeedbackPayload(
            int casterEntityId, int ringIndex, float shake, float fovKick,
            int flashTicks, int flashColor, boolean monochrome
    ) implements CustomPacketPayload {
        public static final Type<CinematicFeedbackPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "cinematic_feedback"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CinematicFeedbackPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.casterEntityId);
                    buf.writeVarInt(p.ringIndex);
                    buf.writeFloat(p.shake);
                    buf.writeFloat(p.fovKick);
                    buf.writeVarInt(p.flashTicks);
                    buf.writeInt(p.flashColor);
                    buf.writeBoolean(p.monochrome);
                },
                buf -> new CinematicFeedbackPayload(
                        buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readFloat(),
                        buf.readVarInt(), buf.readInt(), buf.readBoolean()
                )
        );
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private ModNetworking() {}
}
