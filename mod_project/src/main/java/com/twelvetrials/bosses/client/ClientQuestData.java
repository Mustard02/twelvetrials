package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端缓存的十二试炼全量 RPG 任务快照与提示横幅（Toast）状态。
 */
public class ClientQuestData {
    private static QuestSnapshot snapshot = QuestSnapshot.EMPTY;

    // 顶部提示横幅状态（类似上古卷轴 / 巫师 3）
    public static int toastType = 0; // 0=无, 1=新任务, 2=进度更新, 3=任务完成
    public static String toastTitle = "";
    public static String toastSubtitle = "";
    public static long toastStartMs = 0L;

    public static QuestSnapshot getSnapshot() {
        return snapshot;
    }

    public static void update(QuestSnapshot newSnap, int type, String title, String subtitle) {
        snapshot = newSnap == null ? QuestSnapshot.EMPTY : newSnap;
        if (type > 0 && title != null && !title.isEmpty()) {
            toastType = type;
            toastTitle = title;
            toastSubtitle = subtitle == null ? "" : subtitle;
            toastStartMs = System.currentTimeMillis();

            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                if (type == 3) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.7F));
                } else {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F, 0.9F));
                }
            }
        }
    }

    public static void setTrackedQuestLocal(String questId) {
        snapshot = snapshot.withTrackedQuest(questId);
    }

    public static void reset() {
        snapshot = QuestSnapshot.EMPTY;
        toastType = 0;
        toastTitle = "";
        toastSubtitle = "";
        toastStartMs = 0L;
    }

    @Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class LogoutCleaner {
        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            reset();
        }
    }
}
