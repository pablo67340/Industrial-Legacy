package com.industriallegacy.registry;

import com.industriallegacy.IndustrialLegacy;
import com.industriallegacy.content.Materials;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModContent {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, IndustrialLegacy.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, IndustrialLegacy.MOD_ID);
    public static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();

    public static final ItemGroup TAB = new ItemGroup(IndustrialLegacy.MOD_ID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ITEM_MAP.get("tin_ingot").get());
        }
    };

    private ModContent() {
    }

    public static void init() {
        for (Materials.Ore ore : Materials.ORES) {
            block(ore.ore(), AbstractBlock.Properties.of(Material.STONE).strength(3.0F, 3.0F), ore.needsIronTool);
        }
        for (Materials.StorageBlock storage : Materials.STORAGE_BLOCKS) {
            block(storage.block(), AbstractBlock.Properties.of(Material.METAL, MaterialColor.METAL)
                    .strength(5.0F, 6.0F).sound(SoundType.METAL), storage.needsIronTool);
        }
        for (String ingot : Materials.INGOTS) {
            ITEM_MAP.put(ingot, ITEMS.register(ingot, () -> new Item(new Item.Properties().tab(TAB))));
        }
    }

    private static void block(String name, AbstractBlock.Properties props, boolean needsIron) {
        AbstractBlock.Properties tooled = props.harvestTool(ToolType.PICKAXE).harvestLevel(needsIron ? 2 : 1)
                .requiresCorrectToolForDrops();
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(tooled));
        BLOCK_MAP.put(name, block);
        ITEM_MAP.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().tab(TAB))));
    }
}
