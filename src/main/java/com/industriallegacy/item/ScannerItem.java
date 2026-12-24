package com.industriallegacy.item;

import com.industriallegacy.compat.Tools;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if <1.21.2 {
import net.minecraft.world.InteractionResultHolder;
//?} else {
/*import net.minecraft.world.InteractionResult;
*///?}

/**
 * OD and OV scanners. Right-click reports the ore density, or with the OV scanner the ore value,
 * of the column under the player. In a miner they find ore around the pipe tip.
 */
public class ScannerItem extends ElectricToolItem {
    private final int range;
    private final boolean advanced;

    public ScannerItem(Properties properties, int tier, double cost, int range, boolean advanced) {
        super(properties, 10000.0, 50.0, tier, cost);
        this.range = range;
        this.advanced = advanced;
    }

    @Override
    //? if <1.21.2 {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return this.scan(level, player, stack) ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide()) : InteractionResultHolder.pass(stack);
    }
    //?} else {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return this.scan(level, player, player.getItemInHand(hand)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    *///?}

    private boolean scan(Level level, Player player, ItemStack stack) {
        if (level.isClientSide()) {
            return canUse(stack, this.cost, player);
        }
        if (!use(stack, this.cost, player)) {
            return false;
        }
        BlockPos pos = player.blockPosition();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
        String key = this.advanced ? "chat.industriallegacy.scanner.value" : "chat.industriallegacy.scanner.density";
        Tools.tell(player, Component.translatable(key, this.valueOfArea(level, pos)));
        return true;
    }

    private int valueOfArea(Level level, BlockPos pos) {
        long score = 0;
        long scanned = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = pos.getY(); y > minY(level); y--) {
            for (int x = pos.getX() - this.range; x <= pos.getX() + this.range; x++) {
                for (int z = pos.getZ() - this.range; z <= pos.getZ() + this.range; z++) {
                    int value = OreValue.of(level.getBlockState(at.set(x, y, z)));
                    score += this.advanced ? value : value > 0 ? 1 : 0;
                    scanned++;
                }
            }
        }
        return scanned > 0 ? (int) (1000.0 * score / scanned) : 0;
    }

    /** Pays for a miner's layer scan and gives its range, or 0 without the charge. */
    public int startLayerScan(ItemStack stack) {
        return use(stack, this.cost, null) ? this.range : 0;
    }

    private static int minY(Level level) {
        //? if >=1.21.2 {
        /*return level.getMinY();
        *///?} else {
        return level.getMinBuildHeight();
        //?}
    }
}
