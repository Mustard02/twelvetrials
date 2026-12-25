package com.twelvetrials.bosses.client;

import net.minecraft.client.Minecraft;

public class ClientScreenHelper {
    public static void openTrialJournal() {
        Minecraft.getInstance().setScreen(new TrialJournalScreen());
    }

    public static void openFateChoice(int bossBit) {
        Minecraft.getInstance().setScreen(new BossFateChoiceScreen(bossBit));
    }
}
