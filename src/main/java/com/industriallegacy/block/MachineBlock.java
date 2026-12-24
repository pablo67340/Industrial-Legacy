package com.industriallegacy.block;

import com.industriallegacy.blockentity.ElectricBlockEntity;
import com.industriallegacy.blockentity.MachineBlockEntity;
import com.industriallegacy.blockentity.StorageBlockEntity;
import com.industriallegacy.compat.Types;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.item.WrenchItem;
import com.industriallegacy.registry.ModBlockEntities;
import com.industriallegacy.registry.ModItems;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
//? if >=1.21.2 {
/*import net.minecraft.world.level.block.state.properties.EnumProperty;
*///?} else {
import net.minecraft.world.level.block.state.properties.DirectionProperty;
//?}
import net.minecraft.world.InteractionHand;
//? if >=1.20.6 && <1.21.2 {
import net.minecraft.world.ItemInteractionResult;
//?}
//? if <1.20 {
/*import net.minecraft.world.level.storage.loot.LootContext;
*///?} else {
import net.minecraft.world.level.storage.loot.LootParams;
//?}

/**
 * Every energy block: storage, transformers and generators. The {@link Spec} sets how it faces
 * and what it drops when broken without a wrench.
 */
public class MachineBlock extends BaseEntityBlock {
    //? if >=1.21.2 {
    /*public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    *///?} else {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    //?}
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /** What a machine drops when broken without a wrench. */
    public enum Drop {
        SELF(null), MACHINE("machine"), ADVANCED_MACHINE("advanced_machine"), GENERATOR("generator");

        final String item;

        Drop(String item) {
            this.item = item;
        }
    }

    /** {@code redstone} marks blocks that can output a redstone signal and a comparator level. */
    public record Spec(String name, boolean horizontal, boolean redstone, Drop drop) {
    }

    public final Spec spec;
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<MachineBlock> codec;
    //?}

    public MachineBlock(Properties properties, Spec spec) {
        super(properties);
        this.spec = spec;
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new MachineBlock(p, spec));
        //?}
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
    }

    //? if >=1.20.6 {
    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return this.codec;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    //? if <1.21.2 {
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
    //?}

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE)) {
            MachineEffects.animate(this.spec.name, state.getValue(FACING), level, pos, random);
        }
    }

    public boolean canFace(Direction side) {
        return !this.spec.horizontal || side.getAxis().isHorizontal();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = this.spec.horizontal
                ? context.getHorizontalDirection().getOpposite()
                : context.getNearestLookingDirection().getOpposite();
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.create(this.spec.name, pos, state);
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

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MachineBlockEntity) {
            ((MachineBlockEntity) level.getBlockEntity(pos)).onPlaced(stack);
        }
    }

    // ------------------------------------------------------------------ interaction

    private InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity) || !((MachineBlockEntity) level.getBlockEntity(pos)).hasMenu()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer) {
            Types.open((ServerPlayer) player, (MachineBlockEntity) level.getBlockEntity(pos), pos);
        }
        //? if <1.21.2 {
        return InteractionResult.sidedSuccess(level.isClientSide());
        //?} else {
        /*return InteractionResult.SUCCESS;
        *///?}
    }

    //? if <1.20.6 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).getItem() instanceof WrenchItem) {
            return InteractionResult.PASS;
        }
        return this.open(level, pos, player);
    }
    *///?} else {
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return this.open(level, pos, player);
    }
    //?}

    //? if >=1.20.6 && <1.21.2 {
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.getItem() instanceof WrenchItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    //?} else if >=1.21.2 {
    /*@Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.getItem() instanceof WrenchItem ? InteractionResult.PASS
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    *///?}

    // ------------------------------------------------------------------ redstone

    @Override
    public boolean isSignalSource(BlockState state) {
        return this.spec.redstone;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof StorageBlockEntity && ((StorageBlockEntity) be).emitsRedstone() ? 15 : 0;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return this.spec.redstone;
    }

    @Override
    //? if <1.21.11 {
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
    //?} else {
    /*public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
    *///?}
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof StorageBlockEntity ? ((StorageBlockEntity) be).comparatorOutput() : 0;
    }

    // ------------------------------------------------------------------ drops

    /** The item this machine drops; a wrench always gets the machine back with its energy. */
    public ItemStack drop(BlockEntity be, boolean wrench) {
        if (!wrench && this.spec.drop != Drop.SELF && !ILConfig.balance.ignoreWrenchRequirement.get()) {
            return new ItemStack(ModItems.get(this.spec.drop.item));
        }
        ItemStack stack = new ItemStack(this);
        if (be instanceof MachineBlockEntity) {
            ((MachineBlockEntity) be).onDropped(stack);
        }
        return stack;
    }

    @Override
    //? if <1.20 {
    /*public List<ItemStack> getDrops(BlockState state, LootContext.Builder builder) {
    *///?} else {
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
    //?}
        Object tool = builder.getOptionalParameter(LootContextParams.TOOL);
        boolean wrench = tool instanceof ItemStack && ((ItemStack) tool).getItem() instanceof WrenchItem;
        return Collections.singletonList(this.drop(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY), wrench));
    }

    // ------------------------------------------------------------------ removal

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (oldState.is(this) && oldState.getValue(FACING) != state.getValue(FACING)
                && level.getBlockEntity(pos) instanceof ElectricBlockEntity) {
            ((ElectricBlockEntity) level.getBlockEntity(pos)).onFacingChanged();
        }
    }

    //? if <1.21.11 {
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MachineBlockEntity) {
                net.minecraft.world.Containers.dropContents(level, pos, (MachineBlockEntity) be);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
    //?}
}
