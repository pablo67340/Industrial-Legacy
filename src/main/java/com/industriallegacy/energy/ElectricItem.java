package com.industriallegacy.energy;

import net.minecraft.world.item.ItemStack;

/** An item that stores EU. */
public interface ElectricItem {
    double maxCharge(ItemStack stack);

    /** EU moved per tick, or per click for batteries. */
    double transferLimit(ItemStack stack);

    int tier(ItemStack stack);

    /** Whether machines may draw energy out of it, as batteries allow and tools do not. */
    default boolean canProvideEnergy(ItemStack stack) {
        return false;
    }
}
