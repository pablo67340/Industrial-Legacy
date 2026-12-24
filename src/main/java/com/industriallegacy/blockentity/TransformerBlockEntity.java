package com.industriallegacy.blockentity;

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
 * LV to EV transformers. Stepping down takes the higher tier in through the front and sends four
 * packets of its own tier out of the other sides; stepping up does the reverse with one packet.
 */
public class TransformerBlockEntity extends ElectricBlockEntity {
    public static final int MODE_REDSTONE = 0;
    public static final int MODE_STEP_DOWN = 1;
    public static final int MODE_STEP_UP = 2;

    private final int tier;
    private int mode = MODE_REDSTONE;
    private boolean stepUp;
    private boolean initialized;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            TransformerBlockEntity be = TransformerBlockEntity.this;
            switch (index) {
                case 0: return be.mode;
                case 1: return be.stepUp ? 1 : 0;
                default: return 0;
            }
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public TransformerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int tier) {
        super(type, pos, state, 0, EnergyTier.power(tier) * 8.0, tier);
        this.tier = tier;
        this.applyMode(false);
    }

    public int tier() {
        return this.tier;
    }

    public int mode() {
        return this.mode;
    }

    public void setMode(int mode) {
        if (mode >= MODE_REDSTONE && mode <= MODE_STEP_UP) {
            this.mode = mode;
            this.setChanged();
            this.updateMode();
        }
    }

    private void applyMode(boolean up) {
        this.stepUp = up;
        this.sourceTier = up ? this.tier + 1 : this.tier;
        this.sinkTier = up ? this.tier : this.tier + 1;
    }

    private void updateMode() {
        boolean up = this.mode == MODE_REDSTONE ? this.level.hasNeighborSignal(this.worldPosition) : this.mode == MODE_STEP_UP;
        if (up != this.stepUp || !this.initialized) {
            this.initialized = true;
            this.applyMode(up);
            this.setActive(up);
            EnergyNetwork.changed(this.level);
        }
    }

    @Override
    protected int sinkSides() {
        return this.stepUp ? EnergyNetwork.allBut(this.facing()) : EnergyNetwork.sideMask(this.facing());
    }

    @Override
    protected int sourceSides() {
        return this.stepUp ? EnergyNetwork.sideMask(this.facing()) : EnergyNetwork.allBut(this.facing());
    }

    @Override
    protected int packets() {
        int full = (int) Math.floor(this.energy / EnergyTier.power(this.sourceTier));
        return Math.min(this.stepUp ? 1 : 4, full);
    }

    @Override
    protected double offered() {
        return this.packets() > 0 ? this.energy : 0.0;
    }

    @Override
    public void serverTick() {
        this.updateMode();
        this.emitEnergy();
    }

    @Override
    public void onFacingChanged() {
        this.initialized = false;
        super.onFacingChanged();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.TRANSFORMER, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("mode", this.mode);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        int saved = in.getInt("mode");
        this.mode = saved >= MODE_REDSTONE && saved <= MODE_STEP_UP ? saved : MODE_REDSTONE;
    }
}
