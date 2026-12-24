package com.industriallegacy.block;

import com.industriallegacy.energy.CableKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Glass fibre lights up while it carries energy from a source to a sink, and goes dark a second after. */
public class GlassFibreCableBlock extends FlowCableBlock {
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<GlassFibreCableBlock> codec;
    //?}

    public GlassFibreCableBlock(Properties properties, CableKind kind, int insulation) {
        super(properties, kind, insulation);
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new GlassFibreCableBlock(p, kind, insulation));
        //?}
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends Block> codec() {
        return this.codec;
    }
    //?}

    /** Sparks jump off live glass fibre, from the middle or along one of its arms. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE) || random.nextInt(3) != 0) {
            return;
        }
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        Direction side = Direction.values()[random.nextInt(6)];
        if (state.getValue(SIDES[side.get3DDataValue()])) {
            double along = random.nextDouble() * 0.5;
            x += side.getStepX() * along;
            y += side.getStepY() * along;
            z += side.getStepZ() * along;
        }
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z,
                (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3);
    }
}
