package com.soulworld.douluo.registry;

import com.soulworld.douluo.SoulWorldMod;
import com.soulworld.douluo.core.model.BeastAffinity;
import com.soulworld.douluo.core.model.MartialSoulType;
import com.soulworld.douluo.core.model.SpiritBoneSlot;
import com.soulworld.douluo.item.AwakeningCrystalItem;
import com.soulworld.douluo.item.DouluoCodexItem;
import com.soulworld.douluo.item.MartialSoulWeaponItem;
import com.soulworld.douluo.item.SkillSealItem;
import com.soulworld.douluo.item.SoulBoneItem;
import com.soulworld.douluo.item.SpiritEssenceItem;
import com.soulworld.douluo.item.SpiritRingCoreItem;
import com.soulworld.douluo.skills.SkillDefinitions;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SoulWorldMod.MOD_ID);

    public static final DeferredItem<AwakeningCrystalItem> AWAKENING_CRYSTAL = ITEMS.registerItem("awakening_crystal",
            AwakeningCrystalItem::new, props -> props.stacksTo(16).rarity(Rarity.RARE));

    public static final DeferredItem<DouluoCodexItem> DOULUO_CODEX = ITEMS.registerItem("douluo_codex",
            DouluoCodexItem::new, props -> props.stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<SpiritEssenceItem> SPIRIT_ESSENCE = ITEMS.registerItem("spirit_essence",
            SpiritEssenceItem::new, props -> props.stacksTo(64).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<MartialSoulWeaponItem> HAOTIAN_HAMMER = ITEMS.registerItem("haotian_hammer",
            props -> new MartialSoulWeaponItem(MartialSoulType.HAOTIAN_HAMMER, props),
            props -> props.stacksTo(1).rarity(Rarity.EPIC).sword(ToolMaterial.NETHERITE, 7.0f, -2.9f));

    public static final DeferredItem<MartialSoulWeaponItem> BLUE_SILVER_GRASS = ITEMS.registerItem("blue_silver_grass",
            props -> new MartialSoulWeaponItem(MartialSoulType.BLUE_SILVER_GRASS, props),
            props -> props.stacksTo(1).rarity(Rarity.RARE).sword(ToolMaterial.DIAMOND, 3.0f, -2.0f));

    public static final DeferredItem<MartialSoulWeaponItem> WHITE_TIGER_CLAWS = ITEMS.registerItem("white_tiger_claws",
            props -> new MartialSoulWeaponItem(MartialSoulType.WHITE_TIGER, props),
            props -> props.stacksTo(1).rarity(Rarity.EPIC).sword(ToolMaterial.NETHERITE, 5.5f, -1.8f));

    public static final DeferredItem<MartialSoulWeaponItem> SEVEN_KILL_SWORD = ITEMS.registerItem("seven_kill_sword",
            props -> new MartialSoulWeaponItem(MartialSoulType.SEVEN_KILL_SWORD, props),
            props -> props.stacksTo(1).rarity(Rarity.EPIC).sword(ToolMaterial.NETHERITE, 6.5f, -2.2f));

    public static final DeferredItem<SoulBoneItem> HEAD_SOUL_BONE = registerBone("head_soul_bone", SpiritBoneSlot.HEAD);
    public static final DeferredItem<SoulBoneItem> TORSO_SOUL_BONE = registerBone("torso_soul_bone", SpiritBoneSlot.TORSO);
    public static final DeferredItem<SoulBoneItem> LEFT_ARM_SOUL_BONE = registerBone("left_arm_soul_bone", SpiritBoneSlot.LEFT_ARM);
    public static final DeferredItem<SoulBoneItem> RIGHT_ARM_SOUL_BONE = registerBone("right_arm_soul_bone", SpiritBoneSlot.RIGHT_ARM);
    public static final DeferredItem<SoulBoneItem> LEFT_LEG_SOUL_BONE = registerBone("left_leg_soul_bone", SpiritBoneSlot.LEFT_LEG);
    public static final DeferredItem<SoulBoneItem> RIGHT_LEG_SOUL_BONE = registerBone("right_leg_soul_bone", SpiritBoneSlot.RIGHT_LEG);
    public static final DeferredItem<SoulBoneItem> EXTERNAL_SOUL_BONE = registerBone("external_soul_bone", SpiritBoneSlot.EXTERNAL);

    public static final DeferredItem<SpiritRingCoreItem> MANDALA_SNAKE_CORE = registerCore("mandala_snake_core", BeastAffinity.VENOM);
    public static final DeferredItem<SpiritRingCoreItem> GHOST_TIGER_CORE = registerCore("ghost_tiger_core", BeastAffinity.SHADOW);
    public static final DeferredItem<SpiritRingCoreItem> TITAN_APE_CORE = registerCore("titan_ape_core", BeastAffinity.GRAVITY);
    public static final DeferredItem<SpiritRingCoreItem> ICE_SCORPION_CORE = registerCore("ice_scorpion_core", BeastAffinity.FROST);
    public static final DeferredItem<SpiritRingCoreItem> DARK_GOLDEN_BEAR_CORE = registerCore("dark_golden_bear_core", BeastAffinity.DARK_GOLD);

    public static final DeferredItem<SpawnEggItem> MANDALA_SNAKE_EGG = ITEMS.registerItem("mandala_snake_spawn_egg",
            SpawnEggItem::new, props -> props.spawnEgg(ModEntities.MANDALA_SNAKE.get()));

    public static final DeferredItem<SpawnEggItem> GHOST_TIGER_EGG = ITEMS.registerItem("ghost_tiger_spawn_egg",
            SpawnEggItem::new, props -> props.spawnEgg(ModEntities.GHOST_TIGER.get()));

    public static final DeferredItem<SpawnEggItem> TITAN_APE_EGG = ITEMS.registerItem("titan_ape_spawn_egg",
            SpawnEggItem::new, props -> props.spawnEgg(ModEntities.TITAN_APE.get()));

    public static final DeferredItem<SpawnEggItem> ICE_SCORPION_EGG = ITEMS.registerItem("ice_scorpion_spawn_egg",
            SpawnEggItem::new, props -> props.spawnEgg(ModEntities.ICE_SCORPION.get()));

    public static final DeferredItem<SpawnEggItem> DARK_GOLDEN_BEAR_EGG = ITEMS.registerItem("dark_golden_bear_spawn_egg",
            SpawnEggItem::new, props -> props.spawnEgg(ModEntities.DARK_GOLDEN_BEAR.get()));

    public static final Map<String, DeferredItem<SkillSealItem>> SKILL_SEALS = new LinkedHashMap<>();

    static {
        for (SkillDefinitions.SkillSpec spec : SkillDefinitions.allSkills()) {
            String sid = spec.skillId();
            DeferredItem<SkillSealItem> seal = ITEMS.registerItem("skill_" + sid,
                    props -> new SkillSealItem(sid, props),
                    props -> props.stacksTo(1).rarity(spec.isBeastVariant() ? Rarity.EPIC : Rarity.RARE));
            SKILL_SEALS.put(sid, seal);
        }
    }

    private static DeferredItem<SoulBoneItem> registerBone(String name, SpiritBoneSlot slot) {
        return ITEMS.registerItem(name, props -> new SoulBoneItem(slot, props),
                props -> props.stacksTo(1).rarity(Rarity.EPIC));
    }

    private static DeferredItem<SpiritRingCoreItem> registerCore(String name, BeastAffinity affinity) {
        return ITEMS.registerItem(name, props -> new SpiritRingCoreItem(affinity, props),
                props -> props.stacksTo(16).rarity(Rarity.RARE));
    }

    public static Item getSoulWeaponItem(MartialSoulType type) {
        return switch (type) {
            case HAOTIAN_HAMMER -> HAOTIAN_HAMMER.get();
            case BLUE_SILVER_GRASS -> BLUE_SILVER_GRASS.get();
            case WHITE_TIGER -> WHITE_TIGER_CLAWS.get();
            case SEVEN_KILL_SWORD -> SEVEN_KILL_SWORD.get();
        };
    }

    public static Item getBoneItem(SpiritBoneSlot slot) {
        return switch (slot) {
            case HEAD -> HEAD_SOUL_BONE.get();
            case TORSO -> TORSO_SOUL_BONE.get();
            case LEFT_ARM -> LEFT_ARM_SOUL_BONE.get();
            case RIGHT_ARM -> RIGHT_ARM_SOUL_BONE.get();
            case LEFT_LEG -> LEFT_LEG_SOUL_BONE.get();
            case RIGHT_LEG -> RIGHT_LEG_SOUL_BONE.get();
            case EXTERNAL -> EXTERNAL_SOUL_BONE.get();
        };
    }

    public static Item getRingCoreItem(BeastAffinity affinity) {
        return switch (affinity) {
            case VENOM -> MANDALA_SNAKE_CORE.get();
            case SHADOW -> GHOST_TIGER_CORE.get();
            case GRAVITY -> TITAN_APE_CORE.get();
            case FROST -> ICE_SCORPION_CORE.get();
            case DARK_GOLD -> DARK_GOLDEN_BEAR_CORE.get();
        };
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    private ModItems() {}
}
