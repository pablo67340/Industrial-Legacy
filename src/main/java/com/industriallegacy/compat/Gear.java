package com.industriallegacy.compat;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
//? if <1.21.11 {
import com.industriallegacy.registry.ModItems;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
//?}
//? if <1.20 {
/*import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
*///?} else if <1.20.5 {
/*import net.minecraft.sounds.SoundEvent;
*///?}
//? if >=1.20.5 {
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.tags.BlockTags;
//?}
//? if >=1.20.5 && <1.21.11 {
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.DiggerItem;
//?}
//? if >=1.21.11 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
*///?}

/**
 * Bronze tools and armor. As in IC2 they are iron in all but a few numbers: tools last 350 uses,
 * dig at speed 5 and enchant at 13; the armor is iron armor made of bronze.
 */
public final class Gear {
    /** Helmet, chestplate, leggings, boots. */
    public static final int HEAD = 0, CHEST = 1, LEGS = 2, FEET = 3;
    private static final int[] DEFENSE = {2, 6, 5, 2};

    private Gear() {
    }

    //? if <1.21.11 {
    private static Ingredient repair() {
        return Ingredient.of(ModItems.get("bronze_ingot"));
    }
    //?}

    // ------------------------------------------------------------------ tools

    //? if <1.20.5 {
    /*private static final Tier BRONZE = new Tier() {
        @Override
        public int getUses() {
            return 350;
        }

        @Override
        public float getSpeed() {
            return 5.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 2.0F;
        }

        @Override
        public int getLevel() {
            return 2;
        }

        @Override
        public int getEnchantmentValue() {
            return 13;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return repair();
        }
    };

    public static Item pickaxe(Item.Properties p) {
        return new PickaxeItem(BRONZE, 1, -2.8F, p);
    }

    public static Item axe(Item.Properties p) {
        return new AxeItem(BRONZE, 6.0F, -3.1F, p);
    }

    public static Item shovel(Item.Properties p) {
        return new ShovelItem(BRONZE, 1.5F, -3.0F, p);
    }

    public static Item hoe(Item.Properties p) {
        return new HoeItem(BRONZE, -2, -1.0F, p);
    }

    public static Item sword(Item.Properties p) {
        return new SwordItem(BRONZE, 3, -2.4F, p);
    }
    *///?} else if <1.21.11 {
    private static final Tier BRONZE = new Tier() {
        @Override
        public int getUses() {
            return 350;
        }

        @Override
        public float getSpeed() {
            return 5.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 2.0F;
        }

        @Override
        public net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() {
            return BlockTags.INCORRECT_FOR_IRON_TOOL;
        }

        @Override
        public int getEnchantmentValue() {
            return 13;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return repair();
        }
    };

    public static Item pickaxe(Item.Properties p) {
        return new PickaxeItem(BRONZE, p.attributes(DiggerItem.createAttributes(BRONZE, 1.0F, -2.8F)));
    }

    public static Item axe(Item.Properties p) {
        return new AxeItem(BRONZE, p.attributes(DiggerItem.createAttributes(BRONZE, 6.0F, -3.1F)));
    }

    public static Item shovel(Item.Properties p) {
        return new ShovelItem(BRONZE, p.attributes(DiggerItem.createAttributes(BRONZE, 1.5F, -3.0F)));
    }

    public static Item hoe(Item.Properties p) {
        return new HoeItem(BRONZE, p.attributes(DiggerItem.createAttributes(BRONZE, -2.0F, -1.0F)));
    }

