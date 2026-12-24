package com.industriallegacy.item;

import com.industriallegacy.compat.Ids;
import com.industriallegacy.config.ILConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.20 {
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//?} else {
/*import net.minecraft.core.Registry;
*///?}

/**
 * What the scanners and the miner think a block is worth, from IC2's valuable ore table.
 * The config adds other blocks or tags; the default counts any other ore as 1.
 */
public final class OreValue {
    private static List<Entry> entries;

    private OreValue() {
    }

    private static final class Entry {
        final Block block;
        final List<TagKey<Block>> tags;
        final int value;

        Entry(Block block, List<TagKey<Block>> tags, int value) {
            this.block = block;
            this.tags = tags;
            this.value = value;
        }

        boolean matches(BlockState state) {
            if (this.block != null) {
                return state.is(this.block);
            }
            for (TagKey<Block> tag : this.tags) {
                if (state.is(tag)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static int of(BlockState state) {
        if (state.isAir()) {
            return 0;
        }
        for (Entry entry : entries()) {
            if (entry.matches(state)) {
                return entry.value;
            }
        }
        return 0;
    }

    private static List<Entry> entries() {
        if (entries == null) {
            List<Entry> list = new ArrayList<>();
            String[] vanilla = {"diamond_ores 5", "iron_ores 4", "emerald_ores 4", "gold_ores 3", "redstone_ores 3", "lapis_ores 3",
                    "copper_ores 2", "coal_ores 1"};
            for (String ore : vanilla) {
                add(list, "#minecraft:" + ore);
            }
            String[] common = {"uranium 4", "tungsten 5", "ruby 4", "sapphire 4", "silver 3", "copper 2", "tin 2"};
            for (String ore : common) {
                add(list, "#c:ores/" + ore);
            }
            for (String raw : ILConfig.balance.valuableOres.get()) {
                add(list, raw);
            }
            entries = list;
        }
        return entries;
    }

    /** One "block value" or "#tag value" line. Bad lines are skipped. */
    private static void add(List<Entry> list, String raw) {
        String[] parts = raw.trim().split("\\s+");
        if (parts.length != 2) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (value < 1) {
            return;
        }
        String id = parts[0];
        if (id.startsWith("#")) {
            list.add(new Entry(null, tags(id(id.substring(1))), value));
        } else {
            block(id(id)).ifPresent(block -> list.add(new Entry(block, null, value)));
        }
    }

    private static ResourceLocation id(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? Ids.of("minecraft", id) : Ids.of(id.substring(0, colon), id.substring(colon + 1));
    }

    /** c: tags also match the forge: and old Fabric names, as item tags do in the machine recipes. */
    private static List<TagKey<Block>> tags(ResourceLocation rl) {
        List<TagKey<Block>> tags = new ArrayList<>();
        tags.add(tag(rl));
        if ("c".equals(rl.getNamespace())) {
            String path = rl.getPath();
            tags.add(tag(Ids.of("forge", path)));
            int slash = path.indexOf('/');
            if (slash > 0) {
                tags.add(tag(Ids.of("c", path.substring(slash + 1) + "_" + path.substring(0, slash))));
            }
        }
        return tags;
    }

    private static TagKey<Block> tag(ResourceLocation id) {
        //? if >=1.20 {
        return TagKey.create(Registries.BLOCK, id);
        //?} else {
        /*return TagKey.create(Registry.BLOCK_REGISTRY, id);
        *///?}
    }

    private static Optional<Block> block(ResourceLocation id) {
        //? if >=1.20 {
        return BuiltInRegistries.BLOCK.getOptional(id);
        //?} else {
        /*return Registry.BLOCK.getOptional(id);
        *///?}
    }
}
