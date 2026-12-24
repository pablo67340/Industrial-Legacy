package com.industriallegacy.worldgen;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.content.Materials;
import com.industriallegacy.registry.ModContent;
import java.util.Random;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.fml.common.IWorldGenerator;

public class OreGen implements IWorldGenerator {
    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (world.provider.getDimension() != 0) {
            return;
        }
        for (Materials.Ore ore : Materials.ORES) {
            int veins = ILConfig.veins(ore.metal, ore.legacyVeins, random.nextDouble());
            if (veins <= 0) {
                continue;
            }
            WorldGenMinable vein = new WorldGenMinable(ModContent.BLOCKS.get(ore.ore()).getDefaultState(), ore.legacySize);
            for (int i = 0; i < veins; i++) {
                int x = chunkX * 16 + 8 + random.nextInt(16);
                int y = ore.legacyMinY + random.nextInt(ore.legacyMaxY - ore.legacyMinY);
                int z = chunkZ * 16 + 8 + random.nextInt(16);
                vein.generate(world, random, new BlockPos(x, y, z));
            }
        }
    }
}
