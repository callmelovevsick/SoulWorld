package com.soulworld.douluo.item;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.MartialSoulType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class MartialSoulWeaponItem extends Item implements GeoItem {
    private final MartialSoulType soulType;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");

    public MartialSoulWeaponItem(MartialSoulType soulType, Properties properties) {
        super(properties);
        this.soulType = soulType;
    }

    public MartialSoulType getSoulType() {
        return soulType;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("idle_controller", 0, state -> state.setAndContinue(IDLE_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoItemRenderer<MartialSoulWeaponItem> renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (this.renderer == null) {
                    String modelName = soulType == MartialSoulType.WHITE_TIGER ? "white_tiger_claws" : soulType.id();
                    this.renderer = new GeoItemRenderer<>(new DefaultedItemGeoModel<>(
                            Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, modelName)
                    ));
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.soulworld.martial_soul_weapon",
                Component.translatable(soulType.translationKey())).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable(soulType.descriptionKey()).withStyle(ChatFormatting.GRAY));
    }
}
