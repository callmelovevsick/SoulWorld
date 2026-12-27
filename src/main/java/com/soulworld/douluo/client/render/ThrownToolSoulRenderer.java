package com.soulworld.douluo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.entity.projectile.ThrownToolSoulEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class ThrownToolSoulRenderer<R extends EntityRenderState & GeoRenderState> extends GeoEntityRenderer<ThrownToolSoulEntity, R> {
    private static final Identifier HAKI_LIGHTNING_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/haki_lightning.png");
    private static final Identifier LIGHT_PILLAR_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/light_pillar.png");
    private static final Identifier DEATH_GOD_SPHERE_TEX = Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/vfx/death_god_sphere.png");

    private static final DataTicket<String> SOUL_ID = DataTicket.create("thrown_soul_id", String.class);
    private static final DataTicket<Boolean> EMBEDDED = DataTicket.create("thrown_embedded", Boolean.class);
    private static final DataTicket<Float> DIR_X = DataTicket.create("thrown_dx", Float.class);
    private static final DataTicket<Float> DIR_Y = DataTicket.create("thrown_dy", Float.class);
    private static final DataTicket<Float> DIR_Z = DataTicket.create("thrown_dz", Float.class);
    private static final DataTicket<Float> TWIST = DataTicket.create("thrown_twist", Float.class);
    private static final DataTicket<Float> HIT_DX = DataTicket.create("thrown_hdx", Float.class);
    private static final DataTicket<Float> HIT_DY = DataTicket.create("thrown_hdy", Float.class);
    private static final DataTicket<Float> HIT_DZ = DataTicket.create("thrown_hdz", Float.class);

    public ThrownToolSoulRenderer(EntityRendererProvider.Context context) {
        super(context, new ThrownToolGeoModel());
    }

    @Override
    public void addRenderData(ThrownToolSoulEntity animatable, Void relatedObject, R renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SOUL_ID, animatable.getSoulId());
        renderState.addGeckolibData(EMBEDDED, animatable.isEmbedded());
        renderState.addGeckolibData(DIR_X, animatable.getDirX());
        renderState.addGeckolibData(DIR_Y, animatable.getDirY());
        renderState.addGeckolibData(DIR_Z, animatable.getDirZ());
        renderState.addGeckolibData(TWIST, animatable.getTwistYaw());
        var hit = animatable.getHitPoint();
        renderState.addGeckolibData(HIT_DX, (float) (hit.x - animatable.getX()));
        renderState.addGeckolibData(HIT_DY, (float) (hit.y - animatable.getY()));
        renderState.addGeckolibData(HIT_DZ, (float) (hit.z - animatable.getZ()));
    }

    @Override
    protected AABB getBoundingBoxForCulling(ThrownToolSoulEntity entity) {

        return super.getBoundingBoxForCulling(entity).inflate(8.5);
    }

    @Override
    protected void applyRotations(RenderPassInfo<R> renderPassInfo, PoseStack poseStack, float nativeScale) {

        R rs = renderPassInfo.renderState();
        float dx = rs.getOrDefaultGeckolibData(DIR_X, 0.0f);
        float dy = rs.getOrDefaultGeckolibData(DIR_Y, -1.0f);
        float dz = rs.getOrDefaultGeckolibData(DIR_Z, 0.0f);
        float twist = rs.getOrDefaultGeckolibData(TWIST, 0.0f);

        Vector3f dir = new Vector3f(dx, dy, dz);
        if (dir.lengthSquared() < 1e-4f) {
            dir.set(0.0f, -1.0f, 0.0f);
        }
        dir.normalize();
        Quaternionf q = new Quaternionf().rotateTo(new Vector3f(0.0f, 1.0f, 0.0f), dir);
        q.rotateY((float) Math.toRadians(-twist));
        poseStack.mulPose(q);
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<R> renderPassInfo, float widthScale, float heightScale) {
        String id = renderPassInfo.getOrDefaultGeckolibData(SOUL_ID, "haotian_hammer");
        float s = "haotian_hammer".equals(id) ? 1.38f : 1.28f;
        super.scaleModelForRender(renderPassInfo, widthScale * s, heightScale * s);
    }

    @Override
    public RenderType getRenderType(R renderState, Identifier texture) {
        return RenderTypes.entityTranslucent(texture, false);
    }

    @Override
    public void submit(R renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {

        super.submit(renderState, poseStack, collector, camera);

        boolean embedded = renderState.getOrDefaultGeckolibData(EMBEDDED, false);
        if (!embedded) return;

        String soulId = renderState.getOrDefaultGeckolibData(SOUL_ID, "haotian_hammer");
        boolean hammer = "haotian_hammer".equals(soulId);
        float hdx = renderState.getOrDefaultGeckolibData(HIT_DX, 0.0f);
        float hdy = renderState.getOrDefaultGeckolibData(HIT_DY, 0.0f);
        float hdz = renderState.getOrDefaultGeckolibData(HIT_DZ, 0.0f);
        float age = renderState.ageInTicks;

        int cr = hammer ? 235 : 70;
        int cg = hammer ? 45 : 210;
        int cb = hammer ? 65 : 255;
        float pulse = 0.84f + 0.16f * (float) Math.sin(age * 0.18f);

        poseStack.pushPose();

        poseStack.translate(hdx, hdy + 0.18f, hdz);

        float haloR = (hammer ? 3.8f : 3.4f) * (0.96f + 0.04f * (float) Math.sin(age * 0.14f));
        poseStack.pushPose();
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(age * 1.4f));
        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(DEATH_GOD_SPHERE_TEX),
                (pose, vc) -> SkillEffectRenderer.drawTexturedSpectralSphere(pose, vc, haloR, 14, 9,
                        Math.round(cr * 0.42f * pulse), Math.round(cg * 0.42f * pulse), Math.round(cb * 0.42f * pulse), 255));
        poseStack.popPose();

        int arcR = Math.round(cr * pulse);
        int arcG = Math.round(cg * pulse);
        int arcB = Math.round(cb * pulse);
        for (int i = 0; i < 4; i++) {
            float deg = age * (i % 2 == 0 ? 4.2f : -3.4f) + i * 45.0f;
            float arcLen = 2.6f + 0.35f * (float) Math.sin(age * 0.35f + i * 1.7f);
            float arcH = 1.65f + 0.25f * (float) Math.cos(age * 0.4f + i);
            poseStack.pushPose();
            poseStack.translate(0.0f, 0.08f, 0.0f);
            poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(deg));
            collector.submitCustomGeometry(poseStack, RenderTypes.eyes(HAKI_LIGHTNING_TEX), (pose, vc) -> {
                drawVerticalBolt(pose, vc, arcLen, arcH, arcR, arcG, arcB);
            });
            poseStack.popPose();
        }

        SkillEffectRenderer.renderWorldFlatCircle(poseStack, collector, HAKI_LIGHTNING_TEX,
                age * 2.6f, haloR * 0.92f, 0.12f, hammer ? 0xFFEF4444 : 0xFF38BDF8, 0.65f * pulse);

        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(LIGHT_PILLAR_TEX), (pose, vc) -> {
            drawVerticalBolt(pose, vc, 0.65f, 3.8f, arcR / 2, arcG / 2, arcB / 2);
        });

        poseStack.popPose();
    }

    private static void drawVerticalBolt(PoseStack.Pose pose, VertexConsumer vc, float halfW, float h, int r, int g, int b) {
        vc.addVertex(pose, -halfW, h, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
        vc.addVertex(pose, -halfW, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
        vc.addVertex(pose, halfW, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);
        vc.addVertex(pose, halfW, h, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, 1f);

        vc.addVertex(pose, halfW, h, 0f).setColor(r, g, b, 255).setUv(1f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
        vc.addVertex(pose, halfW, 0f, 0f).setColor(r, g, b, 255).setUv(1f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
        vc.addVertex(pose, -halfW, 0f, 0f).setColor(r, g, b, 255).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
        vc.addVertex(pose, -halfW, h, 0f).setColor(r, g, b, 255).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0f, 0f, -1f);
    }

    private static final class ThrownToolGeoModel extends GeoModel<ThrownToolSoulEntity> {
        @Override
        public Identifier getModelResource(GeoRenderState renderState) {
            String id = renderState.getOrDefaultGeckolibData(SOUL_ID, "haotian_hammer");
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "item/" + id);
        }

        @Override
        public Identifier getTextureResource(GeoRenderState renderState) {
            String id = renderState.getOrDefaultGeckolibData(SOUL_ID, "haotian_hammer");
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "textures/item/" + id + ".png");
        }

        @Override
        public Identifier getAnimationResource(ThrownToolSoulEntity animatable) {
            return Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, "item/" + animatable.getSoulId());
        }
    }
}
