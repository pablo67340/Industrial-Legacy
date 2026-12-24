package com.industriallegacy.energy;

import net.minecraft.core.Direction;

/** A block entity that takes EU from cables. */
public interface EnergySink {
    boolean acceptsEnergyFrom(Direction side);

    double demandedEnergy();

    int sinkTier();

    /** Takes up to {@code amount} EU in through {@code side} and returns what it accepted. */
    double injectEnergy(Direction side, double amount);
}
