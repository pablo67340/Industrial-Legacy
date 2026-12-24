package com.industriallegacy.compat;

import com.industriallegacy.IndustrialLegacy;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Registry ids, which Mojang has created three different ways across the supported versions. */
public final class Ids {
    private Ids() {
    }

    public static ResourceLocation id(String path) {
        return of(IndustrialLegacy.MOD_ID, path);
    }

    public static ResourceLocation of(String namespace, String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?} else {
        /*return new ResourceLocation(namespace, path);
        *///?}
    }

    public static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String path) {
        return ResourceKey.create(registry, id(path));
    }
}
