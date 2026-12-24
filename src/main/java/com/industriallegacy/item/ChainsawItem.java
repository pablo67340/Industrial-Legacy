package com.industriallegacy.item;

import com.industriallegacy.compat.Tools;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.2 {
/*import net.minecraft.server.level.ServerLevel;
*///?}

/**
 * Cuts wood, leaves and wool fast. Leaves and vines also drop themselves, as with shears, for
 * twice the EU; a hit with that much charge does 10 damage, and right-clicking shears sheep.
 */
public class ChainsawItem extends ElectricToolItem {
    public ChainsawItem(Properties properties) {
        super(properties, 10000.0, 100.0, 1, 50.0);
    }

    private static boolean effective(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.WOOL) || shearable(state);
    }

    private static boolean shearable(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(Blocks.VINE);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return effective(state) && canUse(stack, this.cost, null) ? 12.0F : 1.0F;
    }

    @Override
    //? if <1.20.6 {
    /*public boolean isCorrectToolForDrops(BlockState state) {
    *///?} else {
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
    //?}
        return effective(state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (level.isClientSide()) {
            return true;
        }
        if (shearable(state) && use(stack, 2.0 * this.cost, miner)) {
            Block.popResource(level, pos, new ItemStack(state.getBlock()));
        }
        if (state.getDestroySpeed(level, pos) != 0.0F) {
            use(stack, this.cost, miner);
        }
        return true;
    }

    @Override
    //? if <1.21.11 {
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        this.cut(stack, target, attacker);
        return true;
    }
    //?} else {
    /*public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        this.cut(stack, target, attacker);
    }
    *///?}

    /** Runs after the normal hit, so with the hurt cooldown it tops the damage up to 10. */
    private void cut(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!level(attacker).isClientSide() && use(stack, 2.0 * this.cost, attacker)) {
            target.hurt(attack(attacker), 10.0F);
        }
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Shearable) || !((Shearable) target).readyForShearing()) {
            return InteractionResult.PASS;
        }
        Level level = level(player);
        if (!level.isClientSide()) {
            if (!use(stack, 2.0 * this.cost, player)) {
                return InteractionResult.PASS;
            }
            //? if <1.21.2 {
            ((Shearable) target).shear(SoundSource.PLAYERS);
            //?} else {
            /*((Shearable) target).shear((ServerLevel) level, SoundSource.PLAYERS, stack);
            *///?}
        }
        return Tools.success(level);
    }

    private static Level level(Entity entity) {
        //? if <1.20 {
        /*return entity.level;
        *///?} else {
        return entity.level();
        //?}
    }

    private static DamageSource attack(LivingEntity attacker) {
        return Tools.attack(attacker);
    }
}
