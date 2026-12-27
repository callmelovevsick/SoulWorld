package com.soulworld.douluo.client.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.client.DouluoCinematicEffects;
import com.soulworld.douluo.core.cultivation.SoulDataHelper;
import com.soulworld.douluo.core.model.MartialSoulEntry;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.PlayerSoulData;
import com.soulworld.douluo.core.model.SpiritRingData;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.soulworld.douluo.registry.ModItems;
import com.soulworld.douluo.registry.ModMobEffects;
import com.soulworld.douluo.spiritsea.SpiritSeaManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpiritRingRenderLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public static final Identifier SOUL_RING_TEXTURE = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/ring/soul_ring.png");
    public static final Identifier RING_OUTER_SEAL = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/ring/ring_outer_seal.png");
    public static final Identifier RING_BLACK_THORNS = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/ring/ring_black_thorns.png");
    public static final Identifier RING_RED_LOTUS = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/ring/ring_red_lotus.png");
    public static final Identifier RING_GOLD_GOD = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/ring/ring_gold_god.png");
    public static final Identifier LIGHT_PILLAR_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/light_pillar.png");
    public static final Identifier SWORD_FLIGHT_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/item/seven_kill_sword.png");
    private static final Identifier SWORD_GEO_RES = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "geckolib/models/item/seven_kill_sword.geo.json");
    private static final Identifier MAGIC_SWORD = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/magic_circle_sword.png");
    private static final Identifier MAGIC_VINE = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/magic_circle_vine.png");
    private static final Identifier AIR_SHOCK_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/air_shock_wave.png");

    private record SwordFaceQuad(
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1
    ) {}

    private static List<SwordFaceQuad> cachedSwordQuads = null;

    private static final float GROUND_Y = 1.46f;

    private static final double WORLD_RING_ELEVATION = 0.34;
    private static final float STAGGER_TICKS = 6.0f;
    private static final float EXPAND_TICKS = 13.0f;

    private static final Map<Integer, SummonAnimState> ANIM_STATES = new HashMap<>();
    private static final Map<Integer, Vec3> VINE_ANCHORS = new HashMap<>();

    public static void setVineGrappleAnchor(int entityId, boolean active, double x, double y, double z) {
        if (active) {
            VINE_ANCHORS.put(entityId, new Vec3(x, y, z));
        } else {
            VINE_ANCHORS.remove(entityId);
        }
    }

    private final MirrorClonePlayerModel cloneClassic;
    private final MirrorClonePlayerModel cloneSlim;

    public SpiritRingRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
        this(renderer, null);
    }

    public SpiritRingRenderLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer, EntityModelSet modelSet) {
        super(renderer);
        if (modelSet != null) {
            this.cloneClassic = new MirrorClonePlayerModel(modelSet.bakeLayer(ModelLayers.PLAYER), false);
            this.cloneSlim = new MirrorClonePlayerModel(modelSet.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        } else {
            this.cloneClassic = null;
            this.cloneSlim = null;
        }
    }

    private static final class MirrorClonePlayerModel extends PlayerModel {
        private final Map<Integer, PartPose[]> capturedPoses = new HashMap<>();

        MirrorClonePlayerModel(ModelPart root, boolean slim) {
            super(root, slim);
        }

        void captureFrom(int entityId, PlayerModel src) {
            capturedPoses.put(entityId, new PartPose[]{
                    src.head.storePose(),
                    src.hat.storePose(),
                    src.body.storePose(),
                    src.jacket.storePose(),
                    src.rightArm.storePose(),
                    src.rightSleeve.storePose(),
                    src.leftArm.storePose(),
                    src.leftSleeve.storePose()
            });
        }

        void applyCaptured(AvatarRenderState state) {
            PartPose[] poses = capturedPoses.get(state.id);
            if (poses != null && poses.length == 8) {
                this.head.loadPose(poses[0]);
                this.hat.loadPose(poses[1]);
                this.body.loadPose(poses[2]);
                this.jacket.loadPose(poses[3]);
                this.rightArm.loadPose(poses[4]);
                this.rightSleeve.loadPose(poses[5]);
                this.leftArm.loadPose(poses[6]);
                this.leftSleeve.loadPose(poses[7]);
            }
            this.rightLeg.visible = false;
            this.leftLeg.visible = false;
            this.rightPants.visible = false;
            this.leftPants.visible = false;
            this.head.visible = true;
            this.hat.visible = state.showHat;
            this.body.visible = true;
            this.jacket.visible = state.showJacket;
            this.rightArm.visible = true;
            this.rightSleeve.visible = state.showRightSleeve;
            this.leftArm.visible = true;
            this.leftSleeve.visible = state.showLeftSleeve;
        }

        @Override
        public void setupAnim(AvatarRenderState state) {
            super.setupAnim(state);
            applyCaptured(state);
        }
    }

    private static final class SummonAnimState {
        int activeSoulIndex = -1;
        int ringCount = 0;
        float summonStartTick = 0f;
        double smoothedY = Double.NaN;
        final float[] ringStartTicks = new float[9];
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, AvatarRenderState state, float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(state.id);
        if (entity == null) return;

        float t = state.ageInTicks;

        if (entity instanceof Player player && player.isAlive()
                && player.hasEffect(ModMobEffects.SOUL_AVATAR)
                && cloneClassic != null && cloneSlim != null
                && !(player == mc.player && mc.options.getCameraType().isFirstPerson())
                && mc.screen == null) {
            PlayerSoulData pData = SoulDataHelper.get(player);
            MartialSoulEntry active = pData.getActiveSoul();
            if (active != null && active.type() == MartialSoulType.HAOTIAN_HAMMER && state.skin != null) {
                boolean slim = state.skin.model() == PlayerModelType.SLIM;
                MirrorClonePlayerModel cloneModel = slim ? cloneSlim : cloneClassic;
                cloneModel.captureFrom(state.id, getParentModel());
                cloneModel.applyCaptured(state);

                HumanoidArm hammerArm = state.mainArm == HumanoidArm.LEFT ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
                ItemStackRenderState armItemState = hammerArm == HumanoidArm.LEFT ? state.leftHandItemState : state.rightHandItemState;
                ItemStack armItemStack = hammerArm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
                ItemDisplayContext displayCtx = hammerArm == HumanoidArm.LEFT
                        ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                        : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
                ItemStackRenderState hammerState;
                if (armItemStack != null && armItemStack.is(ModItems.HAOTIAN_HAMMER.get()) && armItemState != null && !armItemState.isEmpty()) {
                    hammerState = armItemState;
                } else {
                    hammerState = new ItemStackRenderState();
                    mc.getItemModelResolver().updateForLiving(hammerState,
                            new ItemStack(ModItems.HAOTIAN_HAMMER.get()),
                            displayCtx, player);
                }

                poseStack.pushPose();
                float breathe = (float) Math.sin(t * 0.09f) * 0.09f;
                poseStack.translate(0.0f, -2.55f + breathe, 1.95f);
                poseStack.scale(3.65f, 3.65f, 3.65f);

                int alpha = 82 + (int) Math.round(22 * (0.5 + 0.5 * Math.sin(t * 0.16f)));
                int crimsonTint = (alpha << 24) | 0xFF2A2A;
                Identifier skinTex = state.skin.body().texturePath();
                collector.submitModel(cloneModel, state, poseStack,
                        RenderTypes.eyes(skinTex),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, crimsonTint, null);

                if (!hammerState.isEmpty()) {
                    poseStack.pushPose();
                    cloneModel.translateToHand(state, hammerArm, poseStack);
                    poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
                    poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
                    poseStack.translate((hammerArm == HumanoidArm.LEFT ? -1.0f : 1.0f) / 16.0f, 0.125f, -0.625f);
                    hammerState.submit(poseStack, collector, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
                    poseStack.popPose();
                }
                poseStack.popPose();
            }
        }

        if (entity instanceof MeditationCloneEntity clone) {
            List<SpiritRingTier> cloneRings = clone.getRingTiers();
            int rc = cloneRings.size();
            for (int i = 0; i < rc; i++) {
                boolean isOuter = (i == rc - 1);
                SpiritRingTier rt = cloneRings.get(i);
                float rRad = 1.28f + i * 0.68f;
                float spin = (i % 2 == 0 ? 1.0f : -1.0f) * t * 1.15f;
                renderTierSpiritRing(poseStack, collector, spin, rt, rRad, GROUND_Y - 0.14f - i * 0.015f, 0f, 0.92f, 0f, isOuter);
            }
            if (clone.getRingAge() > 0) {
                SpiritRingTier absorbTier = SpiritRingTier.fromYears(clone.getRingAge());
                float bob = (float) Math.sin(t * 0.09f) * 0.14f;
                renderTierSpiritRing(poseStack, collector, t * 1.4f, absorbTier, 1.45f, 0.85f + bob, 5.0f, 0.95f, 0f, true);
            }

            int cloneBaseColor = !cloneRings.isEmpty() ? cloneRings.get(cloneRings.size() - 1).argb() : 0xFF38BDF8;
            renderMeditationDistortionVortexCollector(poseStack, collector, t, cloneBaseColor);
        }
    }

    public static void renderWorldPlayerRings(RenderLevelStageEvent.AfterEntities event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ANIM_STATES.clear();
            return;
        }

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        boolean inSpiritSea = mc.level.dimension().equals(SpiritSeaManager.SPIRIT_SEA_LEVEL);

        for (Player player : mc.level.players()) {
            if (!player.isAlive() || player.isDeadOrDying() || player.isSpectator()) {
                ANIM_STATES.remove(player.getId());
                continue;
            }
            PlayerSoulData data = SoulDataHelper.get(player);
            if (!data.isAwakened()) {
                ANIM_STATES.remove(player.getId());
                continue;
            }

            MartialSoulEntry active = data.getActiveSoul();
            boolean isSwordFlying = active != null && active.type() == MartialSoulType.SEVEN_KILL_SWORD
                    && !data.isActiveSoulThrown()
                    && (player.getAbilities().flying || player.isFallFlying());
            boolean isMedVortex = data.isMeditating() && !inSpiritSea;
            Vec3 vineAnchor = VINE_ANCHORS.get(player.getId());

            double px = Mth.lerp(partialTick, player.xo, player.getX());
            double rawPy = Mth.lerp(partialTick, player.yo, player.getY());
            double pz = Mth.lerp(partialTick, player.zo, player.getZ());
            float t = player.tickCount + partialTick;

            if (vineAnchor != null && active != null && active.type() == MartialSoulType.BLUE_SILVER_GRASS) {
                drawBlueSilverGrappleVine(poseStack, buffer, player, px, rawPy, pz, camPos, vineAnchor, t);
            }

            if (isSwordFlying) {
                drawSevenKillFlightSword(poseStack, buffer, player, px - camPos.x, rawPy - camPos.y, pz - camPos.z, partialTick, t);
            }

            if (isMedVortex && !(player == mc.player && mc.options.getCameraType().isFirstPerson())) {
                MartialSoulEntry medSoul = active != null ? active : data.getPrimarySoul();
                int primaryCol = resolveMeditationColor(medSoul, data.getLevel(), t);
                drawMeditationDistortionVortex(poseStack, buffer, px - camPos.x, rawPy - camPos.y, pz - camPos.z, t, primaryCol);
            }

            if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
                continue;
            }

            boolean shouldShow = active != null || data.isMeditating();
            MartialSoulEntry displaySoul = active != null ? active : data.getPrimarySoul();
            int displaySoulIdx = active != null ? data.getActiveSoulIndex() : (displaySoul != null ? 0 : -1);

            SummonAnimState anim = ANIM_STATES.computeIfAbsent(player.getId(), k -> new SummonAnimState());
            if (!shouldShow || displaySoul == null) {
                anim.activeSoulIndex = -1;
                anim.ringCount = 0;
                continue;
            }

            int currentRings = displaySoul.rings().size();
            if (anim.activeSoulIndex != displaySoulIdx || t < anim.summonStartTick) {
                anim.activeSoulIndex = displaySoulIdx;
                anim.summonStartTick = t;
                anim.ringCount = currentRings;
                for (int i = 0; i < 9; i++) {
                    anim.ringStartTicks[i] = t + i * STAGGER_TICKS;
                }
            } else if (currentRings > anim.ringCount) {
                for (int i = anim.ringCount; i < Math.min(9, currentRings); i++) {
                    anim.ringStartTicks[i] = t + (i - anim.ringCount) * STAGGER_TICKS;
                }
                anim.ringCount = currentRings;
            }

            if (Double.isNaN(anim.smoothedY) || Math.abs(rawPy - anim.smoothedY) > 2.2) {
                anim.smoothedY = rawPy;
            } else {
                double alphaY = (player.onGround() || player.getAbilities().flying) ? 0.35 : 0.14;
                anim.smoothedY = anim.smoothedY + (rawPy - anim.smoothedY) * alphaY;
            }
            double baseY = anim.smoothedY + WORLD_RING_ELEVATION;

            poseStack.pushPose();
            poseStack.translate(px - camPos.x, baseY - camPos.y, pz - camPos.z);

            MartialSoulType soulType = displaySoul.type();
            List<SpiritRingData> rings = displaySoul.rings();

            float baseElapsed = Math.max(0f, t - anim.summonStartTick);
            float baseP = Math.min(1.0f, baseElapsed / EXPAND_TICKS);
            float baseEase = 1.0f - (1.0f - baseP) * (1.0f - baseP) * (1.0f - baseP);

            float tr = ((soulType.themeColor() >> 16) & 0xFF) / 255f;
            float tg = ((soulType.themeColor() >> 8) & 0xFF) / 255f;
            float tb = (soulType.themeColor() & 0xFF) / 255f;

            if (active != null && baseElapsed < 24.0f) {
                float shockP = baseElapsed / 24.0f;
                float shockR = 0.4f + shockP * (2.6f + rings.size() * 0.72f);
                float shockA = (1.0f - shockP) * (1.0f - shockP) * 0.85f;
                drawWorldAdditiveRing(poseStack, buffer, SOUL_RING_TEXTURE, t * 2.2f, shockR, 0.02f, tr, tg, tb, shockA);

                boolean hasMythicRing = rings.stream().anyMatch(r -> r.tier() == SpiritRingTier.RED || r.tier() == SpiritRingTier.GOLD);
                float pillarR = (hasMythicRing ? 1.55f : 0.95f) * (1.0f - shockP * 0.45f);
                float pillarH = hasMythicRing ? 22.0f : 11.0f;
                float pillarA = (1.0f - shockP) * (hasMythicRing ? 0.82f : 0.55f);
                float pr = hasMythicRing ? 1.0f : tr;
                float pg = hasMythicRing ? (rings.stream().anyMatch(r -> r.tier() == SpiritRingTier.GOLD) ? 0.86f : 0.22f) : tg;
                float pb = hasMythicRing ? (rings.stream().anyMatch(r -> r.tier() == SpiritRingTier.GOLD) ? 0.30f : 0.25f) : tb;
                drawWorldLightPillar(poseStack, buffer, t, pillarR, pillarH, 0.0f, pr, pg, pb, pillarA);
            }

            if (rings.isEmpty()) {
                float radius = 0.12f + 1.15f * baseEase;
                drawWorldQuadRing(poseStack, buffer, SOUL_RING_TEXTURE, t * 1.35f, radius, 0.0f, tr, tg, tb, 0.82f * baseEase, true);
                drawWorldAdditiveRing(poseStack, buffer, SOUL_RING_TEXTURE, -t * 1.1f, radius * 0.92f, 0.01f, tr, tg, tb, 0.55f * baseEase);
            } else {
                int count = rings.size();
                for (int i = 0; i < count; i++) {
                    float elapsed = t - anim.ringStartTicks[i];
                    if (elapsed <= 0.0f) continue;

                    float p = Math.min(1.0f, elapsed / EXPAND_TICKS);
                    float ease = 1.0f - (1.0f - p) * (1.0f - p) * (1.0f - p);
                    SpiritRingTier tier = rings.get(i).tier();
                    float skillFlash = DouluoCinematicEffects.getRingFlashIntensity(player.getId(), i);

                    boolean isOutermost = (i == count - 1);
                    float targetRadius = 1.35f + i * 0.85f + (isOutermost ? 0.24f : 0.0f);
                    float currentRadius = 0.12f + (targetRadius - 0.12f) * ease + skillFlash * 0.42f;

                    float restY = i * 0.014f;
                    float hoverWave = (float) Math.sin(t * 0.055f + i * 0.75f) * 0.025f;
                    float currentY = restY + hoverWave + skillFlash * 0.72f;

                    float spinDir = (i % 2 == 0 ? 1.0f : -1.0f);
                    float spinSpeed = (1.15f - Math.min(0.45f, i * 0.045f)) * (1.0f + skillFlash * 1.4f);
                    float spinAngle = t * spinDir * spinSpeed + (1.0f - ease) * spinDir * 55.0f;
                    float alpha = Math.min(0.98f, 0.28f + p * 0.85f);

                    drawWorldTierRing(poseStack, buffer, spinAngle, tier, currentRadius, currentY, alpha, skillFlash, isOutermost);
                    if (skillFlash > 0.15f) {
                        drawWorldLightPillar(poseStack, buffer, t * 2.0f, currentRadius * 0.28f, 8.5f * skillFlash,
                                0.0f, tier.r(), tier.g(), tier.b(), skillFlash * 0.55f);
                    }
                }
            }

            poseStack.popPose();
        }
        buffer.endLastBatch();
    }

    private static void drawSevenKillFlightSword(PoseStack poseStack, MultiBufferSource buffer, Player player,
                                                 double relX, double relY, double relZ, float partialTick, float t) {
        List<SwordFaceQuad> quads = getOrLoadSwordQuads();
        if (quads.isEmpty()) return;

        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float bob = (float) Math.sin(t * 0.14f) * 0.03f;

        poseStack.pushPose();
        poseStack.translate(relX, relY - 0.02 + bob, relZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));

        poseStack.translate(0.0f, 0.0f, 0.42f);

        poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
        float mScale = 0.94f / 16.0f;
        poseStack.scale(mScale, mScale, mScale);

        PoseStack.Pose pose = poseStack.last();
        VertexConsumer vc = buffer.getBuffer(RenderTypes.entityTranslucent(SWORD_FLIGHT_TEX, false));
        for (SwordFaceQuad q : quads) {
            vc.addVertex(pose, q.x0, q.y0, q.z0).setColor(255, 255, 255, 248).setUv(q.u0, q.v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, q.nx, q.ny, q.nz);
            vc.addVertex(pose, q.x1, q.y1, q.z1).setColor(255, 255, 255, 248).setUv(q.u1, q.v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, q.nx, q.ny, q.nz);
            vc.addVertex(pose, q.x2, q.y2, q.z2).setColor(255, 255, 255, 248).setUv(q.u1, q.v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, q.nx, q.ny, q.nz);
            vc.addVertex(pose, q.x3, q.y3, q.z3).setColor(255, 255, 255, 248).setUv(q.u0, q.v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, q.nx, q.ny, q.nz);
        }
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(relX, relY - 0.04 + bob, relZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        poseStack.translate(0.0f, 0.0f, -0.55f);
        poseStack.scale(0.65f, 1.0f, 1.65f);
        int pulseA = 145 + (int) Math.round(55 * Math.sin(t * 0.25f));
        drawDoubleSidedQuad(poseStack.last(), buffer.getBuffer(RenderTypes.eyes(AIR_SHOCK_TEX)), 1.0f,
                (int) (0.28f * pulseA), (int) (0.85f * pulseA), pulseA, 255);
        poseStack.popPose();
    }

    private static List<SwordFaceQuad> getOrLoadSwordQuads() {
        if (cachedSwordQuads != null) return cachedSwordQuads;
        List<SwordFaceQuad> list = new ArrayList<>();
        try (var stream = Minecraft.getInstance().getResourceManager().getResource(SWORD_GEO_RES).orElseThrow().open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject geo = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            for (JsonElement bEl : geo.getAsJsonArray("bones")) {
                JsonObject bone = bEl.getAsJsonObject();
                if (!bone.has("cubes")) continue;
                for (JsonElement cEl : bone.getAsJsonArray("cubes")) {
                    JsonObject c = cEl.getAsJsonObject();
                    var ori = c.getAsJsonArray("origin");
                    var sz = c.getAsJsonArray("size");
                    float x0 = ori.get(0).getAsFloat();
                    float y0 = ori.get(1).getAsFloat();
                    float z0 = ori.get(2).getAsFloat();
                    float x1 = x0 + sz.get(0).getAsFloat();
                    float y1 = y0 + sz.get(1).getAsFloat();
                    float z1 = z0 + sz.get(2).getAsFloat();
                    if (!c.has("uv") || !c.get("uv").isJsonObject()) continue;
                    JsonObject uvs = c.getAsJsonObject("uv");
                    addFace(list, uvs, "north", x1, y1, z0, x0, y1, z0, x0, y0, z0, x1, y0, z0, 0, 0, -1);
                    addFace(list, uvs, "south", x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, 0, 0, 1);
                    addFace(list, uvs, "west",  x0, y1, z0, x0, y1, z1, x0, y0, z1, x0, y0, z0, -1, 0, 0);
                    addFace(list, uvs, "east",  x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1, 0, 0);
                    addFace(list, uvs, "up",    x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0);
                    addFace(list, uvs, "down",  x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0);
                }
            }
        } catch (Exception ignored) {
            list.clear();
        }
        cachedSwordQuads = list;
        return cachedSwordQuads;
    }

    private static void addFace(List<SwordFaceQuad> out, JsonObject uvs, String faceName,
                                float x0, float y0, float z0,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float x3, float y3, float z3,
                                float nx, float ny, float nz) {
        if (!uvs.has(faceName) || !uvs.get(faceName).isJsonObject()) return;
        JsonObject f = uvs.getAsJsonObject(faceName);
        var uv = f.getAsJsonArray("uv");
        var uvSz = f.getAsJsonArray("uv_size");
        float u0 = uv.get(0).getAsFloat() / 64.0f;
        float v0 = uv.get(1).getAsFloat() / 64.0f;
        float u1 = (uv.get(0).getAsFloat() + uvSz.get(0).getAsFloat()) / 64.0f;
        float v1 = (uv.get(1).getAsFloat() + uvSz.get(1).getAsFloat()) / 64.0f;
        out.add(new SwordFaceQuad(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, u0, v0, u1, v1));
    }

    private static int resolveMeditationColor(MartialSoulEntry soul, int level, float t) {
        int soulCol = soul != null ? soul.type().themeColor() : 0xFF38BDF8;
        int rankCol = level >= 90 ? 0xFFFDE047
                : (level >= 70 ? 0xFFF43F5E
                : (level >= 50 ? 0xFFFBBF24
                : (level >= 30 ? 0xFFA855F7 : 0xFF22D3EE)));

        float sr = ((soulCol >> 16) & 0xFF) * 0.62f + ((rankCol >> 16) & 0xFF) * 0.38f;
        float sg = ((soulCol >> 8) & 0xFF) * 0.62f + ((rankCol >> 8) & 0xFF) * 0.38f;
        float sb = (soulCol & 0xFF) * 0.62f + (rankCol & 0xFF) * 0.38f;

        float shiftWave = Math.max(0.0f, (float) Math.sin(t * 0.045f));
        float mix = shiftWave * shiftWave * 0.42f;
        int[] altPalette = {0xFF34D399, 0xFFC084FC, 0xFFFDE047, 0xFF38BDF8};
        int alt = altPalette[((int) (t / 95.0f)) & 3];
        float mr = sr * (1f - mix) + ((alt >> 16) & 0xFF) * mix;
        float mg = sg * (1f - mix) + ((alt >> 8) & 0xFF) * mix;
        float mb = sb * (1f - mix) + (alt & 0xFF) * mix;
        return 0xFF000000 | (Math.clamp(Math.round(mr), 0, 255) << 16)
                | (Math.clamp(Math.round(mg), 0, 255) << 8)
                | Math.clamp(Math.round(mb), 0, 255);
    }

    private static void drawMeditationDistortionVortex(PoseStack poseStack, MultiBufferSource buffer,
                                                       double relX, double relY, double relZ,
                                                       float t, int primaryCol) {
        float rf = ((primaryCol >> 16) & 0xFF) / 255f;
        float gf = ((primaryCol >> 8) & 0xFF) / 255f;
        float bf = (primaryCol & 0xFF) / 255f;

        poseStack.pushPose();
        poseStack.translate(relX, relY, relZ);

        float breath = 1.0f + (float) Math.sin(t * 0.08f) * 0.08f;
        drawWorldAdditiveRing(poseStack, buffer, MAGIC_SWORD, -t * 1.4f, 2.35f * breath, 0.05f, rf, gf, bf, 0.52f);

        for (int i = 0; i < 3; i++) {
            float warpX = 1.45f + (float) Math.sin(t * 0.13f + i * 2.1f) * 0.34f;
            float warpZ = 1.45f + (float) Math.cos(t * 0.11f + i * 2.1f) * 0.34f;
            poseStack.pushPose();
            poseStack.translate(0.0f, 0.85f, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(t * (2.2f + i * 0.8f) + i * 60f));
            poseStack.mulPose(Axis.XP.rotationDegrees(52f + i * 26f + (float) Math.sin(t * 0.07f + i) * 14f));
            poseStack.scale(warpX, 1.0f, warpZ);
            float shellAlpha = 0.32f + 0.14f * (float) Math.sin(t * 0.15f + i);
            drawDoubleSidedQuad(poseStack.last(), buffer.getBuffer(RenderTypes.eyes(SOUL_RING_TEXTURE)), 1.0f,
                    Math.round(rf * shellAlpha * 255), Math.round(gf * shellAlpha * 255), Math.round(bf * shellAlpha * 255), 255);
            poseStack.popPose();
        }

        VertexConsumer vc = buffer.getBuffer(RenderTypes.eyes(LIGHT_PILLAR_TEX));
        int r = Math.clamp(Math.round(rf * 210), 0, 255);
        int g = Math.clamp(Math.round(gf * 210), 0, 255);
        int b = Math.clamp(Math.round(bf * 210), 0, 255);
        for (int i = 0; i < 6; i++) {
            float phase = ((t * 0.045f + i / 6.0f) % 1.0f);
            float dist = (1.0f - phase) * 2.8f + 0.25f;
            float ang = i * 60f + phase * 140f + t * 2.4f;
            float y = 0.85f + (float) Math.sin(phase * Math.PI + i) * 0.75f * (1.0f - phase);
            float streamLen = 0.75f * (1.0f - phase * 0.4f);

            poseStack.pushPose();
            poseStack.translate(0.0f, y, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(ang));
            poseStack.translate(dist, 0.0f, 0.0f);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0f));
            PoseStack.Pose p = poseStack.last();
            vc.addVertex(p, -0.14f, streamLen, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 0f, 1f);
            vc.addVertex(p, -0.14f, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 0f, 1f);
            vc.addVertex(p, 0.14f, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 0f, 1f);
            vc.addVertex(p, 0.14f, streamLen, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 0f, 1f);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void renderMeditationDistortionVortexCollector(PoseStack poseStack, SubmitNodeCollector collector,
                                                                  float t, int primaryCol) {
        float rf = ((primaryCol >> 16) & 0xFF) / 255f;
        float gf = ((primaryCol >> 8) & 0xFF) / 255f;
        float bf = (primaryCol & 0xFF) / 255f;
        renderAdditiveRing(poseStack, collector, MAGIC_SWORD, -t * 1.4f, 2.25f, GROUND_Y - 0.18f, 0f, rf, gf, bf, 0.55f);
        for (int i = 0; i < 2; i++) {
            float warp = 1.55f + (float) Math.sin(t * 0.12f + i * 2.1f) * 0.30f;
            renderAdditiveRing(poseStack, collector, SOUL_RING_TEXTURE, t * (2.1f + i), warp, 0.70f, 45f + i * 35f, rf, gf, bf, 0.38f);
        }
    }

    private static void drawWorldTierRing(PoseStack poseStack, MultiBufferSource buffer, float timeTicks,
                                          SpiritRingTier tier, float radius, float yOffset,
                                          float alpha, float skillFlash, boolean isOutermost) {
        float pulse = (tier == SpiritRingTier.GOLD || tier == SpiritRingTier.RED)
                ? 1.0f + (float) Math.sin(timeTicks * 0.12f) * 0.025f
                : 1.0f + (float) Math.sin(timeTicks * 0.07f) * 0.012f;
        float rScaled = radius * pulse;

        if (tier == SpiritRingTier.BLACK) {
            drawWorldQuadRing(poseStack, buffer, SOUL_RING_TEXTURE, timeTicks, rScaled, yOffset, 0.12f, 0.10f, 0.16f, 0.96f * alpha, false);
            drawWorldAdditiveRing(poseStack, buffer, SOUL_RING_TEXTURE, -timeTicks * 0.85f, rScaled * 1.03f, yOffset + 0.005f, 0.48f, 0.16f, 0.85f, (0.42f + skillFlash * 0.42f) * alpha);
        } else {
            drawWorldQuadRing(poseStack, buffer, SOUL_RING_TEXTURE, timeTicks, rScaled, yOffset, tier.r(), tier.g(), tier.b(), alpha, true);
            drawWorldAdditiveRing(poseStack, buffer, SOUL_RING_TEXTURE, timeTicks * 1.10f, rScaled * 1.04f, yOffset + 0.005f,
                    Math.min(1f, tier.r() * 1.18f), Math.min(1f, tier.g() * 1.18f), Math.min(1f, tier.b() * 1.18f), (0.68f + skillFlash * 0.30f) * alpha);
            if (tier == SpiritRingTier.RED || tier == SpiritRingTier.GOLD) {
                drawWorldAdditiveRing(poseStack, buffer, SOUL_RING_TEXTURE, -timeTicks * 1.25f, rScaled * 0.94f, yOffset + 0.008f,
                        Math.min(1f, tier.r() * 1.12f), Math.min(1f, tier.g() * 1.12f), Math.min(1f, tier.b() * 1.12f), (0.58f + skillFlash * 0.30f) * alpha);
            }
        }
        if (skillFlash > 0.02f) {
            drawWorldAdditiveRing(poseStack, buffer, SOUL_RING_TEXTURE, -timeTicks * 2.2f, rScaled * (1.04f + skillFlash * 0.08f),
                    yOffset + 0.012f, 1f, 0.96f, 0.85f, skillFlash * 0.95f);
        }
    }

    private static void drawWorldQuadRing(PoseStack poseStack, MultiBufferSource buffer, Identifier texture,
                                          float timeTicks, float radius, float yOffset,
                                          float rf, float gf, float bf, float alpha, boolean emissive) {
        poseStack.pushPose();
        poseStack.translate(0.0f, yOffset, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.85f));
        poseStack.scale(radius, 1.0f, radius);
        int r = Math.clamp(Math.round(rf * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * 255f), 0, 255);
        int a = Math.clamp(Math.round(alpha * 255f), 0, 255);
        RenderType rt = emissive ? RenderTypes.entityTranslucentEmissive(texture, false) : RenderTypes.entityTranslucent(texture, false);
        drawDoubleSidedQuad(poseStack.last(), buffer.getBuffer(rt), 1.0f, r, g, b, a);
        poseStack.popPose();
    }

    private static void drawWorldAdditiveRing(PoseStack poseStack, MultiBufferSource buffer, Identifier texture,
                                              float timeTicks, float radius, float yOffset,
                                              float rf, float gf, float bf, float alpha) {
        poseStack.pushPose();
        poseStack.translate(0.0f, yOffset, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.85f));
        poseStack.scale(radius, 1.0f, radius);
        int r = Math.clamp(Math.round(rf * alpha * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * alpha * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * alpha * 255f), 0, 255);
        drawDoubleSidedQuad(poseStack.last(), buffer.getBuffer(RenderTypes.eyes(texture)), 1.0f, r, g, b, 255);
        poseStack.popPose();
    }

    private static void drawWorldLightPillar(PoseStack poseStack, MultiBufferSource buffer, float timeTicks,
                                             float radius, float height, float baseY,
                                             float rf, float gf, float bf, float alpha) {
        if (alpha <= 0.01f || radius <= 0.01f) return;
        int r = Math.clamp(Math.round(rf * alpha * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * alpha * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * alpha * 255f), 0, 255);
        VertexConsumer consumer = buffer.getBuffer(RenderTypes.eyes(LIGHT_PILLAR_TEX));
        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0f, baseY, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.4f + i * 60.0f));
            PoseStack.Pose pose = poseStack.last();

            consumer.addVertex(pose, -radius, height, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
            consumer.addVertex(pose, -radius, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
            consumer.addVertex(pose, radius, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
            consumer.addVertex(pose, radius, height, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);

            consumer.addVertex(pose, radius, height, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            consumer.addVertex(pose, radius, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            consumer.addVertex(pose, -radius, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            consumer.addVertex(pose, -radius, height, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            poseStack.popPose();
        }
    }

    public static void renderTierSpiritRing(PoseStack poseStack, SubmitNodeCollector collector, float timeTicks,
                                            SpiritRingTier tier, float radius, float yOffset, float tiltDeg, float alpha) {
        renderTierSpiritRing(poseStack, collector, timeTicks, tier, radius, yOffset, tiltDeg, alpha, 0.0f, true);
    }

    public static void renderTierSpiritRing(PoseStack poseStack, SubmitNodeCollector collector, float timeTicks,
                                            SpiritRingTier tier, float radius, float yOffset, float tiltDeg,
                                            float alpha, float skillFlash) {
        renderTierSpiritRing(poseStack, collector, timeTicks, tier, radius, yOffset, tiltDeg, alpha, skillFlash, true);
    }

    public static void renderTierSpiritRing(PoseStack poseStack, SubmitNodeCollector collector, float timeTicks,
                                            SpiritRingTier tier, float radius, float yOffset, float tiltDeg,
                                            float alpha, float skillFlash, boolean isOutermost) {
        float pulse = (tier == SpiritRingTier.GOLD || tier == SpiritRingTier.RED)
                ? 1.0f + (float) Math.sin(timeTicks * 0.12f) * 0.025f
                : 1.0f + (float) Math.sin(timeTicks * 0.07f) * 0.012f;
        float rScaled = radius * pulse;

        if (tier == SpiritRingTier.BLACK) {
            renderTexturedRing(poseStack, collector, SOUL_RING_TEXTURE, timeTicks, rScaled, yOffset, tiltDeg,
                    0.12f, 0.10f, 0.16f, 0.96f * alpha, false);
            renderAdditiveRing(poseStack, collector, SOUL_RING_TEXTURE, -timeTicks * 0.85f, rScaled * 1.03f, yOffset - 0.006f, tiltDeg,
                    0.48f, 0.16f, 0.85f, (0.42f + skillFlash * 0.42f) * alpha);
        } else {
            renderTexturedRing(poseStack, collector, SOUL_RING_TEXTURE, timeTicks, rScaled, yOffset, tiltDeg,
                    tier.r(), tier.g(), tier.b(), alpha, true);
            renderAdditiveRing(poseStack, collector, SOUL_RING_TEXTURE, timeTicks * 1.10f, rScaled * 1.04f, yOffset - 0.005f, tiltDeg,
                    Math.min(1.0f, tier.r() * 1.18f), Math.min(1.0f, tier.g() * 1.18f), Math.min(1.0f, tier.b() * 1.18f),
                    (0.68f + skillFlash * 0.30f) * alpha);
            if (tier == SpiritRingTier.RED || tier == SpiritRingTier.GOLD) {
                renderAdditiveRing(poseStack, collector, SOUL_RING_TEXTURE, -timeTicks * 1.25f, rScaled * 0.94f, yOffset - 0.008f, tiltDeg,
                        Math.min(1.0f, tier.r() * 1.12f), Math.min(1.0f, tier.g() * 1.12f), Math.min(1.0f, tier.b() * 1.12f),
                        (0.58f + skillFlash * 0.30f) * alpha);
            }
        }

        if (skillFlash > 0.02f) {
            renderAdditiveRing(poseStack, collector, SOUL_RING_TEXTURE, -timeTicks * 2.2f, rScaled * (1.04f + skillFlash * 0.08f),
                    yOffset - 0.012f, tiltDeg, 1.0f, 0.96f, 0.85f, skillFlash * 0.95f);
        }
    }

    public static void renderTexturedRing(PoseStack poseStack, SubmitNodeCollector collector, Identifier texture,
                                          float timeTicks, float radius, float yOffset, float tiltDeg,
                                          float rf, float gf, float bf, float alpha, boolean emissive) {
        poseStack.pushPose();
        poseStack.translate(0.0f, yOffset, 0.0f);
        if (tiltDeg != 0.0f) {
            poseStack.mulPose(Axis.XP.rotationDegrees(tiltDeg));
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.85f));
        poseStack.scale(radius, 1.0f, radius);

        int r = Math.clamp(Math.round(rf * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * 255f), 0, 255);
        int a = Math.clamp(Math.round(alpha * 255f), 0, 255);

        var renderType = emissive
                ? RenderTypes.entityTranslucentEmissive(texture, false)
                : RenderTypes.entityTranslucent(texture, false);

        collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) ->
                drawDoubleSidedQuad(pose, consumer, 1.0f, r, g, b, a));
        poseStack.popPose();
    }

    public static void renderAdditiveRing(PoseStack poseStack, SubmitNodeCollector collector, Identifier texture,
                                          float timeTicks, float radius, float yOffset, float tiltDeg,
                                          float rf, float gf, float bf, float alpha) {
        poseStack.pushPose();
        poseStack.translate(0.0f, yOffset, 0.0f);
        if (tiltDeg != 0.0f) {
            poseStack.mulPose(Axis.XP.rotationDegrees(tiltDeg));
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(timeTicks * 1.85f));
        poseStack.scale(radius, 1.0f, radius);

        int r = Math.clamp(Math.round(rf * alpha * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * alpha * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * alpha * 255f), 0, 255);

        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(texture), (pose, consumer) ->
                drawDoubleSidedQuad(pose, consumer, 1.0f, r, g, b, 255));
        poseStack.popPose();
    }

    public static void renderLightPillar(PoseStack poseStack, SubmitNodeCollector collector, float timeTicks,
                                         float radius, float height, float baseY,
                                         float rf, float gf, float bf, float alpha) {
        if (alpha <= 0.01f || radius <= 0.01f) return;
        int r = Math.clamp(Math.round(rf * alpha * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * alpha * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * alpha * 255f), 0, 255);

        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0f, baseY, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(timeTicks * 2.4f + i * 60.0f));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(LIGHT_PILLAR_TEX), (pose, consumer) -> {

                consumer.addVertex(pose, -radius, -height, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, -radius, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, radius, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, radius, -height, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);

                consumer.addVertex(pose, radius, -height, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, radius, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, -radius, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, -radius, -height, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            });
            poseStack.popPose();
        }
    }

    public static void drawDoubleSidedQuad(PoseStack.Pose pose, VertexConsumer consumer, float half, int r, int g, int b, int a) {
        consumer.addVertex(pose, -half, 0f, -half).setColor(r, g, b, a).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);
        consumer.addVertex(pose, -half, 0f, half).setColor(r, g, b, a).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);
        consumer.addVertex(pose, half, 0f, half).setColor(r, g, b, a).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);
        consumer.addVertex(pose, half, 0f, -half).setColor(r, g, b, a).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);

        consumer.addVertex(pose, half, 0f, -half).setColor(r, g, b, a).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
        consumer.addVertex(pose, half, 0f, half).setColor(r, g, b, a).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
        consumer.addVertex(pose, -half, 0f, half).setColor(r, g, b, a).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
        consumer.addVertex(pose, -half, 0f, -half).setColor(r, g, b, a).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
    }

    private static void drawBlueSilverGrappleVine(PoseStack poseStack, MultiBufferSource buffer, Player player,
                                                  double px, double py, double pz, Vec3 camPos, Vec3 anchor, float t) {
        double startX = px - camPos.x;
        double startY = py + 1.18 - camPos.y;
        double startZ = pz - camPos.z;
        double endX = anchor.x - camPos.x;
        double endY = anchor.y - camPos.y;
        double endZ = anchor.z - camPos.z;

        double dx = endX - startX;
        double dy = endY - startY;
        double dz = endZ - startZ;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.2) return;

        Vec3 forward = new Vec3(dx / len, dy / len, dz / len);
        Vec3 upRef = Math.abs(forward.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(upRef).normalize();
        Vec3 up = right.cross(forward).normalize();

        VertexConsumer vc = buffer.getBuffer(RenderTypes.eyes(LIGHT_PILLAR_TEX));
        PoseStack.Pose p = poseStack.last();
        int segs = 16;
        double sagMax = Math.min(0.85, len * 0.045);

        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs;
            float f1 = (i + 1) / (float) segs;
            double sag0 = -Math.sin(f0 * Math.PI) * sagMax;
            double sag1 = -Math.sin(f1 * Math.PI) * sagMax;
            double spiral0 = Math.sin(f0 * Math.PI * 3.0 + t * 0.35f) * 0.09 * Math.sin(f0 * Math.PI);
            double spiral1 = Math.sin(f1 * Math.PI * 3.0 + t * 0.35f) * 0.09 * Math.sin(f1 * Math.PI);

            Vec3 p0 = new Vec3(startX + dx * f0, startY + dy * f0 + sag0, startZ + dz * f0)
                    .add(right.scale(spiral0));
            Vec3 p1 = new Vec3(startX + dx * f1, startY + dy * f1 + sag1, startZ + dz * f1)
                    .add(right.scale(spiral1));

            double halfW = 0.075;

            Vec3[] offsets = { right.scale(halfW), up.scale(halfW) };
            for (Vec3 off : offsets) {
                vc.addVertex(p, (float) (p0.x - off.x), (float) (p0.y - off.y), (float) (p0.z - off.z)).setColor(48, 225, 255, 255).setUv(0f, f0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 1f, 0f);
                vc.addVertex(p, (float) (p1.x - off.x), (float) (p1.y - off.y), (float) (p1.z - off.z)).setColor(56, 255, 195, 255).setUv(0f, f1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 1f, 0f);
                vc.addVertex(p, (float) (p1.x + off.x), (float) (p1.y + off.y), (float) (p1.z + off.z)).setColor(56, 255, 195, 255).setUv(1f, f1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 1f, 0f);
                vc.addVertex(p, (float) (p0.x + off.x), (float) (p0.y + off.y), (float) (p0.z + off.z)).setColor(48, 225, 255, 255).setUv(1f, f0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0f, 1f, 0f);
            }
        }

        poseStack.pushPose();
        poseStack.translate(endX, endY, endZ);
        drawWorldAdditiveRing(poseStack, buffer, MAGIC_VINE, t * 3.5f, 0.95f, 0.02f, 0.25f, 0.92f, 1.0f, 0.85f);
        poseStack.popPose();
    }
}
