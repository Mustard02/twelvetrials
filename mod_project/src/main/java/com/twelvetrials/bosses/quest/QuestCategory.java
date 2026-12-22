package com.twelvetrials.bosses.quest;

/**
 * RPG 任务分类：主线 / 支线 / 试炼悬赏
 */
public enum QuestCategory {
    MAIN("主线任务", "主线", 0xFFE6BE5A, "❖"),
    SIDE("支线任务", "支线", 0xFF56D4A0, "✦"),
    CONTRACT("试炼悬赏", "悬赏", 0xFFE07B53, "⚔");

    private final String displayName;
    private final String shortTag;
    private final int accentColor;
    private final String symbol;

    QuestCategory(String displayName, String shortTag, int accentColor, String symbol) {
        this.displayName = displayName;
        this.shortTag = shortTag;
        this.accentColor = accentColor;
        this.symbol = symbol;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortTag() {
        return shortTag;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public String getSymbol() {
        return symbol;
    }
}
