package com.industriallegacy.compat;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//?}

/** Food values, which moved to item components in 1.20.5, and canned food, eaten through consumables from 1.21.2. */
public final class Foods {
    private Foods() {
    }

    /** Hunger points eating {@code stack} restores, or 0 if it is not food. */
    public static int nutrition(ItemStack stack) {
        //? if <1.20.5 {
        /*FoodProperties food = stack.getItem().getFoodProperties();
        return food == null ? 0 : food.getNutrition();
        *///?} else {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food == null ? 0 : food.nutrition();
        //?}
    }

    /** IC2's filled tin can: 2 hunger and 0.95 saturation, eaten quickly. */
    public static Item.Properties cannedFood(Item.Properties props) {
        //? if <1.20.5 {
        /*return props.food(new FoodProperties.Builder().nutrition(2).saturationMod(0.95F).fast().build());
        *///?} else if <1.21.2 {
        return props.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.95F).fast().build());
        //?} else {
        /*return props.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.95F).build(),
                net.minecraft.world.item.component.Consumables.defaultFood().consumeSeconds(0.8F).build());
        *///?}
    }
}
