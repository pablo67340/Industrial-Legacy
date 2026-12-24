package com.industriallegacy.energy;

/** EU voltage tiers. Tier n carries packets of up to 8 * 4^n EU: 32, 128, 512, 2048, 8192 for tiers 1 to 5. */
public final class EnergyTier {
    private EnergyTier() {
    }

    public static double power(int tier) {
        return tier <= 0 ? 8.0 : 8.0 * Math.pow(4.0, tier);
    }

    public static int fromPower(double power) {
        if (power <= 0.0) {
            return 0;
        }
        return Math.max(0, (int) Math.ceil(Math.log(power / 8.0) / Math.log(4.0)));
    }
}
