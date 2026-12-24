package com.industriallegacy.registry;

import com.industriallegacy.blockentity.CannerBlockEntity;
import com.industriallegacy.blockentity.ElectrolyzerBlockEntity;
import com.industriallegacy.blockentity.GeneratorBlockEntity;
import com.industriallegacy.blockentity.GeothermalGeneratorBlockEntity;
import com.industriallegacy.blockentity.InductionFurnaceBlockEntity;
import com.industriallegacy.blockentity.LuminatorBlockEntity;
import com.industriallegacy.blockentity.IronFurnaceBlockEntity;
import com.industriallegacy.blockentity.MachineBlockEntity;
import com.industriallegacy.blockentity.MagnetizerBlockEntity;
import com.industriallegacy.blockentity.MinerBlockEntity;
import com.industriallegacy.blockentity.PumpBlockEntity;
import com.industriallegacy.blockentity.SolarArrayBlockEntity;
import com.industriallegacy.blockentity.SolarGeneratorBlockEntity;
import com.industriallegacy.blockentity.StandardMachineBlockEntity;
import com.industriallegacy.blockentity.StorageBlockEntity;
import com.industriallegacy.blockentity.TransformerBlockEntity;
import com.industriallegacy.blockentity.WaterMillBlockEntity;
import com.industriallegacy.blockentity.WindMillBlockEntity;
import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.compat.Types;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** One block entity type per machine, named after its block like IC2's. */
public final class ModBlockEntities {
    private static final Map<String, Supplier<BlockEntityType<MachineBlockEntity>>> TYPES = new LinkedHashMap<>();
    public static final Map<String, Supplier<BlockEntityType<MachineBlockEntity>>> ALL = Collections.unmodifiableMap(TYPES);

    private ModBlockEntities() {
    }

    private interface Factory {
        MachineBlockEntity create(BlockEntityType<?> type, BlockPos pos, BlockState state);
    }

    /** Call after {@link ModBlocks#init()}. */
    public static void init() {
        storage("batbox", 1, 40000.0);
        storage("mfe", 2, 600000.0);
        storage("mfsu", 3, 10000000.0);
        transformer("lv_transformer", 1);
        transformer("mv_transformer", 2);
        transformer("hv_transformer", 3);
        register("generator", GeneratorBlockEntity::new);
        register("geo_generator", GeothermalGeneratorBlockEntity::new);
        register("water_generator", WaterMillBlockEntity::new);
        register("solar_generator", SolarGeneratorBlockEntity::new);
        register("wind_generator", WindMillBlockEntity::new);
        register("pump", PumpBlockEntity::new);
        register("electrolyzer", ElectrolyzerBlockEntity::new);
        register("canner", CannerBlockEntity::new);
        register("miner", MinerBlockEntity::new);
        register("magnetizer", MagnetizerBlockEntity::new);
        register("induction_furnace", InductionFurnaceBlockEntity::new);
        register("luminator", LuminatorBlockEntity::new);
        solarArray("lv_solar_array", 1, 8);
        solarArray("mv_solar_array", 2, 64);
        solarArray("hv_solar_array", 3, 512);
        register("iron_furnace", IronFurnaceBlockEntity::new);
        standard("electric_furnace", StandardMachineBlockEntity.SMELTING, 3, 130);
        standard("macerator", "macerator", 2, 400);
        standard("compressor", "compressor", 2, 400);
        standard("extractor", "extractor", 2, 400);
        standard("recycler", StandardMachineBlockEntity.RECYCLER, 1, 45);
    }

    private static void standard(String name, String recipes, int energyPerTick, int length) {
        register(name, (type, pos, state) -> new StandardMachineBlockEntity(type, pos, state, recipes, energyPerTick, length));
    }

    public static BlockEntity create(String name, BlockPos pos, BlockState state) {
        return TYPES.get(name).get().create(pos, state);
    }

    private static void storage(String name, int tier, double capacity) {
        register(name, (type, pos, state) -> new StorageBlockEntity(type, pos, state, tier, capacity));
    }

    private static void solarArray(String name, int tier, int output) {
        register(name, (type, pos, state) -> new SolarArrayBlockEntity(type, pos, state, tier, output));
    }

    private static void transformer(String name, int tier) {
        register(name, (type, pos, state) -> new TransformerBlockEntity(type, pos, state, tier));
    }

    @SuppressWarnings("unchecked")
    private static void register(String name, Factory factory) {
        Supplier<BlockEntityType<MachineBlockEntity>>[] self = new Supplier[1];
        self[0] = Registration.register(Kind.BLOCK_ENTITY_TYPE, name,
                () -> Types.blockEntity((pos, state) -> factory.create(self[0].get(), pos, state), () -> ModBlocks.get(name)));
        TYPES.put(name, self[0]);
    }
}
