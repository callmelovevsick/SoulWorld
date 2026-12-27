package com.soulworld.douluo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.entity.effect.SkillEffectEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class SkillEffectRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<SkillEffectEntity, R> {
    private static final Identifier MAGIC_SWORD = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/magic_circle_sword.png");
    private static final Identifier MAGIC_HAMMER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/magic_circle_hammer.png");
    private static final Identifier MAGIC_VINE = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/magic_circle_vine.png");
    private static final Identifier MAGIC_TIGER = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/magic_circle_tiger.png");
    private static final Identifier SLASH_ARC_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/slash_ribbon_sharp.png");
    private static final Identifier SLASH_X_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/slash_x_cross.png");
    private static final Identifier JUDGMENT_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/judgment_slashes.png");
    private static final Identifier AIR_SHOCK_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/air_shock_wave.png");
    private static final Identifier DUST_PLUME_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/dust_plume.png");
    private static final Identifier HAKI_LIGHTNING_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/haki_lightning.png");
    private static final Identifier HIT_SPARK_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/hit_spark.png");
    private static final Identifier LOTUS_LASH_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/lotus_lash.png");
    private static final Identifier ANCIENT_RUNES_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/ancient_runes.png");
    private static final Identifier LIGHT_PILLAR_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/light_pillar.png");
    private static final Identifier DEATH_GOD_CIRCLE_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/death_god_domain_circle.png");
    private static final Identifier DEATH_GOD_SPHERE_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/death_god_sphere.png");

    private static final DataTicket<Float> EFFECT_SCALE = DataTicket.create("soulworld_effect_scale", Float.class);
    private static final DataTicket<Integer> EFFECT_KIND = DataTicket.create("soulworld_effect_kind", Integer.class);
    private static final DataTicket<Integer> EFFECT_COLOR = DataTicket.create("soulworld_effect_color", Integer.class);
    private static final DataTicket<Integer> EFFECT_VARIANT = DataTicket.create("soulworld_effect_variant", Integer.class);
    private static final DataTicket<Integer> EFFECT_MAX_LIFE = DataTicket.create("soulworld_effect_max_life", Integer.class);
    private static final DataTicket<Float> EFFECT_YAW = DataTicket.create("soulworld_effect_yaw", Float.class);
    private static final DataTicket<Float> EFFECT_PITCH = DataTicket.create("soulworld_effect_pitch", Float.class);

    public SkillEffectRenderer(EntityRendererProvider.Context context) {
        super(context, new MultiSkillGeoModel());
    }

    @Override
    public void addRenderData(SkillEffectEntity animatable, Void relatedObject, R renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        int kind = animatable.getKind();
        float bodyYaw = animatable.getYRot();

        if (SkillEffectEntity.isSoulAvatarKind(kind)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity owner = mc.level.getEntity(animatable.getOwnerEntityId());
                if (owner instanceof LivingEntity living) {
                    bodyYaw = Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot);
                }
            }
            renderState.addGeckolibData(DataTickets.ENTITY_BODY_YAW, bodyYaw);
        } else if (kind == SkillEffectEntity.KIND_FLYING_SWORD
                || kind == SkillEffectEntity.KIND_ENERGY_WAVE
                || kind == SkillEffectEntity.KIND_METEOR_ORB
                || kind == SkillEffectEntity.KIND_SWORD_RAIN) {
            renderState.addGeckolibData(DataTickets.ENTITY_BODY_YAW, bodyYaw);
        }

        renderState.addGeckolibData(EFFECT_SCALE, animatable.getEffectScale());
        renderState.addGeckolibData(EFFECT_KIND, kind);
        renderState.addGeckolibData(EFFECT_COLOR, animatable.getEffectColor());
        renderState.addGeckolibData(EFFECT_VARIANT, animatable.getVariant());
        renderState.addGeckolibData(EFFECT_MAX_LIFE, animatable.getMaxLifeTicks());
        renderState.addGeckolibData(EFFECT_YAW, bodyYaw);
        renderState.addGeckolibData(EFFECT_PITCH, animatable.getXRot());
    }

    @Override
    public void submit(R renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int kind = renderState.getOrDefaultGeckolibData(EFFECT_KIND, SkillEffectEntity.KIND_ENERGY_WAVE);
        float scale = renderState.getOrDefaultGeckolibData(EFFECT_SCALE, 1.0f);
        int color = renderState.getOrDefaultGeckolibData(EFFECT_COLOR, 0xFF38BDF8);
        int variant = renderState.getOrDefaultGeckolibData(EFFECT_VARIANT, 0);
        int maxLife = renderState.getOrDefaultGeckolibData(EFFECT_MAX_LIFE, 60);
        float yaw = renderState.getOrDefaultGeckolibData(EFFECT_YAW, 0.0f);
        float pitch = renderState.getOrDefaultGeckolibData(EFFECT_PITCH, 0.0f);
        float age = renderState.ageInTicks;

        if (kind == SkillEffectEntity.KIND_SLASH_ARC) {
            renderSlashArc(poseStack, collector, age, maxLife, scale, color, variant, yaw, pitch);
            return;
        }

        if (kind == SkillEffectEntity.KIND_GROUND_SHOCKWAVE) {
            renderGroundShockwave(poseStack, collector, age, maxLife, scale, color, variant);
            return;
        }

        if (kind == SkillEffectEntity.KIND_AIR_SHOCK_WAVE) {
            renderAirShockWave(poseStack, collector, age, maxLife, scale, color, yaw);
            return;
        }

        if (kind == SkillEffectEntity.KIND_HAKI_LIGHTNING) {
            renderHakiLightning(poseStack, collector, age, maxLife, scale, color);
            return;
        }

        if (kind == SkillEffectEntity.KIND_HIT_SPARK) {
            renderHitSpark(poseStack, collector, age, maxLife, scale, color);
            return;
        }

        if (kind == SkillEffectEntity.KIND_JUDGMENT_CUT) {
            renderJudgmentCut(poseStack, collector, age, maxLife, scale, color);
            return;
        }

        if (kind == SkillEffectEntity.KIND_MAGIC_CIRCLE) {
            renderCinematicMagicCircle(poseStack, collector, age, maxLife, scale, color, variant);
            return;
        }

        if (kind == SkillEffectEntity.KIND_DEATH_GOD_DOMAIN) {
            renderDeathGodDomainSphere(poseStack, collector, age, maxLife, scale, variant);
            return;
        }

        if (kind == SkillEffectEntity.KIND_AVATAR_HAOTIAN) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.getCameraType().isFirstPerson() && mc.player != null) {
                return;
            }
        }
        super.submit(renderState, poseStack, collector, camera);

        if (kind == SkillEffectEntity.KIND_DOMAIN_AURA) {
            Identifier circleTex = circleTexForColor(color);
            float r = Math.min(14.0f, 6.8f * scale);
            renderWorldFlatCircle(poseStack, collector, circleTex, age * 0.9f, r, 0.08f, color, 0.85f);
            renderWorldFlatCircle(poseStack, collector, circleTex, -age * 1.45f, r * 0.68f, 0.12f, 0xFFFFFFFF, 0.55f);
            renderSwirlingRunes(poseStack, collector, age, r * 0.55f, 3.8f, color, 0.72f);
        } else if (SkillEffectEntity.isSoulAvatarKind(kind)) {
            Identifier circleTex = switch (kind) {
                case SkillEffectEntity.KIND_AVATAR_HAOTIAN -> MAGIC_HAMMER;
                case SkillEffectEntity.KIND_AVATAR_BLUE_SILVER -> MAGIC_VINE;
                case SkillEffectEntity.KIND_AVATAR_WHITE_TIGER -> MAGIC_TIGER;
                default -> MAGIC_SWORD;
            };
            float grow = Math.min(1.0f, age / 14.0f);
            renderWorldFlatCircle(poseStack, collector, circleTex, age * 1.1f, 4.8f * grow, 0.06f, 0xFFFFFFFF, 0.72f);
            if (age < 26.0f) {
                float pA = (1.0f - age / 26.0f) * 0.85f;
                renderWorldLightPillar(poseStack, collector, age, 2.2f, 24.0f, color, pA);
            }
        }
    }

    private void renderGroundShockwave(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                       float scale, int color, int variant) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float ease = 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t * t) * 0.95f;
        if (alpha <= 0.02f) return;

        Identifier tex = switch (variant) {
            case 1 -> MAGIC_HAMMER;
            case 2 -> MAGIC_VINE;
            case 3 -> MAGIC_TIGER;
            default -> MAGIC_SWORD;
        };
        float outerR = (0.7f + ease * 5.8f) * scale;
        float innerR = (0.4f + ease * 3.8f) * scale;

        renderWorldFlatCircle(poseStack, collector, DUST_PLUME_TEX, age * 1.4f, outerR * 1.18f, 0.18f, 0xFFEAE6DC, alpha * 0.85f);
        renderWorldFlatCircle(poseStack, collector, tex, age * 2.2f, outerR, 0.08f, color, alpha);
        renderWorldFlatCircle(poseStack, collector, SpiritRingRenderLayer.SOUL_RING_TEXTURE, -age * 3.6f, outerR * 1.12f, 0.14f, 0xFFFFFFFF, alpha * 0.90f);
        renderWorldFlatCircle(poseStack, collector, SpiritRingRenderLayer.SOUL_RING_TEXTURE, age * 4.0f, innerR, 0.24f, color, alpha * 0.78f);
    }

    private void renderDeathGodDomainSphere(PoseStack poseStack, SubmitNodeCollector collector,
                                            float age, int maxLife, float scale, int variant) {
        boolean sustain = (variant == 1);
        float radius;
        float membraneAlpha;
        float equatorAlpha;

        if (sustain) {
            float bloom = Math.clamp(age / 22.0f, 0.0f, 1.0f);
            float ease = 1.0f - (1.0f - bloom) * (1.0f - bloom) * (1.0f - bloom);
            float breath = 1.0f + 0.025f * (float) Math.sin(age * 0.09f);
            radius = (0.75f + ease * 10.75f) * scale * breath;
            membraneAlpha = 0.28f + 0.08f * (float) Math.sin(age * 0.14f);
            equatorAlpha = 0.56f;
        } else {
            float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
            float ease = 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t);
            float fade = 1.0f - t * t;
            radius = (0.55f + ease * 13.0f) * scale;
            membraneAlpha = 0.44f * fade;
            equatorAlpha = 0.85f * fade;
        }

        if (membraneAlpha <= 0.015f) return;

        renderWorldFlatCircle(poseStack, collector, DEATH_GOD_CIRCLE_TEX, age * 1.15f, radius, 0.08f, 0xFFE11D48, equatorAlpha * 0.65f);

        int outerAlpha = Math.clamp(Math.round(membraneAlpha * 255f), 8, 128);
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.9f, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 1.65f));
        poseStack.mulPose(Axis.XP.rotationDegrees(14.0f));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(DEATH_GOD_SPHERE_TEX, false),
                (pose, vc) -> drawTexturedSpectralSphere(pose, vc, radius, 22, 14, 210, 26, 44, outerAlpha));
        poseStack.popPose();

        int veinR = Math.clamp(Math.round(145f * membraneAlpha * 2.1f), 8, 180);
        int veinG = Math.clamp(Math.round(18f * membraneAlpha * 2.1f), 2, 48);
        int veinB = Math.clamp(Math.round(32f * membraneAlpha * 2.1f), 4, 72);
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.9f, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(-age * 2.4f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(-22.0f));
        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(DEATH_GOD_SPHERE_TEX),
                (pose, vc) -> drawTexturedSpectralSphere(pose, vc, radius * 0.97f, 20, 12, veinR, veinG, veinB, 255));
        poseStack.popPose();

        if (age < 16.0f) {
            float coreFade = 1.0f - age / 16.0f;
            float coreR = Math.min(radius * 0.55f, 0.45f + age * 0.16f);
            int cR = Math.round(185 * coreFade);
            int cG = Math.round(24 * coreFade);
            int cB = Math.round(36 * coreFade);
            poseStack.pushPose();
            poseStack.translate(0.0f, 0.9f, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(age * 4.5f));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(DEATH_GOD_SPHERE_TEX),
                    (pose, vc) -> drawTexturedSpectralSphere(pose, vc, coreR, 14, 10, cR, cG, cB, 255));
            poseStack.popPose();
        }
    }

    public static void drawTexturedSpectralSphere(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer vc,
                                                  float radius, int slices, int stacks,
                                                  int r, int g, int b, int a) {
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            double phi0 = Math.PI * v0;
            double phi1 = Math.PI * v1;
            float y0 = (float) Math.cos(phi0) * radius;
            float y1 = (float) Math.cos(phi1) * radius;
            float r0 = (float) Math.sin(phi0) * radius;
            float r1 = (float) Math.sin(phi1) * radius;

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = 2.0 * Math.PI * u0;
                double th1 = 2.0 * Math.PI * u1;

                float x00 = (float) Math.cos(th0) * r0;
                float z00 = (float) Math.sin(th0) * r0;
                float x10 = (float) Math.cos(th1) * r0;
                float z10 = (float) Math.sin(th1) * r0;

                float x01 = (float) Math.cos(th0) * r1;
                float z01 = (float) Math.sin(th0) * r1;
                float x11 = (float) Math.cos(th1) * r1;
                float z11 = (float) Math.sin(th1) * r1;

                vc.addVertex(pose, x00, y0, z00).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);
                vc.addVertex(pose, x01, y1, z01).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);
                vc.addVertex(pose, x11, y1, z11).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);
                vc.addVertex(pose, x10, y0, z10).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 1f, 0f);

                vc.addVertex(pose, x10, y0, z10).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
                vc.addVertex(pose, x11, y1, z11).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
                vc.addVertex(pose, x01, y1, z01).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
                vc.addVertex(pose, x00, y0, z00).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, -1f, 0f);
            }
        }
    }

    private void renderAirShockWave(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                    float scale, int color, float yaw) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float alpha = (1.0f - t * t) * 0.96f;
        if (alpha <= 0.02f) return;

        int r = Math.clamp(Math.round(((color >> 16) & 0xFF) * alpha), 0, 255);
        int g = Math.clamp(Math.round(((color >> 8) & 0xFF) * alpha), 0, 255);
        int b = Math.clamp(Math.round((color & 0xFF) * alpha), 0, 255);
        int wA = Math.clamp(Math.round(alpha * 255f), 0, 255);

        float length = (3.4f + t * 2.8f) * scale;
        float width = (2.2f + t * 1.6f) * scale;

        for (float roll : new float[]{0.0f, 48.0f, -48.0f}) {
            poseStack.pushPose();
            poseStack.translate(0.0f, 0.85f, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
            poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
            poseStack.scale(width, 1.0f, length);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(AIR_SHOCK_TEX, false),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, 255, 255, 255, wA));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(AIR_SHOCK_TEX),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.08f, r, g, b, 255));
            poseStack.popPose();
        }

        renderWorldFlatCircle(poseStack, collector, DUST_PLUME_TEX, age * 4.0f, width * 1.15f, 0.16f, 0xFFE6E4DE, alpha * 0.72f);
    }

    private void renderHakiLightning(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                     float scale, int color) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float flicker = 0.65f + 0.35f * (float) Math.sin(age * 4.5f);
        float alpha = (1.0f - t * t) * flicker;
        if (alpha <= 0.04f) return;

        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = Math.clamp(Math.round(alpha * 255f), 0, 255);
        float radius = (2.4f + t * 1.4f) * scale;

        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(age * 18.0f + i * 45.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(32.0f * (i - 1.5f) + (float) Math.sin(age * 1.7f + i) * 28.0f));
            poseStack.scale(radius, 1.0f, radius);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(HAKI_LIGHTNING_TEX, false),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, r, g, b, a));
            poseStack.popPose();
        }
    }

    private void renderHitSpark(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                float scale, int color) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t * t) * 0.98f;
        if (alpha <= 0.02f) return;

        int r = Math.clamp(Math.round(((color >> 16) & 0xFF) * alpha), 0, 255);
        int g = Math.clamp(Math.round(((color >> 8) & 0xFF) * alpha), 0, 255);
        int b = Math.clamp(Math.round((color & 0xFF) * alpha), 0, 255);
        int wA = Math.clamp(Math.round(alpha * 255f), 0, 255);
        float size = (0.65f + ease * 1.45f) * scale;

        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 60.0f + age * 12.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(i * 45.0f));
            poseStack.scale(size, 1.0f, size);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(HIT_SPARK_TEX, false),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, 255, 255, 255, wA));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(HIT_SPARK_TEX),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.25f, r, g, b, 255));
            poseStack.popPose();
        }
    }

    private void renderJudgmentCut(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                   float scale, int color) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float alpha = (t < 0.2f ? (t / 0.2f) : (1.0f - (t - 0.2f) / 0.8f)) * 0.98f;
        if (alpha <= 0.02f) return;

        int r = Math.clamp(Math.round(((color >> 16) & 0xFF) * alpha), 0, 255);
        int g = Math.clamp(Math.round(((color >> 8) & 0xFF) * alpha), 0, 255);
        int b = Math.clamp(Math.round((color & 0xFF) * alpha), 0, 255);
        int wA = Math.clamp(Math.round(alpha * 255f), 0, 255);
        float size = (3.4f + t * 2.2f) * scale;

        for (int i = 0; i < 6; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0f, 1.4f, 0.0f);
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 30.0f + age * 14.0f));
            poseStack.mulPose(Axis.XP.rotationDegrees(28.0f * (i - 2.5f)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(age * 16.0f * (i % 2 == 0 ? 1f : -1f)));
            poseStack.scale(size, 1.0f, size);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(JUDGMENT_TEX, false),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, 255, 255, 255, wA));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(JUDGMENT_TEX),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.1f, r, g, b, 255));
            poseStack.popPose();
        }
    }

    private void renderSlashArc(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                float scale, int color, int variant, float yaw, float pitch) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float ease = 1.0f - (1.0f - t) * (1.0f - t);
        float alpha = (1.0f - t * t) * 0.98f;
        if (alpha <= 0.02f) return;

        float rf = ((color >> 16) & 0xFF) / 255f;
        float gf = ((color >> 8) & 0xFF) / 255f;
        float bf = (color & 0xFF) / 255f;

        int comboStep = variant & 0x3;
        boolean useLotus = (variant & 16) != 0;
        boolean useXCross = (variant & 32) != 0;
        Identifier tex = useLotus ? LOTUS_LASH_TEX : SLASH_ARC_TEX;

        if (useXCross) {
            float size = (2.6f + ease * 2.2f) * scale;
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0f + pitch * 0.5f));
            poseStack.scale(size, 1.0f, size);
            int r = Math.clamp(Math.round(rf * 255f), 0, 255);
            int g = Math.clamp(Math.round(gf * 255f), 0, 255);
            int b = Math.clamp(Math.round(bf * 255f), 0, 255);
            int a = Math.clamp(Math.round(alpha * 255f), 0, 255);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(SLASH_X_TEX, false),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, r, g, b, a));
            int wr = Math.clamp(Math.round(255f * alpha), 0, 255);
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(SLASH_X_TEX),
                    (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 0.94f, wr, wr, wr, 255));
            poseStack.popPose();
        }

        float rollDeg = switch (comboStep) {
            case 0 -> -26.0f;
            case 1 -> 28.0f;
            case 2 -> 4.0f;
            default -> 88.0f;
        };
        float sweepDir = (comboStep == 1) ? -1.0f : 1.0f;
        float sweepRot = sweepDir * (-58.0f + ease * 136.0f);
        float radius = (2.45f + ease * 1.45f) * scale;

        drawSingleSlashPlane(poseStack, collector, tex, yaw, pitch, rollDeg, sweepRot, radius, rf, gf, bf, alpha);
        drawSingleSlashPlane(poseStack, collector, tex, yaw, pitch, rollDeg + 6.0f, sweepRot - sweepDir * 14.0f, radius * 1.16f, rf, gf, bf, alpha * 0.58f);
        if (comboStep >= 2) {
            drawSingleSlashPlane(poseStack, collector, tex, yaw, pitch, rollDeg + 82.0f, sweepRot * 0.85f, radius * 1.08f, 1.0f, 1.0f, 1.0f, alpha * 0.85f);
        }
    }

    private void drawSingleSlashPlane(PoseStack poseStack, SubmitNodeCollector collector, Identifier tex, float yaw, float pitch,
                                      float rollDeg, float sweepRot, float radius, float rf, float gf, float bf, float alpha) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch * 0.65f));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rollDeg));
        poseStack.mulPose(Axis.YP.rotationDegrees(sweepRot));
        poseStack.scale(radius, 1.0f, radius);

        int r = Math.clamp(Math.round(rf * 255f), 0, 255);
        int g = Math.clamp(Math.round(gf * 255f), 0, 255);
        int b = Math.clamp(Math.round(bf * 255f), 0, 255);
        int a = Math.clamp(Math.round(alpha * 255f), 0, 255);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(tex, false),
                (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, r, g, b, a));

        int wr = Math.clamp(Math.round(255f * alpha), 0, 255);
        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(tex),
                (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 0.94f, wr, wr, wr, 255));
        poseStack.popPose();
    }

    private void renderCinematicMagicCircle(PoseStack poseStack, SubmitNodeCollector collector, float age, int maxLife,
                                            float scale, int color, int variant) {
        float t = Math.clamp(age / Math.max(1.0f, maxLife), 0.0f, 1.0f);
        float enter = Math.min(1.0f, age / 10.0f);
        float enterEase = 1.0f - (1.0f - enter) * (1.0f - enter) * (1.0f - enter);
        float fadeOut = t > 0.78f ? Math.max(0.0f, 1.0f - (t - 0.78f) / 0.22f) : 1.0f;
        float alpha = Math.min(0.96f, enterEase * fadeOut);
        if (alpha <= 0.01f) return;

        Identifier tex = switch (variant) {
            case SkillEffectEntity.CIRCLE_ULT_HAMMER -> MAGIC_HAMMER;
            case SkillEffectEntity.CIRCLE_ULT_VINE -> MAGIC_VINE;
            case SkillEffectEntity.CIRCLE_ULT_TIGER -> MAGIC_TIGER;
            default -> MAGIC_SWORD;
        };

        float baseR = 9.2f * scale * (0.25f + 0.75f * enterEase);

        renderWorldFlatCircle(poseStack, collector, tex, age * 1.15f, baseR, 0.10f, 0xFFFFFFFF, alpha);
        renderWorldFlatCircle(poseStack, collector, tex, -age * 2.1f, baseR * 0.62f, 0.16f, color, alpha * 0.85f);

        float pillarFade = t < 0.65f ? (0.45f + 0.55f * (float) Math.sin(age * 0.35f)) : fadeOut;
        renderWorldLightPillar(poseStack, collector, age, 2.2f * scale * (0.5f + 0.5f * enterEase),
                32.0f, color, alpha * pillarFade * 0.82f);

        renderSwirlingRunes(poseStack, collector, age, baseR * 0.52f, 5.2f * enterEase, color, alpha * 0.88f);
    }

    public static void renderWorldFlatCircle(PoseStack poseStack, SubmitNodeCollector collector, Identifier tex,
                                             float rotDeg, float radius, float yOff, int color, float alpha) {
        poseStack.pushPose();
        poseStack.translate(0.0f, yOff, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotDeg));
        poseStack.scale(radius, 1.0f, radius);
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        int a = Math.clamp(Math.round(alpha * 255f), 0, 255);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(tex, false),
                (pose, consumer) -> SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 1.0f, r, g, b, a));
        poseStack.popPose();
    }

    private void renderWorldLightPillar(PoseStack poseStack, SubmitNodeCollector collector, float age,
                                        float radius, float height, int color, float alpha) {
        if (alpha <= 0.01f) return;
        int r = Math.clamp(Math.round(((color >> 16) & 0xFF) * alpha), 0, 255);
        int g = Math.clamp(Math.round(((color >> 8) & 0xFF) * alpha), 0, 255);
        int b = Math.clamp(Math.round((color & 0xFF) * alpha), 0, 255);
        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(age * 2.5f + i * 60.0f));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(LIGHT_PILLAR_TEX), (pose, consumer) -> {

                consumer.addVertex(pose, -radius, height, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, -radius, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, radius, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, radius, height, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);

                consumer.addVertex(pose, radius, height, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, radius, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, -radius, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, -radius, height, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            });
            poseStack.popPose();
        }
    }

    private void renderSwirlingRunes(PoseStack poseStack, SubmitNodeCollector collector, float age,
                                     float radius, float height, int color, float alpha) {
        if (alpha <= 0.02f) return;
        int r = Math.clamp(Math.round(((color >> 16) & 0xFF) * alpha), 0, 255);
        int g = Math.clamp(Math.round(((color >> 8) & 0xFF) * alpha), 0, 255);
        int b = Math.clamp(Math.round((color & 0xFF) * alpha), 0, 255);

        int panels = 8;
        float halfW = (float) (radius * Math.PI / panels);
        for (int i = 0; i < panels; i++) {
            float deg = age * 2.2f + i * (360.0f / panels);
            float yRise = ((age * 0.08f + i * 0.45f) % 2.4f);
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(deg));
            poseStack.translate(0.0f, 0.6f + yRise, radius);
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(ANCIENT_RUNES_TEX), (pose, consumer) -> {
                float h = height * 0.52f;
                consumer.addVertex(pose, -halfW, h, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, -halfW, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, halfW, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
                consumer.addVertex(pose, halfW, h, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);

                consumer.addVertex(pose, halfW, h, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, halfW, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, -halfW, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
                consumer.addVertex(pose, -halfW, h, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
            });
            poseStack.popPose();
        }
    }

    private static Identifier circleTexForColor(int color) {
        int r = (color >> 16) & 0xFF;
        int g = (color >> 8) & 0xFF;
        int b = color & 0xFF;
        if (r > 200 && g > 140 && b < 120) return MAGIC_TIGER;
        if (g > 180 && b > 140 && r < 100) return MAGIC_VINE;
        if (r > 120 && b > 180 && g < 120) return MAGIC_HAMMER;
        return MAGIC_SWORD;
    }

    @Override
    public RenderType getRenderType(R renderState, Identifier texture) {
        int kind = renderState.getOrDefaultGeckolibData(EFFECT_KIND, SkillEffectEntity.KIND_ENERGY_WAVE);
        if (kind == SkillEffectEntity.KIND_EARTH_SHATTER) {
            return RenderTypes.entityTranslucent(texture, false);
        }
        return RenderTypes.entityTranslucentEmissive(texture, false);
    }

    @Override
    public int getRenderColor(SkillEffectEntity animatable, Void relatedObject, float partialTick) {
        if (animatable.getKind() == SkillEffectEntity.KIND_AVATAR_HAOTIAN) {

            double pulse = 0.5 + 0.5 * Math.sin((animatable.tickCount + partialTick) * 0.16);
            int alpha = 136 + (int) Math.round(36 * pulse);
            return (alpha << 24) | 0xFF3434;
        }
        if (animatable.getKind() == SkillEffectEntity.KIND_DEATH_GOD_DOMAIN) {
            if (animatable.getVariant() == 0) {
                float t = Math.clamp(animatable.tickCount / Math.max(1.0f, animatable.getMaxLifeTicks()), 0.0f, 1.0f);
                int a = Math.clamp(Math.round((1.0f - t * t) * 245f), 0, 255);
                return (a << 24) | 0xFFFFFF;
            }
            return 0xEAFFFFFF;
        }
        if (animatable.getKind() == SkillEffectEntity.KIND_DOMAIN_AURA) {
            return animatable.getEffectColor();
        }
        return 0xFFFFFFFF;
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<R> renderPassInfo) {

        super.adjustRenderPose(renderPassInfo);
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<R> renderPassInfo, float widthScale, float heightScale) {
        float s = renderPassInfo.getOrDefaultGeckolibData(EFFECT_SCALE, 1.0f);
        super.scaleModelForRender(renderPassInfo, widthScale * s, heightScale * s);
    }

    private static String modelNameForKind(int kind) {
        return switch (kind) {
            case SkillEffectEntity.KIND_FALLING_HAMMER -> "skill_falling_hammer";
            case SkillEffectEntity.KIND_VINE_PRISON -> "skill_vine_prison";
            case SkillEffectEntity.KIND_FLYING_SWORD -> "skill_flying_sword";
            case SkillEffectEntity.KIND_DOMAIN_AURA -> "skill_domain_aura";
            case SkillEffectEntity.KIND_DEATH_GOD_DOMAIN -> "skill_death_god_domain";
            case SkillEffectEntity.KIND_METEOR_ORB -> "skill_meteor_rain";
            case SkillEffectEntity.KIND_EARTH_SHATTER -> "skill_earth_shatter";
            case SkillEffectEntity.KIND_SWORD_RAIN -> "skill_sword_rain";
            case SkillEffectEntity.KIND_AVATAR_HAOTIAN -> "avatar_haotian_hammer";
            case SkillEffectEntity.KIND_AVATAR_BLUE_SILVER -> "avatar_blue_silver";
            case SkillEffectEntity.KIND_AVATAR_WHITE_TIGER -> "avatar_white_tiger";
            case SkillEffectEntity.KIND_AVATAR_SEVEN_KILL -> "avatar_seven_kill";
            default -> "skill_tiger_wave";
        };
    }

    private static final class MultiSkillGeoModel extends GeoModel<SkillEffectEntity> {
        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            int kind = renderState.getOrDefaultGeckolibData(EFFECT_KIND, SkillEffectEntity.KIND_ENERGY_WAVE);
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "entity/" + modelNameForKind(kind));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            int kind = renderState.getOrDefaultGeckolibData(EFFECT_KIND, SkillEffectEntity.KIND_ENERGY_WAVE);
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/entity/" + modelNameForKind(kind) + ".png");
        }

        @Override
        public Identifier getAnimationResource(SkillEffectEntity animatable) {
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "entity/" + modelNameForKind(animatable.getKind()));
        }
    }
}
