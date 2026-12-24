package com.industriallegacy.registry;

import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.content.Materials;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

public final class ModContent {
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<String, Block>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<String, Item>();

    public static final CreativeTabs TAB = new CreativeTabs(IndustrialLegacy.MOD_ID) {
        @Override
        public Item getTabIconItem() {
            return ITEMS.get("tin_ingot");
        }
    };

    private ModContent() {
    }

    public static void register() {
        for (Materials.Ore ore : Materials.ORES) {
            block(ore.ore(), new SimpleBlock(Material.rock, Block.soundTypeStone, 3.0F, 5.0F), ore.needsIronTool);
        }
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            block(storage.block(), new SimpleBlock(Material.iron, Block.soundTypeMetal, 5.0F, 10.0F), storage.needsIronTool);
        }
        for (String ingot : Materials.INGOTS) {
            Item item = new Item().setUnlocalizedName(IndustrialLegacy.MOD_ID + "." + ingot)
                    .setTextureName(IndustrialLegacy.MOD_ID + ":" + ingot).setCreativeTab(TAB);
            GameRegistry.registerItem(item, ingot);
            ITEMS.put(ingot, item);
        }
        for (Materials.Ore ore : Materials.ORES) {
            OreDictionary.registerOre("ore" + capitalize(ore.metal), BLOCKS.get(ore.ore()));
        }
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            OreDictionary.registerOre("block" + capitalize(storage.metal), BLOCKS.get(storage.block()));
        }
        for (String ingot : Materials.INGOTS) {
            if (!"mixed_metal_ingot".equals(ingot)) {
                OreDictionary.registerOre("ingot" + camel(metalOf(ingot)), ITEMS.get(ingot));
            }
        }
    }

    public static void registerRecipes() {
        for (Materials.Ore ore : Materials.ORES) {
            GameRegistry.addSmelting(BLOCKS.get(ore.ore()), new ItemStack(ITEMS.get(ore.ingot)), 0.5F);
        }
        GameRegistry.addSmelting(Items.iron_ingot, new ItemStack(ITEMS.get("refined_iron_ingot")), 0.0F);
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            Block block = BLOCKS.get(storage.block());
            GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(block), "###", "###", "###", '#', "ingot" + capitalize(storage.metal)));
            GameRegistry.addShapelessRecipe(new ItemStack(ITEMS.get(storage.metal + "_ingot"), 9), block);
        }
    }

    private static void block(String name, Block block, boolean needsIron) {
        block.setBlockName(IndustrialLegacy.MOD_ID + "." + name);
        block.setBlockTextureName(IndustrialLegacy.MOD_ID + ":" + name);
        block.setCreativeTab(TAB);
        block.setHarvestLevel("pickaxe", needsIron ? 2 : 1);
        GameRegistry.registerBlock(block, name);
        BLOCKS.put(name, block);
        ITEMS.put(name, Item.getItemFromBlock(block));
    }

    /** refined_iron to RefinedIron, as in ingotRefinedIron. */
    private static String camel(String s) {
        StringBuilder out = new StringBuilder();
        for (String part : s.split("_")) {
            out.append(capitalize(part));
        }
        return out.toString();
    }

    private static String metalOf(String ingot) {
        return ingot.substring(0, ingot.length() - "_ingot".length());
    }

    private static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static final class SimpleBlock extends Block {
        SimpleBlock(Material material, SoundType sound, float hardness, float resistance) {
            super(material);
            setStepSound(sound);
            setHardness(hardness);
            setResistance(resistance);
        }
    }
}
