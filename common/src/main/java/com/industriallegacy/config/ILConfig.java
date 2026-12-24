package com.industriallegacy.config;

import com.industriallegacy.config.TomlConfig.Value;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * config/industriallegacy-common.toml. The options follow IC2 1.97's, the version in Tekkit
 * Classic. Options tagged (planned) belong to features that are not in the mod yet and are kept
 * so the layout does not change when they arrive.
 */
public final class ILConfig {
    public static final String FILE_NAME = "industriallegacy-common.toml";
    private static final TomlConfig CONFIG = new TomlConfig(
            "Industrial Legacy common config, shared by the server and every client.",
            "Options tagged (planned) have no effect yet.");

    public static final Worldgen worldgen = new Worldgen(CONFIG);
    public static final Protection protection = new Protection(CONFIG);
    public static final Balance balance = new Balance(CONFIG);
    public static final Recipes recipes = new Recipes(CONFIG);
    public static final Misc misc = new Misc(CONFIG);
    public static final Migration migration = new Migration(CONFIG);

    private ILConfig() {
    }

    /** Loads the file in {@code configDir}, writes it back complete, and returns any problems found. */
    public static List<String> load(File configDir) {
        return CONFIG.load(new File(configDir, FILE_NAME));
    }

    /** Whether worldgen should place the named ore ("tin" or "uranium"). */
    public static boolean oreEnabled(String ore) {
        if ("tin".equals(ore)) {
            return worldgen.tinOre.get();
        }
        if ("uranium".equals(ore)) {
            return worldgen.uraniumOre.get();
        }
        return true;
    }

    /**
     * Veins per chunk for {@code ore} ("rubber_tree" for trees): 0 while it is turned off, otherwise
     * {@code base} scaled by its density factor. {@code roll} in [0, 1) decides the leftover fraction.
     */
    public static int veins(String ore, int base, double roll) {
        boolean tree = "rubber_tree".equals(ore);
        if (tree ? !worldgen.rubberTree.get() : !oreEnabled(ore)) {
            return 0;
        }
        double scaled = base * (tree ? worldgen.treeDensityFactor : worldgen.oreDensityFactor).get();
        int whole = (int) scaled;
        return roll < scaled - whole ? whole + 1 : whole;
    }

    private static String planned(String text) {
        return "(planned) " + text;
    }

    public static final class Worldgen {
        public final Value<Boolean> tinOre;
        public final Value<Boolean> uraniumOre;
        public final Value<Double> oreDensityFactor;
        public final Value<Boolean> rubberTree;
        public final Value<Double> treeDensityFactor;

        Worldgen(TomlConfig c) {
            c.push("worldgen");
            tinOre = c.comment("Generate tin ore.").define("tinOre", true);
            uraniumOre = c.comment("Generate uranium ore.").define("uraniumOre", true);
            oreDensityFactor = c.comment("Multiplies how many ore veins generate per chunk. 0 turns all of them off.")
                    .defineInRange("oreDensityFactor", 1.0, 0.0, Double.MAX_VALUE);
            rubberTree = c.comment("Generate rubber trees.").define("rubberTree", true);
            treeDensityFactor = c.comment("Multiplies how many rubber trees generate. 0 turns them off.")
                    .defineInRange("treeDensityFactor", 1.0, 0.0, Double.MAX_VALUE);
            c.pop();
        }
    }

    public static final class Protection {
        public final Value<Boolean> wrenchLogging;
        public final Value<Double> nukeExplosionPower;
        public final Value<Double> reactorExplosionPowerLimit;

        Protection(TomlConfig c) {
            c.push("protection");
            wrenchLogging = c.comment("Log which player removed a machine with a wrench.").define("wrenchLogging", true);
            nukeExplosionPower = c.comment(planned("Nuke explosion power. TNT is 4."))
                    .defineInRange("nukeExplosionPower", 35.0, 0.0, Double.MAX_VALUE);
            reactorExplosionPowerLimit = c.comment(planned("Largest nuclear reactor explosion. TNT is 4."))
                    .defineInRange("reactorExplosionPowerLimit", 45.0, 0.0, Double.MAX_VALUE);
            c.pop();
        }
    }

    public static final class Balance {
        public final Value<Boolean> minerLapotron;
        public final Value<Boolean> teleporterUseInventoryWeight;
        public final Value<Double> energyRetainedInStorageBlockDrops;
        public final Value<String> recyclerBlacklist;
        public final Value<String> recyclerWhitelist;
        public final Value<Boolean> ignoreWrenchRequirement;
        public final Value<List<String>> valuableOres;
        public final Energy energy;

