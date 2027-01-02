package com.soulworld.douluo.client;

import com.soulworld.douluo.client.hud.SoulHudOverlay;
import com.soulworld.douluo.client.pal.PlayerAnimationHandler;
import com.soulworld.douluo.client.render.MeditationCloneRenderer;
import com.soulworld.douluo.client.render.SkillEffectRenderer;
import com.soulworld.douluo.client.render.SpiritBeastRenderer;
import com.soulworld.douluo.client.render.SpiritCoreEntityRenderer;
import com.soulworld.douluo.client.render.SpiritRingEntityRenderer;
import com.soulworld.douluo.client.render.SpiritRingRenderLayer;
import com.soulworld.douluo.client.render.ThrownToolSoulRenderer;
import com.soulworld.douluo.client.screen.DouluoCodexScreen;
import com.soulworld.douluo.client.screen.SoulStatusScreen;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.item.DouluoCodexItem;
import com.soulworld.douluo.item.MartialSoulWeaponItem;
import com.soulworld.douluo.network.ModNetworking;
import com.soulworld.douluo.registry.ModEntities;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

public final class SoulWorldClient {
    public static void init(IEventBus modBus) {
        modBus.addListener(SoulWorldClient::onClientSetup);
        modBus.addListener(SoulWorldClient::onRegisterRenderers);
        modBus.addListener(SoulWorldClient::onAddLayers);
        modBus.addListener(SoulWorldClient::onRegisterScreens);
        modBus.addListener(SoulWorldKeybinds::onRegisterKeyMappings);
        modBus.addListener(SoulHudOverlay::registerGuiLayers);

        NeoForge.EVENT_BUS.addListener(SoulWorldKeybinds::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(SoulWorldKeybinds::onClientTick);
        NeoForge.EVENT_BUS.addListener(SoulWorldKeybinds::onKeyInput);
        NeoForge.EVENT_BUS.addListener(SoulWorldKeybinds::onMouseScroll);
        NeoForge.EVENT_BUS.addListener(SoulHudOverlay::onPreRenderVanillaLayer);
        NeoForge.EVENT_BUS.addListener(SpiritRingRenderLayer::renderWorldPlayerRings);
        NeoForge.EVENT_BUS.addListener(SoulWorldClient::onPreRenderLiving);
        NeoForge.EVENT_BUS.addListener(SoulWorldClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(SoulWorldClient::onClientTickEffects);
        NeoForge.EVENT_BUS.addListener(SoulWorldClient::onAttackSwing);
        NeoForge.EVENT_BUS.addListener(DouluoCinematicEffects::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(DouluoCinematicEffects::onComputeFovModifier);
    }

    private static void onAttackSwing(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null
                && mc.player.getMainHandItem().getItem() instanceof MartialSoulWeaponItem) {
            if (!mc.options.getCameraType().isFirstPerson()) {
                event.setSwingHand(false);
            }
            ClientPacketDistributor.sendToServer(new ModNetworking.NormalAttackSlashPayload());
        }
    }

    private static boolean isSevenKillSwordFlying(Player p) {
        if (p == null || !p.isAlive() || (!p.getAbilities().flying && !p.isFallFlying())) return false;
        PlayerSoulData data = SoulDataHelper.get(p);
        MartialSoulEntry active = data.getActiveSoul();
        return active != null && active.type() == com.soulworld.douluo.core.model.MartialSoulType.SEVEN_KILL_SWORD
                && !data.isActiveSoulThrown();
    }

    private static void onPreRenderLiving(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (event.getRenderState() instanceof AvatarRenderState avatarState) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            var ent = mc.level.getEntity(avatarState.id);
            if (ent instanceof Player p && isSevenKillSwordFlying(p)) {

                avatarState.chestEquipment = ItemStack.EMPTY;
                avatarState.showCape = false;

                if (avatarState.rightHandItemStack != null && avatarState.rightHandItemStack.is(ModItems.SEVEN_KILL_SWORD.get())) {
                    avatarState.rightHandItemState.clear();
                    avatarState.rightHandItemStack = ItemStack.EMPTY;
                    avatarState.rightArmPose = HumanoidModel.ArmPose.EMPTY;
                }
                if (avatarState.leftHandItemStack != null && avatarState.leftHandItemStack.is(ModItems.SEVEN_KILL_SWORD.get())) {
                    avatarState.leftHandItemState.clear();
                    avatarState.leftHandItemStack = ItemStack.EMPTY;
                    avatarState.leftArmPose = HumanoidModel.ArmPose.EMPTY;
                }
            }
        }
    }

    private static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && isSevenKillSwordFlying(mc.player)
                && event.getItemStack().is(ModItems.SEVEN_KILL_SWORD.get())) {

            event.setCanceled(true);
        }
    }

    private static void onClientTickEffects(ClientTickEvent.Post event) {
        SoulHudOverlay.tickClient();
        DouluoCinematicEffects.tickClient();
        PlayerAnimationHandler.tickClient();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        long gameTime = mc.level.getGameTime();

        if (gameTime % 2 == 0) {
            boolean inSea = mc.level.dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL);
            for (Player player : mc.level.players()) {
                if (!player.onGround() || player.isCrouching() || player.isInWater() || player.getAbilities().flying) continue;
                PlayerSoulData pData = SoulDataHelper.get(player);
                if (!pData.isAwakened() || (pData.isMeditating() && !inSea)) continue;
                if (!player.getMainHandItem().is(ModItems.HAOTIAN_HAMMER.get())) continue;
                if (PlayerAnimationHandler.isActionPlaying(player.getId())) continue;
                double dx = player.getX() - player.xo;
                double dz = player.getZ() - player.zo;
                double speedSq = dx * dx + dz * dz;
                if (speedSq < 0.0022) continue;

                float yawRad = (float) Math.toRadians(player.yBodyRot);
                double fwdX = -Math.sin(yawRad);
                double fwdZ = Math.cos(yawRad);
                double rightX = -fwdZ;
                double rightZ = fwdX;
                double dragX = player.getX() - fwdX * 1.05 + rightX * 0.54;
                double dragZ = player.getZ() - fwdZ * 1.05 + rightZ * 0.54;
                double dragY = player.getY() + 0.08;

                BlockPos groundPos = BlockPos.containing(dragX, player.getY() - 0.25, dragZ);
                BlockState groundState = mc.level.getBlockState(groundPos);
                if (!groundState.isAir()) {
                    mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, groundState),
                            dragX, dragY, dragZ, -fwdX * 0.06, 0.04, -fwdZ * 0.06);
                    if (speedSq > 0.035 || gameTime % 4 == 0) {
                        mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                                dragX + (mc.level.random.nextDouble() - 0.5) * 0.2,
                                dragY + 0.05,
                                dragZ + (mc.level.random.nextDouble() - 0.5) * 0.2,
                                -fwdX * 0.08, 0.07, -fwdZ * 0.08);
                    }
                    int soundMod = speedSq > 0.045 ? 6 : 10;
                    if (gameTime % soundMod == 0) {
                        mc.level.playLocalSound(dragX, dragY, dragZ,
                                SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS,
                                0.14f, 0.48f + mc.level.random.nextFloat() * 0.10f, false);
                    }
                }
            }
        }

        if (gameTime % 3 != 0) return;

        boolean inSpiritSea = mc.level.dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL);
        for (Player player : mc.level.players()) {
            PlayerSoulData data = SoulDataHelper.get(player);
            if (!data.isAwakened()) continue;
            MartialSoulEntry active = data.getActiveSoul();
            if (active == null && !data.isMeditating()) continue;

            if (data.isMeditating() && !inSpiritSea) {
                MartialSoulEntry baseSoul = active != null ? active : data.getPrimarySoul();
                double theta = mc.level.random.nextDouble() * Math.PI * 2.0;
                double rad = 2.6 + mc.level.random.nextDouble() * 1.1;
                double sx = player.getX() + Math.cos(theta) * rad;
                double sz = player.getZ() + Math.sin(theta) * rad;
                double sy = player.getY() + 0.3 + mc.level.random.nextDouble() * 1.8;
                double vx = (player.getX() - sx) * 0.14;
                double vy = ((player.getY() + 0.9) - sy) * 0.14;
                double vz = (player.getZ() - sz) * 0.14;
                var medP = (gameTime % 24 == 0)
                        ? ParticleTypes.ELECTRIC_SPARK
                        : (baseSoul != null && baseSoul.type() == com.soulworld.douluo.core.model.MartialSoulType.BLUE_SILVER_GRASS
                                ? ParticleTypes.GLOW
                                : ParticleTypes.END_ROD);
                mc.level.addParticle(medP, sx, sy, sz, vx, vy, vz);
                continue;
            }

            if (active != null && active.type() == com.soulworld.douluo.core.model.MartialSoulType.SEVEN_KILL_SWORD
                    && !data.isActiveSoulThrown()
                    && (player.getAbilities().flying || player.isFallFlying())) {
                mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        player.getX() + (mc.level.random.nextDouble() - 0.5) * 0.4,
                        player.getY() + 0.05,
                        player.getZ() + (mc.level.random.nextDouble() - 0.5) * 0.4,
                        0, -0.02, 0);
            } else if ((player.getAbilities().flying || player.isFallFlying()) && SoulDataHelper.hasFlightSpiritBone(data)) {
                mc.level.addParticle(ParticleTypes.END_ROD,
                        player.getX() + (mc.level.random.nextDouble() - 0.5) * 0.85,
                        player.getY() + 0.9,
                        player.getZ() + (mc.level.random.nextDouble() - 0.5) * 0.85,
                        0, -0.03, 0);
            }

            double angle = (gameTime * 0.25) % (Math.PI * 2.0);
            double radius = 0.85 + Math.min(0.45, (active != null ? active.rings().size() : 0) * 0.05);
            double px = player.getX() + Math.cos(angle) * radius;
            double pz = player.getZ() + Math.sin(angle) * radius;
            double py = player.getY() + 0.15 + (mc.level.random.nextDouble() * 1.45);

            var particle = active == null ? ParticleTypes.ENCHANT : switch (active.type()) {
                case HAOTIAN_HAMMER -> ParticleTypes.ELECTRIC_SPARK;
                case BLUE_SILVER_GRASS -> ParticleTypes.GLOW;
                case WHITE_TIGER -> ParticleTypes.END_ROD;
                case SEVEN_KILL_SWORD -> ParticleTypes.SOUL_FIRE_FLAME;
            };
            mc.level.addParticle(particle, px, py, pz, 0.0, 0.035, 0.0);
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            PlayerAnimationHandler.init();
            DouluoCodexItem.clientOpenHook = () -> Minecraft.getInstance().setScreen(new DouluoCodexScreen());
            ModNetworking.clientPlayAnimHandler = PlayerAnimationHandler::playOnEntity;
            ModNetworking.clientSpiritWarningHandler = SoulHudOverlay::triggerSpiritSeaWarning;
            ModNetworking.clientCinematicHandler = DouluoCinematicEffects::trigger;
            ModNetworking.clientVineGrappleHandler = (id, active, x, y, z) -> {
                SpiritRingRenderLayer.setVineGrappleAnchor(id, active, x, y, z);
                PlayerAnimationHandler.setVineGrappleActive(id, active);
            };
            com.soulworld.douluo.entity.effect.SkillEffectEntity.clientActionCheck = PlayerAnimationHandler::isActionPlaying;
            MartialSoulWeaponItem.clientWeaponAnimState = () -> {
                if (SoulWorldKeybinds.getHoldingSkillSlot() >= 0) return 1;
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && PlayerAnimationHandler.isActionPlaying(mc.player.getId())) return 2;
                return 0;
            };
        });
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SPIRIT_RING.get(), SpiritRingEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.SPIRIT_CORE.get(), SpiritCoreEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.MEDITATION_CLONE.get(), MeditationCloneRenderer::new);
        event.registerEntityRenderer(ModEntities.SKILL_EFFECT.get(), SkillEffectRenderer::new);
        event.registerEntityRenderer(ModEntities.THROWN_TOOL_SOUL.get(), ThrownToolSoulRenderer::new);
        event.registerEntityRenderer(ModEntities.MANDALA_SNAKE.get(), ctx -> new SpiritBeastRenderer<>(ctx, "mandala_snake"));
        event.registerEntityRenderer(ModEntities.GHOST_TIGER.get(), ctx -> new SpiritBeastRenderer<>(ctx, "ghost_tiger"));
        event.registerEntityRenderer(ModEntities.TITAN_APE.get(), ctx -> new SpiritBeastRenderer<>(ctx, "titan_ape"));
        event.registerEntityRenderer(ModEntities.ICE_SCORPION.get(), ctx -> new SpiritBeastRenderer<>(ctx, "ice_scorpion"));
        event.registerEntityRenderer(ModEntities.DARK_GOLDEN_BEAR.get(), ctx -> new SpiritBeastRenderer<>(ctx, "dark_golden_bear"));
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType modelType : event.getSkins()) {
            AvatarRenderer<?> renderer = event.getPlayerRenderer(modelType);
            if (renderer != null) {
                renderer.addLayer(new SpiritRingRenderLayer(renderer, event.getEntityModels()));
            }
        }
    }

    private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(com.soulworld.douluo.registry.ModMenus.SOUL_STATUS_MENU.get(), SoulStatusScreen::new);
    }

    private SoulWorldClient() {}
}
