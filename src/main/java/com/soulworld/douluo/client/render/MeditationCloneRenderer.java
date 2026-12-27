package com.soulworld.douluo.client.render;

import com.soulworld.douluo.entity.clone.MeditationCloneEntity;
import com.zigythebird.playeranim.accessors.IAvatarAnimationState;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

public class MeditationCloneRenderer extends LivingEntityRenderer<MeditationCloneEntity, AvatarRenderState, PlayerModel> {
    private final PlayerSkinRenderCache skinCache;
    private final PlayerModel wideModel;
    private final PlayerModel slimModel;

    public MeditationCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.skinCache = context.getPlayerSkinRenderCache();
        this.wideModel = this.model;
        this.slimModel = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.addLayer(new SpiritRingRenderLayer(this));
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new AvatarRenderState();
    }

    @Override
    public void extractRenderState(MeditationCloneEntity entity, AvatarRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.id = entity.getId();
        PlayerSkinRenderCache.RenderInfo info = skinCache.getOrDefault(entity.getCloneProfile());
        state.skin = info.playerSkin();
        state.showHat = true;
        state.showJacket = true;
        state.showLeftPants = true;
        state.showRightPants = true;
        state.showLeftSleeve = true;
        state.showRightSleeve = true;
        state.showCape = false;
        this.model = state.skin.model() == PlayerModelType.SLIM ? slimModel : wideModel;
        if (state instanceof IAvatarAnimationState animState) {
            animState.playerAnimLib$setAnimManager(PlayerAnimationAccess.getPlayerAnimManager(entity));
        }
    }

    @Override
    public Identifier getTextureLocation(AvatarRenderState state) {
        return state.skin.body().texturePath();
    }
}
