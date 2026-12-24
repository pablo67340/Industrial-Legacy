package com.industriallegacy.block;

import com.industriallegacy.compat.Tools;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
//? if >=1.20.6 && <1.21.2 {
import net.minecraft.world.ItemInteractionResult;
//?}

/**
 * A log or wood block that an axe strips. The block handles the axe itself, so stripping works
 * the same on every loader without touching the axe's own table.
 */
public class StrippableLogBlock extends RotatedPillarBlock {
    private final Supplier<Block> stripped;
    //? if >=1.20.6 {
    private final com.mojang.serialization.MapCodec<RotatedPillarBlock> codec;
    //?}

    public StrippableLogBlock(Properties properties, Supplier<Block> stripped) {
        super(properties);
        this.stripped = stripped;
        //? if >=1.20.6 {
        this.codec = simpleCodec(p -> new StrippableLogBlock(p, stripped));
        //?}
    }

    //? if >=1.20.6 {
    @Override
    public com.mojang.serialization.MapCodec<? extends RotatedPillarBlock> codec() {
        return this.codec;
    }
    //?}

    /** Runs after the block was swapped for its stripped form, on the server only. */
    protected void onStripped(BlockState state, Level level, BlockPos pos) {
    }

    private boolean strip(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(stack.getItem() instanceof AxeItem)) {
            return false;
        }
        level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (!level.isClientSide()) {
            level.setBlock(pos, this.stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS)), Block.UPDATE_ALL_IMMEDIATE);
            this.onStripped(state, level, pos);
            Tools.damage(stack, 1, player, hand);
        }
        return true;
    }

    //? if <1.20.6 {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.strip(player.getItemInHand(hand), state, level, pos, player, hand) ? Tools.success(level) : InteractionResult.PASS;
    }
    *///?} else if <1.21.2 {
    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.strip(stack, state, level, pos, player, hand) ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    //?} else {
    /*@Override
    public InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return this.strip(stack, state, level, pos, player, hand) ? InteractionResult.SUCCESS
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    *///?}
}
