package com.industriallegacy.item;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mining and diamond drills: a pickaxe and shovel in one, at iron or diamond level. Every block
 * costs EU, and a drill without enough mines at hand speed.
 */
public class DrillItem extends ElectricToolItem {
    private final float speed;
    private final boolean diamond;

    public DrillItem(Properties properties, double cost, float speed, boolean diamond) {
        super(properties, 10000.0, 100.0, 1, cost);
        this.speed = speed;
        this.diamond = diamond;
    }

    private static boolean effective(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    public double cost() {
        return this.cost;
    }

    public boolean diamond() {
        return this.diamond;
    }

    /** Whether this drill gets drops from {@code state}. */
    public boolean harvests(BlockState state) {
        return effective(state) && (this.diamond || !state.is(BlockTags.NEEDS_DIAMOND_TOOL));
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return effective(state) && canUse(stack, this.cost, null) ? this.speed : 1.0F;
    }

    @Override
    //? if <1.20.6 {
    /*public boolean isCorrectToolForDrops(BlockState state) {
    *///?} else {
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
    //?}
        return this.harvests(state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0F) {
            use(stack, this.cost, miner);
        }
        return true;
    }
}
