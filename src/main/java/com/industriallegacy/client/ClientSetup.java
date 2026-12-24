package com.industriallegacy.client;

import com.industriallegacy.menu.MachineMenu;
import com.industriallegacy.registry.ModBlocks;
import com.industriallegacy.registry.ModMenus;
import net.minecraft.world.level.block.Block;
//? if fabric {
/*import net.minecraft.client.gui.screens.MenuScreens;
*///?} else if neoforge {
import com.industriallegacy.IndustrialLegacy;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
//?} else {
/*import com.industriallegacy.IndustrialLegacy;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
*///?}
//? if forge && <1.21.11 {
/*import net.minecraftforge.eventbus.api.SubscribeEvent;
*///?} else if forge {
/*import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
*///?}

//? if neoforge && <1.21.2 {
@EventBusSubscriber(modid = IndustrialLegacy.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
//?} else if neoforge {
/*@EventBusSubscriber(modid = IndustrialLegacy.MOD_ID, value = Dist.CLIENT)
*///?} else if forge {
/*@Mod.EventBusSubscriber(modid = IndustrialLegacy.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
*///?}
public final class ClientSetup {
    /** Blocks with see-through pixels. Leaves use mipmaps where the version has a separate layer for it. */
    private static final String[] CUTOUT = {"rubber_sapling", "rubber_door", "rubber_trapdoor", "reinforced_glass", "reinforced_door",
            "scaffold", "iron_scaffold"};
    private static final String[] CUTOUT_MIPPED = {"rubber_leaves"};
    private static final String[] TRANSLUCENT = {"glass_fibre_cable"};

    private ClientSetup() {
    }

    //? if fabric {
    /*public static void init() {
        for (MachineMenu.Kind kind : MachineMenu.Kind.values()) {
            MenuScreens.register(ModMenus.type(kind), MachineScreen::new);
        }
        renderLayers();
        KeyInput.init();
    }
    *///?} else if neoforge {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        for (MachineMenu.Kind kind : MachineMenu.Kind.values()) {
            event.register(ModMenus.type(kind), MachineScreen::new);
        }
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        KeyInput.register(event);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(KeyInput::onTick);
        event.enqueueWork(ClientSetup::renderLayers);
    }
    //?} else {
    /*@SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (MachineMenu.Kind kind : MachineMenu.Kind.values()) {
                MenuScreens.register(ModMenus.type(kind), MachineScreen::new);
            }
            renderLayers();
        });
    }
    *///?}

    /** From 1.21.11 Forge and NeoForge read the layer from the model, and 26.1 picks it from the texture. */
    private static void renderLayers() {
        for (String name : CUTOUT) {
            layer(ModBlocks.get(name), false);
        }
        for (String name : CUTOUT_MIPPED) {
            layer(ModBlocks.get(name), true);
        }
        for (String name : TRANSLUCENT) {
            translucent(ModBlocks.get(name));
        }
    }

    private static void translucent(Block block) {
        //? if fabric && <1.21.11 {
        /*net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(block, net.minecraft.client.renderer.RenderType.translucent());
        *///?} else if fabric && <26.1 {
        /*net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(block, net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT);
        *///?} else if <1.21.11 {
        net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(block, net.minecraft.client.renderer.RenderType.translucent());
        //?}
    }

    private static void layer(Block block, boolean mipped) {
        //? if fabric && <1.21.11 {
        /*net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(block,
                mipped ? net.minecraft.client.renderer.RenderType.cutoutMipped() : net.minecraft.client.renderer.RenderType.cutout());
        *///?} else if fabric && <26.1 {
        /*net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(block, net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT);
        *///?} else if <1.21.11 {
        net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(block,
                mipped ? net.minecraft.client.renderer.RenderType.cutoutMipped() : net.minecraft.client.renderer.RenderType.cutout());
        //?}
    }
}
