package com.industriallegacy.block;

import com.industriallegacy.network.Keys;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if <1.21.11 {
import net.minecraft.world.level.LevelAccessor;
//?} else {
/*import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ScheduledTickAccess;
*///?}

/**
 * IC2 1.97's rubber sheet: a trampoline hung from the blocks beside it. Over open air it bounces
 * anything landing hard enough, higher while jumping, and tears if nothing holds the span up.
 * Lying on a solid block it is just a mat.
 */
public class RubberSheetBlock extends Block {
    /** Four pixels: the least height that still counts as what an entity landed on. */
    private static final VoxelShape SHAPE = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.25, 1.0);
    private static final int MAX_SPAN = 64;
    /** Fall speed caught on landing, applied after the collision has stopped the entity, and the tick it is for. */
    private static final Map<Entity, double[]> LANDED = Collections.synchronizedMap(new WeakHashMap<>());
    //? if >=1.20.6 {
    public static final com.mojang.serialization.MapCodec<RubberSheetBlock> CODEC = simpleCodec(RubberSheetBlock::new);
    //?}

    public RubberSheetBlock(Properties properties) {
        super(properties);
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends Block> codec() {
        return CODEC;
    }
    //?}

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private boolean holds(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(this) || !state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean solid(BlockGetter level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (this.holds(level, pos.relative(side))) {
                return true;
            }
        }
        return false;
    }

    @Override
    //? if <1.21.11 {
    public BlockState updateShape(BlockState state, Direction side, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
    //?} else {
    /*public BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                  BlockPos neighborPos, BlockState neighborState, RandomSource random) {
    *///?}
        return this.canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    private static boolean overAir(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        return !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** Whether the run of sheets through {@code pos} is held at both ends along x or along z. */
    private boolean canSupportWeight(BlockGetter level, BlockPos pos) {
        return this.heldTowards(level, pos, Direction.WEST) && this.heldTowards(level, pos, Direction.EAST)
                || this.heldTowards(level, pos, Direction.NORTH) && this.heldTowards(level, pos, Direction.SOUTH);
    }

    private boolean heldTowards(BlockGetter level, BlockPos pos, Direction side) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 0; i < MAX_SPAN; i++) {
            if (!level.getBlockState(at).is(this)) {
                return solid(level, at);
            }
            if (solid(level, at.below())) {
                return true;
            }
            at.move(side);
        }
        return false;
    }

    @Override
    //? if <1.21.11 {
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
    //?} else {
    /*public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    *///?}
        if (!overAir(level, pos)) {
            super.fallOn(level, state, pos, entity, fallDistance);
            return;
        }
        double speed = entity.getDeltaMovement().y;
        if (speed <= -0.4) {
            LANDED.put(entity, new double[]{speed, level.getGameTime()});
        }
    }

    @Override
    //? if <1.21.11 {
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    //?} else {
    /*public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean precise) {
    *///?}
        if (!overAir(level, pos)) {
            return;
        }
        if (entity instanceof LivingEntity && !this.canSupportWeight(level, pos)) {
            if (!level.isClientSide()) {
                level.destroyBlock(pos, false);
            }
            return;
        }
        double[] landed = LANDED.remove(entity);
        if (landed == null || (long) landed[1] != level.getGameTime()) {
            return;
        }
        entity.resetFallDistance();
        double factor = -0.8;
        if (entity instanceof Player && Keys.isJumpKeyDown((Player) entity)) {
            factor = -1.3;
        } else if (entity instanceof Player && entity.isShiftKeyDown()) {
            factor = -0.1;
        }
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * 1.1, landed[0] * factor, motion.z * 1.1);
    }
}
