package com.twelvetrials.bosses.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.network.FateActionPacket;
import com.twelvetrials.bosses.network.ModNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientKeyEvents {
    public static final KeyMapping OPEN_JOURNAL_KEY = new KeyMapping(
            "key.twelvetrials.open_journal",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "key.categories.twelvetrials"
    );
    public static final KeyMapping CAST_FATE_SKILL_KEY = new KeyMapping(
            "key.twelvetrials.cast_fate_skill",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.twelvetrials"
    );
    public static final KeyMapping CYCLE_FATE_SKILL_KEY = new KeyMapping(
            "key.twelvetrials.cycle_fate_skill",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.twelvetrials"
    );

    @Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_JOURNAL_KEY);
            event.register(CAST_FATE_SKILL_KEY);
            event.register(CYCLE_FATE_SKILL_KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static class ForgeBusEvents {
        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            if (OPEN_JOURNAL_KEY.consumeClick()) {
                mc.setScreen(new TrialJournalScreen());
            } else if (CAST_FATE_SKILL_KEY.consumeClick()) {
                ModNetwork.sendToServer(new FateActionPacket(FateActionPacket.ACTION_CAST_SKILL, 0));
            } else if (CYCLE_FATE_SKILL_KEY.consumeClick()) {
                ModNetwork.sendToServer(new FateActionPacket(FateActionPacket.ACTION_CYCLE_SKILL, 0));
            }
        }
    }
}
