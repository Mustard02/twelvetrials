package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端原版背景音乐抑制器：
 * 玩家处于管风琴 / 圣殿钢琴演奏范围内时暂停原版 BGM，离开范围或暂停演奏后自动恢复。
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientOrganBgmGuard {
    private static volatile long suppressUntilMs = 0L;

    private ClientOrganBgmGuard() {}

    public static void activate(int suppressTicks) {
        if (suppressTicks <= 0) {
            suppressUntilMs = 0L;
            return;
        }
        long until = System.currentTimeMillis() + suppressTicks * 50L;
        if (until > suppressUntilMs) {
            suppressUntilMs = until;
        }
        Minecraft mc = Minecraft.getInstance();
        mc.getMusicManager().stopPlaying();
        mc.getSoundManager().stop(null, SoundSource.MUSIC);
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (System.currentTimeMillis() >= suppressUntilMs) return;
        if (event.getSound() != null && event.getSound().getSource() == SoundSource.MUSIC) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        suppressUntilMs = 0L;
    }
}
