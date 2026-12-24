package com.industriallegacy.network;

//? if fabric && <1.20.5 {
/*import com.industriallegacy.compat.Ids;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;
*///?} else if fabric {
/*import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
*///?} else if forge && <1.20.5 {
/*import com.industriallegacy.compat.Ids;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
*///?} else if forge {
/*import com.industriallegacy.compat.Ids;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;
*///?} else {
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
//?}

/** Server side of our one channel. The client sends from {@code client.KeyInput}. */
public final class Network {
    //? if fabric && <1.20.5 {
    /*public static final ResourceLocation KEYS = Ids.id("keys");
    *///?} else if forge && <1.20.5 {
    /*private static final String VERSION = "1";
    public static SimpleChannel channel;
    *///?} else if forge {
    /*public static SimpleChannel channel;
    *///?}

    private Network() {
    }

    //? if fabric && <1.20.5 {
    /*public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(KEYS, (server, player, handler, buf, sender) -> Keys.receive(player, buf.readVarInt()));
    }
    *///?} else if fabric && <26.1 {
    /*public static void init() {
        PayloadTypeRegistry.playC2S().register(KeyMessage.TYPE, KeyMessage.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(KeyMessage.TYPE, (message, context) -> Keys.receive(context.player(), message.state()));
    }
    *///?} else if fabric {
    /*public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(KeyMessage.TYPE, KeyMessage.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(KeyMessage.TYPE, (message, context) -> Keys.receive(context.player(), message.state()));
    }
    *///?} else if forge && <1.20.5 {
    /*public static void init() {
        channel = NetworkRegistry.newSimpleChannel(Ids.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);
        channel.registerMessage(0, KeyMessage.class, KeyMessage::write, KeyMessage::read, (message, supplier) -> {
            NetworkEvent.Context context = supplier.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                Keys.receive(player, message.state());
            }
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    *///?} else if forge {
    /*public static void init() {
        channel = ChannelBuilder.named(Ids.id("main")).networkProtocolVersion(1).simpleChannel()
                .messageBuilder(KeyMessage.class)
                .encoder(KeyMessage::write)
                .decoder(KeyMessage::read)
                .consumerMainThread((message, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        Keys.receive(player, message.state());
                    }
                })
                .add();
    }
    *///?} else {
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(KeyMessage.TYPE, KeyMessage.CODEC, (message, context) -> Keys.receive(context.player(), message.state()));
    }
    //?}
}
