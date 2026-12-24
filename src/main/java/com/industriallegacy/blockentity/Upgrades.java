package com.industriallegacy.blockentity;

import com.industriallegacy.item.UpgradeItem;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** The combined effect of a machine's upgrade slots, using IC2 1.97's formulas. */
final class Upgrades {
    private static final int MAX_OVERCLOCKERS = 32;
    private static final int MAX_TRANSFORMERS = 10;
    private int overclockers;
    private int transformers;
    private int storage;

    void scan(List<ItemStack> items, int first, int count) {
        this.overclockers = 0;
        this.transformers = 0;
        this.storage = 0;
        for (int i = first; i < first + count; i++) {
            ItemStack stack = items.get(i);
            if (!(stack.getItem() instanceof UpgradeItem)) {
                continue;
            }
            int n = stack.getCount();
            switch (((UpgradeItem) stack.getItem()).type) {
                case OVERCLOCKER:
                    this.overclockers += n;
                    break;
                case TRANSFORMER:
                    this.transformers += n;
                    break;
                default:
                    this.storage += n;
                    break;
            }
        }
        this.overclockers = Math.min(this.overclockers, MAX_OVERCLOCKERS);
        this.transformers = Math.min(this.transformers, MAX_TRANSFORMERS);
    }

    int operationLength(int length) {
        return Math.max(1, (int) Math.round(length * Math.pow(UpgradeItem.OVERCLOCK_TIME, this.overclockers)));
    }

    int energyPerTick(int energyPerTick) {
        return (int) Math.min(energyPerTick * Math.pow(UpgradeItem.OVERCLOCK_POWER, this.overclockers), Integer.MAX_VALUE);
    }

    int tier(int tier) {
        return tier + this.transformers;
    }

    /** The base buffer plus storage upgrades plus one packet of the input tier, less 1 EU. */
    double storage(int base, double packet) {
        return base + (double) UpgradeItem.STORAGE * this.storage + packet - 1.0;
    }
}
