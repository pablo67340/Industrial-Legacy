package com.industriallegacy.energy;

import com.industriallegacy.compat.ItemData;
import com.industriallegacy.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Charging and draining electric items, following IC2's electric item manager. */
public final class ItemEnergy {
    public static final String CHARGE = "charge";

    private ItemEnergy() {
    }

    public static double get(ItemStack stack) {
        return ItemData.getDouble(stack, CHARGE);
    }

    public static void set(ItemStack stack, double charge) {
        ItemData.setDouble(stack, CHARGE, charge);
    }

    public static ItemStack full(ItemStack stack) {
        if (stack.getItem() instanceof ElectricItem) {
            set(stack, ((ElectricItem) stack.getItem()).maxCharge(stack));
        }
        return stack;
    }

    /** Adds up to {@code amount} EU and returns what was added. Items above {@code tier} take nothing. */
    public static double charge(ItemStack stack, double amount, int tier, boolean ignoreLimit, boolean simulate) {
        if (!(stack.getItem() instanceof ElectricItem) || stack.getCount() != 1 || amount <= 0.0) {
            return 0.0;
        }
        ElectricItem item = (ElectricItem) stack.getItem();
        if (item.tier(stack) > tier) {
            return 0.0;
        }
        if (!ignoreLimit) {
            amount = Math.min(amount, item.transferLimit(stack));
        }
        double charge = get(stack);
        amount = Math.min(amount, item.maxCharge(stack) - charge);
        if (amount <= 0.0) {
            return 0.0;
        }
        if (!simulate) {
            set(stack, charge + amount);
        }
        return amount;
    }

    /**
     * Takes up to {@code amount} EU and returns what was taken. {@code externally} means a machine
     * or battery is pulling, which only items that provide energy allow.
     */
    public static double discharge(ItemStack stack, double amount, int tier, boolean ignoreLimit, boolean externally, boolean simulate) {
        if (!(stack.getItem() instanceof ElectricItem) || stack.getCount() != 1 || amount <= 0.0) {
            return 0.0;
        }
        ElectricItem item = (ElectricItem) stack.getItem();
        if (item.tier(stack) > tier || (externally && !item.canProvideEnergy(stack))) {
            return 0.0;
        }
        if (!ignoreLimit) {
            amount = Math.min(amount, item.transferLimit(stack));
        }
        double charge = get(stack);
        amount = Math.min(amount, charge);
        if (amount <= 0.0) {
            return 0.0;
        }
        if (!simulate) {
            set(stack, charge - amount);
        }
        return amount;
    }

    /** EU a storage block's discharge slot gets by using up one redstone or single-use battery. */
    public static double burnValue(ItemStack stack) {
        if (stack.is(Items.REDSTONE)) {
            return 500.0;
        }
        return stack.is(ModItems.get("single_use_battery")) ? 1000.0 : 0.0;
    }

    /**
     * What a discharge slot gives towards {@code space} EU: charge from a battery, or one plain
     * item burnt whole. Machines ({@code machineBuffer} above 0) take it even if it overfills,
     * and get their whole buffer from redstone; storage blocks only burn what fits.
     */
    public static double dischargeSlot(ItemStack stack, double space, int tier, double machineBuffer) {
        if (stack.isEmpty() || space <= 0.0) {
            return 0.0;
        }
        double taken = discharge(stack, space, tier, false, true, false);
        if (taken > 0.0) {
            return taken;
        }
        double value = burnValue(stack);
        if (machineBuffer > 0.0 && stack.is(Items.REDSTONE)) {
            value = machineBuffer;
        }
        if (value <= 0.0 || machineBuffer <= 0.0 && value > space) {
            return 0.0;
        }
        stack.shrink(1);
        return value;
    }
}
