package dev.arcana.wands.network;

import dev.arcana.wands.client.ClientMagicState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMagicDataPacket {
    private final int mana;
    private final int maxMana;
    private final int flightTicks;

    public SyncMagicDataPacket(int mana, int maxMana, int flightTicks) {
        this.mana = mana;
        this.maxMana = maxMana;
        this.flightTicks = flightTicks;
    }

    public static void encode(SyncMagicDataPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.mana);
        buf.writeVarInt(msg.maxMana);
        buf.writeVarInt(msg.flightTicks);
    }

    public static SyncMagicDataPacket decode(FriendlyByteBuf buf) {
        return new SyncMagicDataPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SyncMagicDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientMagicState.mana = msg.mana;
            ClientMagicState.maxMana = Math.max(1, msg.maxMana);
            ClientMagicState.flightTicks = msg.flightTicks;
        });
        ctx.get().setPacketHandled(true);
    }
}
