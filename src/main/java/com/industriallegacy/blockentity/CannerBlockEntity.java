package com.industriallegacy.blockentity;

import com.industriallegacy.compat.Foods;
import com.industriallegacy.compat.ItemData;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.item.FuelCanItem;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * IC2 1.97's canning machine. With tin cans below it cans food, one can per two hunger, 50 ticks a
 * can. With an empty fuel can it takes a fuel item every 100 ticks for 600 ticks: coalfuel and
 * biofuel cells add fuel, then redstone, glowstone and gunpowder add 20, 30 and 40% of what is in.
 */
public class CannerBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_DISCHARGE = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_CAN = 3;
    public static final int LENGTH = 600;
    private static final int FOOD = 1;
    private static final int FUEL = 2;

    private int progress;
    private int fuelQuality;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            CannerBlockEntity be = CannerBlockEntity.this;
            switch (index) {
                case 0: return (int) be.energy;
                case 1: return be.progress;
                default: return be.length();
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

    public CannerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 4, 631.0, 1);
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public void serverTick() {
        boolean can = this.canOperate();
        if (can && this.energy <= LENGTH) {
            this.dischargeSlot(SLOT_DISCHARGE, this.sinkTier, LENGTH);
        }
        int mode = this.mode();
        if (can && (mode == FOOD && this.progress >= this.foodValue(this.items.get(SLOT_INPUT)) * 50
                || mode == FUEL && this.progress > 0 && this.progress % 100 == 0)) {
            boolean incremental = mode == FUEL && this.progress < LENGTH;
            this.operate(mode, incremental);
            if (!incremental) {
                this.fuelQuality = 0;
                this.progress = 0;
                can = this.canOperate();
            }
            this.setChanged();
        }
        boolean active = can && this.energy >= 1.0;
        if (!can && mode != FUEL && (this.progress != 0 || this.fuelQuality != 0)) {
            this.progress = 0;
            this.fuelQuality = 0;
            this.setChanged();
        }
        if (active) {
            this.progress++;
            this.energy -= 1.0;
            this.setChanged();
        }
        this.setActive(active);
    }

    /** Ticks the current job takes, for the progress gauge. */
    private int length() {
        if (this.mode() == FOOD) {
            int food = this.foodValue(this.items.get(SLOT_INPUT));
            if (food > 0) {
                return 50 * food;
            }
        }
        return LENGTH;
    }

    private int mode() {
        ItemStack can = this.items.get(SLOT_CAN);
        if (can.is(ModItems.get("tin_can"))) {
            return FOOD;
        }
        return can.is(ModItems.get("empty_fuel_can")) ? FUEL : 0;
    }

    private boolean canOperate() {
        ItemStack input = this.items.get(SLOT_INPUT);
        if (input.isEmpty()) {
            return false;
        }
        ItemStack output = this.items.get(SLOT_OUTPUT);
        switch (this.mode()) {
            case FOOD:
                int food = this.foodValue(input);
                return food > 0 && food <= this.items.get(SLOT_CAN).getCount() && (output.isEmpty()
                        || output.is(ModItems.get("filled_tin_can")) && output.getCount() + food <= output.getMaxStackSize());
            case FUEL:
                return this.fuelValue(input) > 0 && output.isEmpty();
            default:
                return false;
        }
    }

    private void operate(int mode, boolean incremental) {
        ItemStack input = this.items.get(SLOT_INPUT);
        if (mode == FOOD) {
            int food = this.foodValue(input);
            ItemStack bowl = remainderOf(input);
            input.shrink(1);
            if (input.isEmpty() && !bowl.isEmpty()) {
                this.items.set(SLOT_INPUT, bowl);
            }
            this.items.get(SLOT_CAN).shrink(food);
            ItemStack output = this.items.get(SLOT_OUTPUT);
            if (output.isEmpty()) {
                this.items.set(SLOT_OUTPUT, new ItemStack(ModItems.get("filled_tin_can"), food));
            } else {
                output.grow(food);
            }
            return;
        }
        int fuel = this.fuelValue(input);
        input.shrink(1);
        this.fuelQuality += fuel;
        if (!incremental) {
            this.items.get(SLOT_CAN).shrink(1);
            ItemStack filled = new ItemStack(ModItems.get("filled_fuel_can"));
            ItemData.setInt(filled, FuelCanItem.VALUE, this.fuelQuality);
            this.items.set(SLOT_OUTPUT, filled);
        }
    }

    /** Stews and soups leave their bowl, honey its bottle. */
    private static ItemStack remainderOf(ItemStack food) {
        if (food.is(Items.MUSHROOM_STEW) || food.is(Items.RABBIT_STEW) || food.is(Items.BEETROOT_SOUP) || food.is(Items.SUSPICIOUS_STEW)) {
            return new ItemStack(Items.BOWL);
        }
        return food.is(Items.HONEY_BOTTLE) ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY;
    }

    /** Tin cans the food fills: half its hunger, rounded up, and 6 for a cake. */
    private int foodValue(ItemStack stack) {
        if (stack.is(Items.CAKE)) {
            return 6;
        }
        if (stack.is(ModItems.get("filled_tin_can"))) {
            return 0;
        }
        return (Foods.nutrition(stack) + 1) / 2;
    }

    private int fuelValue(ItemStack stack) {
        if (stack.is(ModItems.get("coalfuel_cell"))) {
            return 2548;
        }
        if (stack.is(ModItems.get("biofuel_cell"))) {
            return 868;
        }
        if (this.fuelQuality <= 0) {
            return 0;
        }
        if (stack.is(Items.REDSTONE)) {
            return (int) (this.fuelQuality * 0.2);
        }
        if (stack.is(Items.GLOWSTONE_DUST)) {
            return (int) (this.fuelQuality * 0.3);
        }
        return stack.is(Items.GUNPOWDER) ? (int) (this.fuelQuality * 0.4) : 0;
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.CANNER, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        switch (slot) {
            case SLOT_INPUT:
                return stack.is(Items.CAKE) || stack.is(ModItems.get("coalfuel_cell")) || stack.is(ModItems.get("biofuel_cell"))
                        || stack.is(Items.REDSTONE) || stack.is(Items.GLOWSTONE_DUST) || stack.is(Items.GUNPOWDER)
                        || Foods.nutrition(stack) > 0 && !stack.is(ModItems.get("filled_tin_can"));
            case SLOT_DISCHARGE:
                return MachineMenu.dischargeable(stack);
            case SLOT_CAN:
                return stack.is(ModItems.get("tin_can")) || stack.is(ModItems.get("empty_fuel_can"));
            default:
                return false;
        }
    }

    /** Like IC2: food and fuel go in the top, cans in the bottom, batteries in the sides. */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        int target = side == Direction.UP ? SLOT_INPUT : side == Direction.DOWN ? SLOT_CAN : SLOT_DISCHARGE;
        return slot == target && this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT;
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("progress", this.progress);
        out.putInt("fuelQuality", this.fuelQuality);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.progress = Math.max(0, in.getInt("progress"));
        this.fuelQuality = Math.max(0, in.getInt("fuelQuality"));
    }
}
