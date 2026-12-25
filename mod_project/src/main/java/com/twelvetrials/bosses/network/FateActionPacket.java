package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.event.FateSystemEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 -> 服务端：双路线（堕神 / 新神）统一操作包。
 */
public class FateActionPacket {
    public static final int ACTION_DEVOUR = 1;
    public static final int ACTION_PURIFY = 2;
    public static final int ACTION_CAST_SKILL = 3;
    public static final int ACTION_CYCLE_SKILL = 4;
    public static final int ACTION_EQUIP_SKILL = 5;
    public static final int ACTION_UNLOCK_DIVINITY = 6;
    public static final int ACTION_TOGGLE_FALLEN_DUEL = 7;

    public final int actionType;
    public final int param;

    public FateActionPacket(int actionType, int param) {
        this.actionType = actionType;
        this.param = param;
    }

    public static void encode(FateActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.actionType);
        buf.writeVarInt(msg.param);
    }

    public static FateActionPacket decode(FriendlyByteBuf buf) {
        return new FateActionPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(FateActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                FateSystemEvents.handleAction(sender, msg.actionType, msg.param);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
