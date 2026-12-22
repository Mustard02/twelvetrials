package com.twelvetrials.bosses.quest;

/**
 * 任务状态
 */
public enum QuestStatus {
    UNDISCOVERED("未接取", 0xFF8C92A4),
    ACTIVE("进行中", 0xFFFFD452),
    COMPLETED("已完成", 0xFF4CE08A),
    RUMOR("传闻", 0xFF9E8FD6);

    private final String label;
    private final int color;

    QuestStatus(String label, int color) {
        this.label = label;
        this.color = color;
    }

    public String getLabel() {
        return label;
    }

    public int getColor() {
        return color;
    }
}
