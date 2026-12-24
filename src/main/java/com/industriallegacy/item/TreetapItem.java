package com.industriallegacy.item;

import com.industriallegacy.block.RubberLogBlock;
import com.industriallegacy.block.RubberLogBlock.Resin;
import com.industriallegacy.compat.Tools;
import com.industriallegacy.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Taps resin from the hole on a rubber log. Wet holes give one to three resin and dry out; a
 * dry hole has a one in five chance to give a single resin and a one in five chance to close.
 */
public class TreetapItem extends Item {
    public TreetapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return tap(context, c -> {
            if (c.getPlayer() != null) {
                Tools.damage(c.getItemInHand(), 1, c.getPlayer(), c.getHand());
            }
        });
    }

    /** Taps the clicked hole, calling {@code cost} on the server when it gave or dried anything. */
    public static InteractionResult tap(UseOnContext context, Consumer<UseOnContext> cost) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RubberLogBlock)) {
            return InteractionResult.PASS;
        }
        Resin resin = state.getValue(RubberLogBlock.RESIN);
        if (resin.isPlain() || resin.facing != context.getClickedFace()) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        RandomSource random = level.getRandom();
        boolean worked = false;
        if (resin.wet) {
            level.setBlockAndUpdate(pos, state.setValue(RubberLogBlock.RESIN, resin.withWet(false)));
            eject(level, pos, resin.facing, 1 + random.nextInt(3));
            worked = true;
        } else {
            if (random.nextInt(5) == 0) {
                level.setBlockAndUpdate(pos, state.setValue(RubberLogBlock.RESIN, Resin.PLAIN));
                worked = true;
            }
            if (random.nextInt(5) == 0) {
                eject(level, pos, resin.facing, 1);
                worked = true;
            }
        }
        if (!worked) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 0.6F, 1.2F);
        cost.accept(context);
        return InteractionResult.SUCCESS;
    }

    private static void eject(Level level, BlockPos pos, Direction side, int count) {
        double x = pos.getX() + 0.5 + side.getStepX() * 0.3;
        double y = pos.getY() + 0.5 + side.getStepY() * 0.3;
        double z = pos.getZ() + 0.5 + side.getStepZ() * 0.3;
        for (int i = 0; i < count; i++) {
            ItemEntity entity = new ItemEntity(level, x, y, z, new ItemStack(ModItems.get("resin")));
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
    }
}
