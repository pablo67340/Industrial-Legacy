package com.industriallegacy.blockentity;

import com.industriallegacy.compat.Fuel;
import com.industriallegacy.compat.Smelting;
import com.industriallegacy.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A furnace that smelts in 160 ticks on normal furnace fuel and keeps its experience. */
public class IronFurnaceBlockEntity extends MachineBlockEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_FUEL = 2;
    private static final int LENGTH = 160;

    private int fuel;
    private int totalFuel;
    private int progress;
    private double experience;
    private Item cachedItem;
    private Smelting.Result cachedRecipe;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            IronFurnaceBlockEntity be = IronFurnaceBlockEntity.this;
            switch (index) {
                case 0: return Math.min(be.fuel, Short.MAX_VALUE);
                case 1: return Math.min(be.totalFuel, Short.MAX_VALUE);
                case 2: return be.progress;
                case 3: return LENGTH;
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

    public IronFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 3);
    }

    @Override
    public void serverTick() {
        Smelting.Result recipe = this.recipeFor(this.items.get(SLOT_INPUT));
        boolean ready = recipe != null && Smelting.fits(this.items.get(SLOT_OUTPUT), recipe.output());
        if (this.fuel <= 0 && ready) {
            this.burnFuel();
        }
        if (this.fuel > 0 && ready) {
            if (++this.progress >= LENGTH) {
                this.progress = 0;
                this.operate(recipe);
            }
            this.setChanged();
        } else if (this.progress != 0) {
            this.progress = 0;
            this.setChanged();
        }
        if (this.fuel > 0) {
            this.fuel--;
            this.setChanged();
        }
        this.setActive(this.fuel > 0);
    }

    private Smelting.Result recipeFor(ItemStack input) {
        if (input.isEmpty()) {
            this.cachedItem = null;
            return null;
        }
        if (input.getItem() != this.cachedItem) {
            this.cachedItem = input.getItem();
            this.cachedRecipe = Smelting.find(this.level, input);
        }
        return this.cachedRecipe;
    }

    private void burnFuel() {
        ItemStack stack = this.items.get(SLOT_FUEL);
        int value = stack.isEmpty() ? 0 : Fuel.burnTime(this.level, stack);
        if (value <= 0) {
            return;
        }
        if (stack.is(Items.LAVA_BUCKET)) {
            this.items.set(SLOT_FUEL, new ItemStack(Items.BUCKET));
        } else {
            stack.shrink(1);
        }
        this.fuel = value;
        this.totalFuel = value;
    }

    private void operate(Smelting.Result recipe) {
        this.items.get(SLOT_INPUT).shrink(1);
        this.experience += recipe.experience();
        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            this.items.set(SLOT_OUTPUT, recipe.output().copy());
        } else {
            output.grow(recipe.output().getCount());
        }
    }

    public void collectExperience(Player player) {
        award(player, this.experience);
        this.experience = 0.0;
        this.setChanged();
    }

    /** Drops {@code amount} experience on {@code player}, rolling the fraction like a furnace. */
    static void award(Player player, double amount) {
        //? if >=1.20 {
        Level level = player.level();
        //?} else {
        /*Level level = player.getLevel();
        *///?}
        if (!(level instanceof ServerLevel) || amount <= 0.0) {
            return;
        }
        int whole = Mth.floor(amount);
        if (level.getRandom().nextDouble() < amount - whole) {
            whole++;
        }
        if (whole > 0) {
            ExperienceOrb.award((ServerLevel) level, player.position(), whole);
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.IRON_FURNACE, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        switch (slot) {
            case SLOT_INPUT: return true;
            case SLOT_FUEL: return this.level != null && Fuel.burnTime(this.level, stack) > 0;
            default: return false;
        }
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT || slot == SLOT_FUEL && stack.is(Items.BUCKET);
    }

    @Override
    protected void write(Out out) {
        out.putInt("fuel", this.fuel);
        out.putInt("totalFuel", this.totalFuel);
        out.putInt("progress", this.progress);
        out.putDouble("experience", this.experience);
    }

    @Override
    protected void read(In in) {
        this.fuel = Math.max(0, in.getInt("fuel"));
        this.totalFuel = Math.max(0, in.getInt("totalFuel"));
        this.progress = Math.max(0, in.getInt("progress"));
        double xp = in.getDouble("experience");
        this.experience = Double.isFinite(xp) ? Math.max(0.0, xp) : 0.0;
    }
}
