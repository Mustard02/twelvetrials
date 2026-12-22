package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientBubbleManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端：在指定实体头顶显示 RPG 悬浮对话气泡。
 */
public class SpeechBubblePacket {
    public final int entityId;
    public final String text;
    public final int borderRgb;
    public final int durationTicks;

    public SpeechBubblePacket(int entityId, String text, int borderRgb, int durationTicks) {
        this.entityId = entityId;
        this.text = text == null ? "" : text;
        this.borderRgb = borderRgb & 0xFFFFFF;
        this.durationTicks = Math.max(40, durationTicks);
    }

    public static void encode(SpeechBubblePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.text, 256);
        buf.writeInt(msg.borderRgb);
        buf.writeVarInt(msg.durationTicks);
    }

    public static SpeechBubblePacket decode(FriendlyByteBuf buf) {
        return new SpeechBubblePacket(
                buf.readVarInt(),
                buf.readUtf(256),
                buf.readInt(),
                buf.readVarInt()
        );
    }

    public static void handle(SpeechBubblePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientBubbleManager.show(msg.entityId, msg.text, msg.borderRgb, msg.durationTicks)
        ));
        ctx.get().setPacketHandled(true);
    }
}
