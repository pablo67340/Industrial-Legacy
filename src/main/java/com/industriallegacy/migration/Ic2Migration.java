package com.industriallegacy.migration;

//? if neoforge {
import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.compat.Ids;
import com.industriallegacy.compat.Registration;
import com.industriallegacy.compat.Registration.Kind;
import com.industriallegacy.config.ILConfig;
import com.industriallegacy.registry.ModBlockEntities;
import com.industriallegacy.registry.ModBlocks;
import com.industriallegacy.registry.ModItems;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
//?}

/**
 * IC2: Nostalgia only ever shipped for NeoForge 1.21.1. Its worlds store blocks and items as
 * ic2:{name}; every Industrial Legacy entry with the same name is aliased so they load intact.
 * Experimental content Tekkit Classic never had becomes the nearest Classic block or item, under
 * both ic2: and industriallegacy: names.
 */
public final class Ic2Migration {
    public static final String IC2_NAMESPACE = "ic2";

    private Ic2Migration() {
    }

    //? if neoforge {
    /** Removed blocks, also applied to their items. Bare names are this mod's. */
    private static final Map<String, String> BLOCKS = new LinkedHashMap<>();
    /** Removed items. */
    private static final Map<String, String> ITEMS = new LinkedHashMap<>();
    private static final Map<String, String> BLOCK_ENTITIES = new LinkedHashMap<>();

    static {
        BLOCKS.put("cesu", "batbox");
        BLOCKS.put("ev_transformer", "hv_transformer");
        BLOCKS.put("metal_former", "machine");
        BLOCKS.put("centrifuge", "advanced_machine");
        BLOCKS.put("lead_ore", "minecraft:stone");
        BLOCKS.put("deepslate_lead_ore", "minecraft:deepslate");
        BLOCKS.put("raw_lead_block", "raw_tin_block");
        BLOCKS.put("lead_block", "tin_block");
        BLOCKS.put("steel_block", "minecraft:iron_block");
        BLOCKS.put("copper_ore", "minecraft:copper_ore");
        BLOCKS.put("insulated_tin_cable", "tin_cable");
        for (String cable : new String[]{"copper", "insulated_copper", "gold", "insulated_gold", "double_insulated_gold", "iron",
                "insulated_iron", "double_insulated_iron", "triple_insulated_iron", "glass_fibre", "tin", "detector", "splitter"}) {
            BLOCKS.put(cable + "_foam_cable", cable + "_cable");
        }
        BLOCKS.put("insulated_tin_foam_cable", "tin_cable");
        BLOCK_ENTITIES.put("cesu", "batbox");
        BLOCK_ENTITIES.put("ev_transformer", "hv_transformer");

        ITEMS.put("tripple_insulated_iron_cable", "triple_insulated_iron_cable");
        String[][] metals = {
                {"iron", "iron_dust", "refined_iron_ingot", "minecraft:iron_block"},
                {"copper", "copper_dust", "minecraft:copper_ingot", "minecraft:copper_block"},
                {"gold", "gold_dust", "minecraft:gold_ingot", "minecraft:gold_block"},
                {"tin", "tin_dust", "tin_ingot", "tin_block"},
                {"bronze", "bronze_dust", "bronze_ingot", "bronze_block"},
                {"lead", "tin_dust", "tin_ingot", "tin_block"},
                {"silver", "silver_dust", "silver_ingot", "silver_block"},
                {"steel", "iron_dust", "refined_iron_ingot", "minecraft:iron_block"},
                {"lapis", "minecraft:lapis_lazuli", "minecraft:lapis_lazuli", "minecraft:lapis_block"},
                {"obsidian", "minecraft:obsidian", "minecraft:obsidian", "minecraft:obsidian"},
                {"sulfur", "minecraft:gunpowder", "minecraft:gunpowder", "minecraft:gunpowder"},
                {"diamond", "industrial_diamond", "industrial_diamond", "industrial_diamond"}};
        for (String[] m : metals) {
            ITEMS.put("crushed_" + m[0], m[1]);
            ITEMS.put("purified_" + m[0], m[1]);
            ITEMS.put(m[0] + "_plate", m[2]);
            ITEMS.put(m[0] + "_casing", m[2]);
            ITEMS.put("dense_" + m[0] + "_plate", m[3]);
            if (!"iron".equals(m[0])) {
                ITEMS.put("small_" + m[0] + "_dust", m[1]);
            }
            if (!m[1].equals(m[0] + "_dust")) {
                ITEMS.put(m[0] + "_dust", m[1]);
            }
        }
        ITEMS.put("crushed_uranium", "raw_uranium");
        ITEMS.put("purified_uranium", "raw_uranium");
        ITEMS.put("raw_lead", "raw_tin");
        ITEMS.put("lead_ingot", "tin_ingot");
        ITEMS.put("steel_ingot", "refined_iron_ingot");
        ITEMS.put("netherrack_dust", "minecraft:netherrack");
        ITEMS.put("stone_dust", "minecraft:cobblestone");
        ITEMS.put("energium_dust", "minecraft:redstone");
        ITEMS.put("slag", "scrap");
        ITEMS.put("forge_hammer", "minecraft:iron_ingot");
        ITEMS.put("coil", "copper_cable");
        ITEMS.put("electric_motor", "refined_iron_ingot");
        ITEMS.put("advanced_re_battery", "re_battery");
        for (String upgrade : new String[]{"ejector", "pulling", "redstone_inverter", "advanced_ejector", "advanced_pulling",
                "fluid_ejector", "fluid_pulling", "advanced_fluid_ejector", "advanced_fluid_pulling"}) {
            ITEMS.put(upgrade + "_upgrade", "circuit");
        }
    }
    //?}

