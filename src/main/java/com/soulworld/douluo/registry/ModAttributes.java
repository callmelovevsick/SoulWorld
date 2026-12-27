package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, SoulWorldMod.MOD_ID);

    public static final DeferredHolder<Attribute, Attribute> MAX_SOUL_POWER = ATTRIBUTES.register("max_soul_power",
            () -> new RangedAttribute("attribute.soulworld.max_soul_power", 100.0, 50.0, 1000000.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> MAX_MENTAL_POWER = ATTRIBUTES.register("max_mental_power",
            () -> new RangedAttribute("attribute.soulworld.max_mental_power", 100.0, 50.0, 1000000.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> CRIT_CHANCE = ATTRIBUTES.register("crit_chance",
            () -> new RangedAttribute("attribute.soulworld.crit_chance", 5.0, 0.0, 100.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> CRIT_DAMAGE = ATTRIBUTES.register("crit_damage",
            () -> new RangedAttribute("attribute.soulworld.crit_damage", 150.0, 100.0, 500.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> ARMOR_PENETRATION = ATTRIBUTES.register("armor_penetration",
            () -> new RangedAttribute("attribute.soulworld.armor_penetration", 0.0, 0.0, 100.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> TRUE_DAMAGE = ATTRIBUTES.register("true_damage",
            () -> new RangedAttribute("attribute.soulworld.true_damage", 0.0, 0.0, 1000.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> LIFESTEAL = ATTRIBUTES.register("lifesteal",
            () -> new RangedAttribute("attribute.soulworld.lifesteal", 0.0, 0.0, 80.0).setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> DODGE_CHANCE = ATTRIBUTES.register("dodge_chance",
            () -> new RangedAttribute("attribute.soulworld.dodge_chance", 0.0, 0.0, 60.0).setSyncable(true));

    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(ModAttributes::onModifyAttributes);
    }

    private static void onModifyAttributes(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, MAX_SOUL_POWER);
        event.add(EntityType.PLAYER, MAX_MENTAL_POWER);
        event.add(EntityType.PLAYER, CRIT_CHANCE);
        event.add(EntityType.PLAYER, CRIT_DAMAGE);
        event.add(EntityType.PLAYER, ARMOR_PENETRATION);
        event.add(EntityType.PLAYER, TRUE_DAMAGE);
        event.add(EntityType.PLAYER, LIFESTEAL);
        event.add(EntityType.PLAYER, DODGE_CHANCE);
    }

    private ModAttributes() {}
}
