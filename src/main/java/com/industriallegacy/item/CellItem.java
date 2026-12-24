package com.industriallegacy.item;

import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
//? if <1.21.2 {
import net.minecraft.world.InteractionResultHolder;
//?} else {
/*import net.minecraft.world.InteractionResult;
*///?}

/** The empty cell: right-click a water or lava source to bottle it. Waterlogged blocks are left alone. */
public class CellItem extends Item {
    public CellItem(Properties properties) {
        super(properties);
    }

    /** Fills one cell from the source the player looks at; false if there is none. */
    private static boolean fill(Level level, Player player, ItemStack stack) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.isSource() || !(level.getBlockState(pos).getBlock() instanceof LiquidBlock) || !level.mayInteract(player, pos)) {
            return false;
        }
        boolean lava = fluid.is(FluidTags.LAVA);
        if (!lava && !fluid.is(FluidTags.WATER)) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
        level.playSound(null, pos, lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        ItemStack filled = new ItemStack(ModItems.get(lava ? "lava_cell" : "water_cell"));
        stack.shrink(1);
        if (!player.getInventory().add(filled)) {
            player.drop(filled, false);
        }
        return true;
    }

    @Override
    //? if <1.21.2 {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return fill(level, player, stack) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide()) : InteractionResultHolder.pass(stack);
    }
    //?} else {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return fill(level, player, player.getItemInHand(hand)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    *///?}
}
