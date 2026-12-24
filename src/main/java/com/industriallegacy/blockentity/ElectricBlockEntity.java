package com.industriallegacy.blockentity;

import com.industriallegacy.block.MachineBlock;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.energy.EnergySink;
import com.industriallegacy.energy.EnergyTier;
import com.industriallegacy.energy.ItemEnergy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A machine with an EU buffer. Subclasses pick which sides take energy in and which send it
 * out; sending runs on the block's own tick through {@link EnergyNetwork#emit}.
 */
public abstract class ElectricBlockEntity extends MachineBlockEntity implements EnergySink {
    protected double energy;
    protected double capacity;
    protected int sinkTier;
    protected int sourceTier;
    private final EnergyNetwork.Routes routes = new EnergyNetwork.Routes();

    protected ElectricBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots, double capacity, int tier) {
        super(type, pos, state, slots);
        this.capacity = capacity;
        this.sinkTier = tier;
        this.sourceTier = tier;
    }

    public double energy() {
        return this.energy;
    }

    public double capacity() {
        return this.capacity;
    }

    public Direction facing() {
        return this.getBlockState().getValue(MachineBlock.FACING);
    }

    /** Sides that take energy in, as a bit mask over direction indexes. */
    protected int sinkSides() {
        return 0;
    }

    /** Sides that send energy out. */
    protected int sourceSides() {
        return 0;
    }

    /** Packets sent per tick. */
    protected int packets() {
        return 1;
    }

    /** EU on offer this tick. */
    protected double offered() {
        return this.energy;
    }

    /** Whether energy enters or leaves through {@code side}, which is where cables attach. */
    public boolean usesSide(Direction side) {
        return ((this.sinkSides() | this.sourceSides()) & (1 << side.get3DDataValue())) != 0;
    }

    @Override
    public boolean acceptsEnergyFrom(Direction side) {
        return (this.sinkSides() & (1 << side.get3DDataValue())) != 0;
    }

    @Override
    public double demandedEnergy() {
        return this.sinkSides() != 0 && this.energy < this.capacity ? this.capacity - this.energy : 0.0;
    }

    @Override
    public int sinkTier() {
        return this.sinkTier;
    }

    @Override
    public double injectEnergy(Direction side, double amount) {
        double accepted = Math.min(amount, this.demandedEnergy());
        if (accepted > 0.0) {
            this.energy += accepted;
            this.setChanged();
        }
        return accepted;
    }

    protected void emitEnergy() {
        int sides = this.sourceSides();
        double offer = this.offered();
        if (sides == 0 || offer <= 0.0 || this.level == null) {
            return;
        }
        double used = EnergyNetwork.emit(this.level, this.worldPosition, this.routes, sides, offer, this.packets(), this.sourceTier);
        if (used > 0.0) {
            this.energy = Math.max(0.0, this.energy - used);
            this.setChanged();
        }
    }

    /** Charges the item in {@code slot} from the buffer. */
    protected void chargeSlot(int slot, int tier) {
        ItemStack stack = this.items.get(slot);
        if (this.energy > 0.0 && !stack.isEmpty()) {
            double moved = ItemEnergy.charge(stack, this.energy, tier, false, false);
            if (moved > 0.0) {
                this.energy -= moved;
                this.setChanged();
            }
        }
    }

    /** Fills the buffer from the battery or redstone in {@code slot}. See {@link ItemEnergy#dischargeSlot}. */
    protected void dischargeSlot(int slot, int tier, double machineBuffer) {
        double space = this.capacity - this.energy;
        double gained = ItemEnergy.dischargeSlot(this.items.get(slot), space, tier, machineBuffer);
        if (gained > 0.0) {
            this.energy += gained;
            this.setChanged();
        }
    }

    /** Called when the block is turned to face another way. */
    public void onFacingChanged() {
        EnergyNetwork.changed(this.level);
    }

    public double packetPower() {
        return EnergyTier.power(this.sourceTier);
    }

    @Override
    protected void write(Out out) {
        out.putDouble("energy", this.energy);
    }

    @Override
    protected void read(In in) {
        double saved = in.getDouble("energy");
        this.energy = Double.isFinite(saved) ? Math.max(0.0, saved) : 0.0;
    }
}
