package com.industriallegacy;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.content.Materials;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.tool.attribute.v1.FabricToolTags;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.data.BuiltinRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RangeDecoratorConfiguration;
import net.minecraft.world.level.levelgen.placement.FeatureDecorator;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class IndustrialLegacy implements ModInitializer {
    public static final String MOD_ID = "industriallegacy";
    public static final Logger LOGGER = LogManager.getLogger("Industrial Legacy");
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    private static CreativeModeTab tab;

    @Override
    public void onInitialize() {
        for (String problem : ILConfig.load(FabricLoader.getInstance().getConfigDir().toFile())) {
            LOGGER.warn(problem);
        }
        tab = FabricItemGroupBuilder.build(id("main"), () -> new ItemStack(ITEMS.get("tin_ingot")));
        for (Materials.Ore ore : Materials.ORES) {
            block(ore.ore(), FabricBlockSettings.of(Material.STONE).strength(3.0F, 3.0F), ore.needsIronTool);
        }
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            block(storage.block(), FabricBlockSettings.of(Material.METAL, MaterialColor.METAL)
                    .strength(5.0F, 6.0F).sounds(SoundType.METAL), storage.needsIronTool);
        }
        for (String ingot : Materials.INGOTS) {
            ITEMS.put(ingot, Registry.register(Registry.ITEM, id(ingot), new Item(new Item.Properties().tab(tab))));
        }
        addOres();
    }

    private static void block(String name, FabricBlockSettings settings, boolean needsIron) {
        Block block = Registry.register(Registry.BLOCK, id(name),
                new Block(settings.breakByTool(FabricToolTags.PICKAXES, needsIron ? 2 : 1).requiresCorrectToolForDrops()));
        BLOCKS.put(name, block);
        ITEMS.put(name, Registry.register(Registry.ITEM, id(name), new BlockItem(block, new Item.Properties().tab(tab))));
    }

    /** 1.16 has no biome modifier files, so the ores are added to overworld biomes here. */
    private static void addOres() {
        for (Materials.Ore ore : Materials.ORES) {
            int veins = ILConfig.veins(ore.metal, ore.legacyVeins, 0.5);
            if (veins <= 0) {
                continue;
            }
            ResourceLocation key = id("ore_" + ore.metal);
            ConfiguredFeature<?, ?> feature = Feature.ORE
                    .configured(new OreConfiguration(OreConfiguration.Predicates.NATURAL_STONE,
                            BLOCKS.get(ore.ore()).defaultBlockState(), ore.legacySize))
                    .decorated(FeatureDecorator.RANGE.configured(new RangeDecoratorConfiguration(ore.legacyMinY, 0, ore.legacyMaxY)))
                    .squared()
                    .count(veins);
            Registry.register(BuiltinRegistries.CONFIGURED_FEATURE, key, feature);
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                    ResourceKey.create(Registry.CONFIGURED_FEATURE_REGISTRY, key));
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
