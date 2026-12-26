package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.event.TownDialogueManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端 -> 服务端：玩家在自研 RPG 对话框中选择了某个分支选项。
 */
public class DialogueChoicePacket {
    public final int speakerEntityId;
    public final String npcKey;
    public final String nodeId;
    public final String optionId;

    public DialogueChoicePacket(int speakerEntityId, String npcKey, String nodeId, String optionId) {
        this.speakerEntityId = speakerEntityId;
        this.npcKey = npcKey == null ? "" : npcKey;
        this.nodeId = nodeId == null ? "" : nodeId;
        this.optionId = optionId == null ? "" : optionId;
    }

    public static void encode(DialogueChoicePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.speakerEntityId);
        buf.writeUtf(msg.npcKey, 64);
        buf.writeUtf(msg.nodeId, 64);
        buf.writeUtf(msg.optionId, 64);
    }

    public static DialogueChoicePacket decode(FriendlyByteBuf buf) {
        return new DialogueChoicePacket(
                buf.readVarInt(),
                buf.readUtf(64),
                buf.readUtf(64),
                buf.readUtf(64)
        );
    }

    public static void handle(DialogueChoicePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                TownDialogueManager.handleChoice(sender, msg.speakerEntityId, msg.npcKey, msg.nodeId, msg.optionId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
