package com.industriallegacy.compat;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
//? if >=1.19.3 {
import net.minecraft.core.registries.Registries;
//?} else {
/*import net.minecraft.core.Registry;
*///?}

/** Block tags by id, since vanilla moved some of its tag constants between classes in 26.1. */
public final class Tags {
    private Tags() {
    }

    public static TagKey<Block> block(String namespace, String path) {
        //? if >=1.19.3 {
        return TagKey.create(Registries.BLOCK, Ids.of(namespace, path));
        //?} else {
        /*return TagKey.create(Registry.BLOCK_REGISTRY, Ids.of(namespace, path));
        *///?}
    }
}
