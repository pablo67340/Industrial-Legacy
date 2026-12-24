package com.industriallegacy.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Joins only other iron fences. A lone one is a pole: a magnetizer charges it and it lifts a
 * player in metal boots, using one charge a tick. Sneaking on a pole slides down slowly.
 */
public class IronFenceBlock extends FenceBlock {
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 15);
    public static final int MAX_CHARGE = 15;
    private static final VoxelShape POLE = Shapes.box(0.375, 0.0, 0.375, 0.625, 1.0, 0.625);
    //? if >=1.20.6 {
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final com.mojang.serialization.MapCodec<FenceBlock> CODEC = (com.mojang.serialization.MapCodec) simpleCodec(IronFenceBlock::new);
    //?}

    public IronFenceBlock(Properties properties) {
        super(properties);
    }

    //? if >=1.20.6 {
    @Override
    public com.mojang.serialization.MapCodec<FenceBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHARGE);
    }

    @Override
    public boolean connectsTo(BlockState state, boolean faceSolid, Direction direction) {
        return state.getBlock() instanceof IronFenceBlock;
    }

    public static boolean isPole(BlockState state) {
        return !state.getValue(NORTH) && !state.getValue(EAST) && !state.getValue(SOUTH) && !state.getValue(WEST);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isPole(state) ? POLE : super.getCollisionShape(state, level, pos, context);
    }

    @Override
    //? if <1.21.11 {
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
    //?} else {
    /*public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean precise) {
    *///?}
        if (entity instanceof Player && isPole(state)) {
            this.lift(state, level, pos, (Player) entity);
        }
    }

    private void lift(BlockState state, Level level, BlockPos pos, Player player) {
        int charge = state.getValue(CHARGE);
        Vec3 motion = player.getDeltaMovement();
        double y = motion.y;
        if (charge > 0 && metalBoots(player)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(CHARGE, charge - 1), Block.UPDATE_CLIENTS);
            }
            y += 0.075;
            if (y > 0.0) {
                y *= 1.03;
                player.resetFallDistance();
            }
            y = Math.min(y, player.isShiftKeyDown() ? 0.3 : 1.5);
        } else if (player.isShiftKeyDown()) {
            if (y < -0.25) {
                y *= 0.9;
            } else {
                player.resetFallDistance();
            }
        }
        if (y != motion.y) {
            player.setDeltaMovement(motion.x, y, motion.z);
        }
    }

    private static boolean metalBoots(Player player) {
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        return boots.is(Items.IRON_BOOTS) || boots.is(Items.CHAINMAIL_BOOTS) || boots.is(Items.GOLDEN_BOOTS)
                || boots.is(Items.NETHERITE_BOOTS)
                //? if >=1.21.11 {
                /*|| boots.is(Items.COPPER_BOOTS)
                *///?}
                ;
    }
}
