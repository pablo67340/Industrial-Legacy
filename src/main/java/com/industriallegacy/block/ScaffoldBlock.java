package com.industriallegacy.block;

import com.industriallegacy.network.Keys;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if <1.21.11 {
import net.minecraft.world.level.LevelAccessor;
//?} else {
/*import net.minecraft.world.level.ScheduledTickAccess;
*///?}
//? if >=1.20.6 && <1.21.2 {
import net.minecraft.world.ItemInteractionResult;
//?}

/**
 * IC2 1.97 scaffolding. Strength spreads from a pillar standing on solid ground and drops by one
 * per block outwards; a block below zero falls. Right-clicking a pillar with sticks (or an iron
 * fence for iron scaffolds) reinforces it, and left-clicking with a scaffold builds the column up.
 * Players inside fall slowly and climb while holding forward.
 */
public class ScaffoldBlock extends Block {
    public static final IntegerProperty STRENGTH = IntegerProperty.create("strength", 0, 12);
    private static final VoxelShape COLLISION = Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375);

    private final int standard;
    private final int reinforced;
    private final Supplier<Item> reinforcer;
    private final int reinforcerCount;
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<ScaffoldBlock> codec;
    //?}

    public ScaffoldBlock(Properties properties, int standard, int reinforced, Supplier<Item> reinforcer, int reinforcerCount) {
        super(properties);
        this.standard = standard;
        this.reinforced = reinforced;
        this.reinforcer = reinforcer;
        this.reinforcerCount = reinforcerCount;
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new ScaffoldBlock(p, standard, reinforced, reinforcer, reinforcerCount));
        //?}
        this.registerDefaultState(this.stateDefinition.any().setValue(STRENGTH, 0));
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends Block> codec() {
        return this.codec;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STRENGTH);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    // ------------------------------------------------------------------ support

    private boolean isPillar(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        while (level.getBlockState(at).is(this)) {
            at.move(Direction.DOWN);
            if (level.isOutsideBuildHeight(at)) {
                return false;
            }
        }
        return level.getBlockState(at).isFaceSturdy(level, at, Direction.UP);
    }

    private int neighbourStrength(BlockGetter level, BlockPos pos, int strength) {
        BlockState state = level.getBlockState(pos);
        int s = state.is(this) ? Math.min(state.getValue(STRENGTH), this.reinforced) : 0;
        return Math.max(s, strength);
    }

    /** What this position would hold up to; below zero means nothing holds it. */
    private int strengthAt(BlockGetter level, BlockPos pos) {
        int strength = this.isPillar(level, pos.below()) ? this.standard + 1 : 0;
        strength = this.neighbourStrength(level, pos.below(), strength);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            strength = this.neighbourStrength(level, pos.relative(side), strength);
        }
        return strength - 1;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return this.strengthAt(level, pos) >= 0;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        int strength = this.strengthAt(context.getLevel(), context.getClickedPos());
        return strength < 0 ? null : this.defaultBlockState().setValue(STRENGTH, strength);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    //? if <1.21.11 {
    public BlockState updateShape(BlockState state, Direction side, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        level.scheduleTick(pos, this, 1);
    //?} else {
    /*public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                  BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        ticks.scheduleTick(pos, this, 1);
    *///?}
        return state;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int own = state.getValue(STRENGTH);
        if (own >= this.reinforced) {
            if (!this.isPillar(level, pos)) {
                own = this.strengthAt(level, pos);
                popResource(level, pos, new ItemStack(this.reinforcer.get(), this.reinforcerCount));
            }
        } else {
            own = this.strengthAt(level, pos);
        }
        if (own < 0) {
            level.removeBlock(pos, false);
            popResource(level, pos, new ItemStack(this));
        } else if (own != state.getValue(STRENGTH)) {
            level.setBlock(pos, state.setValue(STRENGTH, own), Block.UPDATE_ALL);
        }
    }

    // ------------------------------------------------------------------ interaction

    /** Reinforces a pillar block with the held sticks or iron fence. True if it did or would. */
    private boolean reinforce(BlockState state, Level level, BlockPos pos, Player player, ItemStack held) {
        if (!held.is(this.reinforcer.get()) || held.getCount() < this.reinforcerCount
                || state.getValue(STRENGTH) == this.reinforced || !this.isPillar(level, pos)) {
            return false;
        }
        if (!level.isClientSide()) {
            if (!player.getAbilities().instabuild) {
                held.shrink(this.reinforcerCount);
            }
            level.setBlock(pos, state.setValue(STRENGTH, this.reinforced), Block.UPDATE_ALL);
        }
        return true;
    }

    //? if <1.20.6 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.reinforce(state, level, pos, player, player.getItemInHand(hand))
                ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }
    *///?} else if <1.21.2 {
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.reinforce(state, level, pos, player, stack)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide()) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    //?} else {
    /*@Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.reinforce(state, level, pos, player, stack) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    *///?}

    /** Left-clicking with a scaffold adds one on top of the column. */
    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        ItemStack held = player.getMainHandItem();
        if (!level.isClientSide() && held.is(this.asItem())) {
            BlockPos.MutableBlockPos top = pos.mutable();
            while (level.getBlockState(top).is(this) && !level.isOutsideBuildHeight(top)) {
                top.move(Direction.UP);
            }
            int strength = this.strengthAt(level, top);
            if (!level.isOutsideBuildHeight(top) && level.getBlockState(top).isAir() && strength >= 0) {
                level.setBlock(top, this.defaultBlockState().setValue(STRENGTH, strength), Block.UPDATE_ALL);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
            }
        }
        super.attack(state, level, pos, player);
    }

    @Override
    //? if <1.21.11 {
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    //?} else {
    /*public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean precise) {
    *///?}
        if (!(entity instanceof Player)) {
            return;
        }
        Player player = (Player) entity;
        player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement();
        double y = Math.max(motion.y, -0.15);
        if (Keys.isForwardKeyDown(player) && y < 0.2) {
            y = 0.2;
        }
        if (y != motion.y) {
            player.setDeltaMovement(motion.x, y, motion.z);
        }
    }
}