        Balance(TomlConfig c) {
            c.push("balance");
            minerLapotron = c.comment("The miner can draw from energy and lapotron crystals.").define("minerLapotron", false);
            teleporterUseInventoryWeight = c.comment(planned("Teleporting costs more energy the heavier the player's inventory."))
                    .define("teleporterUseInventoryWeight", true);
            energyRetainedInStorageBlockDrops = c.comment("Share of stored energy kept when an energy storage block is wrenched, from 0 to 1.")
                    .defineInRange("energyRetainedInStorageBlockDrops", 0.8, 0.0, 1.0);
            recyclerBlacklist = c.comment("Comma separated items or #tags the recycler never turns into scrap.")
                    .define("recyclerBlacklist", "minecraft:glass_pane, minecraft:stick, minecraft:snowball, industriallegacy:scaffold");
            recyclerWhitelist = c.comment("If not empty, only these comma separated items or #tags give scrap and the blacklist is ignored.")
                    .define("recyclerWhitelist", "");
            ignoreWrenchRequirement = c.comment("Machines can be picked up with a pickaxe instead of needing a wrench.")
                    .define("ignoreWrenchRequirement", false);
            valuableOres = c.comment("Extra blocks or #tags the miner and scanners count as ore, as \"block value\".")
                    .defineList("valuableOres", Arrays.asList("#c:ores 1"));
            energy = new Energy(c);
            c.pop();
        }
    }

    public static final class Energy {
        public final Value<Double> generator;
        public final Value<Double> geothermal;
        public final Value<Double> water;
        public final Value<Double> solar;
        public final Value<Double> wind;
        public final Value<Double> nuclear;

        Energy(TomlConfig c) {
            c.push("energy");
            c.comment("EU multiplier for each generator type. For the water mill it only scales water blocks; buckets and cells stay at 2 EU/t.");
            generator = factor(c, "generator");
            geothermal = factor(c, "geothermal");
            water = factor(c, "water");
            solar = factor(c, "solar");
            wind = factor(c, "wind");
            nuclear = factor(c, "nuclear");
            c.pop();
        }

        private static Value<Double> factor(TomlConfig c, String key) {
            return c.defineInRange(key, 1.0, 0.0, Double.MAX_VALUE);
        }
    }

    public static final class Recipes {
        public final Value<Boolean> craftingBucket;
        public final Value<Boolean> craftingCoin;
        public final Value<Boolean> craftingGlowstoneDust;
        public final Value<Boolean> craftingGunpowder;
        public final Value<Boolean> craftingIndustrialTnt;
        public final Value<Boolean> craftingNuke;
        public final Value<Boolean> craftingRail;

        Recipes(TomlConfig c) {
            c.push("recipes");
            craftingBucket = c.comment(planned("Craft buckets out of tin.")).define("craftingBucket", true);
            craftingCoin = c.comment(planned("Craft Industrial Credits.")).define("craftingCoin", true);
            craftingGlowstoneDust = c.comment(planned("Craft glowstone dust out of gold dust and redstone.")).define("craftingGlowstoneDust", false);
            craftingGunpowder = c.comment(planned("Craft gunpowder out of coal dust and redstone.")).define("craftingGunpowder", true);
            craftingIndustrialTnt = c.comment(planned("Craft industrial TNT.")).define("craftingIndustrialTnt", true);
            craftingNuke = c.comment(planned("Craft nukes.")).define("craftingNuke", true);
            craftingRail = c.comment(planned("Craft rails out of bronze.")).define("craftingRail", false);
            c.pop();
        }
    }

    public static final class Misc {
        public final Value<Boolean> allowBurningScrap;
        public final Value<Boolean> electricBlockRedstoneWhenFull;
        public final Value<Boolean> quantumSpeedOnSprint;
        public final Value<Boolean> roundEnetLoss;
        public final Value<Boolean> enableEnetExplosions;
        public final Value<Boolean> enableEnetCableMeltdown;

        Misc(TomlConfig c) {
            c.push("misc");
            allowBurningScrap = c.comment("Scrap and scrap boxes burn in furnaces and generators.").define("allowBurningScrap", true);
            electricBlockRedstoneWhenFull = c.comment(planned("Energy storage blocks emit redstone while full."))
                    .define("electricBlockRedstoneWhenFull", false);
            quantumSpeedOnSprint = c.comment(planned("Quantum leggings boost speed while sprinting instead of on the boost key."))
                    .define("quantumSpeedOnSprint", false);
            roundEnetLoss = c.comment("Round energy net losses down to whole EU.").define("roundEnetLoss", true);
            enableEnetExplosions = c.comment("Machines explode when fed a higher voltage than they accept.").define("enableEnetExplosions", true);
            enableEnetCableMeltdown = c.comment("Cables melt when carrying more than they are rated for.").define("enableEnetCableMeltdown", true);
            c.pop();
        }
    }

    public static final class Migration {
        public final Value<Boolean> aliasIc2Ids;

        Migration(TomlConfig c) {
            c.push("migration");
            aliasIc2Ids = c.comment(
                    "Load blocks and items saved under ic2: names (IC2: Nostalgia worlds) as their Industrial Legacy equivalents,",
                    "or the nearest Tekkit Classic item for ones this mod does not have.",
                    "Skipped automatically while a mod with the id ic2 is installed. NeoForge only.")
                    .define("aliasIc2Ids", true);
            c.pop();
        }
    }
}
