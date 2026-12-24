package com.industriallegacy.blockentity;

import com.industriallegacy.block.IronFenceBlock;
import com.industriallegacy.energy.EnergyNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tops up the charge of the iron fence columns directly above and below it, up to 20 blocks
 * each way, for one EU per charge. Idles for 10 ticks when nothing needed charging.
 */
public class MagnetizerBlockEntity extends ElectricBlockEntity {
    private static final int REACH = 20;
    private int ticker;

    public MagnetizerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0, 100.0, 1);
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public void serverTick() {
        if (this.ticker-- > 0) {
            return;
        }
        boolean below = this.charge(-1);
        boolean above = this.charge(1);
        if (below || above) {
            this.setChanged();
        } else {
            this.ticker = 10;
        }
    }

    private boolean charge(int step) {
        boolean changed = false;
        for (int i = 1; i <= REACH && this.energy > 0.0; i++) {
            BlockPos pos = this.worldPosition.above(i * step);
            if (this.level.isOutsideBuildHeight(pos)) {
                break;
            }
            BlockState state = this.level.getBlockState(pos);
            if (!(state.getBlock() instanceof IronFenceBlock)) {
                break;
            }
            int need = IronFenceBlock.MAX_CHARGE - state.getValue(IronFenceBlock.CHARGE);
            if (need > 0) {
                changed = true;
                this.energy = Math.max(0.0, this.energy - need);
                this.level.setBlock(pos, state.setValue(IronFenceBlock.CHARGE, IronFenceBlock.MAX_CHARGE), Block.UPDATE_CLIENTS);
            }
        }
        return changed;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("ticker", this.ticker);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.ticker = Math.max(0, in.getInt("ticker"));
    }
}
