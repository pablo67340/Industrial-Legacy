package com.industriallegacy.registry;

import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.worldgen.ConfigCountPlacement;
import java.util.Arrays;
import java.util.List;
//? if fabric {
/*import com.industriallegacy.compat.Ids;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
*///?}

public final class ModWorldgen {
    /** Placed features under data/industriallegacy/worldgen/placed_feature, all added to overworld biomes. */
    public static final List<String> ORE_FEATURES = Arrays.asList(
            "ore_tin_upper", "ore_tin_small", "ore_uranium", "ore_uranium_buried", "ore_uranium_large");

    private ModWorldgen() {
    }

    public static void init() {
        ConfigCountPlacement.type = Registration.register(Kind.PLACEMENT_MODIFIER, "config_count", ConfigCountPlacement::createType);
    }

    //? if fabric {
    /*/^* Forge and NeoForge read data/industriallegacy/neoforge/biome_modifier instead. ^/
    public static void addToBiomes() {
        for (String feature : ORE_FEATURES) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
                    Ids.key(Registries.PLACED_FEATURE, feature));
        }
        GenerationStep.Decoration trees = GenerationStep.Decoration.VEGETAL_DECORATION;
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_FOREST), trees, Ids.key(Registries.PLACED_FEATURE, "trees_rubber_forest"));
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_JUNGLE), trees, Ids.key(Registries.PLACED_FEATURE, "trees_rubber_jungle"));
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.SWAMP, Biomes.MANGROVE_SWAMP), trees,
                Ids.key(Registries.PLACED_FEATURE, "trees_rubber_swamp"));
    }
    *///?}
}
