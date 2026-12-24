package com.industriallegacy.item;

import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.block.MachineBlock;
import com.industriallegacy.compat.Tools;
import com.industriallegacy.config.ILConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Right-click turns a machine to face the clicked side. Sneak right-click or mining with the
 * wrench picks it up with its stored energy, where other tools may only give back a casing.
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.getBlock() instanceof MachineBlock ? 6.0F : super.getDestroySpeed(stack, state);
    }

    @Override
    //? if <1.20.6 {
    /*public boolean isCorrectToolForDrops(BlockState state) {
        return state.getBlock() instanceof MachineBlock || super.isCorrectToolForDrops(state);
    *///?} else {
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return state.getBlock() instanceof MachineBlock || super.isCorrectToolForDrops(stack, state);
    //?}
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        if (!(state.getBlock() instanceof MachineBlock) || player == null || !this.ready(context)) {
            return InteractionResult.PASS;
        }
        MachineBlock block = (MachineBlock) state.getBlock();
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                BlockEntity be = level.getBlockEntity(pos);
                ItemStack drop = block.drop(be, true);
                log(player, block, pos);
                level.removeBlock(pos, false);
                Block.popResource(level, pos, drop);
                this.spend(context);
            }
            return Tools.success(level);
        }
        Direction face = context.getClickedFace();
        if (!block.canFace(face) || state.getValue(MachineBlock.FACING) == face) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(MachineBlock.FACING, face), Block.UPDATE_ALL);
            this.spend(context);
        }
        return Tools.success(level);
    }

    /** Whether the wrench can work now. */
    protected boolean ready(UseOnContext context) {
        return true;
    }

    /** Pays for one use. */
    protected void spend(UseOnContext context) {
        Tools.damage(context.getItemInHand(), 1, context.getPlayer(), context.getHand());
    }

    public static void log(Player player, MachineBlock block, BlockPos pos) {
        if (ILConfig.protection.wrenchLogging.get()) {
            IndustrialLegacy.LOGGER.info("{} wrenched {} at {}", player.getName().getString(), block.spec.name(), pos.toShortString());
        }
    }
}
