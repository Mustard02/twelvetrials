package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.event.CrazyBirdStoryEvents;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;

public class ModNetwork {
    private static final String PROTOCOL = "9";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int packetId = 0;

    public static void register() {
        CHANNEL.messageBuilder(QuestSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QuestSyncPacket::encode)
                .decoder(QuestSyncPacket::decode)
                .consumerMainThread(QuestSyncPacket::handle)
                .add();

        CHANNEL.messageBuilder(TrackQuestPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TrackQuestPacket::encode)
                .decoder(TrackQuestPacket::decode)
                .consumerMainThread(TrackQuestPacket::handle)
                .add();

        CHANNEL.messageBuilder(SpeechBubblePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SpeechBubblePacket::encode)
                .decoder(SpeechBubblePacket::decode)
                .consumerMainThread(SpeechBubblePacket::handle)
                .add();

        CHANNEL.messageBuilder(FateActionPacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FateActionPacket::encode)
                .decoder(FateActionPacket::decode)
                .consumerMainThread(FateActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(OpenFateChoicePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenFateChoicePacket::encode)
                .decoder(OpenFateChoicePacket::decode)
                .consumerMainThread(OpenFateChoicePacket::handle)
                .add();

        CHANNEL.messageBuilder(PlayerVisualSyncPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayerVisualSyncPacket::encode)
                .decoder(PlayerVisualSyncPacket::decode)
                .consumerMainThread(PlayerVisualSyncPacket::handle)
                .add();

        CHANNEL.messageBuilder(OpenDialoguePacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenDialoguePacket::encode)
                .decoder(OpenDialoguePacket::decode)
                .consumerMainThread(OpenDialoguePacket::handle)
                .add();

        CHANNEL.messageBuilder(DialogueChoicePacket.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DialogueChoicePacket::encode)
                .decoder(DialogueChoicePacket::decode)
                .consumerMainThread(DialogueChoicePacket::handle)
                .add();

        CHANNEL.messageBuilder(OrganBgmSuppressPacket.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OrganBgmSuppressPacket::encode)
                .decoder(OrganBgmSuppressPacket::decode)
                .consumerMainThread(OrganBgmSuppressPacket::handle)
                .add();
    }

    public static void sendOrganBgmSuppress(ServerPlayer player, int suppressTicks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OrganBgmSuppressPacket(suppressTicks));
    }

    public static void sendOpenDialogue(ServerPlayer player, OpenDialoguePacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendDialogueChoice(DialogueChoicePacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, QuestSyncPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(TrackQuestPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToServer(FateActionPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendOpenFateChoice(ServerPlayer player, int bossBit) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenFateChoicePacket(bossBit));
    }

    public static void broadcastPlayerVisuals(ServerPlayer player) {
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        PlayerVisualSyncPacket pkt = new PlayerVisualSyncPacket(
                player.getId(), s.devouredMask(), s.divinityCount(), s.fallenDuelMode());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), pkt);
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> player), pkt);
    }

    public static void sendPlayerVisualsTo(ServerPlayer viewer, ServerPlayer target) {
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(target);
        PlayerVisualSyncPacket pkt = new PlayerVisualSyncPacket(
                target.getId(), s.devouredMask(), s.divinityCount(), s.fallenDuelMode());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), pkt);
    }

    public static void sendSpeechBubble(Entity speaker, String text, int borderRgb, int durationTicks) {
        if (speaker == null || speaker.level().isClientSide() || !(speaker.level() instanceof ServerLevel sl)) return;
        SpeechBubblePacket packet = new SpeechBubblePacket(speaker.getId(), text, borderRgb, durationTicks);
        List<ServerPlayer> nearby = sl.getEntitiesOfClass(ServerPlayer.class, speaker.getBoundingBox().inflate(56.0));
        for (ServerPlayer player : nearby) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }
}
