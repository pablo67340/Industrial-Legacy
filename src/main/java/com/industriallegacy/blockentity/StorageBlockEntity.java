package com.industriallegacy.blockentity;

import com.industriallegacy.compat.ItemData;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.energy.EnergyTier;
import com.industriallegacy.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BatCell, MFE and MFS Unit. Energy comes in on every side but the front and leaves
 * through the front, one packet of the block's tier per tick once that much is stored.
 */
public class StorageBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_CHARGE = 0;
    public static final int SLOT_DISCHARGE = 1;
    public static final int REDSTONE_MODES = 6;
    public static final String ENERGY = "energy";

    private final double output;
    private int redstoneMode;
    private boolean emitting;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            StorageBlockEntity be = StorageBlockEntity.this;
            switch (index) {
                case 0: return MachineMenu.low(be.energy);
                case 1: return MachineMenu.high(be.energy);
                case 2: return be.redstoneMode;
                default: return 0;
            }
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int tier, double capacity) {
        super(type, pos, state, 2, capacity, tier);
        this.output = EnergyTier.power(tier);
    }

    public int tier() {
        return this.sourceTier;
    }

    public double output() {
        return this.output;
    }

    /** Moves EU straight in (positive) or out, for the electrolyzer. Returns the signed amount moved. */
    public double transfer(double amount) {
        double next = Math.max(0.0, Math.min(this.capacity, this.energy + amount));
        double moved = next - this.energy;
        if (moved != 0.0) {
            this.energy = next;
            this.setChanged();
        }
        return moved;
    }

    public int redstoneMode() {
        return this.redstoneMode;
    }

    public void cycleRedstoneMode() {
        this.redstoneMode = (this.redstoneMode + 1) % REDSTONE_MODES;
        this.setChanged();
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.allBut(this.facing());
    }

    @Override
    protected int sourceSides() {
        return EnergyNetwork.sideMask(this.facing());
    }

    @Override
    protected double offered() {
        return this.shouldEmitEnergy() && this.energy >= this.output ? this.energy : 0.0;
    }

    @Override
    public void serverTick() {
        this.chargeSlot(SLOT_CHARGE, this.sourceTier);
        this.dischargeSlot(SLOT_DISCHARGE, this.sourceTier, 0.0);
        this.emitEnergy();
        boolean emit = this.shouldEmitRedstone();
        if (emit != this.emitting) {
            this.emitting = emit;
            this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
        }
    }

    public boolean emitsRedstone() {
        return this.emitting;
    }

    public int comparatorOutput() {
        return Math.min((int) (this.energy * 15.0 / this.capacity), 15);
    }

    private boolean shouldEmitRedstone() {
        switch (this.redstoneMode) {
            case 1: return this.energy >= this.capacity;
            case 2: return this.energy > this.output && this.energy < this.capacity;
            case 3: return this.energy < this.output;
            default: return false;
        }
    }

    private boolean shouldEmitEnergy() {
        boolean powered = this.level.hasNeighborSignal(this.worldPosition);
        if (this.redstoneMode == 4) {
            return !powered;
        }
        return this.redstoneMode != 5 || !powered || this.energy >= this.capacity;
    }

    @Override
    public void onPlaced(ItemStack stack) {
        this.energy = Math.min(this.capacity, ItemData.getDouble(stack, ENERGY));
    }

    @Override
    public void onDropped(ItemStack stack) {
        double kept = this.energy * ILConfig.balance.energyRetainedInStorageBlockDrops.get();
        if (kept > 0.0) {
            ItemData.setDouble(stack, ENERGY, kept);
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.STORAGE, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_CHARGE ? stack.getItem() instanceof ElectricItem : MachineMenu.dischargeable(stack);
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("redstoneMode", this.redstoneMode);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.energy = Math.min(this.energy, this.capacity);
        int mode = in.getInt("redstoneMode");
        this.redstoneMode = mode >= 0 && mode < REDSTONE_MODES ? mode : 0;
    }
}
