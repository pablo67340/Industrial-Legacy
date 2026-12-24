package com.industriallegacy.menu;

import com.industriallegacy.blockentity.IronFurnaceBlockEntity;
import com.industriallegacy.blockentity.MachineBlockEntity;
import com.industriallegacy.blockentity.StandardMachineBlockEntity;
import com.industriallegacy.blockentity.StorageBlockEntity;
import com.industriallegacy.blockentity.TransformerBlockEntity;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.ItemEnergy;
import com.industriallegacy.item.UpgradeItem;
import com.industriallegacy.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
//? if <1.21 {
/*import net.minecraft.world.entity.LivingEntity;
*///?}

/** One menu class for every energy block; {@link Kind} picks the slot layout. */
public class MachineMenu extends AbstractContainerMenu {
    public enum Kind {
        STORAGE(196, 2, 3),
        TRANSFORMER(219, 0, 2),
        GENERATOR(166, 2, 4),
        SOLAR(166, 1, 1),
        GEOTHERMAL(166, 2, 5),
        WATER_MILL(166, 2, 5),
        WIND_MILL(166, 1, 5),
        PUMP(166, 2, 2),
        ELECTROLYZER(166, 2, 2),
        CANNER(166, 4, 3),
        MINER(166, 4, 1),
        MACHINE(166, 7, 6),
        IRON_FURNACE(166, 3, 4),
        INDUCTION(166, 5, 4);

        public final int height;
        final int slots;
        final int data;

        Kind(int height, int slots, int data) {
            this.height = height;
            this.slots = slots;
            this.data = data;
        }
    }

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public final Kind kind;
    /** The block entity; on the client this is the client copy and may be null. */
    public final MachineBlockEntity machine;
    private final Container container;
    private final ContainerData data;
    private final int machineSlots;

    public MachineMenu(Kind kind, int id, Inventory inventory, MachineBlockEntity machine, ContainerData data) {
        this(kind, id, inventory, machine, machine, data);
    }

