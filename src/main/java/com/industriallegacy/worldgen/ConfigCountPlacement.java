package com.industriallegacy.worldgen;

import com.industriallegacy.config.ILConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;

/**
 * A vein count that follows the config: zero while the ore is turned off, otherwise the
 * count scaled by oreDensityFactor, with the fraction rolled per chunk.
 */
public final class ConfigCountPlacement extends RepeatingPlacement {
    public static final MapCodec<ConfigCountPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("ore").forGetter(p -> p.ore),
            Codec.intRange(0, 256).fieldOf("count").forGetter(p -> p.count)
    ).apply(instance, ConfigCountPlacement::new));

    public static Supplier<PlacementModifierType<ConfigCountPlacement>> type;

    private final String ore;
    private final int count;

    private ConfigCountPlacement(String ore, int count) {
        this.ore = ore;
        this.count = count;
    }

    public static PlacementModifierType<ConfigCountPlacement> createType() {
        //? if >=1.20.5 {
        return () -> CODEC;
        //?} else {
        /*return () -> CODEC.codec();
        *///?}
    }

    @Override
    protected int count(RandomSource random, BlockPos pos) {
        return ILConfig.veins(ore, count, random.nextDouble());
    }

    @Override
    public PlacementModifierType<?> type() {
        return type.get();
    }
}
