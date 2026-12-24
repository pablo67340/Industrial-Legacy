package com.industriallegacy.item;

import com.industriallegacy.compat.ItemData;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if <1.20.5 {
/*import net.minecraft.world.level.Level;
*///?}
//? if forgelike {
import net.minecraft.world.item.crafting.RecipeType;
//?}
//? if >=1.21.11 {
/*import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
*///?}

/** A filled fuel can. It burns for twice its fuel value, up to 32767 ticks, and leaves the empty can. */
public class FuelCanItem extends Item {
    public static final String VALUE = "value";

    public FuelCanItem(Properties properties) {
        super(properties);
    }

    public static int value(ItemStack stack) {
        return Math.max(0, ItemData.getInt(stack, VALUE));
    }

    public static int burnTime(ItemStack stack) {
        return Math.min(32767, value(stack) * 2);
    }

    //? if forge || neoforge && <1.21.2 {
    @Override
    public int getBurnTime(ItemStack stack, RecipeType<?> type) {
        return burnTime(stack);
    }
    //?} else if neoforge {
    /*@Override
    public int getBurnTime(ItemStack stack, RecipeType<?> type, net.minecraft.world.level.block.entity.FuelValues fuels) {
        return burnTime(stack);
    }
    *///?}

    private static Component text(ItemStack stack) {
        return Component.translatable("tooltip.industriallegacy.fuel_can", value(stack));
    }

    @Override
    //? if <1.20.5 {
    /*public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(text(stack));
    }
    *///?} else if <1.21.11 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(text(stack));
    }
    //?} else {
    /*public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(text(stack));
    }
    *///?}
}
