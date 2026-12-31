package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientOrganBgmGuard;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端：在玩家聆听管风琴 / 钢琴演奏期间压制原版背景音乐（MUSIC）。
 * suppressTicks <= 0 表示立即解除压制。
 */
public class OrganBgmSuppressPacket {
    public final int suppressTicks;

    public OrganBgmSuppressPacket(int suppressTicks) {
        this.suppressTicks = suppressTicks;
    }

    public static void encode(OrganBgmSuppressPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.suppressTicks);
    }

    public static OrganBgmSuppressPacket decode(FriendlyByteBuf buf) {
        return new OrganBgmSuppressPacket(buf.readVarInt());
    }

    public static void handle(OrganBgmSuppressPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientOrganBgmGuard.activate(msg.suppressTicks)
        ));
        ctx.get().setPacketHandled(true);
    }
}
