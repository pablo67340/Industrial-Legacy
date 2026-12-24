package com.industriallegacy.blockentity;

import com.industriallegacy.block.MachineBlock;
import com.industriallegacy.compat.Inventories;
import com.industriallegacy.energy.EnergyNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if <1.21.11 {
import net.minecraft.nbt.CompoundTag;
//?} else {
/*import net.minecraft.world.Containers;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Base for blocks with an inventory and a menu. Subclasses save their own numbers through
 * {@link Out} and {@link In}, which hide that block entities switched from compound tags to
 * value streams in 1.21.6.
 */
public abstract class MachineBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    private static final int CHEST_SIZE = 18;
    protected NonNullList<ItemStack> items;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    public interface Out {
        void putDouble(String key, double value);

        void putInt(String key, int value);
    }

    public interface In {
        double getDouble(String key);

        int getInt(String key);
    }

    public abstract void serverTick();

    protected void write(Out out) {
    }

    protected void read(In in) {
    }

    protected void setActive(boolean active) {
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(MachineBlock.ACTIVE) && state.getValue(MachineBlock.ACTIVE) != active) {
            this.level.setBlock(this.worldPosition, state.setValue(MachineBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    /** A touching chest of at least 18 slots on {@code side}, the kind IC2 drops into. */
    protected Container chest(Direction side) {
        BlockEntity be = this.level.getBlockEntity(this.worldPosition.relative(side));
        return be instanceof Container && !(be instanceof MachineBlockEntity) && ((Container) be).getContainerSize() >= CHEST_SIZE
                ? (Container) be : null;
    }

    /** Into the first touching chest with room, else onto the ground, like IC2's distributeDrop. */
    protected void distribute(ItemStack stack) {
        for (Direction side : Direction.values()) {
            Container chest = this.chest(side);
            if (chest != null) {
                Inventories.insert(chest, stack);
            }
            if (stack.isEmpty()) {
                return;
            }
        }
        Block.popResource(this.level, this.worldPosition, stack);
    }

    /** False for machines with no GUI, so right-clicking them does nothing. */
    public boolean hasMenu() {
        return true;
    }

    /** Copies data from the item the block was placed from. */
    public void onPlaced(ItemStack stack) {
    }

    /** Copies data onto the item the block drops as. */
    public void onDropped(ItemStack stack) {
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        EnergyNetwork.changed(this.level);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        EnergyNetwork.changed(this.level);
    }

    //? if >=1.21.11 {
    /*@Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (this.level != null) {
            Containers.dropContents(this.level, pos, this);
        }
    }
    *///?}

    // ------------------------------------------------------------------ saving

    @Override
    //? if <1.20.6 {
    /*protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.write(tagOut(tag));
    *///?} else if <1.21.11 {
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        this.write(tagOut(tag));
    //?} else {
    /*protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.write(new Out() {
            @Override
            public void putDouble(String key, double value) {
                tag.putDouble(key, value);
            }

            @Override
            public void putInt(String key, int value) {
                tag.putInt(key, value);
            }
        });
    *///?}
    }

    @Override
    //? if <1.20.6 {
    /*public void load(CompoundTag tag) {
        super.load(tag);
        this.items = NonNullList.withSize(this.items.size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items);
        this.read(tagIn(tag));
    *///?} else if <1.21.11 {
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(this.items.size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.read(tagIn(tag));
    //?} else {
    /*protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        this.items = NonNullList.withSize(this.items.size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items);
        this.read(new In() {
            @Override
            public double getDouble(String key) {
                return tag.getDoubleOr(key, 0.0);
            }

            @Override
            public int getInt(String key) {
                return tag.getIntOr(key, 0);
            }
        });
    *///?}
    }

    //? if <1.21.11 {
    private static Out tagOut(CompoundTag tag) {
        return new Out() {
            @Override
            public void putDouble(String key, double value) {
                tag.putDouble(key, value);
            }

            @Override
            public void putInt(String key, int value) {
                tag.putInt(key, value);
            }
        };
    }

    private static In tagIn(CompoundTag tag) {
        return new In() {
            @Override
            public double getDouble(String key) {
                return tag.getDouble(key);
            }

            @Override
            public int getInt(String key) {
                return tag.getInt(key);
            }
        };
    }
    //?}

    // ------------------------------------------------------------------ inventory

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(this.items, slot, amount);
        if (!removed.isEmpty()) {
            this.setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return this.level != null && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5,
                this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] all = new int[this.items.size()];
        for (int i = 0; i < all.length; i++) {
            all[i] = i;
        }
        return all;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }
}
