package com.industriallegacy.blockentity;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** 20 EU/t from lava. A bucket or lava cell is 1000 ticks and the tank holds 24 of them. */
public class GeothermalGeneratorBlockEntity extends BaseGeneratorBlockEntity {
    public static final int MAX_LAVA = 24000;
    private static final int PER_ITEM = 1000;

    public GeothermalGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, Math.round(20.0F * ILConfig.balance.energy.geothermal.get().floatValue()));
    }

    private GeothermalGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int production) {
        super(type, pos, state, 2, production, production);
    }

    @Override
    protected boolean needsFuel() {
        return this.fuel <= MAX_LAVA;
    }

    @Override
    protected void gainFuel() {
        ItemStack stack = this.items.get(SLOT_FUEL);
        if (MAX_LAVA - this.fuel < PER_ITEM || !this.isFuel(stack)) {
            return;
        }
        this.fuel += PER_ITEM;
        this.useFuelItem(stack, stack.is(Items.LAVA_BUCKET) ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY);
    }

    /** Lava piped in by a pump. Half of what fits becomes fuel, as in IC2; returns what is left. */
    public int distributeLava(int amount) {
        int need = Math.max(0, Math.min(MAX_LAVA - this.fuel, amount));
        this.fuel += need / 2;
        this.setChanged();
        return amount - need;
    }

    @Override
    protected boolean isFuel(ItemStack stack) {
        return stack.is(Items.LAVA_BUCKET) || stack.is(ModItems.get("lava_cell"));
    }

    /** The bucket being used, burning down like the generator's flame; the tooltip has the whole tank. */
    @Override
    protected int gauge(int scale) {
        if (this.fuel <= 0) {
            return 0;
        }
        int current = (this.fuel - 1) % PER_ITEM + 1;
        return Math.max(1, (current * scale + PER_ITEM - 1) / PER_ITEM);
    }

    @Override
    protected int secondGauge() {
        return this.capacity <= 0.0 ? 0 : (int) (this.energy * 24 / this.capacity);
    }

    @Override
    protected MachineMenu.Kind kind() {
        return MachineMenu.Kind.GEOTHERMAL;
    }
}
