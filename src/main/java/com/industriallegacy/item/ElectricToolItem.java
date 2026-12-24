package com.industriallegacy.item;

import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.ItemEnergy;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
//? if >=1.21.11 {
/*import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
*///?}

/** A tool that runs on EU instead of durability. It never gives energy to machines. */
public class ElectricToolItem extends Item implements ElectricItem {
    protected final double maxCharge;
    protected final double transferLimit;
    protected final int tier;
    /** EU per block or use. */
    protected final double cost;

    public ElectricToolItem(Properties properties, double maxCharge, double transferLimit, int tier, double cost) {
        super(properties.stacksTo(1));
        this.maxCharge = maxCharge;
        this.transferLimit = transferLimit;
        this.tier = tier;
        this.cost = cost;
    }

    @Override
    public double maxCharge(ItemStack stack) {
        return this.maxCharge;
    }

    @Override
    public double transferLimit(ItemStack stack) {
        return this.transferLimit;
    }

    @Override
    public int tier(ItemStack stack) {
        return this.tier;
    }

    /** Whether {@code stack} holds {@code amount} EU. Creative players always have enough. */
    public static boolean canUse(ItemStack stack, double amount, LivingEntity user) {
        if (user instanceof Player && ((Player) user).getAbilities().instabuild) {
            return true;
        }
        return ItemEnergy.discharge(stack, amount, Integer.MAX_VALUE, true, false, true) >= amount;
    }

    /** Takes {@code amount} EU if it is all there, and says whether it was. */
    public static boolean use(ItemStack stack, double amount, LivingEntity user) {
        if (!canUse(stack, amount, user)) {
            return false;
        }
        if (!(user instanceof Player && ((Player) user).getAbilities().instabuild)) {
            ItemEnergy.discharge(stack, amount, Integer.MAX_VALUE, true, false, false);
        }
        return true;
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
        return barWidth(stack, this.maxCharge);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3FA9F5;
    }

    /** Tooltip lines under the charge. */
    protected void addLines(ItemStack stack, java.util.function.Consumer<Component> lines) {
    }

    public static int barWidth(ItemStack stack, double max) {
        return (int) Math.round(13.0 * Math.min(1.0, ItemEnergy.get(stack) / max));
    }

    @Override
    //? if <1.20.5 {
    /*public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(BatteryItem.chargeText(stack, this.maxCharge));
        this.addLines(stack, lines::add);
    }
    *///?} else if <1.21.11 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(BatteryItem.chargeText(stack, this.maxCharge));
        this.addLines(stack, lines::add);
    }
    //?} else {
    /*public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(BatteryItem.chargeText(stack, this.maxCharge));
        this.addLines(stack, lines);
    }
    *///?}
}
