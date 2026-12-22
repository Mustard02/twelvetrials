package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.event.CrazyBirdStoryEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 -> 服务端：切换当前追踪的 RPG 任务 ID。
 */
public class TrackQuestPacket {
    public final String questId;

    public TrackQuestPacket(String questId) {
        this.questId = questId == null ? "" : questId;
    }

    public static void encode(TrackQuestPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.questId, 64);
    }

    public static TrackQuestPacket decode(FriendlyByteBuf buf) {
        return new TrackQuestPacket(buf.readUtf(64));
    }

    public static void handle(TrackQuestPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                sender.getPersistentData().putString(CrazyBirdStoryEvents.NBT_TRACKED_QUEST, msg.questId);
                CrazyBirdStoryEvents.syncQuestToPlayer(sender);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
