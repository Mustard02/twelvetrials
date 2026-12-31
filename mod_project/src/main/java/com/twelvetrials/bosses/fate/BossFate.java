package com.twelvetrials.bosses.fate;

/**
 * 堕神线 × 新神线 核心枚举与元数据。
 */
public enum BossFate {
    ILLAGER_KING(
            0,
            "illager",
            "灾厄之王",
            "王者战吼斩",
            "向前方扇形横扫重击并震退敌人",
            "暗绿灾厄额冠与双角",
            "村民交易大幅涨价",
            "神格点 +1（战神之脉）",
            0x30D67A
    ),
    CRAZY_BIRD(
            1,
            "bird",
            "疯狂大鸟",
            "大鸟转转转",
            "原地卷起羽暴旋风击飞四周敌人",
            "背后不对称畸形残羽双翼",
            "偶发失恋抽风（不受控鸡叫吓跑动物）",
            "神格点 +1（回旋舞的遗羽）",
            0xE6BE5A
    ),
    NETHER_SOVEREIGN(
            2,
            "nether",
            "幽冥骨皇",
            "冥焰骸骨冲击",
            "向前方释放穿透幽蓝冥焰波并施加凋零",
            "肩背凸出幽蓝骨刺",
            "癫狂潮汐更易附带幽魂失明",
            "神格点 +1（冥焰星骸）",
            0x3AD4F2
    ),
    THUNDER_SCALE(
            3,
            "thunder",
            "雷鳞守卫者",
            "深海雷暴链",
            "在附近至多 3 名敌人间弹射狂雷",
            "双臂覆满电光青色雷鳞",
            "高温/干燥区域更易虚弱",
            "神格点 +1（雷鳞风暴核）",
            0x6EEFFF
    ),
    ABYSSAL_WARDEN(
            4,
            "warden",
            "深渊监守者",
            "深渊回声震爆",
            "向前方释放穿透魂青回声震爆光束并施加黑暗",
            "双臂黑曜骨刃虚影与弯曲骨角",
            "深层黑暗中偶发视野脉动",
            "神格点 +1（渊响之心）",
            0x38D4F0
    ),
    NEMEAN_LION(
            5,
            "lion",
            "涅墨亚巨狮",
            "金皮震天吼",
            "展开黄金狮皮护体并释放震撼四周的狂狮咆哮",
            "肩颈环绕炽烈绯红狮鬃与黄金锐爪",
            "狂怒时偶发兽性咆哮震碎身周微弱格挡",
            "神格点 +1（涅墨亚黄金狮皮）",
            0xE6AE35
    );

    public static final int ALL_FATES_MASK = (1 << values().length) - 1;

    public final int bit;
    public final String cmdKey;
    public final String bossName;
    public final String skillName;
    public final String skillDesc;
    public final String visualDesc;
    public final String costDesc;
    public final String purifyDesc;
    public final int accentRgb;

    BossFate(int bit, String cmdKey, String bossName, String skillName, String skillDesc,
             String visualDesc, String costDesc, String purifyDesc, int accentRgb) {
        this.bit = bit;
        this.cmdKey = cmdKey;
        this.bossName = bossName;
        this.skillName = skillName;
        this.skillDesc = skillDesc;
        this.visualDesc = visualDesc;
        this.costDesc = costDesc;
        this.purifyDesc = purifyDesc;
        this.accentRgb = accentRgb;
    }

    public static BossFate byBit(int bit) {
        for (BossFate f : values()) {
            if (f.bit == bit) return f;
        }
        return null;
    }

    public static BossFate byCmdKey(String key) {
        if (key == null) return null;
        for (BossFate f : values()) {
            if (f.cmdKey.equalsIgnoreCase(key)) return f;
        }
        return null;
    }

    // 新神三大圣佑天赋节点
    public static final int DIV_VALOR = 0;
    public static final int DIV_SWIFT = 1;
    public static final int DIV_RADIANCE = 2;

    public static String divinityNodeName(int node) {
        return switch (node) {
            case DIV_VALOR -> "英勇 · 战神之脉";
            case DIV_SWIFT -> "灵动 · 穹苍之脉";
            case DIV_RADIANCE -> "圣辉 · 贤者之脉";
            default -> "未知神格";
        };
    }

    public static String divinityNodeDesc(int node) {
        return switch (node) {
            case DIV_VALOR -> "击杀敌人获 4s 伤害吸收；对堕落新王伤害 +15%";
            case DIV_SWIFT -> "摔落伤害减半；疾跑获得轻微迅捷加成";
            case DIV_RADIANCE -> "解锁强化[R]圣辉净化脉冲，可驱散负面并为堕神队友镇压 -45 负荷！";
            default -> "";
        };
    }

    public static int divinityNodeRgb(int node) {
        return switch (node) {
            case DIV_VALOR -> 0xFFE6BE5A;
            case DIV_SWIFT -> 0xFF5CE8FF;
            case DIV_RADIANCE -> 0xFF6EF08E;
            default -> 0xFFE6BE5A;
        };
    }

    public static String pathTitle(int corruption, int divinity) {
        if (corruption == 0 && divinity == 0) return "凡人旅者";
        if (corruption == 0 && divinity > 0) return divinity >= 3 ? "圣辉新神" : "受眷勇者";
        if (corruption >= 3) return "堕落新王";
        if (corruption > 0 && divinity > 0) return "背负污浊的救世主";
        if (corruption == 2) return "兽性外显";
        return "初染污浊";
    }

    public static int pathColor(int corruption, int divinity) {
        if (corruption >= 3) return 0xFFFF5566;
        if (corruption > 0 && divinity > 0) return 0xFFC58CFF;
        if (corruption > 0) return 0xFFFF8855;
        return 0xFFE6BE5A;
    }
}
