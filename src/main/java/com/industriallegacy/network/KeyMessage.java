package com.industriallegacy.network;

import net.minecraft.network.FriendlyByteBuf;
//? if fabric && >=1.20.5 || neoforge {
import com.industriallegacy.compat.Ids;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}

/** The client's key bits from {@link Keys}, sent whenever they change. */
//? if fabric && >=1.20.5 || neoforge {
public record KeyMessage(int state) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<KeyMessage> TYPE = new CustomPacketPayload.Type<>(Ids.id("keys"));
    public static final StreamCodec<ByteBuf, KeyMessage> CODEC = ByteBufCodecs.VAR_INT.map(KeyMessage::new, KeyMessage::state);

    @Override
    public CustomPacketPayload.Type<KeyMessage> type() {
        return TYPE;
    }
//?} else {
/*public record KeyMessage(int state) {
*///?}

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.state);
    }

    public static KeyMessage read(FriendlyByteBuf buf) {
        return new KeyMessage(buf.readVarInt());
    }
}
