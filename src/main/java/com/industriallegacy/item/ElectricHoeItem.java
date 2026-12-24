package com.industriallegacy.item;

import com.industriallegacy.compat.Tools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Tills like a hoe for EU, and digs dirt quickly. */
public class ElectricHoeItem extends ElectricToolItem {
    public ElectricHoeItem(Properties properties) {
        super(properties, 10000.0, 100.0, 1, 50.0);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.DIRT) && canUse(stack, this.cost, null) ? 16.0F : 1.0F;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0F) {
            use(stack, this.cost, miner);
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN || !level.getBlockState(pos.above()).isAir()) {
            return InteractionResult.PASS;
        }
        BlockState state = level.getBlockState(pos);
        BlockState tilled;
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.DIRT_PATH)) {
            tilled = Blocks.FARMLAND.defaultBlockState();
        } else if (state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)) {
            tilled = Blocks.DIRT.defaultBlockState();
        } else {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        if (!canUse(stack, this.cost, player)) {
            return InteractionResult.PASS;
        }
        level.playSound(player, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!level.isClientSide()) {
            level.setBlock(pos, tilled, Block.UPDATE_ALL_IMMEDIATE);
            if (state.is(Blocks.ROOTED_DIRT)) {
                Block.popResourceFromFace(level, pos, face, new ItemStack(Items.HANGING_ROOTS));
            }
            use(stack, this.cost, player);
        }
        return Tools.success(level);
    }
}