    /** Call after the blocks and items are registered, before the registration events fire. */
    public static void register() {
        //? if neoforge {
        BLOCKS.forEach((from, to) -> {
            replace(Kind.BLOCK, from, to, ModBlocks.ALL.keySet());
            replace(Kind.ITEM, from, to, ModItems.ALL.keySet());
        });
        ITEMS.forEach((from, to) -> replace(Kind.ITEM, from, to, ModItems.ALL.keySet()));
        BLOCK_ENTITIES.forEach((from, to) -> replace(Kind.BLOCK_ENTITY_TYPE, from, to, ModBlockEntities.ALL.keySet()));
        if (!ILConfig.migration.aliasIc2Ids.get()) {
            return;
        }
        if (ModList.get().isLoaded(IC2_NAMESPACE)) {
            IndustrialLegacy.LOGGER.info("A mod with the id ic2 is installed; ic2: names are left to it.");
            return;
        }
        for (String name : ModBlocks.ALL.keySet()) {
            Registration.alias(Kind.BLOCK, Ids.of(IC2_NAMESPACE, name), Ids.id(name));
        }
        for (String name : ModItems.ALL.keySet()) {
            Registration.alias(Kind.ITEM, Ids.of(IC2_NAMESPACE, name), Ids.id(name));
        }
        for (String name : ModBlockEntities.ALL.keySet()) {
            Registration.alias(Kind.BLOCK_ENTITY_TYPE, Ids.of(IC2_NAMESPACE, name), Ids.id(name));
        }
        ITEMS.forEach((from, to) -> Registration.alias(Kind.ITEM, Ids.of(IC2_NAMESPACE, from), target(to)));
        BLOCKS.forEach((from, to) -> {
            Registration.alias(Kind.BLOCK, Ids.of(IC2_NAMESPACE, from), target(to));
            Registration.alias(Kind.ITEM, Ids.of(IC2_NAMESPACE, from), target(to));
        });
        BLOCK_ENTITIES.forEach((from, to) -> Registration.alias(Kind.BLOCK_ENTITY_TYPE, Ids.of(IC2_NAMESPACE, from), target(to)));
        //?}
    }

    //? if neoforge {
    /** Aliases this mod's old name {@code from}, unless it is still registered. */
    private static void replace(Kind kind, String from, String to, java.util.Set<String> registered) {
        if (!registered.contains(from)) {
            Registration.alias(kind, Ids.id(from), target(to));
        }
    }

    private static ResourceLocation target(String to) {
        int colon = to.indexOf(':');
        return colon < 0 ? Ids.id(to) : Ids.of(to.substring(0, colon), to.substring(colon + 1));
    }
    //?}
}
