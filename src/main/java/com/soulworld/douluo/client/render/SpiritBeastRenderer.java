package com.soulworld.douluo.client.render;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.entity.beast.SpiritBeastEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

public class SpiritBeastRenderer<T extends SpiritBeastEntity, R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> {
    private static final DataTicket<Integer> AGE_YEARS = DataTicket.create("soulworld_beast_age", Integer.class);

    public SpiritBeastRenderer(EntityRendererProvider.Context context, String beastModelName) {
        super(context, new DefaultedEntityGeoModel<>(Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, beastModelName)));
    }

    @Override
    public void addRenderData(T animatable, Void relatedObject, R renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(AGE_YEARS, animatable.getAgeYears());
    }

    @Override
    public int getRenderColor(T animatable, Void relatedObject, float partialTick) {
        if (animatable.isSoulRemnant()) {
            return 0xCC70E6FF;
        }
        return super.getRenderColor(animatable, relatedObject, partialTick);
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<R> renderPassInfo, float widthScale, float heightScale) {
        int ageYears = renderPassInfo.getOrDefaultGeckolibData(AGE_YEARS, 100);
        float ageScale = (float) Math.min(1.65, 0.88 + Math.log10(Math.max(10, ageYears)) * 0.13);
        super.scaleModelForRender(renderPassInfo, widthScale * ageScale, heightScale * ageScale);
    }
}
