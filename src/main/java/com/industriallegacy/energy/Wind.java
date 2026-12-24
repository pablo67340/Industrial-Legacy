package com.industriallegacy.energy;

import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * IC2 1.97's one global wind strength: starts at 10 to 19 and takes a random step every 128
 * overworld ticks, leaning back towards 10 to 20. Steps are caught up when a wind mill asks.
 */
public final class Wind {
    private static final int STEP = 128;
    private static final int MAX_CATCH_UP = 1000;
    private static final Random RANDOM = new Random();
    private static int strength = -1;
    private static long lastStep;

    private Wind() {
    }

    public static synchronized int strength(Level level) {
        long step = overworldTime(level) / STEP;
        if (strength < 0 || step < lastStep) {
            if (strength < 0) {
                strength = 10 + RANDOM.nextInt(10);
            }
            lastStep = step;
        }
        for (long i = Math.min(step - lastStep, MAX_CATCH_UP); i > 0; i--) {
            walk();
        }
        lastStep = step;
        return strength;
    }

    private static void walk() {
        int up = 10;
        int down = 10;
        if (strength > 20) {
            up -= strength - 20;
        }
        if (strength < 10) {
            down -= 10 - strength;
        }
        if (RANDOM.nextInt(100) <= up) {
            strength++;
        } else if (RANDOM.nextInt(100) <= down) {
            strength--;
        }
    }

    private static long overworldTime(Level level) {
        return level instanceof ServerLevel ? ((ServerLevel) level).getServer().overworld().getGameTime() : level.getGameTime();
    }
}
