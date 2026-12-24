package com.industriallegacy.item;

import java.text.DecimalFormat;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if <1.20.5 {
/*import net.minecraft.world.level.Level;
*///?}
//? if >=1.21.11 {
/*import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
*///?}

/** Machine upgrades, as in IC2 1.97: overclocker, transformer and energy storage. */
public class UpgradeItem extends Item {
    public enum Type { OVERCLOCKER, TRANSFORMER, ENERGY_STORAGE }

    public static final double OVERCLOCK_TIME = 0.7;
    public static final double OVERCLOCK_POWER = 1.6;
    public static final int STORAGE = 10000;
    private static final DecimalFormat PERCENT = new DecimalFormat("0.##");

    public final Type type;

    public UpgradeItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    private void describe(ItemStack stack, java.util.function.Consumer<Component> lines) {
        int n = stack.getCount();
        switch (this.type) {
            case OVERCLOCKER:
                lines.accept(gray(Component.translatable("tooltip.industriallegacy.upgrade.overclocker.time",
                        PERCENT.format(100.0 * Math.pow(OVERCLOCK_TIME, n)))));
                lines.accept(gray(Component.translatable("tooltip.industriallegacy.upgrade.overclocker.power",
                        PERCENT.format(100.0 * Math.pow(OVERCLOCK_POWER, n)))));
                break;
            case TRANSFORMER:
                lines.accept(gray(Component.translatable("tooltip.industriallegacy.upgrade.transformer", n)));
                break;
            default:
                lines.accept(gray(Component.translatable("tooltip.industriallegacy.upgrade.storage", STORAGE * n)));
                break;
        }
    }

    private static Component gray(Component text) {
        return text.copy().withStyle(ChatFormatting.GRAY);
    }

    @Override
    //? if <1.20.5 {
    /*public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        this.describe(stack, lines::add);
    }
    *///?} else if <1.21.11 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        this.describe(stack, lines::add);
    }
    //?} else {
    /*public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        this.describe(stack, lines);
    }
    *///?}
}
