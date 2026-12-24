package com.industriallegacy;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.registry.ModContent;
import com.industriallegacy.worldgen.OreGen;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = IndustrialLegacy.MOD_ID, name = "Industrial Legacy", version = "0.1.0", acceptedMinecraftVersions = "[1.7.10]")
public class IndustrialLegacy {
    public static final String MOD_ID = "industriallegacy";
    public static final Logger LOGGER = LogManager.getLogger("Industrial Legacy");

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        for (String problem : ILConfig.load(event.getModConfigurationDirectory())) {
            LOGGER.warn(problem);
        }
        ModContent.register();
        GameRegistry.registerWorldGenerator(new OreGen(), 0);
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        ModContent.registerRecipes();
    }
}
