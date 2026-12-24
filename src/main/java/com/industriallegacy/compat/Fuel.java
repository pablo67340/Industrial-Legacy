package com.industriallegacy.compat;

import com.industriallegacy.item.FuelCanItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if <1.21.2 {
import net.minecraft.world.item.crafting.RecipeType;
//?}
//? if fabric && <1.21.2 {
/*import net.fabricmc.fabric.api.registry.FuelRegistry;
*///?}
//? if forge && <1.21.2 {
/*import net.minecraftforge.common.ForgeHooks;
*///?}

/** Furnace burn time of an item, in ticks. */
public final class Fuel {
    private Fuel() {
    }

    public static int burnTime(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof FuelCanItem) {
            return FuelCanItem.burnTime(stack);
        }
        //? if >=1.21.2 {
        /*return level.fuelValues().burnDuration(stack);
        *///?} else if forge {
        /*return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        *///?} else if neoforge {
        return stack.getBurnTime(RecipeType.SMELTING);
        //?} else {
        /*Integer time = FuelRegistry.INSTANCE.get(stack.getItem());
        return time == null ? 0 : time;
        *///?}
    }
}
