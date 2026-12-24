package com.industriallegacy.blockentity;

import com.industriallegacy.compat.Inventories;
import com.industriallegacy.compat.Smelting;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.energy.EnergyTier;
import com.industriallegacy.item.UpgradeItem;
import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.recipe.MachineRecipes;
import com.industriallegacy.recipe.Recycler;
import com.industriallegacy.registry.ModItems;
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
 * Macerator, compressor, extractor, electric furnace and recycler. Each tick with a recipe, room
 * for the result and enough energy adds one progress; running out of energy keeps the progress,
 * losing the recipe clears it. Upgrades change the speed, power, tier and buffer like IC2 1.97's.
 */
public class StandardMachineBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;
    public static final int SLOT_DISCHARGE = 2;
    public static final int SLOT_UPGRADE = 3;
    public static final int UPGRADES = 4;
    public static final String SMELTING = "smelting";
    public static final String RECYCLER = "recycler";
    private static final Object RECYCLE = new Object();

    /** "macerator", "compressor", "extractor", {@link #SMELTING} or {@link #RECYCLER}. */
    public final String recipes;
    private final int defaultEnergyPerTick;
    private final int defaultLength;
    private final int defaultTier;
    private final Upgrades upgrades = new Upgrades();
    private int energyPerTick;
    private int length;
    private int progress;
    private double experience;
    private Item cachedItem;
    private Object cachedRecipe;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            StandardMachineBlockEntity be = StandardMachineBlockEntity.this;
            switch (index) {
                case 0: return MachineMenu.low(be.energy);
                case 1: return MachineMenu.high(be.energy);
                case 2: return be.progress;
                case 3: return be.length;
                case 4: return MachineMenu.low(be.capacity);
                default: return MachineMenu.high(be.capacity);
            }
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public StandardMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String recipes, int energyPerTick, int length) {
        super(type, pos, state, SLOT_UPGRADE + UPGRADES, energyPerTick * length, 1);
        this.recipes = recipes;
        this.defaultEnergyPerTick = this.energyPerTick = energyPerTick;
        this.defaultLength = this.length = length;
        this.defaultTier = 1;
        this.applyUpgrades();
    }

    @Override
    protected int sinkSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    /** Recomputes rates from the upgrade slots, keeping progress as a share of the operation. */
    private void applyUpgrades() {
        this.upgrades.scan(this.items, SLOT_UPGRADE, UPGRADES);
        double share = this.length <= 0 ? 0.0 : (double) this.progress / this.length;
        this.length = this.upgrades.operationLength(this.defaultLength);
        this.energyPerTick = this.upgrades.energyPerTick(this.defaultEnergyPerTick);
        this.sinkTier = this.upgrades.tier(this.defaultTier);
        this.capacity = this.upgrades.storage(this.defaultEnergyPerTick * this.defaultLength, EnergyTier.power(this.sinkTier));
        this.progress = (int) Math.floor(share * this.length + 0.1);
    }

    @Override
    public void setChanged() {
        if (this.level != null && !this.level.isClientSide()) {
            this.applyUpgrades();
        }
        super.setChanged();
    }

    @Override
    public void serverTick() {
        Object recipe = this.ready();
        if (recipe != null && this.energy <= (double) this.energyPerTick * this.length) {
            this.dischargeSlot(SLOT_DISCHARGE, this.sinkTier, this.defaultEnergyPerTick * this.defaultLength);
        }
        boolean active = false;
        boolean changed = false;
        if (recipe == null) {
            if (this.progress != 0) {
                this.progress = 0;
                changed = true;
            }
        } else if (this.energy >= this.energyPerTick) {
            this.energy -= this.energyPerTick;
            active = true;
            changed = true;
            if (++this.progress >= this.length) {
                this.progress = 0;
                this.operate(recipe);
            }
        }
        if (changed) {
            this.setChanged();
        }
        this.setActive(active);
    }

    /** The recipe for the input if it can run now with room for its result, or null. */
    private Object ready() {
        Object recipe = this.recipeFor(this.items.get(SLOT_INPUT));
        return recipe != null && Inventories.fits(this.items.get(SLOT_OUTPUT), this.preview(recipe)) ? recipe : null;
    }

    /** The recipe for {@code input} with enough items, cached on the item type. */
    private Object recipeFor(ItemStack input) {
        if (input.isEmpty()) {
            this.cachedItem = null;
            return null;
        }
        if (input.getItem() != this.cachedItem) {
            this.cachedItem = input.getItem();
            if (RECYCLER.equals(this.recipes)) {
                this.cachedRecipe = RECYCLE;
            } else if (SMELTING.equals(this.recipes)) {
                this.cachedRecipe = Smelting.find(this.level, input);
            } else {
                this.cachedRecipe = MachineRecipes.find(this.recipes, input);
            }
        }
        Object recipe = this.cachedRecipe;
        if (recipe instanceof MachineRecipes.Recipe && input.getCount() < ((MachineRecipes.Recipe) recipe).count) {
            return null;
        }
        return recipe;
    }

    private ItemStack preview(Object recipe) {
        if (recipe == RECYCLE) {
            return new ItemStack(ModItems.get("scrap"));
        }
        if (recipe instanceof Smelting.Result) {
            return ((Smelting.Result) recipe).output();
        }
        return ((MachineRecipes.Recipe) recipe).output();
    }

    private void operate(Object recipe) {
        ItemStack input = this.items.get(SLOT_INPUT);
        ItemStack result;
        int used = 1;
        if (recipe == RECYCLE) {
            boolean scrap = this.level.getRandom().nextInt(Recycler.CHANCE) == 0 && Recycler.givesScrap(input);
            result = scrap ? new ItemStack(ModItems.get("scrap")) : ItemStack.EMPTY;
        } else if (recipe instanceof Smelting.Result) {
            result = ((Smelting.Result) recipe).output().copy();
            this.experience += ((Smelting.Result) recipe).experience();
        } else {
            result = ((MachineRecipes.Recipe) recipe).output();
            used = ((MachineRecipes.Recipe) recipe).count;
        }
        input.shrink(used);
        if (result.isEmpty()) {
            return;
        }
        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            this.items.set(SLOT_OUTPUT, result);
        } else {
            output.grow(result.getCount());
        }
    }

    public boolean hasExperience() {
        return SMELTING.equals(this.recipes);
    }

    /** Hands out the stored experience to {@code player}. */
    public void collectExperience(Player player) {
        IronFurnaceBlockEntity.award(player, this.experience);
        this.experience = 0.0;
        this.setChanged();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.MACHINE, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_INPUT) {
            return RECYCLER.equals(this.recipes) || !(stack.getItem() instanceof ElectricItem);
        }
        if (slot == SLOT_DISCHARGE) {
            return MachineMenu.dischargeable(stack);
        }
        if (slot >= SLOT_UPGRADE && slot < SLOT_UPGRADE + UPGRADES) {
            return stack.getItem() instanceof UpgradeItem;
        }
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot == SLOT_INPUT || slot == SLOT_DISCHARGE) && this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_OUTPUT;
    }

    @Override
    protected void write(Out out) {
        super.write(out);
        out.putInt("progress", this.progress);
        out.putDouble("experience", this.experience);
    }

    @Override
    protected void read(In in) {
        super.read(in);
        this.progress = 0;
        this.applyUpgrades();
        this.progress = Math.max(0, in.getInt("progress"));
        double xp = in.getDouble("experience");
        this.experience = Double.isFinite(xp) ? Math.max(0.0, xp) : 0.0;
    }
}
