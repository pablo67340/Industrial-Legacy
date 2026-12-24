package com.industriallegacy.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

/** A treetap that runs on EU instead of wearing out. */
public class ElectricTreetapItem extends ElectricToolItem {
    public ElectricTreetapItem(Properties properties) {
        super(properties, 10000.0, 100.0, 1, 50.0);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!canUse(context.getItemInHand(), this.cost, context.getPlayer())) {
            return InteractionResult.PASS;
        }
        return TreetapItem.tap(context, c -> use(c.getItemInHand(), this.cost, c.getPlayer()));
    }
}
