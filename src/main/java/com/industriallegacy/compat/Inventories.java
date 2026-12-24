package com.industriallegacy.compat;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Stack comparisons that changed between versions. */
public final class Inventories {
    private Inventories() {
    }

    public static boolean same(ItemStack a, ItemStack b) {
        //? if <1.20.5 {
        /*return ItemStack.isSameItemSameTags(a, b);
        *///?} else {
        return ItemStack.isSameItemSameComponents(a, b);
        //?}
    }

    /** Whether {@code result} can be added to the stack in a slot holding {@code there}. */
    public static boolean fits(ItemStack there, ItemStack result) {
        return there.isEmpty() || same(there, result) && there.getCount() + result.getCount() <= there.getMaxStackSize();
    }

    /** Merges {@code stack} into {@code container}, topping up matching stacks before empty slots; shrinks it by what went in. */
    public static void insert(Container container, ItemStack stack) {
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < container.getContainerSize() && !stack.isEmpty(); i++) {
                ItemStack there = container.getItem(i);
                if (pass == 0 ? there.isEmpty() || !same(there, stack) : !there.isEmpty()) {
                    continue;
                }
                if (!container.canPlaceItem(i, stack)) {
                    continue;
                }
                int limit = Math.min(container.getMaxStackSize(), stack.getMaxStackSize());
                int move = Math.min(stack.getCount(), limit - there.getCount());
                if (move <= 0) {
                    continue;
                }
                if (there.isEmpty()) {
                    container.setItem(i, stack.split(move));
                } else {
                    there.grow(move);
                    stack.shrink(move);
                }
                container.setChanged();
            }
        }
    }
}
