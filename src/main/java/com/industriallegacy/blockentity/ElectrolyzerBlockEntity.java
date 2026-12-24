package com.industriallegacy.blockentity;

import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Banks a touching BatCell, MFE or MFS Unit in cells. Past 70% full it spends 20000 EU to split a
 * water cell; under 30% it burns an electrolyzed cell back for 14000, 16000 or 18000 EU by tier.
 */
public class ElectrolyzerBlockEntity extends MachineBlockEntity {
    public static final int SLOT_WATER = 0;
    public static final int SLOT_ELECTROLYZED = 1;
    public static final int CELL_ENERGY = 20000;
    private static final Direction[] SEARCH = {Direction.DOWN, Direction.UP, Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};

    private int energy;
    private int ticker = (int) (Math.random() * 16);
    private StorageBlockEntity storage;
    private int mode;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ElectrolyzerBlockEntity be = ElectrolyzerBlockEntity.this;
            return index == 0 ? be.energy : index == 1 ? be.mode : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public ElectrolyzerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 2);
    }

    @Override
    public void serverTick() {
        if (this.ticker++ % 16 == 0) {
            this.storage = this.findStorage();
        }
        if (this.storage != null && this.storage.isRemoved()) {
            this.storage = null;
        }
        int now = 0;
        if (this.storage != null) {
            double fill = this.storage.capacity() <= 0.0 ? 0.0 : this.storage.energy() / this.storage.capacity();
            if (fill >= 0.7 && this.canDrain()) {
                this.drain();
                now = 1;
            }
            if (fill <= 0.3 && (this.canPower() || this.energy > 0)) {
                this.power();
                now = 2;
            }
        }
        this.mode = now;
        this.setActive(now != 0);
    }

    private Item water() {
        return ModItems.get("water_cell");
    }

    private Item electrolyzed() {
        return ModItems.get("electrolyzed_water_cell");
    }

    private boolean canDrain() {
        ItemStack in = this.items.get(SLOT_WATER);
        ItemStack out = this.items.get(SLOT_ELECTROLYZED);
        return in.is(this.water()) && (out.isEmpty() || out.is(this.electrolyzed()) && out.getCount() < out.getMaxStackSize());
    }

    private boolean canPower() {
        ItemStack in = this.items.get(SLOT_WATER);
        ItemStack out = this.items.get(SLOT_ELECTROLYZED);
        return (in.isEmpty() || in.is(this.water()) && in.getCount() < in.getMaxStackSize()) && out.is(this.electrolyzed());
    }

    private int rate() {
        switch (this.storage.tier()) {
            case 2: return 8;
            case 3: return 32;
            default: return 2;
        }
    }

    private void drain() {
        this.energy += (int) -this.storage.transfer(-this.rate());
        if (this.energy >= CELL_ENERGY) {
            this.energy -= CELL_ENERGY;
            this.items.get(SLOT_WATER).shrink(1);
            this.grow(SLOT_ELECTROLYZED, this.electrolyzed());
        }
        this.setChanged();
    }

    private void power() {
        if (this.energy > 0) {
            this.energy -= (int) this.storage.transfer(Math.min(this.rate(), this.energy));
        } else {
            this.energy += 12000 + 2000 * this.storage.tier();
            this.items.get(SLOT_ELECTROLYZED).shrink(1);
            this.grow(SLOT_WATER, this.water());
        }
        this.setChanged();
    }

    private void grow(int slot, Item item) {
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) {
            this.items.set(slot, new ItemStack(item));
        } else {
            stack.grow(1);
        }
    }

    private StorageBlockEntity findStorage() {
        for (Direction side : SEARCH) {
            BlockEntity be = this.level.getBlockEntity(this.worldPosition.relative(side));
            if (be instanceof StorageBlockEntity) {
                return (StorageBlockEntity) be;
            }
        }
        return null;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.ELECTROLYZER, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(slot == SLOT_WATER ? this.water() : this.electrolyzed());
    }

    @Override
    protected void write(Out out) {
        out.putInt("energy", this.energy);
    }

    @Override
    protected void read(In in) {
        this.energy = Math.max(0, in.getInt("energy"));
    }
}
