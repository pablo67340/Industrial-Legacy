package com.industriallegacy;

import com.industriallegacy.item.FuelItem;
import com.industriallegacy.item.ScrapBoxItem;
import com.industriallegacy.registry.ModItems;
import net.minecraft.world.level.block.DispenserBlock;
//? if neoforge {
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
//?} else if forge {
/*import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
*///?}
//? if forge && <1.21.11 {
/*import net.minecraftforge.eventbus.api.SubscribeEvent;
*///?} else if forge {
/*import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
*///?}

/** Work that needs every item registered first. */
//? if neoforge && <1.21.2 {
@EventBusSubscriber(modid = IndustrialLegacy.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
//?} else if neoforge {
/*@EventBusSubscriber(modid = IndustrialLegacy.MOD_ID)
*///?} else if forge {
/*@Mod.EventBusSubscriber(modid = IndustrialLegacy.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
*///?}
public final class CommonSetup {
    private static final String[] FUELS = {"scrap", "scrap_box"};

    private CommonSetup() {
    }

    //? if forgelike {
    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(CommonSetup::init);
    }
    //?}

    public static void init() {
        DispenserBlock.registerBehavior(ModItems.get("scrap_box"), new ScrapBoxItem.Dispense());
        //? if fabric && <1.21.2 {
        /*for (String name : FUELS) {
            FuelItem fuel = (FuelItem) ModItems.get(name);
            if (fuel.burnTime() > 0) {
                net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.add(fuel, fuel.burnTime());
            }
        }
        *///?} else if fabric && <26.1 {
        /*net.fabricmc.fabric.api.registry.FuelRegistryEvents.BUILD.register((builder, context) -> addFuels(builder));
        *///?} else if fabric {
        /*net.fabricmc.fabric.api.registry.FuelValueEvents.BUILD.register((builder, context) -> addFuels(builder));
        *///?}
    }

    //? if fabric && >=1.21.2 {
    /*private static void addFuels(net.minecraft.world.level.block.entity.FuelValues.Builder builder) {
        for (String name : FUELS) {
            FuelItem fuel = (FuelItem) ModItems.get(name);
            if (fuel.burnTime() > 0) {
                builder.add(fuel, fuel.burnTime());
            }
        }
    }
    *///?}
}
