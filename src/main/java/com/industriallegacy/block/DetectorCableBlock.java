package com.industriallegacy.block;

import com.industriallegacy.energy.CableKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** EU-Detector Cable: gives a redstone signal on every side while energy goes through it. */
public class DetectorCableBlock extends FlowCableBlock {
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<DetectorCableBlock> codec;
    //?}

    public DetectorCableBlock(Properties properties, CableKind kind, int insulation) {
        super(properties, kind, insulation);
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new DetectorCableBlock(p, kind, insulation));
        //?}
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends Block> codec() {
        return this.codec;
    }
    //?}

    @Override
    protected int activeFlags() {
        return Block.UPDATE_ALL;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ACTIVE) ? 15 : 0;
    }
}
