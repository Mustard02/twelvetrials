package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientQuestData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端同步疯狂大鸟试炼任务进度与双结局记录。
 */
public class QuestSyncPacket {
    public final int birdStage;
    public final boolean inspectedPot;
    public final int birdEnding;        // 0=未结局, 1=结局一(救下大鸟), 2=结局二(村民晚宴)
    public final boolean ending1Unlocked;
    public final boolean ending2Unlocked;

    public QuestSyncPacket(int birdStage, boolean inspectedPot, int birdEnding,
                           boolean ending1Unlocked, boolean ending2Unlocked) {
        this.birdStage = birdStage;
        this.inspectedPot = inspectedPot;
        this.birdEnding = birdEnding;
        this.ending1Unlocked = ending1Unlocked;
        this.ending2Unlocked = ending2Unlocked;
    }

    public static void encode(QuestSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.birdStage);
        buf.writeBoolean(msg.inspectedPot);
        buf.writeVarInt(msg.birdEnding);
        buf.writeBoolean(msg.ending1Unlocked);
        buf.writeBoolean(msg.ending2Unlocked);
    }

    public static QuestSyncPacket decode(FriendlyByteBuf buf) {
        return new QuestSyncPacket(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(QuestSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientQuestData.update(msg.birdStage, msg.inspectedPot, msg.birdEnding,
                        msg.ending1Unlocked, msg.ending2Unlocked)
        ));
        ctx.get().setPacketHandled(true);
    }
}
