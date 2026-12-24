package com.industriallegacy.item;

import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.ItemEnergy;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
//? if >=1.21.11 {
/*import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
*///?}

/** A wrench that spends 50 EU a use instead of wearing out. */
public class ElectricWrenchItem extends WrenchItem implements ElectricItem {
    private static final double MAX_CHARGE = 12000.0;
    private static final double COST = 50.0;

    public ElectricWrenchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public double maxCharge(ItemStack stack) {
        return MAX_CHARGE;
    }

    @Override
    public double transferLimit(ItemStack stack) {
        return 250.0;
    }

    @Override
    public int tier(ItemStack stack) {
        return 1;
    }

    @Override
    protected boolean ready(UseOnContext context) {
        return ElectricToolItem.canUse(context.getItemInHand(), COST, context.getPlayer());
    }

    @Override
    protected void spend(UseOnContext context) {
        ElectricToolItem.use(context.getItemInHand(), COST, context.getPlayer());
    }

    //? if <1.20 {
    /*@Override
    public void fillItemCategory(net.minecraft.world.item.CreativeModeTab tab, net.minecraft.core.NonNullList<ItemStack> items) {
        if (this.allowedIn(tab)) {
            items.add(new ItemStack(this));
            items.add(ItemEnergy.full(new ItemStack(this)));
        }
    }
    *///?}

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return ElectricToolItem.barWidth(stack, MAX_CHARGE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3FA9F5;
    }

    @Override
    //? if <1.20.5 {
    /*public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(BatteryItem.chargeText(stack, MAX_CHARGE));
    }
    *///?} else if <1.21.11 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(BatteryItem.chargeText(stack, MAX_CHARGE));
    }
    //?} else {
    /*public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(BatteryItem.chargeText(stack, MAX_CHARGE));
    }
    *///?}
}
