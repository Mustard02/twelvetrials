package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.client.ClientScreenHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 服务端 -> 客户端：打开或刷新《巫师 3》风黑曜石古铜金分支对话框。
 * 当 bodyText 与 options 均为空时，客户端关闭对话框。
 */
public class OpenDialoguePacket {
    /** style: 0=普通对话/继续, 1=主线金色菱形◆, 2=支线青色菱形◇, 3=离开灰色× */
    public record OptionEntry(String id, String label, int style) {}

    public final int speakerEntityId;
    public final String npcKey;
    public final String speakerName;
    public final String speakerTitle;
    public final String nodeId;
    public final String bodyText;
    public final List<OptionEntry> options;

    public OpenDialoguePacket(int speakerEntityId, String npcKey, String speakerName,
                              String speakerTitle, String nodeId, String bodyText,
                              List<OptionEntry> options) {
        this.speakerEntityId = speakerEntityId;
        this.npcKey = npcKey == null ? "" : npcKey;
        this.speakerName = speakerName == null ? "" : speakerName;
        this.speakerTitle = speakerTitle == null ? "" : speakerTitle;
        this.nodeId = nodeId == null ? "" : nodeId;
        this.bodyText = bodyText == null ? "" : bodyText;
        this.options = options == null ? List.of() : List.copyOf(options);
    }

    public static OpenDialoguePacket close() {
        return new OpenDialoguePacket(-1, "", "", "", "", "", List.of());
    }

    public static void encode(OpenDialoguePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.speakerEntityId);
        buf.writeUtf(msg.npcKey, 64);
        buf.writeUtf(msg.speakerName, 128);
        buf.writeUtf(msg.speakerTitle, 128);
        buf.writeUtf(msg.nodeId, 64);
        buf.writeUtf(msg.bodyText, 2048);
        buf.writeVarInt(msg.options.size());
        for (OptionEntry opt : msg.options) {
            buf.writeUtf(opt.id(), 64);
            buf.writeUtf(opt.label(), 256);
            buf.writeVarInt(opt.style());
        }
    }

    public static OpenDialoguePacket decode(FriendlyByteBuf buf) {
        int speakerEntityId = buf.readVarInt();
        String npcKey = buf.readUtf(64);
        String speakerName = buf.readUtf(128);
        String speakerTitle = buf.readUtf(128);
        String nodeId = buf.readUtf(64);
        String bodyText = buf.readUtf(2048);
        int count = Math.max(0, Math.min(12, buf.readVarInt()));
        List<OptionEntry> opts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            opts.add(new OptionEntry(buf.readUtf(64), buf.readUtf(256), buf.readVarInt()));
        }
        return new OpenDialoguePacket(speakerEntityId, npcKey, speakerName, speakerTitle, nodeId, bodyText, opts);
    }

    public static void handle(OpenDialoguePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientScreenHelper.openDialogue(msg)
        ));
        ctx.get().setPacketHandled(true);
    }
}
