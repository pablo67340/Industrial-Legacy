package com.industriallegacy.compat;

import com.industriallegacy.IndustrialLegacy;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
//? if fabric {
/*import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
*///?} else if neoforge {
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
//?} else if forge && <1.20 {
/*import net.minecraft.core.Registry;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
*///?} else if forge && <1.21.11 {
/*import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
*///?} else {
/*import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.DeferredRegister;
*///?}

/**
 * Registers content the way each loader wants it: straight into the registry on Fabric, and
 * through deferred registers on Forge and NeoForge, where registries only accept entries
 * during their registration event. Callers always get a supplier back.
 */
public final class Registration {
    public enum Kind { BLOCK, ITEM, CREATIVE_TAB, PLACEMENT_MODIFIER, BLOCK_ENTITY_TYPE, MENU }

    private Registration() {
    }

    //? if fabric {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Supplier<T> register(Kind kind, String name, Supplier<T> factory) {
        T value = factory.get();
        Registry.register((Registry) registry(kind), Ids.id(name), value);
        return () -> value;
    }

    private static Registry<?> registry(Kind kind) {
        switch (kind) {
            case BLOCK: return BuiltInRegistries.BLOCK;
            case ITEM: return BuiltInRegistries.ITEM;
            case CREATIVE_TAB: return BuiltInRegistries.CREATIVE_MODE_TAB;
            case BLOCK_ENTITY_TYPE: return BuiltInRegistries.BLOCK_ENTITY_TYPE;
            case MENU: return BuiltInRegistries.MENU;
            default: return BuiltInRegistries.PLACEMENT_MODIFIER_TYPE;
        }
    }
    *///?} else {
    private static final Map<Kind, DeferredRegister<?>> REGISTERS = new EnumMap<>(Kind.class);

    static {
        //? if forge && <1.20 {
        /*REGISTERS.put(Kind.BLOCK, DeferredRegister.create(Registry.BLOCK_REGISTRY, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.ITEM, DeferredRegister.create(Registry.ITEM_REGISTRY, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.PLACEMENT_MODIFIER, DeferredRegister.create(Registry.PLACEMENT_MODIFIER_REGISTRY, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.BLOCK_ENTITY_TYPE, DeferredRegister.create(Registry.BLOCK_ENTITY_TYPE_REGISTRY, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.MENU, DeferredRegister.create(Registry.MENU_REGISTRY, IndustrialLegacy.MOD_ID));
        *///?} else {
        REGISTERS.put(Kind.BLOCK, DeferredRegister.create(Registries.BLOCK, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.ITEM, DeferredRegister.create(Registries.ITEM, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.CREATIVE_TAB, DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.PLACEMENT_MODIFIER, DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.BLOCK_ENTITY_TYPE, DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IndustrialLegacy.MOD_ID));
        REGISTERS.put(Kind.MENU, DeferredRegister.create(Registries.MENU, IndustrialLegacy.MOD_ID));
        //?}
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Supplier<T> register(Kind kind, String name, Supplier<T> factory) {
        DeferredRegister register = REGISTERS.get(kind);
        return (Supplier<T>) register.register(name, factory);
    }

    //? if forge && >=1.21.11 {
    /*public static void attach(BusGroup modBus) {
    *///?} else {
    public static void attach(IEventBus modBus) {
    //?}
        for (DeferredRegister<?> register : REGISTERS.values()) {
            register.register(modBus);
        }
    }
    //?}

    //? if neoforge {
    /** Makes the registry resolve {@code from} as {@code to}, so saved data under an old name loads. */
    public static void alias(Kind kind, ResourceLocation from, ResourceLocation to) {
        REGISTERS.get(kind).addAlias(from, to);
    }
    //?}
}
