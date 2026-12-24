package com.industriallegacy.content;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The metals every version registers. Registry names match IC2: Nostalgia's, so its worlds
 * map one to one onto these.
 */
public final class Materials {
    /** Ores and the metal they smelt into. Pre-1.17 versions have no deepslate or raw ore. */
    public static final List<Ore> ORES = Collections.unmodifiableList(Arrays.asList(
            new Ore("tin", "tin_ingot", false, 25, 6, 0, 40),
            new Ore("uranium", "uranium_ingot", true, 20, 3, 0, 64)));

    /** Ingots. uranium_ingot is shown as Refined Uranium. */
    public static final List<String> INGOTS = Collections.unmodifiableList(Arrays.asList(
            "refined_iron_ingot", "tin_ingot", "bronze_ingot", "silver_ingot", "uranium_ingot", "mixed_metal_ingot"));

    /** Storage blocks, named {metal}_block, and whether they need an iron pickaxe. */
    public static final List<StorageBlock> STORAGE_BLOCKS = Collections.unmodifiableList(Arrays.asList(
            new StorageBlock("tin", false),
            new StorageBlock("bronze", false),
            new StorageBlock("silver", true),
            new StorageBlock("uranium", true)));

    private Materials() {
    }

    public static final class Ore {
        public final String metal;
        public final String ingot;
        public final boolean needsIronTool;
        /** Veins per chunk, vein size and height range for 0 to 255 worlds (1.16.5 and older). */
        public final int legacyVeins;
        public final int legacySize;
        public final int legacyMinY;
        public final int legacyMaxY;

        Ore(String metal, String ingot, boolean needsIronTool, int legacyVeins, int legacySize, int legacyMinY, int legacyMaxY) {
            this.metal = metal;
            this.ingot = ingot;
            this.needsIronTool = needsIronTool;
            this.legacyVeins = legacyVeins;
            this.legacySize = legacySize;
            this.legacyMinY = legacyMinY;
            this.legacyMaxY = legacyMaxY;
        }

        public String ore() {
            return metal + "_ore";
        }

        public String deepslateOre() {
            return "deepslate_" + metal + "_ore";
        }

        public String raw() {
            return "raw_" + metal;
        }

        public String rawBlock() {
            return "raw_" + metal + "_block";
        }
    }

    public static final class StorageBlock {
        public final String metal;
        public final boolean needsIronTool;

        StorageBlock(String metal, boolean needsIronTool) {
            this.metal = metal;
            this.needsIronTool = needsIronTool;
        }

        public String block() {
            return metal + "_block";
        }
    }
}
