package com.industriallegacy.client;

import com.industriallegacy.network.KeyMessage;
import com.industriallegacy.network.Keys;
import com.industriallegacy.network.Network;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ToggleKeyMapping;
import org.lwjgl.glfw.GLFW;
//? if >=1.21.11 {
/*import com.industriallegacy.compat.Ids;
*///?}
//? if fabric && <1.20.5 {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
*///?}
//? if fabric && <26.1 {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
*///?} else if fabric {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?}
//? if fabric {
/*import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
*///?} else if neoforge {
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//?} else {
/*import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
*///?}
//? if neoforge && <1.21.11 {
import net.neoforged.neoforge.network.PacketDistributor;
//?} else if neoforge {
/*import net.neoforged.neoforge.client.network.ClientPacketDistributor;
*///?} else if forge && <1.21.11 {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
*///?}
//? if forge && >=1.20.5 {
/*import net.minecraftforge.network.PacketDistributor;
*///?}

/** IC2's Alt, Boost and Mode Switch keys, plus forward and jump, polled each tick and sent on change. */
public final class KeyInput {
    //? if <1.21.11 {
    private static final String CATEGORY = "key.categories.industriallegacy";
    //?} else if neoforge {
    /*private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Ids.id("keys"));
    *///?} else {
    /*private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Ids.id("keys"));
    *///?}
    public static final KeyMapping ALT = key("alt", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping BOOST = key("boost", GLFW.GLFW_KEY_LEFT_CONTROL);
    public static final KeyMapping MODE_SWITCH = key("mode_switch", GLFW.GLFW_KEY_M);
    private static final KeyMapping[] ALL = {ALT, BOOST, MODE_SWITCH};

    private static int sent = -1;
    private static Object sentTo;

    private KeyInput() {
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.industriallegacy." + name, code, CATEGORY);
    }

    //? if fabric {
    /*public static void init() {
        for (KeyMapping key : ALL) {
            bind(key);
        }
        ClientTickEvents.START_CLIENT_TICK.register(client -> tick());
    }
    *///?}

    //? if fabric && <26.1 {
    /*private static void bind(KeyMapping key) {
        KeyBindingHelper.registerKeyBinding(key);
    }
    *///?} else if fabric {
    /*private static void bind(KeyMapping key) {
        KeyMappingHelper.registerKeyMapping(key);
    }
    *///?}

    //? if neoforge && >=1.21.11 {
    /*public static void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        for (KeyMapping key : ALL) {
            event.register(key);
        }
    }
    *///?} else if forgelike {
    public static void register(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : ALL) {
            event.register(key);
        }
    }
    //?}

    //? if neoforge {
    public static void onTick(ClientTickEvent.Pre event) {
        tick();
    }
    //?} else if forge && <1.20.5 {
    /*public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            tick();
        }
    }
    *///?} else if forge {
    /*public static void onTick(TickEvent.ClientTickEvent.Pre event) {
        tick();
    }
    *///?}

    //? if forge && <1.21.11 {
    /*public static void attach(IEventBus modBus) {
        modBus.addListener(KeyInput::register);
        MinecraftForge.EVENT_BUS.addListener(KeyInput::onTick);
    }
    *///?} else if forge {
    /*public static void attach() {
        RegisterKeyMappingsEvent.BUS.addListener(KeyInput::register);
        TickEvent.ClientTickEvent.Pre.BUS.addListener(KeyInput::onTick);
    }
    *///?}

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            sent = -1;
            sentTo = null;
            Keys.setClient(0);
            return;
        }
        int state = (down(ALT) ? Keys.ALT : 0)
                | (down(BOOST) ? Keys.BOOST : 0)
                | (down(MODE_SWITCH) ? Keys.MODE_SWITCH : 0)
                | (mc.options.keyUp.isDown() ? Keys.FORWARD : 0)
                | (mc.options.keyJump.isDown() ? Keys.JUMP : 0);
        Keys.setClient(state);
        if ((state != sent || mc.player != sentTo) && send(mc, state)) {
            sent = state;
            sentTo = mc.player;
        }
    }

    /** Vanilla gives a key to only one mapping, so Boost on Left Ctrl also counts sprint being held. */
    private static boolean down(KeyMapping key) {
        if (key.isDown()) {
            return true;
        }
        if (key.isUnbound()) {
            return false;
        }
        for (KeyMapping other : Minecraft.getInstance().options.keyMappings) {
            if (other != key && !(other instanceof ToggleKeyMapping) && other.same(key) && other.isDown()) {
                return true;
            }
        }
        return false;
    }

    /** False when the server doesn't have the mod, so we never send it a packet it can't read. */
    private static boolean send(Minecraft mc, int state) {
        //? if fabric && <1.20.5 {
        /*if (!ClientPlayNetworking.canSend(Network.KEYS)) {
            return false;
        }
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(state);
        ClientPlayNetworking.send(Network.KEYS, buf);
        *///?} else if fabric {
        /*if (!ClientPlayNetworking.canSend(KeyMessage.TYPE)) {
            return false;
        }
        ClientPlayNetworking.send(new KeyMessage(state));
        *///?} else if neoforge && <1.21.11 {
        if (mc.getConnection() == null || !mc.getConnection().hasChannel(KeyMessage.TYPE)) {
            return false;
        }
        PacketDistributor.sendToServer(new KeyMessage(state));
        //?} else if neoforge {
        /*if (mc.getConnection() == null || !mc.getConnection().hasChannel(KeyMessage.TYPE)) {
            return false;
        }
        ClientPacketDistributor.sendToServer(new KeyMessage(state));
        *///?} else if forge && <1.20.5 {
        /*if (mc.getConnection() == null || !Network.channel.isRemotePresent(mc.getConnection().getConnection())) {
            return false;
        }
        Network.channel.sendToServer(new KeyMessage(state));
        *///?} else {
        /*if (mc.getConnection() == null || !Network.channel.isRemotePresent(mc.getConnection().getConnection())) {
            return false;
        }
        Network.channel.send(new KeyMessage(state), PacketDistributor.SERVER.noArg());
        *///?}
        return true;
    }
}
