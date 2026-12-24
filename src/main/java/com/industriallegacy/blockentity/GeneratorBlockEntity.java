package com.industriallegacy.blockentity;

import com.industriallegacy.compat.Fuel;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Burns furnace fuel for 10 EU/t. One item lasts a quarter of its furnace burn time. */
public class GeneratorBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_CHARGE = 0;
    public static final int SLOT_FUEL = 1;

    private int fuel;
    private int totalFuel;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            GeneratorBlockEntity be = GeneratorBlockEntity.this;
            switch (index) {
                case 0: return MachineMenu.low(be.energy);
                case 1: return MachineMenu.high(be.energy);
                case 2: return Math.min(be.fuel, Short.MAX_VALUE);
                case 3: return Math.min(be.totalFuel, Short.MAX_VALUE);
                default: return 0;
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

    public GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 2, 4000.0, 1);
    }

    private double production() {
        return Math.round(10.0F * ILConfig.balance.energy.generator.get().floatValue());
    }

    @Override
    protected int sourceSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public void serverTick() {
        double production = this.production();
        double free = this.capacity - this.energy;
        if (this.fuel <= 0 && free >= production) {
            this.gainFuel();
        }
        boolean active = false;
        if (production > 0.0 && this.fuel > 0 && this.capacity - this.energy >= production) {
            this.energy += production;
            this.fuel--;
            active = true;
            this.setChanged();
        }
        this.setActive(active);
        this.chargeSlot(SLOT_CHARGE, this.sourceTier);
        this.emitEnergy();
    }

    private void gainFuel() {
        ItemStack stack = this.items.get(SLOT_FUEL);
        if (!this.isFuel(stack)) {
            return;
        }
        int value = Fuel.burnTime(this.level, stack) / 4;
        if (value <= 0) {
            return;
        }
        ItemStack remainder = remainderOf(stack);
        stack.shrink(1);
        if (stack.isEmpty() && !remainder.isEmpty()) {
            this.items.set(SLOT_FUEL, remainder);
        }
        this.fuel += value;
        this.totalFuel = value;
        this.setChanged();
    }

    private static ItemStack remainderOf(ItemStack stack) {
        //? if >=26.1 {
        /*net.minecraft.world.item.ItemStackTemplate template = stack.getItem().getCraftingRemainder();
        return template == null ? ItemStack.EMPTY : template.create();
        *///?} else if >=1.21.2 {
        /*ItemStack remainder = stack.getItem().getCraftingRemainder();
        return remainder == null ? ItemStack.EMPTY : remainder.copy();
        *///?} else {
        return stack.getItem().hasCraftingRemainingItem() ? new ItemStack(stack.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
        //?}
    }

    private boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(Items.LAVA_BUCKET) && this.level != null && Fuel.burnTime(this.level, stack) > 0;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.GENERATOR, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_CHARGE ? stack.getItem() instanceof ElectricItem : this.isFuel(stack);
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("fuel", this.fuel);
        out.putInt("totalFuel", this.totalFuel);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.fuel = Math.max(0, in.getInt("fuel"));
        this.totalFuel = Math.max(0, in.getInt("totalFuel"));
    }
}
