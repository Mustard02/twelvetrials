package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端缓存所有可见玩家的 3D 不可逆兽化 / 圣辉光环 / 堕落新王外观状态（联机全队互相可见）。
 */
public class ClientFateVisuals {
    public record VisualState(int devouredMask, int divinityCount, boolean fallenDuelMode) {}

    private static final Map<Integer, VisualState> STATES = new ConcurrentHashMap<>();

    public static void update(int entityId, int devouredMask, int divinityCount, boolean fallenDuelMode) {
        STATES.put(entityId, new VisualState(devouredMask, divinityCount, fallenDuelMode));
    }

    public static VisualState get(int entityId) {
        return STATES.get(entityId);
    }

    public static void clear() {
        STATES.clear();
    }

    @Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class CleanupListener {
        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            clear();
        }
    }
}
