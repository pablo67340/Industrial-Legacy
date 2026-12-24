package com.industriallegacy;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.migration.Ic2Migration;
import com.industriallegacy.network.Network;
import com.industriallegacy.registry.ModBlockEntities;
import com.industriallegacy.registry.ModBlocks;
import com.industriallegacy.registry.ModItems;
import com.industriallegacy.registry.ModMenus;
import com.industriallegacy.registry.ModTabs;
import com.industriallegacy.registry.ModWorldgen;
import java.io.File;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//? if neoforge {
import com.industriallegacy.compat.Registration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
//?} else if forge {
/*import com.industriallegacy.compat.Registration;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
*///?} else {
/*import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
*///?}
//? if forge && <1.21.11 {
/*import net.minecraftforge.eventbus.api.IEventBus;
*///?}

//? if forgelike {
@Mod(IndustrialLegacy.MOD_ID)
public class IndustrialLegacy {
//?} else {
/*public class IndustrialLegacy implements ModInitializer {
*///?}
    public static final String MOD_ID = "industriallegacy";
    public static final Logger LOGGER = LoggerFactory.getLogger("Industrial Legacy");

    //? if neoforge {
    public IndustrialLegacy(IEventBus modBus) {
        setup();
        Registration.attach(modBus);
        modBus.addListener(Network::register);
    }
    //?} else if forge && >=1.21.11 {
    /*public IndustrialLegacy(FMLJavaModLoadingContext context) {
        setup();
        Registration.attach(context.getModBusGroup());
        Network.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.industriallegacy.client.KeyInput.attach();
        }
    }
    *///?} else if forge {
    /*public IndustrialLegacy() {
        setup();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        Registration.attach(modBus);
        Network.init();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.industriallegacy.client.KeyInput.attach(modBus);
        }
    }
    *///?} else {
    /*@Override
    public void onInitialize() {
        setup();
        ModWorldgen.addToBiomes();
        CommonSetup.init();
        Network.init();
    }
    *///?}

    private static void setup() {
        for (String problem : ILConfig.load(configDir())) {
            LOGGER.warn(problem);
        }
        ModBlocks.init();
        ModItems.init();
        ModBlockEntities.init();
        ModMenus.init();
        ModTabs.init();
        ModWorldgen.init();
        Ic2Migration.register();
    }

    private static File configDir() {
        //? if forgelike {
        return FMLPaths.CONFIGDIR.get().toFile();
        //?} else {
        /*return FabricLoader.getInstance().getConfigDir().toFile();
        *///?}
    }
}
