package com.industriallegacy.item;

import com.industriallegacy.energy.ElectricItem;
import com.industriallegacy.energy.ItemEnergy;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
//? if <1.21.2 {
import net.minecraft.world.InteractionResultHolder;
//?} else {
/*import net.minecraft.world.InteractionResult;
*///?}
//? if >=1.21.11 {
/*import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
*///?}

/** RE batteries and energy crystals. Right-clicking one charges the tools on the hotbar. */
public class BatteryItem extends Item implements ElectricItem {
    private final double maxCharge;
    private final double transferLimit;
    private final int tier;

    public BatteryItem(Properties properties, double maxCharge, double transferLimit, int tier) {
        super(properties);
        this.maxCharge = maxCharge;
        this.transferLimit = transferLimit;
        this.tier = tier;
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

    @Override
    public boolean canProvideEnergy(ItemStack stack) {
        return true;
    }

    /** Charges every hotbar item that cannot give energy itself, from {@code battery}. */
    protected void chargeHotbar(Player player, ItemStack battery) {
        for (int i = 0; i < 9; i++) {
            ItemStack target = player.getInventory().getItem(i);
            if (target == battery || !(target.getItem() instanceof ElectricItem)
                    || ((ElectricItem) target.getItem()).canProvideEnergy(target)) {
                continue;
            }
            double room = ItemEnergy.charge(target, this.transferLimit * 2.0, this.tier, true, true);
            double taken = ItemEnergy.discharge(battery, room, Integer.MAX_VALUE, true, true, false);
            if (taken > 0.0) {
                ItemEnergy.charge(target, taken, this.tier, true, false);
            }
        }
    }

    @Override
    //? if <1.21.2 {
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && stack.getCount() == 1) {
            this.chargeHotbar(player, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    //?} else {
    /*public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && stack.getCount() == 1) {
            this.chargeHotbar(player, stack);
        }
        return InteractionResult.SUCCESS;
    }
    *///?}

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
        return (int) Math.round(13.0 * Math.min(1.0, ItemEnergy.get(stack) / this.maxCharge));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3FA9F5;
    }

    public static Component chargeText(ItemStack stack, double max) {
        return Component.literal(String.format("%,d/%,d EU", (long) ItemEnergy.get(stack), (long) max))
                .withStyle(net.minecraft.ChatFormatting.GRAY);
    }

    @Override
    //? if <1.20.5 {
    /*public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(chargeText(stack, this.maxCharge));
    }
    *///?} else if <1.21.11 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(chargeText(stack, this.maxCharge));
    }
    //?} else {
    /*public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(chargeText(stack, this.maxCharge));
    }
    *///?}
}