    public static Item sword(Item.Properties p) {
        return new SwordItem(BRONZE, p.attributes(SwordItem.createAttributes(BRONZE, 3, -2.4F)));
    }
    //?} else {
    /*private static final TagKey<Item> BRONZE_INGOTS = TagKey.create(Registries.ITEM, Ids.of("c", "ingots/bronze"));
    private static final ToolMaterial BRONZE = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 350, 5.0F, 2.0F, 13, BRONZE_INGOTS);

    public static Item pickaxe(Item.Properties p) {
        return new Item(p.pickaxe(BRONZE, 1.0F, -2.8F));
    }

    public static Item axe(Item.Properties p) {
        return new AxeItem(BRONZE, 6.0F, -3.1F, p);
    }

    public static Item shovel(Item.Properties p) {
        return new ShovelItem(BRONZE, 1.5F, -3.0F, p);
    }

    public static Item hoe(Item.Properties p) {
        return new HoeItem(BRONZE, -2.0F, -1.0F, p);
    }

    public static Item sword(Item.Properties p) {
        return new Item(p.sword(BRONZE, 3.0F, -2.4F));
    }
    *///?}

    // ------------------------------------------------------------------ armor

    //? if <1.20 {
    /*private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[] DURABILITY = {11, 16, 15, 13};

    private static int index(EquipmentSlot slot) {
        return 3 - slot.getIndex();
    }

    private static final ArmorMaterial ARMOR = new ArmorMaterial() {
        @Override
        public int getDurabilityForSlot(EquipmentSlot slot) {
            return DURABILITY[index(slot)] * 15;
        }

        @Override
        public int getDefenseForSlot(EquipmentSlot slot) {
            return DEFENSE[index(slot)];
        }

        @Override
        public int getEnchantmentValue() {
            return 9;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_IRON;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return repair();
        }

        @Override
        public String getName() {
            return "industriallegacy:bronze";
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    };

    public static Item armor(Item.Properties p, int piece) {
        return new ArmorItem(ARMOR, SLOTS[piece], p);
    }
    *///?} else if <1.20.5 {
    /*private static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    private static final int[] DURABILITY = {11, 16, 15, 13};

    private static final ArmorMaterial ARMOR = new ArmorMaterial() {
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return DURABILITY[type.ordinal()] * 15;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return DEFENSE[type.ordinal()];
        }

        @Override
        public int getEnchantmentValue() {
            return 9;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_IRON;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return repair();
        }

        @Override
        public String getName() {
            return "industriallegacy:bronze";
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    };

    public static Item armor(Item.Properties p, int piece) {
        return new ArmorItem(ARMOR, TYPES[piece], p);
    }
    *///?} else if <1.21.11 {
    private static final ArmorItem.Type[] TYPES = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
    /** Only read for its values and layers, never saved or synced, so it needs no registry entry. */
    private static final Holder<ArmorMaterial> ARMOR = Holder.direct(new ArmorMaterial(defense(), 9, SoundEvents.ARMOR_EQUIP_IRON,
            Gear::repair, List.of(new ArmorMaterial.Layer(Ids.id("bronze"))), 0.0F, 0.0F));

    private static Map<ArmorItem.Type, Integer> defense() {
        Map<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        for (int i = 0; i < TYPES.length; i++) {
            map.put(TYPES[i], DEFENSE[i]);
        }
        map.put(ArmorItem.Type.BODY, 5);
        return map;
    }

    public static Item armor(Item.Properties p, int piece) {
        return new ArmorItem(ARMOR, TYPES[piece], p.durability(TYPES[piece].getDurability(15)));
    }
    //?} else {
    /*private static final ArmorType[] TYPES = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
    private static final ArmorMaterial ARMOR = new ArmorMaterial(15, defense(), 9, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F,
            BRONZE_INGOTS, ResourceKey.create(EquipmentAssets.ROOT_ID, Ids.id("bronze")));

    private static Map<ArmorType, Integer> defense() {
        Map<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        for (int i = 0; i < TYPES.length; i++) {
            map.put(TYPES[i], DEFENSE[i]);
        }
        map.put(ArmorType.BODY, 5);
        return map;
    }

    public static Item armor(Item.Properties p, int piece) {
        return new Item(p.humanoidArmor(ARMOR, TYPES[piece]));
    }
    *///?}
}
