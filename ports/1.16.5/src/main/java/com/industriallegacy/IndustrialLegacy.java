package com.industriallegacy;

import com.industriallegacy.config.ILConfig;
import com.industriallegacy.registry.ModContent;
import com.industriallegacy.worldgen.OreGen;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(IndustrialLegacy.MOD_ID)
public class IndustrialLegacy {
    public static final String MOD_ID = "industriallegacy";
    public static final Logger LOGGER = LogManager.getLogger("Industrial Legacy");

    public IndustrialLegacy() {
        for (String problem : ILConfig.load(FMLPaths.CONFIGDIR.get().toFile())) {
            LOGGER.warn(problem);
        }
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModContent.init();
        ModContent.BLOCKS.register(modBus);
        ModContent.ITEMS.register(modBus);
        modBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.addListener(OreGen::onBiomeLoading);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(OreGen::registerFeatures);
    }
}
