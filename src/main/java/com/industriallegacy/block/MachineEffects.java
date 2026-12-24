package com.industriallegacy.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Client-side particles and sounds for running generators. */
final class MachineEffects {
    private MachineEffects() {
    }

    static void animate(String name, Direction facing, Level level, BlockPos pos, RandomSource random) {
        switch (name) {
            case "generator" -> fire(facing, level, pos, random);
            case "geo_generator" -> lava(level, pos, random);
            case "water_generator" -> splash(level, pos, random);
            case "pump" -> drip(level, pos, random);
            case "electrolyzer" -> fizz(facing, level, pos, random);
            case "miner" -> grind(level, pos, random);
            default -> {
            }
        }
    }

    /** Smoke and flame at the firebox, like a lit furnace. */
    private static void fire(Direction facing, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        double along = random.nextDouble() * 0.5 - 0.25;
        double px = x + (facing.getStepX() != 0 ? facing.getStepX() * 0.52 : along);
        double pz = z + (facing.getStepZ() != 0 ? facing.getStepZ() * 0.52 : along);
        double py = y + 2.0 / 16.0 + random.nextDouble() * 5.0 / 16.0;
        level.addParticle(ParticleTypes.SMOKE, px, py, pz, 0.0, 0.0, 0.0);
        level.addParticle(ParticleTypes.FLAME, px, py, pz, 0.0, 0.0, 0.0);
    }

    /** Heat haze off the top and the odd lava pop. */
    private static void lava(Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.02;
        double z = pos.getZ() + 0.5;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x + random.nextDouble() * 0.6 - 0.3, y, z + random.nextDouble() * 0.6 - 0.3, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(16) == 0) {
            level.addParticle(ParticleTypes.LAVA, x, y, z, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.2F + random.nextFloat() * 0.2F,
                    0.9F + random.nextFloat() * 0.15F, false);
        }
    }

    /** Splashes where the paddles dip and drips off the top of the wheel. */
    private static void splash(Level level, BlockPos pos, RandomSource random) {
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        double spread = random.nextDouble() * 0.8 - 0.4;
        double px = pos.getX() + 0.5 + (side.getStepX() != 0 ? side.getStepX() * 0.52 : spread);
        double pz = pos.getZ() + 0.5 + (side.getStepZ() != 0 ? side.getStepZ() * 0.52 : spread);
        level.addParticle(ParticleTypes.SPLASH, px, pos.getY() + 0.15 + random.nextDouble() * 0.2, pz, 0.0, 0.0, 0.0);
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.FALLING_WATER, px, pos.getY() + 0.85, pz, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(60) == 0) {
            level.playLocalSound(px, pos.getY() + 0.5, pz, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.15F, 0.9F + random.nextFloat() * 0.2F, false);
        }
    }

    /** Drips off the intake grate while it draws. */
    private static void drip(Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            double px = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double pz = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            level.addParticle(ParticleTypes.DRIPPING_WATER, px, pos.getY() - 0.05, pz, 0.0, 0.0, 0.0);
        }
    }

    /** Dust under the miner and the drill grinding down the shaft. */
    private static void grind(Level level, BlockPos pos, RandomSource random) {
        double px = pos.getX() + 0.3 + random.nextDouble() * 0.4;
        double pz = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, px, pos.getY() - 0.05, pz, 0.0, -0.02, 0.0);
        }
        if (random.nextInt(8) == 0) {
            level.playLocalSound(px, pos.getY(), pz, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.25F, 0.5F + random.nextFloat() * 0.2F, false);
        }
    }

    /** Sparks at the electrodes and bubbles breaking at the tank's surface. */
    private static void fizz(Direction facing, Level level, BlockPos pos, RandomSource random) {
        double along = random.nextDouble() * 0.5 - 0.25;
        double px = pos.getX() + 0.5 + (facing.getStepX() != 0 ? facing.getStepX() * 0.53 : along);
        double pz = pos.getZ() + 0.5 + (facing.getStepZ() != 0 ? facing.getStepZ() * 0.53 : along);
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, px, pos.getY() + 0.75, pz, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, pos.getY() + 0.3 + random.nextDouble() * 0.3, pz, 0.0, 0.0, 0.0);
        }
    }
}
