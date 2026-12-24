package com.industriallegacy.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** IC2's extra keys. The server reads what each client last sent; the client reads its own. */
public final class Keys {
    public static final int ALT = 1;
    public static final int BOOST = 2;
    public static final int MODE_SWITCH = 4;
    public static final int FORWARD = 8;
    public static final int JUMP = 16;
    private static final int ALL = ALT | BOOST | MODE_SWITCH | FORWARD | JUMP;

    private static final Map<UUID, Integer> SERVER = new ConcurrentHashMap<>();
    private static volatile int client;

    private Keys() {
    }

    public static boolean isAltKeyDown(Player player) {
        return down(player, ALT);
    }

    public static boolean isBoostKeyDown(Player player) {
        return down(player, BOOST);
    }

    public static boolean isModeSwitchKeyDown(Player player) {
        return down(player, MODE_SWITCH);
    }

    public static boolean isForwardKeyDown(Player player) {
        return down(player, FORWARD);
    }

    public static boolean isJumpKeyDown(Player player) {
        return down(player, JUMP);
    }

    private static boolean down(Player player, int key) {
        int state = player instanceof ServerPlayer ? SERVER.getOrDefault(player.getUUID(), 0) : client;
        return (state & key) != 0;
    }

    public static void receive(Player player, int state) {
        SERVER.put(player.getUUID(), state & ALL);
    }

    public static void setClient(int state) {
        client = state;
    }
}
