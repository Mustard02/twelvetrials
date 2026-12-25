package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientFateVisuals;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端：同步玩家的 3D 不可逆兽化 / 圣辉光环 / 堕落新王状态（联机全队互相可见）。
 */
public class PlayerVisualSyncPacket {
    public final int entityId;
    public final int devouredMask;
    public final int divinityCount;
    public final boolean fallenDuelMode;

    public PlayerVisualSyncPacket(int entityId, int devouredMask, int divinityCount, boolean fallenDuelMode) {
        this.entityId = entityId;
        this.devouredMask = devouredMask;
        this.divinityCount = divinityCount;
        this.fallenDuelMode = fallenDuelMode;
    }

    public static void encode(PlayerVisualSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.devouredMask);
        buf.writeVarInt(msg.divinityCount);
        buf.writeBoolean(msg.fallenDuelMode);
    }

    public static PlayerVisualSyncPacket decode(FriendlyByteBuf buf) {
        return new PlayerVisualSyncPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean()
        );
    }

    public static void handle(PlayerVisualSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientFateVisuals.update(msg.entityId, msg.devouredMask, msg.divinityCount, msg.fallenDuelMode)
        ));
        ctx.get().setPacketHandled(true);
    }
}
