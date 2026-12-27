package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.menu.SoulStatusMenu;
import com.soulworld.douluo.network.ModNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SoulStatusMenu>> SOUL_STATUS_MENU =
            MENUS.register("soul_status_menu", () -> IMenuTypeExtension.create((id, inv, buf) -> new SoulStatusMenu(id, inv)));

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
        ModNetworking.openStatusMenuHandler = player -> player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new SoulStatusMenu(id, inv),
                Component.translatable("screen.soulworld.status_title")
        ));
    }

    private ModMenus() {}
}
