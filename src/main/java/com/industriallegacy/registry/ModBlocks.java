package com.industriallegacy.registry;

import com.industriallegacy.block.CableBlock;
import com.industriallegacy.block.DetectorCableBlock;
import com.industriallegacy.block.GlassFibreCableBlock;
import com.industriallegacy.block.IronFenceBlock;
import com.industriallegacy.block.LuminatorBlock;
import com.industriallegacy.block.MachineBlock;
import com.industriallegacy.block.MachineBlock.Drop;
import com.industriallegacy.block.MachineBlock.Spec;
import com.industriallegacy.block.MiningPipeBlock;
import com.industriallegacy.block.RubberLogBlock;
import com.industriallegacy.block.RubberSheetBlock;
import com.industriallegacy.block.ScaffoldBlock;
import com.industriallegacy.block.SplitterCableBlock;
import com.industriallegacy.block.StrippableLogBlock;
import com.industriallegacy.compat.Props;
import com.industriallegacy.compat.Props.Look;
import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.compat.WoodParts;
import com.industriallegacy.content.Materials;
import com.industriallegacy.energy.CableKind;
import com.industriallegacy.worldgen.RubberTree;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {
    private static final Map<String, Supplier<Block>> BLOCKS = new LinkedHashMap<>();
    /** Every block by registry name, in registration order. */
    public static final Map<String, Supplier<Block>> ALL = Collections.unmodifiableMap(BLOCKS);
    /** Cable materials in creative tab order. */
    public static final List<CableKind> CABLES = Collections.unmodifiableList(Arrays.asList(
            CableKind.COPPER, CableKind.TIN, CableKind.GOLD, CableKind.IRON, CableKind.GLASS, CableKind.DETECTOR, CableKind.SPLITTER));

    private ModBlocks() {
    }

    public static void init() {
        for (Materials.Ore ore : Materials.ORES) {
            register(ore.ore(), Look.STONE, 3.0F, 3.0F);
            register(ore.deepslateOre(), Look.DEEPSLATE, 4.5F, 3.0F);
        }
        for (Materials.Ore ore : Materials.ORES) {
            register(ore.rawBlock(), Look.STONE, 5.0F, 6.0F);
        }
        for (Materials.StorageBlock block : Materials.STORAGE_BLOCKS) {
            register(block.block(), Look.METAL, 5.0F, 6.0F);
        }
        rubberWood();
        register("machine", Look.METAL, 5.0F, 10.0F);
        register("advanced_machine", Look.METAL, 8.0F, 10.0F);
        for (CableKind kind : CABLES) {
            for (int insulation = 0; insulation <= kind.maxInsulation; insulation++) {
                cable(kind, insulation);
            }
        }
        machine(new Spec("generator", true, false, Drop.SELF));
        machine(new Spec("geo_generator", true, false, Drop.GENERATOR));
        machine(new Spec("water_generator", true, false, Drop.SELF));
        machine(new Spec("solar_generator", true, false, Drop.GENERATOR));
        machine(new Spec("wind_generator", true, false, Drop.GENERATOR));
        machine(new Spec("lv_solar_array", true, false, Drop.SELF));
        machine(new Spec("mv_solar_array", true, false, Drop.SELF));
        machine(new Spec("hv_solar_array", true, false, Drop.SELF));
        machine(new Spec("batbox", false, true, Drop.SELF));
        machine(new Spec("mfe", false, true, Drop.MACHINE));
        machine(new Spec("mfsu", false, true, Drop.ADVANCED_MACHINE));
        machine(new Spec("lv_transformer", false, false, Drop.SELF));
        machine(new Spec("mv_transformer", false, false, Drop.MACHINE));
        machine(new Spec("hv_transformer", false, false, Drop.MACHINE));
        machine(new Spec("iron_furnace", true, false, Drop.SELF));
        machine(new Spec("electric_furnace", true, false, Drop.MACHINE));
        machine(new Spec("macerator", true, false, Drop.MACHINE));
        machine(new Spec("compressor", true, false, Drop.MACHINE));
        machine(new Spec("extractor", true, false, Drop.MACHINE));
        machine(new Spec("recycler", true, false, Drop.MACHINE));
        machine(new Spec("pump", true, false, Drop.MACHINE));
        machine(new Spec("electrolyzer", true, false, Drop.MACHINE));
        machine(new Spec("canner", true, false, Drop.MACHINE));
        machine(new Spec("miner", true, false, Drop.MACHINE));
        machine(new Spec("magnetizer", true, false, Drop.MACHINE));
        machine(new Spec("induction_furnace", true, false, Drop.ADVANCED_MACHINE));
        block("mining_pipe", MiningPipeBlock::new, Look.CABLE, 2.0F, 6.0F);
        BLOCKS.put("iron_fence", Registration.register(Kind.BLOCK, "iron_fence",
                () -> new IronFenceBlock(Props.block("iron_fence", Look.METAL).strength(1.5F, 5.0F).requiresCorrectToolForDrops())));
        // IC2 1.97 resistances are times 3/5 here: 150 there is 90, against obsidian's 1200.
        register("reinforced_stone", Look.STONE, 80.0F, 90.0F);
        block("reinforced_glass", WoodParts::glass, Look.GLASS, 5.0F, 90.0F);
        BLOCKS.put("reinforced_door", Registration.register(Kind.BLOCK, "reinforced_door",
                () -> WoodParts.metalDoor(Props.block("reinforced_door", Look.METAL_DOOR).strength(50.0F, 90.0F).requiresCorrectToolForDrops())));
        block("scaffold", p -> new ScaffoldBlock(p, 2, 5, () -> Items.STICK, 2), Look.SCAFFOLD, 0.5F, 0.12F);
        block("iron_scaffold", p -> new ScaffoldBlock(p, 5, 12, () -> ModItems.get("iron_fence"), 1), Look.IRON_SCAFFOLD, 0.8F, 6.0F);
        block("rubber_sheet", RubberSheetBlock::new, Look.RUBBER, 0.8F, 1.2F);
        block("luminator", p -> new LuminatorBlock(p.lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? 15 : 0)),
                Look.LUMINATOR, 0.3F, 0.3F);
    }

    public static Block get(String name) {
        return BLOCKS.get(name).get();
    }

    private static void register(String name, Look look, float hardness, float resistance) {
        BLOCKS.put(name, Registration.register(Kind.BLOCK, name,
                () -> new Block(Props.block(name, look).strength(hardness, resistance).requiresCorrectToolForDrops())));
    }

    private static void rubberWood() {
        block("rubber_log", p -> new RubberLogBlock(p, () -> get("stripped_rubber_log")), Look.LOG);
        block("rubber_wood", p -> new StrippableLogBlock(p, () -> get("stripped_rubber_wood")), Look.LOG);
        block("stripped_rubber_log", RotatedPillarBlock::new, Look.WOOD);
        block("stripped_rubber_wood", RotatedPillarBlock::new, Look.WOOD);
        block("rubber_leaves", WoodParts::leaves, Look.LEAVES);
        block("rubber_sapling", RubberTree::sapling, Look.SAPLING);
        block("rubber_planks", Block::new, Look.WOOD, 2.0F, 3.0F);
        block("rubber_stairs", p -> new StairBlock(get("rubber_planks").defaultBlockState(), p), Look.WOOD, 2.0F, 3.0F);
        block("rubber_slab", SlabBlock::new, Look.WOOD, 2.0F, 3.0F);
        block("rubber_fence", FenceBlock::new, Look.WOOD, 2.0F, 3.0F);
        block("rubber_fence_gate", WoodParts::fenceGate, Look.WOOD, 2.0F, 3.0F);
        block("rubber_door", WoodParts::door, Look.WOOD_DOOR);
        block("rubber_trapdoor", WoodParts::trapdoor, Look.WOOD_DOOR);
        block("rubber_pressure_plate", WoodParts::pressurePlate, Look.WOOD_BUTTON);
        block("rubber_button", WoodParts::button, Look.WOOD_BUTTON);
    }

    private static void block(String name, Function<BlockBehaviour.Properties, Block> factory, Look look) {
        BLOCKS.put(name, Registration.register(Kind.BLOCK, name, () -> factory.apply(Props.block(name, look))));
    }

    private static void block(String name, Function<BlockBehaviour.Properties, Block> factory, Look look, float hardness, float resistance) {
        BLOCKS.put(name, Registration.register(Kind.BLOCK, name, () -> factory.apply(Props.block(name, look).strength(hardness, resistance))));
    }

    private static void cable(CableKind kind, int insulation) {
        String name = kind.registryName(insulation);
        boolean insulated = insulation > 0 || kind == CableKind.DETECTOR || kind == CableKind.SPLITTER;
        Look look = kind == CableKind.GLASS ? Look.GLASS_CABLE : insulated ? Look.INSULATED_CABLE : Look.CABLE;
        BLOCKS.put(name, Registration.register(Kind.BLOCK, name, () -> cableBlock(Props.block(name, look).strength(0.5F, 5.0F), kind, insulation)));
    }

    private static Block cableBlock(BlockBehaviour.Properties props, CableKind kind, int insulation) {
        switch (kind) {
            case GLASS:
                return new GlassFibreCableBlock(props, kind, insulation);
            case DETECTOR:
                return new DetectorCableBlock(props, kind, insulation);
            case SPLITTER:
                return new SplitterCableBlock(props, kind, insulation);
            default:
                return new CableBlock(props, kind, insulation);
        }
    }

    private static void machine(Spec spec) {
        int light = spec.name().equals("generator") ? 13 : spec.name().equals("geo_generator") ? 10 : 0;
        BLOCKS.put(spec.name(), Registration.register(Kind.BLOCK, spec.name(),
                () -> new MachineBlock(Props.block(spec.name(), Look.MACHINE).strength(2.0F, 10.0F).requiresCorrectToolForDrops()
                        .lightLevel(state -> state.getValue(MachineBlock.ACTIVE) ? light : 0), spec)));
    }
}
