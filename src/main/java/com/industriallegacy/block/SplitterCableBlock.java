package com.industriallegacy.block;

import com.industriallegacy.energy.CableKind;
import com.industriallegacy.energy.EnergyNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** EU-Splitter Cable: a redstone signal cuts it out of the energy net. Checked once a second, as in IC2 1.97. */
public class SplitterCableBlock extends CableBlock {
    /** True while the cable conducts. */
    public static final BooleanProperty ACTIVE = FlowCableBlock.ACTIVE;
    private static final int TICK_RATE = 20;
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<SplitterCableBlock> codec;
    //?}

    public SplitterCableBlock(Properties properties, CableKind kind, int insulation) {
        super(properties, kind, insulation);
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new SplitterCableBlock(p, kind, insulation));
        //?}
        this.registerDefaultState(this.defaultBlockState().setValue(ACTIVE, true));
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends Block> codec() {
        return this.codec;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state.setValue(ACTIVE, !context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!oldState.is(this) && !level.isClientSide()) {
            level.scheduleTick(pos, this, TICK_RATE);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean conducts = !level.hasNeighborSignal(pos);
        if (state.getValue(ACTIVE) != conducts) {
            level.setBlock(pos, state.setValue(ACTIVE, conducts), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            EnergyNetwork.changed(level);
        }
        level.scheduleTick(pos, this, TICK_RATE);
    }
}
