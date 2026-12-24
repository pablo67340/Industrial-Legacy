package com.industriallegacy.compat;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
//? if >=1.21.2 {
/*import net.minecraft.core.registries.Registries;
*///?}
//? if <1.20 {
/*import com.industriallegacy.registry.ModTabs;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
*///?} else {
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
//?}

/** Block and item properties, which gained registry ids in 1.21.2 and lost materials in 1.20. */
public final class Props {
    public enum Look {
        STONE, DEEPSLATE, METAL, MACHINE, CABLE, INSULATED_CABLE, GLASS_CABLE,
        LOG, WOOD, LEAVES, SAPLING, WOOD_BUTTON, WOOD_DOOR,
        GLASS, METAL_DOOR, SCAFFOLD, IRON_SCAFFOLD, RUBBER, LUMINATOR
    }

    private Props() {
    }

    public static BlockBehaviour.Properties block(String name, Look look) {
        //? if <1.20 {
        /*BlockBehaviour.Properties props = switch (look) {
            case STONE -> BlockBehaviour.Properties.of(Material.STONE, MaterialColor.STONE);
            case DEEPSLATE -> BlockBehaviour.Properties.of(Material.STONE, MaterialColor.DEEPSLATE);
            case METAL -> BlockBehaviour.Properties.of(Material.METAL, MaterialColor.METAL);
            case MACHINE -> BlockBehaviour.Properties.of(Material.METAL, MaterialColor.COLOR_LIGHT_GRAY);
            case CABLE, INSULATED_CABLE, GLASS_CABLE -> BlockBehaviour.Properties.of(Material.METAL, MaterialColor.NONE);
            case LOG -> BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.PODZOL);
            case WOOD, WOOD_DOOR -> BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.WOOD);
            case LEAVES -> BlockBehaviour.Properties.of(Material.LEAVES);
            case SAPLING -> BlockBehaviour.Properties.of(Material.PLANT);
            case WOOD_BUTTON -> BlockBehaviour.Properties.of(Material.DECORATION);
            case GLASS, LUMINATOR -> BlockBehaviour.Properties.of(Material.GLASS);
            case METAL_DOOR, IRON_SCAFFOLD -> BlockBehaviour.Properties.of(Material.METAL, MaterialColor.METAL);
            case SCAFFOLD -> BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.WOOD);
            case RUBBER -> BlockBehaviour.Properties.of(Material.WOOL, MaterialColor.COLOR_BLACK);
        };
        *///?} else {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of().mapColor(switch (look) {
            case STONE -> MapColor.STONE;
            case DEEPSLATE -> MapColor.DEEPSLATE;
            case METAL -> MapColor.METAL;
            case MACHINE -> MapColor.COLOR_LIGHT_GRAY;
            case CABLE, INSULATED_CABLE, GLASS_CABLE -> MapColor.NONE;
            case LOG -> MapColor.PODZOL;
            case WOOD, WOOD_BUTTON, WOOD_DOOR, SCAFFOLD -> MapColor.WOOD;
            case LEAVES, SAPLING -> MapColor.PLANT;
            case GLASS, LUMINATOR -> MapColor.NONE;
            case METAL_DOOR, IRON_SCAFFOLD -> MapColor.METAL;
            case RUBBER -> MapColor.COLOR_BLACK;
        });
        switch (look) {
            case LOG, WOOD, WOOD_DOOR, SCAFFOLD -> props = props.ignitedByLava();
            case METAL_DOOR -> props = props.pushReaction(PushReaction.DESTROY);
            case LEAVES -> props = props.ignitedByLava().pushReaction(PushReaction.DESTROY);
            case SAPLING, WOOD_BUTTON -> props = props.pushReaction(PushReaction.DESTROY);
            default -> {
            }
        }
        //?}
        //? if >=1.21.2 {
        /*props = props.setId(Ids.key(Registries.BLOCK, name));
        *///?}
        return switch (look) {
            case STONE -> props;
            case DEEPSLATE -> props.sound(SoundType.DEEPSLATE);
            case METAL, MACHINE -> props.sound(SoundType.METAL);
            case CABLE -> props.sound(SoundType.METAL).noOcclusion();
            case INSULATED_CABLE -> props.sound(SoundType.WOOL).noOcclusion();
            case GLASS_CABLE -> props.sound(SoundType.GLASS).noOcclusion();
            case LOG, WOOD -> props.sound(SoundType.WOOD).strength(2.0F);
            case WOOD_DOOR -> props.sound(SoundType.WOOD).strength(3.0F).noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false);
            case LEAVES -> props.sound(SoundType.GRASS).strength(0.2F).randomTicks().noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false);
            case SAPLING -> noCollision(props).sound(SoundType.GRASS).randomTicks().instabreak();
            case WOOD_BUTTON -> noCollision(props).sound(SoundType.WOOD).strength(0.5F);
            case GLASS -> props.sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false);
            case METAL_DOOR -> props.sound(SoundType.METAL).noOcclusion();
            case SCAFFOLD -> props.sound(SoundType.WOOD).noOcclusion();
            case IRON_SCAFFOLD -> props.sound(SoundType.METAL).noOcclusion();
            case RUBBER -> props.sound(SoundType.WOOL).noOcclusion();
            case LUMINATOR -> props.sound(SoundType.GLASS).noOcclusion();
        };
    }

    private static BlockBehaviour.Properties noCollision(BlockBehaviour.Properties props) {
        //? if >=1.21.11 {
        /*return props.noCollision();
        *///?} else {
        return props.noCollission();
        //?}
    }

    public static Item.Properties item(String name) {
        Item.Properties props = new Item.Properties();
        //? if >=1.21.2 {
        /*props = props.setId(Ids.key(Registries.ITEM, name));
        *///?}
        //? if <1.20 {
        /*props = props.tab(ModTabs.TAB);
        *///?}
        return props;
    }

    /** Properties for a block's item, which takes its name from the block. */
    public static Item.Properties blockItem(String name) {
        //? if >=1.21.2 {
        /*return item(name).useBlockDescriptionPrefix();
        *///?} else {
        return item(name);
        //?}
    }
}
