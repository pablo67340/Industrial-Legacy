package com.industriallegacy.item;

import com.industriallegacy.block.CableBlock;
import com.industriallegacy.compat.Tools;
import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Insulation cutter. Right-click a cable to wrap it in one rubber; left-click strips a layer
 * back off and returns the rubber, at three times the wear.
 */
public class CutterItem extends Item {
    public CutterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        if (!(state.getBlock() instanceof CableBlock) || player == null) {
            return InteractionResult.PASS;
        }
        CableBlock cable = (CableBlock) state.getBlock();
        if (!cable.canAddInsulation() || !hasRubber(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            takeRubber(player);
            cable.addInsulation(level, pos, state);
            Tools.damage(context.getItemInHand(), 1, player, context.getHand());
        }
        return Tools.success(level);
    }

    /** Strips one layer of insulation off the cable at {@code pos}, dropping the rubber. */
    public static void strip(ItemStack tool, Level level, BlockPos pos, BlockState state, Player player) {
        CableBlock cable = (CableBlock) state.getBlock();
        if (cable.insulation <= 0 || level.isClientSide()) {
            return;
        }
        cable.removeInsulation(level, pos, state);
        Block.popResource(level, pos, new ItemStack(ModItems.get("rubber")));
        Tools.damage(tool, 3, player, InteractionHand.MAIN_HAND);
    }

    private static boolean hasRubber(Player player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.get("rubber"))) {
                return true;
            }
        }
        return false;
    }

    private static void takeRubber(Player player) {
        if (player.getAbilities().instabuild) {
            return;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.get("rubber"))) {
                stack.shrink(1);
                return;
            }
        }
    }
}
