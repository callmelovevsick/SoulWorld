package com.soulworld.douluo.worldgen;

import com.soulworld.douluo.SoulWorldMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class SpiritBeastForestZone {
    public static final ResourceKey<Biome> STAR_DOU_OUTER = biomeKey("star_dou_outer");
    public static final ResourceKey<Biome> STAR_DOU_INNER = biomeKey("star_dou_inner");
    public static final ResourceKey<Biome> STAR_DOU_CORE = biomeKey("star_dou_core");
    public static final ResourceKey<Biome> EXTREME_NORTH = biomeKey("extreme_north");

    private static ResourceKey<Biome> biomeKey(String name) {
        return ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(SoulWorldMod.MOD_ID, name));
    }

    public static int rollAgeForLocation(Level level, BlockPos pos, RandomSource rng, int minFloor, int maxCap) {
        Holder<Biome> biome = level.getBiome(pos);
        int min;
        int max;
        if (biome.is(STAR_DOU_CORE)) {
            min = 12_000;
            max = 125_000;
        } else if (biome.is(STAR_DOU_INNER)) {
            min = 1_200;
            max = 18_000;
        } else if (biome.is(STAR_DOU_OUTER)) {
            min = 45;
            max = 980;
        } else if (biome.is(EXTREME_NORTH)) {
            min = 1_500;
            max = 110_000;
        } else {
            double dist = Math.hypot(pos.getX(), pos.getZ());
            if (dist > 8000) {
                min = 10_000;
                max = 105_000;
            } else if (dist > 3500) {
                min = 1_000;
                max = 15_000;
            } else if (dist > 1200) {
                min = 120;
                max = 1_400;
            } else {
                min = 25;
                max = 380;
            }
        }
        int clampedMin = Math.max(minFloor, Math.min(min, maxCap));
        int clampedMax = Math.max(clampedMin + 10, Math.min(max, maxCap));
        return clampedMin + rng.nextInt(clampedMax - clampedMin + 1);
    }

    private SpiritBeastForestZone() {}
}
