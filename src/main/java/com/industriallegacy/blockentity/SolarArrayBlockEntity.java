package com.industriallegacy.blockentity;

import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Compact Solars array: one full packet a tick while the sun is visible, nothing otherwise.
 * The charge slot is served first and output nobody takes is lost.
 */
public class SolarArrayBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_CHARGE = 0;
    private static final int CHECK_RATE = 64;

    private final int output;
    private int ticker;
    private boolean checked;
    private boolean sunVisible;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 && SolarArrayBlockEntity.this.sunVisible ? 1 : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public SolarArrayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int tier, int output) {
        super(type, pos, state, 1, output, tier);
        this.output = output;
        this.ticker = (int) (Math.random() * CHECK_RATE);
    }

    @Override
    protected int sourceSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public void serverTick() {
        if (!this.checked || ++this.ticker % CHECK_RATE == 0) {
            this.checked = true;
            boolean sun = sunVisible(this.level, this.worldPosition.above());
            if (sun != this.sunVisible) {
                this.sunVisible = sun;
                this.setActive(sun);
            }
        }
        if (!this.sunVisible) {
            return;
        }
        this.energy = this.output;
        this.chargeSlot(SLOT_CHARGE, this.sourceTier);
        this.emitEnergy();
        this.energy = 0.0;
    }

    /** Daytime, open sky above and no rain or snow falling on the biome. */
    static boolean sunVisible(Level level, BlockPos above) {
        if (!level.dimensionType().hasSkyLight() || !SolarGeneratorBlockEntity.isDaytime(level) || !level.canSeeSky(above)) {
            return false;
        }
        return !(level.isRaining() && precipitates(level.getBiome(above).value()));
    }

    private static boolean precipitates(Biome biome) {
        //? if >=1.19.4 {
        return biome.hasPrecipitation();
        //?} else {
        /*return biome.getPrecipitation() != Biome.Precipitation.NONE;
        *///?}
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(MachineMenu.Kind.SOLAR, id, inventory, this, this.data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof ElectricItem;
    }
}
