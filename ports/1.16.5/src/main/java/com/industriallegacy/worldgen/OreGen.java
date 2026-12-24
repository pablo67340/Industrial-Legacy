package com.industriallegacy.worldgen;

import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.content.Materials;
import com.industriallegacy.registry.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.OreFeatureConfig;
import net.minecraft.world.gen.placement.Placement;
import net.minecraft.world.gen.placement.TopSolidRangeConfig;
import net.minecraftforge.event.world.BiomeLoadingEvent;

/** 1.16 has no biome modifier files, so the ores are added to overworld biomes here. */
public final class OreGen {
    private static final List<ConfiguredFeature<?, ?>> FEATURES = new ArrayList<>();

    private OreGen() {
    }

    /** Runs on the main thread from FMLCommonSetupEvent; the worldgen registries are not thread-safe. */
    public static void registerFeatures() {
        for (Materials.Ore ore : Materials.ORES) {
            int veins = ILConfig.veins(ore.metal, ore.legacyVeins, 0.5);
            if (veins <= 0) {
                continue;
            }
            ConfiguredFeature<?, ?> feature = Feature.ORE
                    .configured(new OreFeatureConfig(OreFeatureConfig.FillerBlockType.NATURAL_STONE,
                            ModContent.BLOCK_MAP.get(ore.ore()).get().defaultBlockState(), ore.legacySize))
                    .decorated(Placement.RANGE.configured(new TopSolidRangeConfig(ore.legacyMinY, 0, ore.legacyMaxY)))
                    .squared()
                    .count(veins);
            Registry.register(WorldGenRegistries.CONFIGURED_FEATURE, new ResourceLocation(IndustrialLegacy.MOD_ID, "ore_" + ore.metal), feature);
            FEATURES.add(feature);
        }
    }

    public static void onBiomeLoading(BiomeLoadingEvent event) {
        Biome.Category category = event.getCategory();
        if (category == Biome.Category.NETHER || category == Biome.Category.THEEND || category == Biome.Category.NONE) {
            return;
        }
        for (ConfiguredFeature<?, ?> feature : FEATURES) {
            event.getGeneration().addFeature(GenerationStage.Decoration.UNDERGROUND_ORES, feature);
        }
    }
}
