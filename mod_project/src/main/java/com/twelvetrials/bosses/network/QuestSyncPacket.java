package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientQuestData;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 服务端 -> 客户端同步全量十二试炼 RPG 任务快照与提示横幅（Toast）。
 * toastType: 0=静默同步, 1=新任务接取, 2=任务进度更新, 3=任务完成
 */
public class QuestSyncPacket {
    public final QuestSnapshot snapshot;
    public final int toastType;
    public final String toastTitle;
    public final String toastSubtitle;

    public QuestSyncPacket(QuestSnapshot snapshot, int toastType, String toastTitle, String toastSubtitle) {
        this.snapshot = snapshot;
        this.toastType = toastType;
        this.toastTitle = toastTitle == null ? "" : toastTitle;
        this.toastSubtitle = toastSubtitle == null ? "" : toastSubtitle;
    }

    public static void encode(QuestSyncPacket msg, FriendlyByteBuf buf) {
        QuestSnapshot s = msg.snapshot;
        buf.writeVarInt(s.birdStage());
        buf.writeBoolean(s.inspectedPot());
        buf.writeBoolean(s.talkedLi());
        buf.writeBoolean(s.talkedZhao());
        buf.writeBoolean(s.talkedWang());
        buf.writeVarInt(s.birdEnding());
        buf.writeBoolean(s.ending1Unlocked());
        buf.writeBoolean(s.ending2Unlocked());
        buf.writeUtf(s.trackedQuestId() == null ? "" : s.trackedQuestId(), 128);
        buf.writeBoolean(s.killedIllagerKing());
        buf.writeBoolean(s.killedNetherSovereign());
        buf.writeBoolean(s.killedThunderScale());
        buf.writeVarInt(s.relicMask());
        buf.writeVarInt(s.eggsCleared());
        buf.writeVarInt(s.devouredMask());
        buf.writeVarInt(s.purifiedMask());
        buf.writeVarInt(s.pendingFateMask());
        buf.writeVarInt(s.beastLoad());
        buf.writeVarInt(s.equippedBossBit());
        buf.writeVarInt(s.divinityTreeMask());
        buf.writeBoolean(s.fallenDuelMode());
        buf.writeVarInt(s.mainStoryStage());
        buf.writeVarInt(s.villageAcceptedMask());
        buf.writeVarInt(s.villageCompletedMask());
        buf.writeVarInt(s.rawIronCount());
        buf.writeVarInt(s.coalCount());
        buf.writeVarInt(s.oakLogCount());
        buf.writeVarInt(s.wheatCount());
        buf.writeVarInt(s.act2Flags());
        buf.writeVarInt(msg.toastType);
        buf.writeUtf(msg.toastTitle, 128);
        buf.writeUtf(msg.toastSubtitle, 128);
    }

    public static QuestSyncPacket decode(FriendlyByteBuf buf) {
        QuestSnapshot s = new QuestSnapshot(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(128),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt()
        );
        int toastType = buf.readVarInt();
        String toastTitle = buf.readUtf(128);
        String toastSubtitle = buf.readUtf(128);
        return new QuestSyncPacket(s, toastType, toastTitle, toastSubtitle);
    }

    public static void handle(QuestSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientQuestData.update(msg.snapshot, msg.toastType, msg.toastTitle, msg.toastSubtitle)
        ));
        ctx.get().setPacketHandled(true);
    }
}
