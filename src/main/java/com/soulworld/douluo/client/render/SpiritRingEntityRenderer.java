package com.soulworld.douluo.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.soulworld.douluo.core.model.SpiritRingTier;
import com.soulworld.douluo.entity.ring.SpiritRingEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;

public class SpiritRingEntityRenderer extends EntityRenderer<SpiritRingEntity, SpiritRingEntityRenderer.RingState> {
    public SpiritRingEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public RingState createRenderState() {
        return new RingState();
    }

    @Override
    public void extractRenderState(SpiritRingEntity entity, RingState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.tier = entity.getTier();
        state.locked = entity.isLocked();
    }

    @Override
    public void submit(RingState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        float bob = (float) Math.sin(state.ageInTicks * 0.08f) * 0.14f;
        float radius = state.tier.renderScale() * (state.locked ? 0.90f : 1.15f);
        float alpha = state.locked ? 0.65f : 0.96f;
        SpiritRingRenderLayer.renderTierSpiritRing(poseStack, collector, state.ageInTicks * 1.4f,
                state.tier, radius, 0.65f + bob, 16.0f, alpha);
    }

    public static class RingState extends EntityRenderState {
        public SpiritRingTier tier = SpiritRingTier.YELLOW;
        public boolean locked = false;
    }
}
