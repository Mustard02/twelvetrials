package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.network.OpenDialoguePacket;
import net.minecraft.client.Minecraft;

public class ClientScreenHelper {
    public static void openTrialJournal() {
        Minecraft.getInstance().setScreen(new TrialJournalScreen());
    }

    public static void openFateChoice(int bossBit) {
        Minecraft.getInstance().setScreen(new BossFateChoiceScreen(bossBit));
    }

    public static void openDialogue(OpenDialoguePacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (pkt.bodyText.isEmpty() && pkt.options.isEmpty()) {
            if (mc.screen instanceof RpgDialogueScreen) {
                mc.setScreen(null);
            }
            return;
        }
        if (mc.screen instanceof RpgDialogueScreen existing) {
            existing.updateContent(pkt);
        } else {
            mc.setScreen(new RpgDialogueScreen(pkt));
        }
    }
}
