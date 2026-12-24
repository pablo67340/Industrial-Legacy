package com.industriallegacy.registry;

import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.content.Materials;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

@Mod.EventBusSubscriber(modid = IndustrialLegacy.MOD_ID)
public final class ModContent {
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    public static final CreativeTabs TAB = new CreativeTabs(IndustrialLegacy.MOD_ID) {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(ITEMS.get("tin_ingot"));
        }
    };

    private ModContent() {
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        for (Materials.Ore ore : Materials.ORES) {
            block(event, ore.ore(), new SimpleBlock(Material.ROCK, SoundType.STONE, 3.0F, 5.0F), ore.needsIronTool);
        }
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            block(event, storage.block(), new SimpleBlock(Material.IRON, SoundType.METAL, 5.0F, 10.0F), storage.needsIronTool);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Map.Entry<String, Block> entry : BLOCKS.entrySet()) {
            item(event, entry.getKey(), new ItemBlock(entry.getValue()));
        }
        for (String ingot : Materials.INGOTS) {
            item(event, ingot, new Item());
        }
        registerOres();
    }

    public static void registerSmelting() {
        for (Materials.Ore ore : Materials.ORES) {
            GameRegistry.addSmelting(BLOCKS.get(ore.ore()), new ItemStack(ITEMS.get(ore.ingot)), 0.5F);
        }
        GameRegistry.addSmelting(Items.IRON_INGOT, new ItemStack(ITEMS.get("refined_iron_ingot")), 0.0F);
    }

    private static void registerOres() {
        for (Materials.Ore ore : Materials.ORES) {
            OreDictionary.registerOre("ore" + capitalize(ore.metal), BLOCKS.get(ore.ore()));
        }
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            OreDictionary.registerOre("block" + capitalize(storage.metal), BLOCKS.get(storage.block()));
        }
        for (String ingot : Materials.INGOTS) {
            if (!"mixed_metal_ingot".equals(ingot)) {
                OreDictionary.registerOre("ingot" + camel(ingot.substring(0, ingot.length() - "_ingot".length())), ITEMS.get(ingot));
            }
        }
    }

    /** refined_iron to RefinedIron, as in ingotRefinedIron. */
    private static String camel(String s) {
        StringBuilder out = new StringBuilder();
        for (String part : s.split("_")) {
            out.append(capitalize(part));
        }
        return out.toString();
    }

    private static void block(RegistryEvent.Register<Block> event, String name, Block block, boolean needsIron) {
        block.setRegistryName(IndustrialLegacy.MOD_ID, name);
        block.setTranslationKey(IndustrialLegacy.MOD_ID + "." + name);
        block.setCreativeTab(TAB);
        block.setHarvestLevel("pickaxe", needsIron ? 2 : 1);
        event.getRegistry().register(block);
        BLOCKS.put(name, block);
    }

    private static void item(RegistryEvent.Register<Item> event, String name, Item item) {
        item.setRegistryName(IndustrialLegacy.MOD_ID, name);
        item.setTranslationKey(IndustrialLegacy.MOD_ID + "." + name);
        item.setCreativeTab(TAB);
        event.getRegistry().register(item);
        ITEMS.put(name, item);
    }

    private static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static final class SimpleBlock extends Block {
        SimpleBlock(Material material, SoundType sound, float hardness, float resistance) {
            super(material);
            setSoundType(sound);
            setHardness(hardness);
            setResistance(resistance);
        }
    }
}
