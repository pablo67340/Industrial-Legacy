package com.industriallegacy.block;

import com.industriallegacy.registry.ModItems;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Rubber log. Natural logs can carry a resin hole on one side: wet holes give resin to a
 * treetap and turn dry, and dry holes fill up again while the tree still has its leaves.
 */
public class RubberLogBlock extends StrippableLogBlock {
    public enum Resin implements StringRepresentable {
        PLAIN(null, false),
        DRY_NORTH(Direction.NORTH, false), DRY_SOUTH(Direction.SOUTH, false),
        DRY_WEST(Direction.WEST, false), DRY_EAST(Direction.EAST, false),
        WET_NORTH(Direction.NORTH, true), WET_SOUTH(Direction.SOUTH, true),
        WET_WEST(Direction.WEST, true), WET_EAST(Direction.EAST, true);

        public final Direction facing;
        public final boolean wet;

        Resin(Direction facing, boolean wet) {
            this.facing = facing;
            this.wet = wet;
        }

        public boolean isPlain() {
            return this.facing == null;
        }

        public Resin withWet(boolean wet) {
            for (Resin resin : values()) {
                if (resin.facing == this.facing && resin.wet == wet && !resin.isPlain()) {
                    return resin;
                }
            }
            return this;
        }

        @Override
        public String getSerializedName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Resin> RESIN = EnumProperty.create("state", Resin.class);

    public RubberLogBlock(Properties properties, Supplier<Block> stripped) {
        super(properties, stripped);
        this.registerDefaultState(this.defaultBlockState().setValue(RESIN, Resin.PLAIN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RESIN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(RESIN, Resin.PLAIN);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        Resin resin = state.getValue(RESIN);
        return !resin.isPlain() && !resin.wet;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Resin resin = state.getValue(RESIN);
        if (random.nextInt(7) == 0 && !resin.isPlain() && !resin.wet && hasLeavesAbove(level, pos)) {
            level.setBlockAndUpdate(pos, state.setValue(RESIN, resin.withWet(true)));
        }
    }

    /** True when the trunk this log is part of still ends in leaves. */
    private boolean hasLeavesAbove(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        while (level.getBlockState(cursor.above()).is(this)) {
            cursor.move(Direction.UP);
        }
        return level.getBlockState(cursor.above()).is(BlockTags.LEAVES);
    }

    @Override
    protected void onStripped(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(RESIN).wet) {
            Block.popResource(level, pos, new ItemStack(ModItems.get("resin"), 1 + level.getRandom().nextInt(2)));
        }
    }
}
