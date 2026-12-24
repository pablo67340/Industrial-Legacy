package com.industriallegacy.block;

import com.industriallegacy.blockentity.ElectricBlockEntity;
import com.industriallegacy.energy.CableKind;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.item.CutterItem;
import com.industriallegacy.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if <1.21.11 {
import net.minecraft.world.level.LevelAccessor;
//?} else {
/*import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
*///?}

/** A cable. Connections are only for looks; the energy net finds its own way through any cable. */
public class CableBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty[] SIDES = {
            BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST};
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public final CableKind kind;
    public final int insulation;
    private final VoxelShape[] shapes = new VoxelShape[64];
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<CableBlock> codec;
    //?}

    public CableBlock(Properties properties, CableKind kind, int insulation) {
        super(properties);
        this.kind = kind;
        this.insulation = insulation;
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new CableBlock(p, kind, insulation));
        //?}
        BlockState state = this.stateDefinition.any().setValue(WATERLOGGED, false);
        for (BooleanProperty side : SIDES) {
            state = state.setValue(side, false);
        }
        this.registerDefaultState(state);
        double t = kind.thickness(insulation) / 2.0;
        double lo = 0.5 - t;
        double hi = 0.5 + t;
        VoxelShape core = Shapes.box(lo, lo, lo, hi, hi, hi);
        VoxelShape[] arms = {
                Shapes.box(lo, 0, lo, hi, lo, hi), Shapes.box(lo, hi, lo, hi, 1, hi),
                Shapes.box(lo, lo, 0, hi, hi, lo), Shapes.box(lo, lo, hi, hi, hi, 1),
                Shapes.box(0, lo, lo, lo, hi, hi), Shapes.box(hi, lo, lo, 1, hi, hi)};
        for (int mask = 0; mask < 64; mask++) {
            VoxelShape shape = core;
            for (int i = 0; i < 6; i++) {
                if ((mask & (1 << i)) != 0) {
                    shape = Shapes.or(shape, arms[i]);
                }
            }
            this.shapes[mask] = shape.optimize();
        }
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends Block> codec() {
        return this.codec;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIDES).add(WATERLOGGED);
    }

    private static boolean connects(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos other = pos.relative(side);
        if (level.getBlockState(other).getBlock() instanceof CableBlock) {
            return true;
        }
        BlockEntity be = level.getBlockEntity(other);
        return be instanceof ElectricBlockEntity && ((ElectricBlockEntity) be).usesSide(side.getOpposite());
    }

    private BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            state = state.setValue(SIDES[side.get3DDataValue()], connects(level, pos, side));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean water = level.getFluidState(pos).getType() == Fluids.WATER;
        return this.withConnections(this.defaultBlockState().setValue(WATERLOGGED, water), level, pos);
    }

    @Override
    //? if <1.21.11 {
    public BlockState updateShape(BlockState state, Direction side, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
    //?} else {
    /*public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                  BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
    *///?}
        return state.setValue(SIDES[side.get3DDataValue()], connects(level, pos, side));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (int i = 0; i < 6; i++) {
            if (state.getValue(SIDES[i])) {
                mask |= 1 << i;
            }
        }
        return this.shapes[mask];
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!oldState.is(this)) {
            EnergyNetwork.changed(level);
        }
    }

    //? if <1.21.11 {
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) {
            EnergyNetwork.changed(level);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
    //?} else {
    /*@Override
    public void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        if (!level.getBlockState(pos).is(this)) {
            EnergyNetwork.changed(level);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }
    *///?}

    /** Left-clicking with the insulation cutter strips a layer, as in IC2 1.97. */
    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof CutterItem) {
            CutterItem.strip(held, level, pos, state, player);
        }
        super.attack(state, level, pos, player);
    }

    public boolean canAddInsulation() {
        return this.insulation < this.kind.maxInsulation;
    }

    public void addInsulation(Level level, BlockPos pos, BlockState state) {
        if (this.canAddInsulation()) {
            this.setInsulation(level, pos, state, this.insulation + 1);
        }
    }

    public void removeInsulation(Level level, BlockPos pos, BlockState state) {
        if (this.insulation > 0) {
            this.setInsulation(level, pos, state, this.insulation - 1);
        }
    }

    private void setInsulation(Level level, BlockPos pos, BlockState state, int insulation) {
        Block block = ModBlocks.get(this.kind.registryName(insulation));
        BlockState next = block.defaultBlockState().setValue(WATERLOGGED, state.getValue(WATERLOGGED));
        for (BooleanProperty side : SIDES) {
            next = next.setValue(side, state.getValue(side));
        }
        level.setBlock(pos, next, Block.UPDATE_ALL);
    }
}
