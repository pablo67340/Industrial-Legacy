package com.industriallegacy.compat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
//? if <1.21 {
/*import net.minecraft.world.SimpleContainer;
*///?} else {
import net.minecraft.world.item.crafting.SingleRecipeInput;
//?}

/** Furnace recipe lookups, whose input, holder and result calls changed with nearly every version. */
public final class Smelting {
    public record Result(ItemStack output, float experience) {
    }

    private Smelting() {
    }

    /** The smelting result for one of {@code input}, or null. */
    public static Result find(Level level, ItemStack input) {
        if (!(level instanceof ServerLevel server) || input.isEmpty()) {
            return null;
        }
        ItemStack one = input.copy();
        one.setCount(1);
        //? if <1.20 {
        /*SimpleContainer in = new SimpleContainer(one);
        return server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, server)
                .map(r -> new Result(r.assemble(in), r.getExperience())).orElse(null);
        *///?} else if <1.20.6 {
        /*SimpleContainer in = new SimpleContainer(one);
        return server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, server)
                .map(r -> new Result(r.assemble(in, server.registryAccess()), r.getExperience())).orElse(null);
        *///?} else if <1.21 {
        /*SimpleContainer in = new SimpleContainer(one);
        return server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, server)
                .map(r -> new Result(r.value().assemble(in, server.registryAccess()), r.value().getExperience())).orElse(null);
        *///?} else if <1.21.2 {
        SingleRecipeInput in = new SingleRecipeInput(one);
        return server.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, server)
                .map(r -> new Result(r.value().assemble(in, server.registryAccess()), r.value().getExperience())).orElse(null);
        //?} else if <26.1 {
        /*SingleRecipeInput in = new SingleRecipeInput(one);
        return server.recipeAccess().getRecipeFor(RecipeType.SMELTING, in, server)
                .map(r -> new Result(r.value().assemble(in, server.registryAccess()), r.value().experience())).orElse(null);
        *///?} else {
        /*SingleRecipeInput in = new SingleRecipeInput(one);
        return server.recipeAccess().getRecipeFor(RecipeType.SMELTING, in, server)
                .map(r -> new Result(r.value().assemble(in), r.value().experience())).orElse(null);
        *///?}
    }

    /** Whether all of {@code add} fits on top of {@code into}. */
    public static boolean fits(ItemStack into, ItemStack add) {
        if (add.isEmpty() || into.isEmpty()) {
            return true;
        }
        //? if <1.20.5 {
        /*boolean same = ItemStack.isSameItemSameTags(into, add);
        *///?} else {
        boolean same = ItemStack.isSameItemSameComponents(into, add);
        //?}
        return same && into.getCount() + add.getCount() <= into.getMaxStackSize();
    }
}
