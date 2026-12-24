package com.industriallegacy.block;

import com.industriallegacy.blockentity.LuminatorBlockEntity;
import com.industriallegacy.blockentity.MachineBlockEntity;
import com.industriallegacy.registry.ModBlockEntities;
import com.industriallegacy.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if <1.21.11 {
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.LevelAccessor;
//?} else {
/*import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.ScheduledTickAccess;
*///?}
//? if >=1.20.6 && <1.21.2 {
import net.minecraft.world.ItemInteractionResult;
//?}

/**
 * IC2 1.97's luminator: a lamp on a block face, lit while it has EU. It takes power only from a
 * cable it is mounted on, and right-clicking with a battery fills it. On glass, fences and cables
 * it is a full panel, otherwise a small fitting. Lit, it burns monsters touching it.
 * Like the original it drops nothing when broken.
 */
public class LuminatorBlock extends BaseEntityBlock {
    public static final BooleanProperty FULL = BooleanProperty.create("full");
    /** Index: facing, then 1 for the full panel. */
    private static final VoxelShape[][] SHAPES = new VoxelShape[6][2];
    //? if >=1.20.6 {
    public static final com.mojang.serialization.MapCodec<LuminatorBlock> CODEC = simpleCodec(LuminatorBlock::new);
    //?}

    static {
        double[][] small = {
                {4, 13, 4, 12, 16, 12}, {0, 0, 0, 16, 1, 16}, {6, 3, 14, 10, 13, 16},
                {6, 3, 0, 10, 13, 2}, {14, 3, 6, 16, 13, 10}, {0, 3, 6, 2, 13, 10}};
        double[][] full = {
                {0, 15, 0, 16, 16, 16}, {0, 0, 0, 16, 1, 16}, {0, 0, 15, 16, 16, 16},
                {0, 0, 0, 16, 16, 1}, {15, 0, 0, 16, 16, 16}, {0, 0, 0, 1, 16, 16}};
        for (int i = 0; i < 6; i++) {
            SHAPES[i][0] = box(small[i]);
            SHAPES[i][1] = box(full[i]);
        }
    }

    private static VoxelShape box(double[] b) {
        return Shapes.box(b[0] / 16, b[1] / 16, b[2] / 16, b[3] / 16, b[4] / 16, b[5] / 16);
    }

    public LuminatorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(MachineBlock.FACING, Direction.UP)
                .setValue(MachineBlock.ACTIVE, false).setValue(FULL, false));
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MachineBlock.FACING, MachineBlock.ACTIVE, FULL);
    }

    //? if <1.21.2 {
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
    //?}

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(MachineBlock.FACING).get3DDataValue()][state.getValue(FULL) ? 1 : 0];
    }

    // ------------------------------------------------------------------ mounting

    /** Glass, fences and cables, which a luminator covers fully and can hang from. */
    private static boolean special(BlockState state) {
        return state.getBlock() instanceof FenceBlock || state.getBlock() instanceof CableBlock
                || state.is(Blocks.GLASS) || state.is(ModBlocks.get("reinforced_glass"));
    }

    private static boolean supports(BlockGetter level, BlockPos pos, Direction facing) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && (special(state) || state.isFaceSturdy(level, pos, facing));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(MachineBlock.FACING);
        return supports(level, pos.relative(facing.getOpposite()), facing);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        BlockPos support = context.getClickedPos().relative(facing.getOpposite());
        BlockState state = this.defaultBlockState().setValue(MachineBlock.FACING, facing)
                .setValue(FULL, special(context.getLevel().getBlockState(support)));
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    //? if <1.21.11 {
    public BlockState updateShape(BlockState state, Direction side, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
    //?} else {
    /*public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                  BlockPos neighborPos, BlockState neighborState, RandomSource random) {
    *///?}
        if (side != state.getValue(MachineBlock.FACING).getOpposite()) {
            return state;
        }
        if (!this.canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state.setValue(FULL, special(neighborState));
    }

    // ------------------------------------------------------------------ energy

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.create("luminator", pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return (l, pos, s, be) -> {
            if (be instanceof MachineBlockEntity) {
                ((MachineBlockEntity) be).serverTick();
            }
        };
    }

    private static boolean charge(Level level, BlockPos pos, ItemStack held) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof LuminatorBlockEntity && ((LuminatorBlockEntity) be).chargeFrom(held, level.isClientSide());
    }

    //? if <1.20.6 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return charge(level, pos, player.getItemInHand(hand)) ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }
    *///?} else if <1.21.2 {
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return charge(level, pos, stack) ? ItemInteractionResult.sidedSuccess(level.isClientSide()) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    //?} else {
    /*@Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return charge(level, pos, stack) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    *///?}

    @Override
    //? if <1.21.11 {
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    //?} else {
    /*public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean precise) {
    *///?}
        if (level.isClientSide() || !state.getValue(MachineBlock.ACTIVE) || !(entity instanceof Monster)) {
            return;
        }
        int seconds = entity instanceof Zombie || entity instanceof AbstractSkeleton ? 20 : 10;
        //? if <1.20.6 {
        /*entity.setSecondsOnFire(seconds);
        *///?} else {
        entity.igniteForSeconds(seconds);
        //?}
    }
}
