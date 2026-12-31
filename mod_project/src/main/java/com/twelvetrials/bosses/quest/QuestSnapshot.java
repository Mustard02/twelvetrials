package com.twelvetrials.bosses.quest;

import com.twelvetrials.bosses.fate.BossFate;

/**
 * 由服务端同步至客户端的完整任务状态快照。
 * relicMask 位定义：
 *   bit 0 (1) = 希波吕忒的战神腰带 (WAR_GOD_BELT)
 *   bit 1 (2) = 冥焰星骸 (NETHER_STAR_REMNANT)
 *   bit 2 (4) = 雷鳞风暴核 (THUNDER_SCALE_CORE)
 *   bit 3 (8) = 狂禽金羽 (CRAZY_BIRD_FEATHER)
 */
public record QuestSnapshot(
        int birdStage,
        boolean inspectedPot,
        boolean talkedLi,
        boolean talkedZhao,
        boolean talkedWang,
        int birdEnding,
        boolean ending1Unlocked,
        boolean ending2Unlocked,
        String trackedQuestId,
        boolean killedIllagerKing,
        boolean killedNetherSovereign,
        boolean killedThunderScale,
        int relicMask,
        int eggsCleared,
        int devouredMask,
        int purifiedMask,
        int pendingFateMask,
        int beastLoad,
        int equippedBossBit,
        int divinityTreeMask,
        boolean fallenDuelMode,
        int mainStoryStage,
        int villageAcceptedMask,
        int villageCompletedMask,
        int rawIronCount,
        int coalCount,
        int oakLogCount,
        int wheatCount,
        int act2Flags
) {
    public static final int RELIC_WAR_GOD_BELT = 0;
    public static final int RELIC_NETHER_STAR = 1;
    public static final int RELIC_THUNDER_CORE = 2;
    public static final int RELIC_BIRD_FEATHER = 3;

    public static final int ACT2_READ_SELENE_LETTER = 0;
    public static final int ACT2_USED_WHETSTONE = 1;
    public static final int ACT2_HELPED_HODE = 2;
    public static final int ACT2_FOUND_BADGE = 3;
    public static final int ACT2_CAMP_FLANK_USED = 4;
    public static final int ACT2_OPENED_COFFER = 5;
    public static final int ACT2_CHOSE_BIRD_DETOUR = 6;
    public static final int ACT2_SENTINEL_CHARM_GIVEN = 7;
    public static final int ACT2_INSPECTED_STELES = 8;

    public static final String DEFAULT_TRACKED_QUEST = "main_act1";

    public static final QuestSnapshot EMPTY = new QuestSnapshot(
            0, false, false, false, false, 0, false, false,
            DEFAULT_TRACKED_QUEST,
            false, false, false,
            0, 0,
            0, 0, 0, 0, -1, 0, false,
            0,
            0, 0, 0, 0, 0, 0,
            0
    );

    public int relicCount() {
        return Integer.bitCount(relicMask & 0xF);
    }

    public boolean hasRelic(int bit) {
        return (relicMask & (1 << bit)) != 0;
    }

    public int corruptionCount() {
        return Integer.bitCount(devouredMask & BossFate.ALL_FATES_MASK);
    }

    public int divinityCount() {
        return Integer.bitCount(purifiedMask & BossFate.ALL_FATES_MASK);
    }

    public int availableDivinityPoints() {
        return Math.max(0, divinityCount() - Integer.bitCount(divinityTreeMask & 0x7));
    }

    public boolean hasDevoured(int bit) {
        return (devouredMask & (1 << bit)) != 0;
    }

    public boolean hasPurified(int bit) {
        return (purifiedMask & (1 << bit)) != 0;
    }

    public boolean hasPendingFate(int bit) {
        return (pendingFateMask & (1 << bit)) != 0;
    }

    public boolean hasDivinityNode(int bit) {
        return (divinityTreeMask & (1 << bit)) != 0;
    }

    public boolean isVillageAccepted(int bit) {
        return (villageAcceptedMask & (1 << bit)) != 0;
    }

    public boolean isVillageCompleted(int bit) {
        return (villageCompletedMask & (1 << bit)) != 0;
    }

    public boolean hasAct2Flag(int bit) {
        return (act2Flags & (1 << bit)) != 0;
    }

    public int villageProgressForSlot(int slot) {
        return switch (slot) {
            case 0 -> rawIronCount;
            case 1 -> coalCount;
            case 2 -> oakLogCount;
            case 3 -> wheatCount;
            default -> 0;
        };
    }

    public QuestSnapshot withTrackedQuest(String questId) {
        return new QuestSnapshot(
                birdStage, inspectedPot, talkedLi, talkedZhao, talkedWang, birdEnding, ending1Unlocked, ending2Unlocked,
                questId == null ? "" : questId,
                killedIllagerKing, killedNetherSovereign, killedThunderScale,
                relicMask, eggsCleared,
                devouredMask, purifiedMask, pendingFateMask, beastLoad, equippedBossBit, divinityTreeMask, fallenDuelMode,
                mainStoryStage,
                villageAcceptedMask, villageCompletedMask,
                rawIronCount, coalCount, oakLogCount, wheatCount,
                act2Flags
        );
    }
}
