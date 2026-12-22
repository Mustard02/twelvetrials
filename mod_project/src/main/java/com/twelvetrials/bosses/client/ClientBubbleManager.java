package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端管理每个实体当前的头顶 RPG 对话气泡状态。
 */
public class ClientBubbleManager {
    public record BubbleEntry(String text, int borderRgb, long startMs, long durationMs) {}

    private static final Map<Integer, BubbleEntry> ACTIVE = new ConcurrentHashMap<>();

    public static void show(int entityId, String text, int borderRgb, int durationTicks) {
        if (text == null || text.isEmpty()) return;
        long durationMs = Math.max(2500L, durationTicks * 50L);
        ACTIVE.put(entityId, new BubbleEntry(text, borderRgb & 0xFFFFFF, System.currentTimeMillis(), durationMs));
    }

    public static BubbleEntry getActive(int entityId) {
        BubbleEntry entry = ACTIVE.get(entityId);
        if (entry == null) return null;
        if (System.currentTimeMillis() - entry.startMs() >= entry.durationMs()) {
            ACTIVE.remove(entityId);
            return null;
        }
        return entry;
    }

    public static void clear() {
        ACTIVE.clear();
    }

    @Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class CleanupListener {
        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            clear();
        }
    }
}
