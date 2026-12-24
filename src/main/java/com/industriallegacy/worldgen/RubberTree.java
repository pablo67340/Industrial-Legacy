package com.industriallegacy.worldgen;

import com.industriallegacy.compat.Ids;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
//? if >=1.20.6 {
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.grower.TreeGrower;
//?} else if >=1.20 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
*///?} else {
/*import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
*///?}

/** The rubber tree feature and the sapling that grows it; tree growers changed shape twice. */
public final class RubberTree {
    //? if >=1.20 {
    public static final ResourceKey<ConfiguredFeature<?, ?>> FEATURE = Ids.key(Registries.CONFIGURED_FEATURE, "rubber_tree");
    //?} else {
    /*public static final ResourceKey<ConfiguredFeature<?, ?>> FEATURE = Ids.key(Registry.CONFIGURED_FEATURE_REGISTRY, "rubber_tree");
    *///?}

    private RubberTree() {
    }

    public static SaplingBlock sapling(BlockBehaviour.Properties properties) {
        //? if >=1.20.6 {
        return new SaplingBlock(new TreeGrower(Ids.id("rubber").toString(), Optional.empty(), Optional.of(FEATURE), Optional.empty()), properties);
        //?} else {
        /*return new SaplingBlock(new Grower(), properties);
        *///?}
    }

    //? if >=1.20 && <1.20.6 {
    /*private static final class Grower extends AbstractTreeGrower {
        @Override
        protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean bees) {
            return FEATURE;
        }
    }
    *///?} else if <1.20 {
    /*private static final class Grower extends AbstractTreeGrower {
        @Override
        protected Holder<? extends ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean bees) {
            return null;
        }

        @Override
        protected Holder<? extends ConfiguredFeature<?, ?>> getConfiguredFeature(ServerLevel level, ChunkGenerator generator, BlockPos pos,
                BlockState state, RandomSource random, boolean bees) {
            return level.registryAccess().registryOrThrow(Registry.CONFIGURED_FEATURE_REGISTRY).getHolder(FEATURE).orElse(null);
        }
    }
    *///?}
}
