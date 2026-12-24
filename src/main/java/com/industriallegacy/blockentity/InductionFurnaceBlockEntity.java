package com.industriallegacy.blockentity;

import com.industriallegacy.block.MachineBlock;
import com.industriallegacy.compat.Inventories;
import com.industriallegacy.compat.Smelting;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Smelts two stacks side by side. Heat climbs one point a tick while it has work or a redstone
 * signal, up to 10000, and each tick of work adds heat / 30 progress for 15 EU; 4000 progress
 * smelts one item from each input. Without work or energy the heat drops 4 a tick.
 */
public class InductionFurnaceBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_DISCHARGE = 2;
    public static final int MAX_HEAT = 10000;
    public static final int LENGTH = 4000;
    private static final int[] INPUTS = {0, 1};
    private static final int[] OUTPUTS = {3, 4};
    private static final int COST = 15;

    private int heat;
    private int progress;
    private final Item[] cachedItem = new Item[2];
    private final Smelting.Result[] cachedResult = new Smelting.Result[2];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            InductionFurnaceBlockEntity be = InductionFurnaceBlockEntity.this;
            switch (index) {
                case 0: return MachineMenu.low(be.energy);
                case 1: return MachineMenu.high(be.energy);
                case 2: return be.progress;
                default: return be.heat;
            }
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 4;
        }
    };

    public InductionFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 5, MAX_HEAT, 2);
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public void serverTick() {
        boolean changed = false;
        if (this.energy < this.capacity) {
            double before = this.energy;
            this.dischargeSlot(SLOT_DISCHARGE, this.sinkTier, this.capacity);
            changed = this.energy != before;
        }
        boolean active = this.getBlockState().getValue(MachineBlock.ACTIVE) && this.heat > 0;
        if (this.progress >= LENGTH) {
            this.operate(0);
            this.operate(1);
            this.progress = 0;
            active = false;
            changed = true;
        }
        boolean canOperate = this.canOperate(0) || this.canOperate(1);
        if (this.energy > 0.0 && (canOperate || this.level.hasNeighborSignal(this.worldPosition))) {
            this.energy = Math.max(0.0, this.energy - 1.0);
            if (this.heat < MAX_HEAT) {
                this.heat++;
            }
            active = true;
            changed = true;
        } else if (this.heat > 0) {
            this.heat -= Math.min(this.heat, 4);
            changed = true;
        }
        if (active && this.progress != 0) {
            if (!canOperate || this.energy < COST) {
                if (!canOperate) {
                    this.progress = 0;
                }
                active = false;
            }
        } else if (canOperate) {
            if (this.energy >= COST) {
                active = true;
            }
        } else {
            this.progress = 0;
        }
        if (active && canOperate) {
            this.progress += this.heat / 30;
            this.energy = Math.max(0.0, this.energy - COST);
        }
        if (changed) {
            this.setChanged();
        }
        this.setActive(active);
    }

    private Smelting.Result result(int pair) {
        ItemStack input = this.items.get(INPUTS[pair]);
        if (input.isEmpty()) {
            this.cachedItem[pair] = null;
            return null;
        }
        if (input.getItem() != this.cachedItem[pair]) {
            this.cachedItem[pair] = input.getItem();
            this.cachedResult[pair] = Smelting.find(this.level, input);
        }
        return this.cachedResult[pair];
    }

    private boolean canOperate(int pair) {
        Smelting.Result result = this.result(pair);
        return result != null && Inventories.fits(this.items.get(OUTPUTS[pair]), result.output());
    }

    private void operate(int pair) {
        if (!this.canOperate(pair)) {
            return;
        }
        ItemStack result = this.result(pair).output().copy();
        ItemStack output = this.items.get(OUTPUTS[pair]);
        if (output.isEmpty()) {
            this.items.set(OUTPUTS[pair], result);
        } else {
            output.grow(result.getCount());
        }
        this.items.get(INPUTS[pair]).shrink(1);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.INDUCTION, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == INPUTS[0] || slot == INPUTS[1]) {
            return !(stack.getItem() instanceof ElectricItem);
        }
        return slot == SLOT_DISCHARGE && MachineMenu.dischargeable(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != OUTPUTS[0] && slot != OUTPUTS[1] && this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUTS[0] || slot == OUTPUTS[1];
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("heat", this.heat);
        out.putInt("progress", this.progress);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.heat = Math.max(0, Math.min(MAX_HEAT, in.getInt("heat")));
        this.progress = Math.max(0, in.getInt("progress"));
    }
}
