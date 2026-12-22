package com.twelvetrials.bosses.client;

/**
 * 客户端缓存的十二试炼任务进度与双结局记录（由服务端 QuestSyncPacket 实时同步）。
 */
public class ClientQuestData {
    public static int birdStage = 0;
    public static boolean inspectedPot = false;
    public static int birdEnding = 0; // 0=未定, 1=结局一(救下大鸟), 2=结局二(袖手旁观)
    public static boolean ending1Unlocked = false;
    public static boolean ending2Unlocked = false;

    public static void update(int stage, boolean pot, int ending, boolean e1, boolean e2) {
        birdStage = stage;
        inspectedPot = pot;
        birdEnding = ending;
        ending1Unlocked = e1;
        ending2Unlocked = e2;
    }

    public static void reset() {
        birdStage = 0;
        inspectedPot = false;
        birdEnding = 0;
        ending1Unlocked = false;
        ending2Unlocked = false;
    }
}
