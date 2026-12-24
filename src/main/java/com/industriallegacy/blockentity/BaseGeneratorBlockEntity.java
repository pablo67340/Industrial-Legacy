package com.industriallegacy.blockentity;

import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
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
 * IC2 1.97's base generator: fuel turns into a tiny buffer that empties into the charge slot
 * first, then onto the net at no more than {@link #production} a tick.
 */
public abstract class BaseGeneratorBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_CHARGE = 0;
    public static final int SLOT_FUEL = 1;
    private static final int ACTIVITY_PERIOD = 256;
    /** Keeps the lamp and light on through one-tick gaps when the net takes output unevenly. */
    private static final int HOLD_TICKS = 20;

    protected int fuel;
    protected double production;
    private int activityTicks = (int) (Math.random() * ACTIVITY_PERIOD);
    private int activityMeter;
    private int hold;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            BaseGeneratorBlockEntity be = BaseGeneratorBlockEntity.this;
            switch (index) {
                case 0: return MachineMenu.low(be.energy);
                case 1: return MachineMenu.high(be.energy);
                case 2: return be.gauge(14);
                case 3: return be.secondGauge();
                case 4: return Math.min(be.readout(), Short.MAX_VALUE);
                default: return 0;
            }
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    protected BaseGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, double production, double buffer) {
        super(type, pos, state, slots, buffer, 1);
        this.production = production;
    }

    @Override
    protected int sourceSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    protected double offered() {
        return Math.min(this.production, this.energy);
    }

    @Override
    public void serverTick() {
        if (this.needsFuel()) {
            this.gainFuel();
        }
        boolean active = this.gainEnergy();
        if (this.isRemoved()) {
            return;
        }
        this.energy = Math.min(this.energy, this.capacity);
        if (this.energy > 0.0) {
            this.chargeSlot(SLOT_CHARGE, this.sourceTier);
            this.emitEnergy();
        }
        if (!this.delayActiveUpdate()) {
            this.hold = active ? HOLD_TICKS : Math.max(0, this.hold - 1);
            this.setActive(this.hold > 0);
            return;
        }
        if (this.activityTicks++ % ACTIVITY_PERIOD == 0) {
            this.setActive(this.activityMeter > 0);
            this.activityMeter = 0;
        }
        this.activityMeter += active ? 1 : -1;
    }

    protected boolean needsFuel() {
        return this.fuel <= 0 && this.energy + this.production <= this.capacity;
    }

    protected abstract void gainFuel();

    protected boolean gainEnergy() {
        if (this.fuel > 0 && this.energy + this.production <= this.capacity) {
            this.energy += this.production;
            this.fuel--;
            this.setChanged();
            return true;
        }
        return false;
    }

    /** Water and wind smooth their lamp over 256 ticks so it does not flicker. */
    protected boolean delayActiveUpdate() {
        return false;
    }

    /** The main gauge, out of {@code scale}. */
    protected abstract int gauge(int scale);

    protected int secondGauge() {
        return 0;
    }

    /** A number for the gauge tooltip. */
    protected int readout() {
        return this.fuel;
    }

    /** Swaps a used fuel item for what it leaves behind, such as the bucket. */
    protected void useFuelItem(ItemStack stack, ItemStack remainder) {
        if (!remainder.isEmpty() && stack.getCount() == 1) {
            this.items.set(SLOT_FUEL, remainder);
        } else {
            stack.shrink(1);
        }
        this.setChanged();
    }

    protected abstract MachineMenu.Kind kind();

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(this.kind(), id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_CHARGE ? stack.getItem() instanceof ElectricItem : this.isFuel(stack);
    }

    protected boolean isFuel(ItemStack stack) {
        return false;
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("fuel", this.fuel);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.fuel = Math.max(0, in.getInt("fuel"));
    }
}
