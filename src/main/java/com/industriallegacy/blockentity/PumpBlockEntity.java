package com.industriallegacy.blockentity;

import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Spends 1 EU a tick for 200 ticks, then lifts the water or lava source below into an empty
 * cell or bucket. Lava goes to a touching geothermal generator first. Filled containers go into
 * a touching chest, or drop when none has room.
 */
public class PumpBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_DISCHARGE = 1;
    public static final int CHARGE_TIME = 200;

    private int pumpCharge;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            PumpBlockEntity be = PumpBlockEntity.this;
            return index == 0 ? (int) be.energy : index == 1 ? be.pumpCharge : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public PumpBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 2, 200.0, 1);
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    private boolean ready() {
        return this.pumpCharge >= CHARGE_TIME;
    }

    @Override
    public void serverTick() {
        if (this.energy >= 1.0 && !this.ready()) {
            this.energy -= 1.0;
            this.pumpCharge++;
            this.setChanged();
        }
        this.dischargeSlot(SLOT_DISCHARGE, this.sinkTier, this.capacity);
        if (this.ready()) {
            this.pump();
        }
        if (this.energy >= 1.0) {
            this.setActive(!this.ready());
        }
    }

    private void pump() {
        if (!this.hasContainer()) {
            return;
        }
        BlockPos below = this.worldPosition.below();
        FluidState fluid = this.level.getFluidState(below);
        if (!fluid.isSource() || !(this.level.getBlockState(below).getBlock() instanceof LiquidBlock)) {
            return;
        }
        boolean lava = fluid.is(FluidTags.LAVA);
        if (!lava && !fluid.is(FluidTags.WATER)) {
            return;
        }
        this.level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        this.pumpThis(lava);
    }

    /** Charged with somewhere to put a liquid, so a miner can hand it one. */
    public boolean canHarvest() {
        return this.ready() && this.hasContainer();
    }

    /** Takes a source block the caller already removed. */
    public void pumpThis(boolean lava) {
        this.pumpCharge = 0;
        this.setChanged();
        if (lava && this.deliverLavaToGeo()) {
            return;
        }
        ItemStack input = this.items.get(SLOT_INPUT);
        if (input.is(Items.BUCKET)) {
            input.shrink(1);
            this.distribute(new ItemStack(lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET));
        } else if (input.is(ModItems.get("empty_cell"))) {
            input.shrink(1);
            this.distribute(new ItemStack(ModItems.get(lava ? "lava_cell" : "water_cell")));
        } else {
            this.fillChestBucket(lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET);
        }
    }

    private boolean hasContainer() {
        ItemStack input = this.items.get(SLOT_INPUT);
        return input.is(Items.BUCKET) || input.is(ModItems.get("empty_cell")) || this.chestBucket() != null;
    }

    /** IC2 offers 3000 and counts it delivered once more than 20 is taken. */
    private boolean deliverLavaToGeo() {
        int lava = 3000;
        for (Direction side : Direction.values()) {
            if (lava <= 0) {
                break;
            }
            BlockEntity be = this.level.getBlockEntity(this.worldPosition.relative(side));
            if (be instanceof GeothermalGeneratorBlockEntity) {
                lava = ((GeothermalGeneratorBlockEntity) be).distributeLava(lava);
            }
        }
        return lava < 2980;
    }

    private Container chestBucket() {
        for (Direction side : Direction.values()) {
            Container chest = this.chest(side);
            if (chest != null && slotOf(chest, Items.BUCKET) >= 0) {
                return chest;
            }
        }
        return null;
    }

    private static int slotOf(Container container, Item item) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (container.getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    private void fillChestBucket(Item filled) {
        Container chest = this.chestBucket();
        if (chest == null) {
            return;
        }
        int slot = slotOf(chest, Items.BUCKET);
        ItemStack bucket = chest.getItem(slot);
        if (bucket.getCount() == 1) {
            chest.setItem(slot, new ItemStack(filled));
            chest.setChanged();
            return;
        }
        bucket.shrink(1);
        chest.setChanged();
        this.distribute(new ItemStack(filled));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.PUMP, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT ? stack.is(Items.BUCKET) || stack.is(ModItems.get("empty_cell")) : MachineMenu.dischargeable(stack);
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("pumpCharge", this.pumpCharge);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.pumpCharge = Math.max(0, in.getInt("pumpCharge"));
    }
}
