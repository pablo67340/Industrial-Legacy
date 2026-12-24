package com.industriallegacy.item;

import com.industriallegacy.config.ILConfig;
import net.minecraft.world.item.Item;
//? if forgelike {
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
//?}

/** Scrap and scrap boxes, which burn in furnaces and generators unless allowBurningScrap is off. */
public class FuelItem extends Item {
    public final int burnTime;

    public FuelItem(Properties properties, int burnTime) {
        super(properties);
        this.burnTime = burnTime;
    }

    public int burnTime() {
        return ILConfig.misc.allowBurningScrap.get() ? this.burnTime : 0;
    }

    //? if forge || neoforge && <1.21.2 {
    @Override
    public int getBurnTime(ItemStack stack, RecipeType<?> type) {
        return this.burnTime();
    }
    //?} else if neoforge {
    /*@Override
    public int getBurnTime(ItemStack stack, RecipeType<?> type, net.minecraft.world.level.block.entity.FuelValues fuels) {
        return this.burnTime();
    }
    *///?}
}
