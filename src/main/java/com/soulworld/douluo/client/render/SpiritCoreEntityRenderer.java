package com.soulworld.douluo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.soulworld.douluo.entity.ring.SpiritCoreEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;

public class SpiritCoreEntityRenderer extends EntityRenderer<SpiritCoreEntity, EntityRenderState> {
    public SpiritCoreEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        poseStack.pushPose();
        poseStack.translate(0.0f, 0.45f, 0.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.ageInTicks * 4.0f));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
        poseStack.scale(0.45f, 0.45f, 0.45f);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(SpiritRingRenderLayer.SOUL_RING_TEXTURE), (pose, consumer) -> {
            SpiritRingRenderLayer.drawDoubleSidedQuad(pose, consumer, 0.9f, 95, 225, 255, 220);
        });
        poseStack.popPose();
    }
}
