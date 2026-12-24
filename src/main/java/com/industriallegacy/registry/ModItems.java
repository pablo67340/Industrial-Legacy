package com.industriallegacy.registry;

import com.industriallegacy.compat.Foods;
import com.industriallegacy.compat.Gear;
import com.industriallegacy.compat.Props;
import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.content.Materials;
import com.industriallegacy.item.BatteryItem;
import com.industriallegacy.item.CellItem;
import com.industriallegacy.item.ChainsawItem;
import com.industriallegacy.item.CutterItem;
import com.industriallegacy.item.DrillItem;
import com.industriallegacy.item.ElectricHoeItem;
import com.industriallegacy.item.ElectricTreetapItem;
import com.industriallegacy.item.ElectricWrenchItem;
import com.industriallegacy.item.FilledTinCanItem;
import com.industriallegacy.item.FuelCanItem;
import com.industriallegacy.item.FuelItem;
import com.industriallegacy.item.MeterItem;
import com.industriallegacy.item.MiningLaserItem;
import com.industriallegacy.item.ScannerItem;
import com.industriallegacy.item.ScrapBoxItem;
import com.industriallegacy.item.TreetapItem;
import com.industriallegacy.item.UpgradeItem;
import com.industriallegacy.item.WrenchItem;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;

public final class ModItems {
    private static final Map<String, Supplier<Item>> ITEMS = new LinkedHashMap<>();
    /** Every item by registry name, in creative tab order. */
    public static final Map<String, Supplier<Item>> ALL = Collections.unmodifiableMap(ITEMS);
    public static final List<String> DUSTS = Collections.unmodifiableList(Arrays.asList(
            "coal", "copper", "gold", "iron", "tin", "silver", "bronze", "clay"));

    private ModItems() {
    }

    /** Call after {@link ModBlocks#init()}: every block gets its item here. */
    public static void init() {
        for (String block : ModBlocks.ALL.keySet()) {
            ITEMS.put(block, Registration.register(Kind.ITEM, block, () -> block.endsWith("_door")
                    ? new DoubleHighBlockItem(ModBlocks.get(block), Props.blockItem(block))
                    : new BlockItem(ModBlocks.get(block), Props.blockItem(block))));
        }
        for (Materials.Ore ore : Materials.ORES) {
            item(ore.raw());
        }
        for (String ingot : Materials.INGOTS) {
            item(ingot);
        }
        for (String name : new String[]{"resin", "rubber", "circuit", "advanced_circuit", "single_use_battery"}) {
            item(name);
        }
        for (String name : DUSTS) {
            item(name + "_dust");
        }
        for (String name : new String[]{"small_iron_dust", "carbon_fibre", "carbon_mesh", "carbon_plate", "alloy",
                "coal_ball", "coal_block", "coal_chunk", "industrial_diamond"}) {
            item(name);
        }
        item("empty_cell", CellItem::new);
        item("water_cell");
        item("lava_cell");
        item("electrolyzed_water_cell");
        item("coolant_cell", p -> new Item(p.durability(10000)));
        item("hydration_cell", p -> new Item(p.durability(10000)));
        for (String name : new String[]{"plant_ball", "compressed_plants", "coal_fuel_dust", "compressed_hydrated_coal",
                "bio_cell", "coal_cell", "biofuel_cell", "coalfuel_cell", "empty_fuel_can", "tin_can"}) {
            item(name);
        }
        item("filled_fuel_can", p -> new FuelCanItem(p.stacksTo(1).craftRemainder(get("empty_fuel_can"))));
        item("filled_tin_can", p -> new FilledTinCanItem(Foods.cannedFood(p)));
        item("treetap", p -> new TreetapItem(p.durability(16)));
        item("re_battery", p -> new BatteryItem(p, 10000.0, 100.0, 1));
        item("energy_crystal", p -> new BatteryItem(p, 100000.0, 250.0, 2));
        item("lapotron_crystal", p -> new BatteryItem(p, 1000000.0, 600.0, 3));
        item("cutter", p -> new CutterItem(p.durability(512)));
        item("wrench", p -> new WrenchItem(p.durability(160)));
        item("electric_treetap", ElectricTreetapItem::new);
        item("electric_wrench", ElectricWrenchItem::new);
        item("meter", MeterItem::new);
        item("drill", p -> new DrillItem(p, 50.0, 8.0F, false));
        item("diamond_drill", p -> new DrillItem(p, 80.0, 16.0F, true));
        item("chainsaw", ChainsawItem::new);
        item("electric_hoe", ElectricHoeItem::new);
        item("scanner", p -> new ScannerItem(p, 1, 50.0, 2, false));
        item("advanced_scanner", p -> new ScannerItem(p, 2, 250.0, 4, true));
        item("mining_laser", p -> new MiningLaserItem(p.rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
        item("bronze_pickaxe", Gear::pickaxe);
        item("bronze_axe", Gear::axe);
        item("bronze_sword", Gear::sword);
        item("bronze_shovel", Gear::shovel);
        item("bronze_hoe", Gear::hoe);
        item("bronze_helmet", p -> Gear.armor(p, Gear.HEAD));
        item("bronze_chestplate", p -> Gear.armor(p, Gear.CHEST));
        item("bronze_leggings", p -> Gear.armor(p, Gear.LEGS));
        item("bronze_boots", p -> Gear.armor(p, Gear.FEET));
        item("tool_box", p -> new Item(p.stacksTo(1)));
        item("scrap", p -> new FuelItem(p, 350));
        item("scrap_box", p -> new ScrapBoxItem(p, 3150));
        for (UpgradeItem.Type type : UpgradeItem.Type.values()) {
            item(type.name().toLowerCase(java.util.Locale.ROOT) + "_upgrade", p -> new UpgradeItem(p, type));
        }
    }

    public static Item get(String name) {
        return ITEMS.get(name).get();
    }

    private static void item(String name) {
        item(name, Item::new);
    }

    private static void item(String name, Function<Item.Properties, Item> factory) {
        ITEMS.put(name, Registration.register(Kind.ITEM, name, () -> factory.apply(Props.item(name))));
    }
}