    private MachineMenu(Kind kind, int id, Inventory inventory, MachineBlockEntity machine, Container container, ContainerData data) {
        super(ModMenus.type(kind), id);
        this.kind = kind;
        this.machine = machine;
        this.container = container;
        this.data = data;
        switch (kind) {
            case STORAGE:
                this.addSlot(new MachineSlot(container, StorageBlockEntity.SLOT_CHARGE, 56, 17));
                this.addSlot(new MachineSlot(container, StorageBlockEntity.SLOT_DISCHARGE, 56, 53));
                for (int col = 0; col < ARMOR.length; col++) {
                    this.addSlot(new ArmorSlot(inventory, ARMOR[col], 8 + col * 18, 84));
                }
                break;
            case GENERATOR:
                this.addSlot(new MachineSlot(container, 0, 57, 17));
                this.addSlot(new MachineSlot(container, 1, 57, 53));
                break;
            case SOLAR:
                this.addSlot(new MachineSlot(container, 0, 81, 27));
                break;
            case GEOTHERMAL:
                this.addSlot(new MachineSlot(container, 0, 66, 17));
                this.addSlot(new MachineSlot(container, 1, 66, 53));
                break;
            case WATER_MILL:
                this.addSlot(new MachineSlot(container, 0, 80, 17));
                this.addSlot(new MachineSlot(container, 1, 80, 53));
                break;
            case WIND_MILL:
                this.addSlot(new MachineSlot(container, 0, 80, 26));
                break;
            case PUMP:
                this.addSlot(new MachineSlot(container, 0, 62, 17));
                this.addSlot(new MachineSlot(container, 1, 62, 53));
                break;
            case ELECTROLYZER:
                this.addSlot(new MachineSlot(container, 0, 53, 35));
                this.addSlot(new MachineSlot(container, 1, 112, 35));
                break;
            case CANNER:
                this.addSlot(new MachineSlot(container, 0, 69, 17));
                this.addSlot(new MachineSlot(container, 1, 30, 45));
                this.addSlot(new MachineSlot(container, 2, 119, 35));
                this.addSlot(new MachineSlot(container, 3, 69, 53));
                break;
            case MINER:
                this.addSlot(new MachineSlot(container, 0, 81, 59));
                this.addSlot(new MachineSlot(container, 1, 117, 22));
                this.addSlot(new MachineSlot(container, 2, 81, 22));
                this.addSlot(new MachineSlot(container, 3, 45, 22));
                break;
            case MACHINE:
            case IRON_FURNACE:
                this.addSlot(new MachineSlot(container, 0, 56, 17));
                this.addSlot(new MachineSlot(container, 1, 116, 35));
                this.addSlot(new MachineSlot(container, 2, 56, 53));
                if (kind == Kind.MACHINE) {
                    this.addUpgradeSlots(container);
                }
                break;
            case INDUCTION:
                this.addSlot(new MachineSlot(container, 0, 47, 17));
                this.addSlot(new MachineSlot(container, 1, 63, 17));
                this.addSlot(new MachineSlot(container, 2, 56, 53));
                this.addSlot(new MachineSlot(container, 3, 113, 35));
                this.addSlot(new MachineSlot(container, 4, 131, 35));
                break;
            default:
                break;
        }
        this.machineSlots = this.slots.size();
        int top = kind.height - 82;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, top + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, top + 58));
        }
        this.addDataSlots(data);
    }

    private void addUpgradeSlots(Container container) {
        for (int i = 0; i < StandardMachineBlockEntity.UPGRADES; i++) {
            this.addSlot(new MachineSlot(container, StandardMachineBlockEntity.SLOT_UPGRADE + i, 152, 8 + 18 * i));
        }
    }

    /** Whether this layout has upgrade slots, which hold menu slots 3 to 6. */
    public boolean hasUpgrades() {
        return this.kind == Kind.MACHINE;
    }

    /** Client side: rebuilt from the block position the server sent. */
    public static MachineMenu client(Kind kind, int id, Inventory inventory, BlockPos pos) {
        BlockEntity be = levelOf(inventory.player).getBlockEntity(pos);
        MachineBlockEntity machine = be instanceof MachineBlockEntity ? (MachineBlockEntity) be : null;
        Container container = machine != null ? machine : new SimpleContainer(kind.slots);
        return new MachineMenu(kind, id, inventory, machine, container, new SimpleContainerData(kind.data));
    }

    private static Level levelOf(Player player) {
        //? if >=1.20 {
        return player.level();
        //?} else {
        /*return player.getLevel();
        *///?}
    }

    // ------------------------------------------------------------------ synced values

    public static int low(double value) {
        return (int) value & 0xFFFF;
    }

    public static int high(double value) {
        return ((int) value >>> 16) & 0xFFFF;
    }

    private int joined(int lowIndex) {
        return (this.data.get(lowIndex) & 0xFFFF) | ((this.data.get(lowIndex + 1) & 0xFFFF) << 16);
    }

    public int get(int index) {
        return this.data.get(index);
    }

    /** Stored EU, for the storage blocks and the generator. */
    public int energy() {
        return this.joined(0);
    }

    /** Buffer size of a processing machine, which upgrades change. */
    public int capacity() {
        return this.joined(4);
    }

    public static boolean dischargeable(ItemStack stack) {
        return stack.getItem() instanceof ElectricItem && ((ElectricItem) stack.getItem()).canProvideEnergy(stack)
                || ItemEnergy.burnValue(stack) > 0.0;
    }

    // ------------------------------------------------------------------ buttons

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.machine instanceof StorageBlockEntity && id == 0) {
            ((StorageBlockEntity) this.machine).cycleRedstoneMode();
            return true;
        }
        if (this.machine instanceof TransformerBlockEntity && id >= 0 && id <= 2) {
            ((TransformerBlockEntity) this.machine).setMode(id);
            return true;
        }
        if (this.machine instanceof StandardMachineBlockEntity && ((StandardMachineBlockEntity) this.machine).hasExperience() && id == 0) {
            ((StandardMachineBlockEntity) this.machine).collectExperience(player);
            return true;
        }
        if (this.machine instanceof IronFurnaceBlockEntity && id == 0) {
            ((IronFurnaceBlockEntity) this.machine).collectExperience(player);
            return true;
        }
        return false;
    }

    /** Progress out of 24, for the arrow. */
    public int progress() {
        return this.progress(24);
    }

    public int progress(int scale) {
        int length = this.data.get(3);
        return length <= 0 ? 0 : Math.min(scale, this.data.get(2) * scale / length);
    }

    // ------------------------------------------------------------------ slots

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int end = this.slots.size();
        if (index < this.machineSlots) {
            if (!this.moveItemStackTo(stack, this.machineSlots, end, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveIntoMachine(stack)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    private boolean moveIntoMachine(ItemStack stack) {
        boolean moved = false;
        if (this.hasUpgrades() && stack.getItem() instanceof UpgradeItem) {
            int first = StandardMachineBlockEntity.SLOT_UPGRADE;
            if (this.slots.get(first).mayPlace(stack) && this.moveItemStackTo(stack, first, first + StandardMachineBlockEntity.UPGRADES, false)) {
                return true;
            }
        }
        if (this.kind == Kind.MACHINE || this.kind == Kind.IRON_FURNACE || this.kind == Kind.INDUCTION) {
            Slot extra = this.slots.get(2);
            if (extra.mayPlace(stack) && this.moveItemStackTo(stack, 2, 3, false)) {
                moved = true;
            }
        }
        for (int i = 0; i < this.machineSlots && !stack.isEmpty(); i++) {
            if (this.slots.get(i).mayPlace(stack) && this.moveItemStackTo(stack, i, i + 1, false)) {
                moved = true;
            }
        }
        return moved;
    }

    private static final class MachineSlot extends Slot {
        MachineSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.getContainerSlot(), stack);
        }
    }

    private static final class ArmorSlot extends Slot {
        private final EquipmentSlot type;
        private final Player owner;

        ArmorSlot(Inventory inventory, EquipmentSlot type, int x, int y) {
            super(inventory, 36 + type.getIndex(), x, y);
            this.type = type;
            this.owner = inventory.player;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            //? if >=1.21 {
            return this.owner.getEquipmentSlotForItem(stack) == this.type;
            //?} else {
            /*return LivingEntity.getEquipmentSlotForItem(stack) == this.type;
            *///?}
        }
    }
}
