package com.industriallegacy.blockentity;

import com.industriallegacy.compat.Ids;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.EnergyNetwork;
import com.industriallegacy.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.19.3 {
import net.minecraft.core.registries.Registries;
//?} else {
/*import net.minecraft.core.Registry;
*///?}

/** 1 EU/t in full daylight, less in rain, at dusk or under partial cover. */
public class SolarGeneratorBlockEntity extends ElectricBlockEntity {
    public static final int SLOT_CHARGE = 0;
    private static final int TICK_RATE = 128;
    private static final int ACTIVITY_PERIOD = 256;
    @SuppressWarnings("unchecked")
    private static final TagKey<Biome>[] SANDY = new TagKey[]{biomeTag("c", "is_sandy"), biomeTag("forge", "is_sandy")};

    private float skyLight;
    private int ticker;
    private int activityTicks;
    private int activityMeter;
    private boolean checked;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 && SolarGeneratorBlockEntity.this.skyLight > 0.0F ? 1 : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public SolarGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 1, 2.0, 1);
        this.ticker = (int) (Math.random() * TICK_RATE);
        this.activityTicks = (int) (Math.random() * ACTIVITY_PERIOD);
    }

    private static TagKey<Biome> biomeTag(String namespace, String path) {
        //? if >=1.19.3 {
        return TagKey.create(Registries.BIOME, Ids.of(namespace, path));
        //?} else {
        /*return TagKey.create(Registry.BIOME_REGISTRY, Ids.of(namespace, path));
        *///?}
    }

    @Override
    protected int sourceSides() {
        return EnergyNetwork.ALL_SIDES;
    }

    @Override
    public void serverTick() {
        if (!this.checked || ++this.ticker % TICK_RATE == 0) {
            this.checked = true;
            this.skyLight = skyLight(this.level, this.worldPosition.above());
        }
        boolean active = this.skyLight > 0.0F;
        if (active) {
            double gain = ILConfig.balance.energy.solar.get() * this.skyLight;
            this.energy = Math.min(this.capacity, this.energy + gain);
            this.setChanged();
        }
        if (++this.activityTicks % ACTIVITY_PERIOD == 0) {
            this.setActive(this.activityMeter > 0);
            this.activityMeter = 0;
        }
        this.activityMeter += active ? 1 : -1;
        this.chargeSlot(SLOT_CHARGE, this.sourceTier);
        this.emitEnergy();
    }

    /** How strongly the sun reaches {@code pos}, from 0 to 1. */
    public static float skyLight(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight()) {
            return 0.0F;
        }
        float sun = clamp((float) Math.cos(sunAngle(level)) * 2.0F + 0.2F);
        if (!isSandy(level, pos)) {
            sun *= 1.0F - level.getRainLevel(1.0F) * 5.0F / 16.0F;
            sun *= 1.0F - level.getThunderLevel(1.0F) * 5.0F / 16.0F;
            sun = clamp(sun);
        }
        return level.getBrightness(LightLayer.SKY, pos) / 15.0F * sun;
    }

    /** Vanilla's day test, a sky darkening under 4 of 11, without the rain dimming. */
    static boolean isDaytime(Level level) {
        float light = clamp((float) Math.cos(sunAngle(level)) * 2.0F + 0.5F);
        return (int) ((1.0F - light) * 11.0F) < 4;
    }

    private static boolean isSandy(Level level, BlockPos pos) {
        for (TagKey<Biome> tag : SANDY) {
            if (level.getBiome(pos).is(tag)) {
                return true;
            }
        }
        return false;
    }

    private static double sunAngle(Level level) {
        //? if >=26.1 {
        /*long time = level.getDefaultClockTime();
        *///?} else {
        long time = level.getDayTime();
        //?}
        double d = time / 24000.0 - 0.25;
        d -= Math.floor(d);
        double e = 0.5 - Math.cos(d * Math.PI) / 2.0;
        return (d * 2.0 + e) / 3.0 * Math.PI * 2.0;
    }

    private static float clamp(float value) {
        return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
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
