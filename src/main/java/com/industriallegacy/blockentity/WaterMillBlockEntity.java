package com.industriallegacy.blockentity;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 2 EU/t for 500 ticks per water bucket or cell. Without one it trickles 0.01 EU/t for each
 * water block in the 3x3x3 around it, recounted every 128 ticks.
 */
public class WaterMillBlockEntity extends BaseGeneratorBlockEntity {
    public static final int MAX_WATER = 2000;
    private static final int PER_ITEM = 500;
    private static final int TICK_RATE = 128;

    private int ticker = (int) (Math.random() * TICK_RATE);
    private boolean counted;
    private int water;
    private int microStorage;

    public WaterMillBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 2, 2, 2);
    }

    @Override
    protected boolean needsFuel() {
        return this.fuel <= MAX_WATER;
    }

    @Override
    protected void gainFuel() {
        ItemStack stack = this.items.get(SLOT_FUEL);
        if (!stack.isEmpty() && MAX_WATER - this.fuel >= PER_ITEM) {
            if (this.isFuel(stack)) {
                this.production = 2;
                this.fuel += PER_ITEM;
                this.useFuelItem(stack, stack.is(Items.WATER_BUCKET) ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY);
            }
        } else if (this.fuel <= 0) {
            this.flowPower();
            this.production = this.microStorage / 100;
            this.microStorage -= (int) this.production * 100;
            if (this.production > 0) {
                this.fuel++;
            }
        }
    }

    private void flowPower() {
        if (!this.counted || this.ticker++ % TICK_RATE == 0) {
            this.counted = true;
            this.water = (int) Math.round(this.countWater() * ILConfig.balance.energy.water.get());
        }
        this.microStorage += Math.max(0, this.water);
    }

    private int countWater() {
        int count = 0;
        for (BlockPos p : BlockPos.betweenClosed(this.worldPosition.offset(-1, -1, -1), this.worldPosition.offset(1, 1, 1))) {
            if (this.level.getFluidState(p).is(FluidTags.WATER)) {
                count++;
            }
        }
        return count;
    }

    @Override
    protected boolean isFuel(ItemStack stack) {
        return stack.is(Items.WATER_BUCKET) || stack.is(ModItems.get("water_cell"));
    }

    @Override
    protected boolean delayActiveUpdate() {
        return true;
    }

    @Override
    protected int gauge(int scale) {
        return this.fuel <= 0 ? 0 : this.fuel * scale / MAX_WATER;
    }

    @Override
    protected MachineMenu.Kind kind() {
        return MachineMenu.Kind.WATER_MILL;
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("microStorage", this.microStorage);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.microStorage = Math.max(0, in.getInt("microStorage"));
    }
}
