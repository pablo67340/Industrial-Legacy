package com.industriallegacy.blockentity;

import com.industriallegacy.block.CableBlock;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.energy.ItemEnergy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Holds 10000 EU and burns one every 4 ticks while lit. Takes 32 EU packets from the cable it is mounted on. */
public class LuminatorBlockEntity extends ElectricBlockEntity {
    public static final double CAPACITY = 10000.0;
    private int ticker;

    public LuminatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0, CAPACITY, 1);
    }

    @Override
    protected int sinkSides() {
        if (this.level == null) {
            return 0;
        }
        BlockPos support = this.worldPosition.relative(this.facing().getOpposite());
        return this.level.getBlockState(support).getBlock() instanceof CableBlock ? EnergyNetwork.sideMask(this.facing().getOpposite()) : 0;
    }

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public void serverTick() {
        if (++this.ticker % 4 == 0 && this.energy > 0.0) {
            this.energy = Math.max(0.0, this.energy - 1.0);
            this.setChanged();
        }
        this.setActive(this.energy > 0.0);
    }

    /** Fills the buffer from a held electric item, as much as it has and the luminator has room for. */
    public boolean chargeFrom(ItemStack held, boolean simulate) {
        double room = this.capacity - this.energy;
        if (room <= 0.0) {
            return false;
        }
        double moved = ItemEnergy.discharge(held, room, 2, true, false, simulate);
        if (moved <= 0.0) {
            return false;
        }
        if (!simulate) {
            this.energy += moved;
            this.setChanged();
            this.setActive(true);
        }
        return true;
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
