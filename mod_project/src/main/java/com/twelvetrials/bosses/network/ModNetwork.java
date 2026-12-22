package com.twelvetrials.bosses.network;

import com.twelvetrials.bosses.TwelveTrialsMod;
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
    private static final String PROTOCOL = "3";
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
    }

    public static void sendToPlayer(ServerPlayer player, QuestSyncPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(TrackQuestPacket packet) {
        CHANNEL.sendToServer(packet);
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
