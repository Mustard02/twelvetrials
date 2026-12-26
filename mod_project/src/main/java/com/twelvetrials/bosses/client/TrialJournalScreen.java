package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.network.FateActionPacket;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.network.TrackQuestPacket;
import com.twelvetrials.bosses.quest.QuestCatalog;
import com.twelvetrials.bosses.quest.QuestCategory;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import com.twelvetrials.bosses.quest.QuestStatus;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 赫拉克勒斯的 12 试炼 · 经典 RPG 任务日志（模仿《巫师 3》与《上古卷轴》）
 * 支持主线 / 支线 / 悬赏 / 已完成分类标签、可折叠滚动任务树、实时追踪按钮、
 * 顶部 HUD 追踪联动、可滚动冒险手记、双结局分支切换与物品悬停预览。
 */
public class TrialJournalScreen extends Screen {
    // 顶部筛选标签
    private static final int TAB_ALL = 0;
    private static final int TAB_MAIN = 1;
    private static final int TAB_SIDE = 2;
    private static final int TAB_CONTRACT = 3;
    private static final int TAB_DONE = 4;
    private static final int TAB_FATE = 5;
    private static final String[] TAB_NAMES = {"全部", "主线", "支线", "悬赏", "已完成", "神格"};

    // 黑曜石皮革 + 仿古铜金 RPG 配色板
    private static final int COL_BG_OUTER = 0xF210131C;
    private static final int COL_BG_HEADER = 0xFF171C29;
    private static final int COL_BG_LEFT = 0xEE131722;
    private static final int COL_BG_RIGHT = 0xEE181D2B;
    private static final int COL_BG_CARD = 0xFF1A1F2F;
    private static final int COL_BG_CARD_HOV = 0xFF232A3F;
    private static final int COL_BG_CARD_SEL = 0xFF2B324A;
    private static final int COL_BG_CALLOUT = 0xCC242016;
    private static final int COL_BG_GROUP = 0xFF1D2233;
    private static final int COL_BORDER_OUTER = 0xFF3E3018;
    private static final int COL_GOLD_BRIGHT = 0xFFE6BE5A;
    private static final int COL_GOLD_BORDER = 0xFFCFA84F;
    private static final int COL_GOLD_DIM = 0xFF8C6B23;
    private static final int COL_TEXT_MAIN = 0xFFF2EDE0;
    private static final int COL_TEXT_SUB = 0xFFB8B0A0;
    private static final int COL_TEXT_MUTED = 0xFF72788A;
    private static final int COL_DONE = 0xFF4CE08A;
    private static final int COL_ACTIVE = 0xFFFFD452;
    private static final int COL_COMPLETED_BAR = 0xFF8F98AE;
    private static final int COL_ENDING1 = 0xFF5CE8FF;
    private static final int COL_ENDING2 = 0xFF6EF08E;

    // 布局参数
    private int guiX, guiY, guiW, guiH;
    private int leftW;
    private int headerH = 30;
    private int tabBarH = 22;
    private int footerH = 17;

    // 交互状态
    private int activeTab = TAB_ALL;
    private String selectedQuestId = QuestSnapshot.DEFAULT_TRACKED_QUEST;
    private int crazyBirdViewedEnding = 0;

    private final Map<QuestCategory, Boolean> groupCollapsed = new EnumMap<>(QuestCategory.class);
    private boolean doneGroupCollapsed = false;

    private double leftScroll = 0;
    private int leftMaxScroll = 0;
    private double rightScroll = 0;
    private int rightMaxScroll = 0;

    // 渲染帧命中测试缓存
    private final List<LeftRow> renderedLeftRows = new ArrayList<>();
    private final List<RewardSlot> activeRewardSlots = new ArrayList<>();
    private final List<FateClickBox> fateClickBoxes = new ArrayList<>();
    private int trackBtnX, trackBtnY, trackBtnW, trackBtnH;
    private int endingBtnX, endingBtnY, endingBtnW, endingBtnH;
    private boolean endingBtnVisible = false;
    private int[] tabXs = new int[TAB_NAMES.length];
    private int[] tabWs = new int[TAB_NAMES.length];

    private record LeftRow(int x, int y, int w, int h, boolean isHeader, String groupKey, QuestCatalog.QuestView quest) {}
    private record RewardSlot(int x, int y, ItemStack stack) {}
    private record FateClickBox(int x, int y, int w, int h, int action, int param) {}

    public TrialJournalScreen() {
        super(Component.literal("十二试炼 · 冒险任务日志"));
        for (QuestCategory cat : QuestCategory.values()) {
            groupCollapsed.put(cat, false);
        }
    }

    @Override
    protected void init() {
        super.init();
        this.guiW = Math.min(540, this.width - 20);
        this.guiH = Math.min(316, this.height - 20);
        this.guiX = (this.width - this.guiW) / 2;
        this.guiY = (this.height - this.guiH) / 2;
        this.leftW = Math.max(166, (int) (this.guiW * 0.36));

        QuestSnapshot snap = ClientQuestData.getSnapshot();
        List<QuestCatalog.QuestView> all = QuestCatalog.buildAll(snap, crazyBirdViewedEnding);

        // 优先聚焦当前追踪的任务，其次聚焦首个进行中的任务
        String tracked = snap.trackedQuestId();
        boolean matched = false;
        if (tracked != null && !tracked.isEmpty()) {
            for (QuestCatalog.QuestView q : all) {
                if (q.id().equals(tracked)) {
                    this.selectedQuestId = q.id();
                    matched = true;
                    break;
                }
            }
        }
        if (!matched) {
            for (QuestCatalog.QuestView q : all) {
                if (q.status() == QuestStatus.ACTIVE) {
                    this.selectedQuestId = q.id();
                    matched = true;
                    break;
                }
            }
        }
        if (!matched && !all.isEmpty()) {
            this.selectedQuestId = all.get(0).id();
        }

        if (snap.birdEnding() == 1 || snap.birdEnding() == 2) {
            this.crazyBirdViewedEnding = snap.birdEnding();
        } else if (snap.ending1Unlocked()) {
            this.crazyBirdViewedEnding = 1;
        } else if (snap.ending2Unlocked()) {
            this.crazyBirdViewedEnding = 2;
        } else {
            this.crazyBirdViewedEnding = 0;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_J || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_T) {
            toggleTrackSelected();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_DOWN) {
            moveSelection(keyCode == GLFW.GLFW_KEY_DOWN ? 1 : -1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int contentTop = guiY + headerH + tabBarH;
        int contentBot = guiY + guiH - footerH;
        if (mouseY >= contentTop && mouseY <= contentBot && mouseX >= guiX && mouseX <= guiX + guiW) {
            if (mouseX < guiX + leftW) {
                leftScroll = clampScroll(leftScroll - delta * 22.0, leftMaxScroll);
            } else {
                rightScroll = clampScroll(rightScroll - delta * 22.0, rightMaxScroll);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // 1. 关闭按钮
            int closeX = guiX + guiW - 22;
            int closeY = guiY + 8;
            if (hit(mouseX, mouseY, closeX, closeY, 14, 14)) {
                this.onClose();
                return true;
            }

            // 2. 顶部筛选标签
            int tabY = guiY + headerH;
            if (mouseY >= tabY && mouseY <= tabY + tabBarH) {
                for (int i = 0; i < TAB_NAMES.length; i++) {
                    if (mouseX >= tabXs[i] && mouseX <= tabXs[i] + tabWs[i]) {
                        this.activeTab = i;
                        this.leftScroll = 0;
                        return true;
                    }
                }
            }

            // 2.5 「神格与异化」专属交互按钮
            if (activeTab == TAB_FATE) {
                for (FateClickBox box : fateClickBoxes) {
                    if (hit(mouseX, mouseY, box.x, box.y, box.w, box.h)) {
                        if (box.action == -99) {
                            ClientScreenHelper.openFateChoice(box.param);
                        } else {
                            ModNetwork.sendToServer(new FateActionPacket(box.action, box.param));
                        }
                        return true;
                    }
                }
                return super.mouseClicked(mouseX, mouseY, button);
            }

            // 3. 左侧任务树点击（必须在 scissor 区域内）
            int listTop = guiY + headerH + tabBarH + 4;
            int listBot = guiY + guiH - footerH - 2;
            if (mouseX >= guiX && mouseX <= guiX + leftW && mouseY >= listTop && mouseY <= listBot) {
                for (LeftRow row : renderedLeftRows) {
                    if (hit(mouseX, mouseY, row.x, row.y, row.w, row.h)) {
                        if (row.isHeader) {
                            if ("DONE".equals(row.groupKey)) {
                                doneGroupCollapsed = !doneGroupCollapsed;
                            } else {
                                QuestCategory cat = QuestCategory.valueOf(row.groupKey);
                                groupCollapsed.put(cat, !groupCollapsed.getOrDefault(cat, false));
                            }
                            return true;
                        } else if (row.quest != null) {
                            // 点击左侧菱形区域直接切换追踪
                            if (mouseX <= row.x + 19) {
                                toggleTrackQuest(row.quest.id());
                            } else {
                                this.selectedQuestId = row.quest.id();
                                this.rightScroll = 0;
                            }
                            return true;
                        }
                    }
                }
            }

            // 4. 右侧详情头操作按钮
            if (hit(mouseX, mouseY, trackBtnX, trackBtnY, trackBtnW, trackBtnH)) {
                toggleTrackSelected();
                return true;
            }
            if (endingBtnVisible && hit(mouseX, mouseY, endingBtnX, endingBtnY, endingBtnW, endingBtnH)) {
                this.crazyBirdViewedEnding = (this.crazyBirdViewedEnding == 1) ? 2 : 1;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        renderedLeftRows.clear();
        activeRewardSlots.clear();
        fateClickBoxes.clear();
        endingBtnVisible = false;

        QuestSnapshot snap = ClientQuestData.getSnapshot();
        List<QuestCatalog.QuestView> allQuests = QuestCatalog.buildAll(snap, crazyBirdViewedEnding);

        // 确保选中任务有效
        QuestCatalog.QuestView selected = findQuest(allQuests, selectedQuestId);
        if (selected == null && !allQuests.isEmpty()) {
            selected = allQuests.get(0);
            selectedQuestId = selected.id();
        }

        // 1. 外框双层古铜金边框 + 黑曜石底板
        g.fill(guiX - 2, guiY - 2, guiX + guiW + 2, guiY + guiH + 2, COL_BORDER_OUTER);
        g.fill(guiX - 1, guiY - 1, guiX + guiW + 1, guiY + guiH + 1, COL_GOLD_BORDER);
        g.fill(guiX, guiY, guiX + guiW, guiY + guiH, COL_BG_OUTER);

        // 四角 L 形金纹包角
        drawCornerBracket(g, guiX + 1, guiY + 1, 1, 1);
        drawCornerBracket(g, guiX + guiW - 2, guiY + 1, -1, 1);
        drawCornerBracket(g, guiX + 1, guiY + guiH - 2, 1, -1);
        drawCornerBracket(g, guiX + guiW - 2, guiY + guiH - 2, -1, -1);

        // 2. 顶部标题栏
        g.fill(guiX + 1, guiY + 1, guiX + guiW - 1, guiY + headerH, COL_BG_HEADER);
        g.fill(guiX + 1, guiY + headerH - 1, guiX + guiW - 1, guiY + headerH, COL_GOLD_DIM);
        g.renderItem(new ItemStack(ModItems.TRIAL_JOURNAL.get()), guiX + 8, guiY + 7);
        g.drawString(this.font, "§6§l赫拉克勒斯的 12 试炼 §8│ §f冒险任务日志", guiX + 28, guiY + 10, COL_TEXT_MAIN, true);

        // 右上角神格信物计数徽章
        String relicBadge = "❖ 神格信物 " + snap.relicCount() + "/4";
        int badgeW = this.font.width(relicBadge) + 12;
        int badgeX = guiX + guiW - 28 - badgeW;
        g.fill(badgeX, guiY + 7, badgeX + badgeW, guiY + 23, 0xFF231E14);
        g.fill(badgeX, guiY + 7, badgeX + badgeW, guiY + 8, COL_GOLD_DIM);
        g.fill(badgeX, guiY + 22, badgeX + badgeW, guiY + 23, COL_GOLD_DIM);
        g.drawString(this.font, relicBadge, badgeX + 6, guiY + 11, COL_GOLD_BRIGHT, false);

        // 关闭按钮
        int closeX = guiX + guiW - 22;
        int closeY = guiY + 8;
        boolean hoverClose = hit(mouseX, mouseY, closeX, closeY, 14, 14);
        g.fill(closeX, closeY, closeX + 14, closeY + 14, hoverClose ? 0xFF8C2424 : 0xFF262B3E);
        g.drawCenteredString(this.font, "×", closeX + 7, closeY + 3, 0xFFFFFFFF);

        // 3. 顶部筛选标签栏
        renderTabBar(g, allQuests, mouseX, mouseY);

        // 4. 内容主体（左任务树 + 右卷宗详情）
        int contentTop = guiY + headerH + tabBarH;
        int contentBot = guiY + guiH - footerH;
        g.fill(guiX + 1, contentTop, guiX + leftW, contentBot, COL_BG_LEFT);
        g.fill(guiX + leftW, contentTop, guiX + leftW + 1, contentBot, COL_GOLD_DIM);
        g.fill(guiX + leftW + 1, contentTop, guiX + guiW - 1, contentBot, COL_BG_RIGHT);

        if (activeTab == TAB_FATE) {
            renderFateTab(g, snap, contentTop, contentBot, mouseX, mouseY);
        } else {
            renderLeftPane(g, allQuests, snap, contentTop, contentBot, mouseX, mouseY);
            if (selected != null) {
                renderRightPane(g, selected, snap, contentTop, contentBot, mouseX, mouseY);
            } else {
                int rx = guiX + leftW + 10;
                int rw = guiW - leftW - 22;
                int midY = (contentTop + contentBot) / 2 - 4;
                g.drawCenteredString(this.font, "§7尚未记下此类任务，去与镇民交谈或探索世界吧", rx + rw / 2, midY, COL_TEXT_MUTED);
            }
        }

        // 5. 底部快捷操作提示栏
        g.fill(guiX + 1, contentBot, guiX + guiW - 1, contentBot + 1, 0xFF2B324B);
        g.fill(guiX + 1, contentBot + 1, guiX + guiW - 1, guiY + guiH - 1, 0xFF121520);
        g.drawString(this.font,
                "§7[↑/↓] 切换任务  |  [T] 追踪/取消  |  滚轮翻页  |  [J/ESC] 关闭",
                guiX + 10, contentBot + 5, COL_TEXT_MUTED, false);

        // 6. 悬停奖励物品原生 Tooltip（必须在 disableScissor 之后绘制）
        for (RewardSlot slot : activeRewardSlots) {
            if (hit(mouseX, mouseY, slot.x, slot.y, 16, 16)) {
                g.renderTooltip(this.font, slot.stack, mouseX, mouseY);
            }
        }
    }

    private void renderTabBar(GuiGraphics g, List<QuestCatalog.QuestView> all, int mouseX, int mouseY) {
        int barY = guiY + headerH;
        g.fill(guiX + 1, barY, guiX + guiW - 1, barY + tabBarH, 0xFF121622);
        g.fill(guiX + 1, barY + tabBarH - 1, guiX + guiW - 1, barY + tabBarH, 0xFF2E354D);

        int[] counts = new int[TAB_NAMES.length];
        counts[TAB_ALL] = all.size();
        for (QuestCatalog.QuestView q : all) {
            if (q.status() == QuestStatus.COMPLETED) {
                counts[TAB_DONE]++;
            } else {
                switch (q.category()) {
                    case MAIN -> counts[TAB_MAIN]++;
                    case SIDE -> counts[TAB_SIDE]++;
                    case CONTRACT -> counts[TAB_CONTRACT]++;
                }
            }
        }

        int tx = guiX + 8;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            String label = (i == TAB_FATE) ? "✦ " + TAB_NAMES[i] : TAB_NAMES[i] + "(" + counts[i] + ")";
            int tw = this.font.width(label) + 14;
            tabXs[i] = tx;
            tabWs[i] = tw;

            boolean active = (i == activeTab);
            boolean hov = hit(mouseX, mouseY, tx, barY + 1, tw, tabBarH - 2);
            if (active) {
                g.fill(tx, barY + 1, tx + tw, barY + tabBarH - 1, 0xFF23293D);
                g.fill(tx, barY + tabBarH - 2, tx + tw, barY + tabBarH, COL_GOLD_BRIGHT);
            } else if (hov) {
                g.fill(tx, barY + 1, tx + tw, barY + tabBarH - 1, 0xFF1B2030);
            }

            int col = active ? COL_GOLD_BRIGHT : (hov ? COL_TEXT_MAIN : COL_TEXT_SUB);
            g.drawCenteredString(this.font, label, tx + tw / 2, barY + 7, col);
            tx += tw + 3;
        }
    }

    private void renderFateTab(GuiGraphics g, QuestSnapshot snap, int top, int bot, int mx, int my) {
        int corr = snap.corruptionCount();
        int div = snap.divinityCount();
        int availPts = snap.availableDivinityPoints();

        // === 左栏：双路线天平 / 兽性负荷 / 待抉择 / 堕落新王 ===
        int lx = guiX + 10;
        int lw = leftW - 20;
        int ly = top + 10;

        String title = BossFate.pathTitle(corr, div);
        g.drawString(this.font, "❖ 当前神格", lx, ly, COL_GOLD_BRIGHT, true);
        ly += 12;
        g.drawString(this.font, title, lx, ly, BossFate.pathColor(corr, div), true);
        ly += 15;

        // 堕化 / 神性双计数器
        g.fill(lx, ly, lx + lw, ly + 22, 0xFF1A1F2E);
        g.fill(lx, ly, lx + 2, ly + 22, 0xFFFF5566);
        g.fill(lx + lw - 2, ly, lx + lw, ly + 22, COL_GOLD_BRIGHT);
        int totalFates = BossFate.values().length;
        g.drawString(this.font, "§c堕化 " + corr + "/" + totalFates, lx + 8, ly + 7, 0xFFFF8899, false);
        String divStr = "§e神性 " + div + "/" + totalFates;
        g.drawString(this.font, divStr, lx + lw - this.font.width(divStr) - 8, ly + 7, COL_GOLD_BRIGHT, false);
        ly += 30;

        // 兽性负荷条
        g.drawString(this.font, "§c▍ 兽性负荷：" + snap.beastLoad() + "%", lx, ly, 0xFFD9C0C4, false);
        ly += 11;
        g.fill(lx, ly, lx + lw, ly + 7, 0xFF23161B);
        int fill = (int) (lw * (Math.min(100, snap.beastLoad()) / 100.0F));
        if (fill > 0) g.fill(lx, ly, lx + fill, ly + 7, snap.beastLoad() >= 75 ? 0xFFFF3344 : 0xFFC94458);
        ly += 14;

        // 当前反噬说明
        String backlash = switch (corr) {
            case 0 -> "纯净状态 · 无堕化反噬";
            case 1 -> "初染污浊：熟食反胃，生肉甘甜";
            case 2 -> "兽性外显：黑烟溢出，村民躲避";
            default -> "旧神低语：每75s触发癫狂潮汐+村民恐惧";
        };
        for (FormattedCharSequence seq : this.font.split(Component.literal(backlash), lw)) {
            g.drawString(this.font, seq, lx, ly, corr == 0 ? COL_DONE : 0xFFD49A9A, false);
            ly += 10;
        }
        ly += 6;

        // 待处理的战后残骸抉择按钮
        if (snap.pendingFateMask() != 0) {
            g.drawString(this.font, "§e✦ 待抉择的 Boss 残骸：", lx, ly, COL_ACTIVE, false);
            ly += 12;
            for (BossFate f : BossFate.values()) {
                if (snap.hasPendingFate(f.bit) && ly + 18 <= bot - 28) {
                    boolean hov = hit(mx, my, lx, ly, lw, 17);
                    g.fill(lx, ly, lx + lw, ly + 17, COL_GOLD_BRIGHT);
                    g.fill(lx + 1, ly + 1, lx + lw - 1, ly + 16, hov ? 0xFF33291A : 0xFF231E15);
                    g.drawCenteredString(this.font, "§e抉择：" + f.bossName, lx + lw / 2, ly + 5, 0xFFFFFFFF);
                    fateClickBoxes.add(new FateClickBox(lx, ly, lw, 17, -99, f.bit));
                    ly += 20;
                }
            }
        }

        // 底部：堕落新王 PvP 裁决模式开关
        int duelY = bot - 26;
        boolean canDuel = corr >= 3;
        boolean duelOn = snap.fallenDuelMode();
        boolean hovDuel = canDuel && hit(mx, my, lx, duelY, lw, 18);
        g.fill(lx, duelY, lx + lw, duelY + 18, duelOn ? 0xFFFF4455 : (canDuel ? 0xFF8C3B48 : 0xFF2B324B));
        g.fill(lx + 1, duelY + 1, lx + lw - 1, duelY + 17, duelOn ? 0xFF42141B : (hovDuel ? 0xFF2F171F : 0xFF171B26));
        String duelText = !canDuel ? "§8堕落新王 (需堕化≥3)" : (duelOn ? "§c✔ 新王裁决中 (点击退出)" : "§e⚔ 开启堕落新王对决");
        g.drawCenteredString(this.font, duelText, lx + lw / 2, duelY + 5, 0xFFFFFFFF);
        if (canDuel) {
            fateClickBoxes.add(new FateClickBox(lx, duelY, lw, 18, FateActionPacket.ACTION_TOGGLE_FALLEN_DUEL, 0));
        }

        // === 右栏：堕神 Boss 掠夺技能槽 + 新神圣佑天赋树 ===
        int rx = guiX + leftW + 10;
        int rw = guiW - leftW - 20;
        int ry = top + 10;

        g.drawString(this.font, "§c▍ 堕神 · Boss 掠夺技能槽（点击装备 · [R]施放 [G]切换）", rx, ry, 0xFFFF8899, true);
        ry += 13;
        int cardGap = 6;
        int cw = (rw - cardGap) / 2;
        int ch = 32;
        int rowGap = 4;
        for (int i = 0; i < BossFate.values().length; i++) {
            BossFate f = BossFate.values()[i];
            int cx = rx + (i % 2) * (cw + cardGap);
            int cy = ry + (i / 2) * (ch + rowGap);
            boolean owned = snap.hasDevoured(f.bit);
            boolean purified = snap.hasPurified(f.bit);
            boolean eq = owned && snap.equippedBossBit() == f.bit;
            boolean hov = owned && hit(mx, my, cx, cy, cw, ch);

            int bCol = eq ? COL_GOLD_BRIGHT : (owned ? (0xFF000000 | f.accentRgb) : (purified ? 0xFF3E6B58 : 0xFF2B324B));
            int bgCol = eq ? 0xFF2D2518 : (hov ? 0xFF25202E : 0xFF171B26);
            g.fill(cx, cy, cx + cw, cy + ch, bCol);
            g.fill(cx + 1, cy + 1, cx + cw - 1, cy + ch - 1, bgCol);

            String tag = eq ? "§e[已装备] " : (owned ? "§c[已吞噬] " : (purified ? "§a[已净化] " : "§8[未抉择] "));
            g.drawString(this.font, tag + f.skillName, cx + 5, cy + 3, owned ? 0xFFF2EDE0 : COL_TEXT_MUTED, false);
            g.drawString(this.font, this.font.plainSubstrByWidth(f.bossName + " · " + f.visualDesc, cw - 10),
                    cx + 5, cy + 13, owned ? COL_TEXT_SUB : COL_TEXT_MUTED, false);
            g.drawString(this.font, this.font.plainSubstrByWidth(f.skillDesc, cw - 10),
                    cx + 5, cy + 22, owned ? 0xFFD9C07A : 0xFF555B6E, false);
            if (owned) {
                fateClickBoxes.add(new FateClickBox(cx, cy, cw, ch, FateActionPacket.ACTION_EQUIP_SKILL, f.bit));
            }
        }
        int fateRows = (BossFate.values().length + 1) / 2;
        ry += (ch + rowGap) * fateRows + 4;

        // 新神圣佑天赋树
        g.drawString(this.font, "§e▍ 新神 · 圣佑天赋树（可用神格点：" + availPts + "）", rx, ry, COL_GOLD_BRIGHT, true);
        ry += 12;
        int nGap = 6;
        int nw = (rw - nGap * 2) / 3;
        int nh = 54;
        for (int n = 0; n < 3; n++) {
            int nx = rx + n * (nw + nGap);
            boolean unlocked = snap.hasDivinityNode(n);
            boolean canBuy = !unlocked && availPts > 0;
            boolean hov = canBuy && hit(mx, my, nx, ry, nw, nh);
            int accent = BossFate.divinityNodeRgb(n);
            g.fill(nx, ry, nx + nw, ry + nh, unlocked ? accent : (canBuy ? COL_GOLD_DIM : 0xFF2B324B));
            g.fill(nx + 1, ry + 1, nx + nw - 1, ry + nh - 1, unlocked ? 0xFF1A282B : (hov ? 0xFF262D42 : 0xFF151924));

            g.drawString(this.font, BossFate.divinityNodeName(n), nx + 5, ry + 4, unlocked ? accent : COL_TEXT_MAIN, false);
            int dy = ry + 15;
            for (FormattedCharSequence seq : this.font.split(Component.literal(BossFate.divinityNodeDesc(n)), nw - 10)) {
                if (dy + 9 > ry + nh - 12) break;
                g.drawString(this.font, seq, nx + 5, dy, COL_TEXT_SUB, false);
                dy += 9;
            }
            String st = unlocked ? "§a✔ 已点亮" : (canBuy ? "§e点击点亮 (-1)" : "§8需神格点");
            g.drawCenteredString(this.font, st, nx + nw / 2, ry + nh - 11, 0xFFFFFFFF);
            if (canBuy) {
                fateClickBoxes.add(new FateClickBox(nx, ry, nw, nh, FateActionPacket.ACTION_UNLOCK_DIVINITY, n));
            }
        }
        ry += nh + 6;

        // 联机混队互动提示条
        g.fill(rx, ry, rx + rw, ry + 26, 0xCC1E222F);
        g.fill(rx, ry, rx + 2, ry + 26, 0xFF5CE8FF);
        g.drawString(this.font, "§b❖ 联机混队互动：「光暗双生」", rx + 7, ry + 4, 0xFF5CE8FF, false);
        g.drawString(this.font, "§710格内新神与堕神同行：负荷涨幅-20%；新神[R]圣辉脉冲可替堕神队友强压负荷！",
                rx + 7, ry + 15, COL_TEXT_SUB, false);
    }

    private void renderLeftPane(GuiGraphics g, List<QuestCatalog.QuestView> all, QuestSnapshot snap,
                                int contentTop, int contentBot, int mouseX, int mouseY) {
        int listX = guiX + 6;
        int listTop = contentTop + 4;
        int listBot = contentBot - 4;
        int viewH = listBot - listTop;
        int cardW = leftW - 16;

        // 组装需要绘制的项（分组头 + 任务卡片）
        record BuildRow(boolean isHeader, String groupKey, String headerLabel, int headerAccent, QuestCatalog.QuestView quest, int height) {}
        List<BuildRow> rows = new ArrayList<>();

        if (activeTab == TAB_ALL) {
            for (QuestCategory cat : QuestCategory.values()) {
                List<QuestCatalog.QuestView> group = filterByCategory(all, cat, false);
                if (!group.isEmpty()) {
                    boolean collapsed = groupCollapsed.getOrDefault(cat, false);
                    String arrow = collapsed ? "▸ " : "▾ ";
                    rows.add(new BuildRow(true, cat.name(), arrow + cat.getSymbol() + " " + cat.getDisplayName() + " (" + group.size() + ")", cat.getAccentColor(), null, 18));
                    if (!collapsed) {
                        for (QuestCatalog.QuestView q : group) {
                            rows.add(new BuildRow(false, cat.name(), "", cat.getAccentColor(), q, 34));
                        }
                    }
                }
            }
            List<QuestCatalog.QuestView> done = filterCompleted(all);
            if (!done.isEmpty()) {
                String arrow = doneGroupCollapsed ? "▸ " : "▾ ";
                rows.add(new BuildRow(true, "DONE", arrow + "✔ 已完成 (" + done.size() + ")", COL_COMPLETED_BAR, null, 18));
                if (!doneGroupCollapsed) {
                    for (QuestCatalog.QuestView q : done) {
                        rows.add(new BuildRow(false, "DONE", "", COL_COMPLETED_BAR, q, 34));
                    }
                }
            }
        } else if (activeTab == TAB_DONE) {
            for (QuestCatalog.QuestView q : filterCompleted(all)) {
                rows.add(new BuildRow(false, "DONE", "", COL_COMPLETED_BAR, q, 34));
            }
        } else {
            QuestCategory target = switch (activeTab) {
                case TAB_MAIN -> QuestCategory.MAIN;
                case TAB_SIDE -> QuestCategory.SIDE;
                default -> QuestCategory.CONTRACT;
            };
            for (QuestCatalog.QuestView q : filterByCategory(all, target, false)) {
                rows.add(new BuildRow(false, target.name(), "", target.getAccentColor(), q, 34));
            }
        }

        int totalH = 0;
        for (BuildRow r : rows) totalH += r.height + 3;
        leftMaxScroll = Math.max(0, totalH - viewH);
        leftScroll = clampScroll(leftScroll, leftMaxScroll);

        g.enableScissor(guiX + 1, listTop, guiX + leftW - 1, listBot);
        int curY = listTop - (int) leftScroll;

        if (rows.isEmpty()) {
            g.drawCenteredString(this.font, "§8暂无此类任务", guiX + leftW / 2, listTop + 20, COL_TEXT_MUTED);
        }

        for (BuildRow r : rows) {
            int rh = r.height;
            if (curY + rh >= listTop && curY <= listBot) {
                if (r.isHeader) {
                    boolean hov = hit(mouseX, mouseY, listX, curY, cardW, rh);
                    g.fill(listX, curY, listX + cardW, curY + rh, hov ? 0xFF252B40 : COL_BG_GROUP);
                    g.fill(listX, curY, listX + 2, curY + rh, r.headerAccent);
                    g.drawString(this.font, r.headerLabel, listX + 6, curY + 5, r.headerAccent, true);
                    renderedLeftRows.add(new LeftRow(listX, curY, cardW, rh, true, r.groupKey, null));
                } else {
                    QuestCatalog.QuestView q = r.quest;
                    boolean selected = q.id().equals(selectedQuestId);
                    boolean tracked = q.id().equals(snap.trackedQuestId());
                    boolean hov = hit(mouseX, mouseY, listX, curY, cardW, rh);
                    boolean isDone = q.status() == QuestStatus.COMPLETED;

                    int bg = selected ? COL_BG_CARD_SEL : (hov ? COL_BG_CARD_HOV : COL_BG_CARD);
                    int border = selected ? COL_GOLD_BRIGHT : (hov ? 0xFF47506F : 0xFF262C42);
                    g.fill(listX, curY, listX + cardW, curY + rh, border);
                    g.fill(listX + 1, curY + 1, listX + cardW - 1, curY + rh - 1, bg);

                    // 左侧分类色条
                    int barColor = isDone ? COL_COMPLETED_BAR : q.category().getAccentColor();
                    g.fill(listX + 1, curY + 1, listX + 3, curY + rh - 1, barColor);

                    // 追踪菱形图标
                    String mark = tracked ? "◆" : "◇";
                    int markCol = tracked ? COL_GOLD_BRIGHT : (isDone ? COL_DONE : COL_TEXT_MUTED);
                    g.drawString(this.font, mark, listX + 7, curY + 6, markCol, tracked);

                    // 标题
                    int maxTitleW = cardW - 24;
                    String titleStr = this.font.plainSubstrByWidth(q.title(), maxTitleW);
                    int titleCol = selected ? 0xFFFFFFFF : (isDone ? COL_TEXT_SUB : COL_TEXT_MAIN);
                    g.drawString(this.font, titleStr, listX + 19, curY + 6, titleCol, false);

                    // 副标题：地点 · 进度
                    String sub = q.location() + " · " + q.shortProgress();
                    String subStr = this.font.plainSubstrByWidth(sub, maxTitleW);
                    int subCol = isDone ? COL_DONE : (q.status() == QuestStatus.UNDISCOVERED ? COL_TEXT_MUTED : COL_TEXT_SUB);
                    g.drawString(this.font, subStr, listX + 19, curY + 19, subCol, false);

                    renderedLeftRows.add(new LeftRow(listX, curY, cardW, rh, false, r.groupKey, q));
                }
            }
            curY += rh + 3;
        }
        g.disableScissor();

        // 细滚动条
        if (leftMaxScroll > 0) {
            drawScrollbar(g, guiX + leftW - 5, listTop, viewH, (int) leftScroll, leftMaxScroll, totalH);
        }
    }

    private void renderRightPane(GuiGraphics g, QuestCatalog.QuestView q, QuestSnapshot snap,
                                 int contentTop, int contentBot, int mouseX, int mouseY) {
        int rx = guiX + leftW + 10;
        int rw = guiW - leftW - 22;
        int headerY = contentTop + 8;

        // 1. 固定卷宗头部（图标框 + 分类 + 标题 + 元数据 + 操作按钮）
        int iconBox = 26;
        g.fill(rx, headerY, rx + iconBox, headerY + iconBox, COL_GOLD_DIM);
        g.fill(rx + 1, headerY + 1, rx + iconBox - 1, headerY + iconBox - 1, 0xFF10141F);
        g.renderItem(q.icon(), rx + 5, headerY + 5);

        // 右上角操作按钮：追踪任务
        boolean isTracked = q.id().equals(snap.trackedQuestId());
        String trackLabel = isTracked ? "✔ 追踪中" : "◆ 追踪任务";
        trackBtnW = this.font.width(trackLabel) + 12;
        trackBtnH = 16;
        trackBtnX = rx + rw - trackBtnW;
        trackBtnY = headerY;
        boolean hovTrack = hit(mouseX, mouseY, trackBtnX, trackBtnY, trackBtnW, trackBtnH);
        g.fill(trackBtnX, trackBtnY, trackBtnX + trackBtnW, trackBtnY + trackBtnH, isTracked ? COL_GOLD_BRIGHT : COL_GOLD_DIM);
        g.fill(trackBtnX + 1, trackBtnY + 1, trackBtnX + trackBtnW - 1, trackBtnY + trackBtnH - 1,
                isTracked ? 0xFF2B2616 : (hovTrack ? 0xFF2D3550 : 0xFF1D2234));
        g.drawCenteredString(this.font, trackLabel, trackBtnX + trackBtnW / 2, trackBtnY + 4,
                isTracked ? COL_GOLD_BRIGHT : COL_TEXT_MAIN);

        // 若双结局都解锁，则在追踪按钮下方绘制「⇄ 切换结局」按钮
        if (q.hasBranchingEnding() && q.ending1Unlocked() && q.ending2Unlocked()) {
            String endLabel = "⇄ 切换结局";
            endingBtnW = this.font.width(endLabel) + 12;
            endingBtnH = 15;
            endingBtnX = rx + rw - endingBtnW;
            endingBtnY = headerY + 19;
            endingBtnVisible = true;
            boolean hovEnd = hit(mouseX, mouseY, endingBtnX, endingBtnY, endingBtnW, endingBtnH);
            g.fill(endingBtnX, endingBtnY, endingBtnX + endingBtnW, endingBtnY + endingBtnH, COL_GOLD_DIM);
            g.fill(endingBtnX + 1, endingBtnY + 1, endingBtnX + endingBtnW - 1, endingBtnY + endingBtnH - 1,
                    hovEnd ? 0xFF343E63 : 0xFF1F263B);
            g.drawCenteredString(this.font, "§e" + endLabel, endingBtnX + endingBtnW / 2, endingBtnY + 3, 0xFFFFFFFF);
        }

        int textMaxW = rw - iconBox - 10 - Math.max(trackBtnW, endingBtnVisible ? endingBtnW : 0) - 6;
        String catTag = q.category().getSymbol() + " " + q.category().getShortTag() + " · " + q.status().getLabel();
        g.drawString(this.font, catTag, rx + iconBox + 7, headerY, q.status() == QuestStatus.COMPLETED ? COL_DONE : q.category().getAccentColor(), false);

        String titleTrim = this.font.plainSubstrByWidth(q.title(), Math.max(60, textMaxW));
        g.drawString(this.font, titleTrim, rx + iconBox + 7, headerY + 11, COL_GOLD_BRIGHT, true);

        int metaY = headerY + iconBox + 4;
        String meta = "委托：" + q.giver() + "  ·  地点：" + q.location() + "  ·  建议：" + q.recommendedGear();
        g.drawString(this.font, this.font.plainSubstrByWidth(meta, rw), rx, metaY, COL_TEXT_SUB, false);

        // 装饰分割线（带中央菱形）
        int divY = metaY + 12;
        int midX = rx + rw / 2;
        g.fill(rx, divY, midX - 6, divY + 1, COL_GOLD_DIM);
        g.fill(midX + 6, divY, rx + rw, divY + 1, COL_GOLD_DIM);
        g.drawCenteredString(this.font, "◆", midX, divY - 3, COL_GOLD_BRIGHT);

        // 2. 可滚动卷宗正文
        int bodyTop = divY + 7;
        int bodyBot = contentBot - 6;
        int viewH = bodyBot - bodyTop;
        int bodyW = rw - 6;

        // 预计算内容总高度
        int contentH = measureRightContentHeight(q, bodyW);
        rightMaxScroll = Math.max(0, contentH - viewH);
        rightScroll = clampScroll(rightScroll, rightMaxScroll);

        g.enableScissor(rx - 2, bodyTop, rx + rw + 2, bodyBot);
        int cy = bodyTop - (int) rightScroll;

        // A. ◆ 任务目标
        g.drawString(this.font, "◆ 任务目标", rx, cy, COL_GOLD_BRIGHT, true);
        cy += 12;

        // 活跃目标高亮框
        for (QuestCatalog.ObjectiveLine line : q.objectives()) {
            if (line.active()) {
                List<FormattedCharSequence> wrapped = this.font.split(Component.literal("◆ " + line.text()), bodyW - 12);
                int boxH = wrapped.size() * 10 + 8;
                g.fill(rx, cy, rx + bodyW, cy + boxH, COL_GOLD_DIM);
                g.fill(rx + 1, cy + 1, rx + bodyW - 1, cy + boxH - 1, COL_BG_CALLOUT);
                int oy = cy + 4;
                for (FormattedCharSequence seq : wrapped) {
                    g.drawString(this.font, seq, rx + 6, oy, COL_ACTIVE, false);
                    oy += 10;
                }
                cy += boxH + 4;
            }
        }
        // 已完成或后续目标列表
        for (QuestCatalog.ObjectiveLine line : q.objectives()) {
            if (line.active()) continue;
            String prefix = line.done() ? "✔ " : "○ ";
            int col = line.done() ? COL_DONE : COL_TEXT_MUTED;
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(prefix + line.text()), bodyW - 8);
            for (FormattedCharSequence seq : wrapped) {
                g.drawString(this.font, seq, rx + 4, cy, col, false);
                cy += 10;
            }
            cy += 2;
        }
        cy += 6;

        // B. 命运分支与结局史册卡片（仅分支任务显示）
        if (q.hasBranchingEnding()) {
            int unlockedCount = (q.ending1Unlocked() ? 1 : 0) + (q.ending2Unlocked() ? 1 : 0);
            int borderCol = q.activeEnding() == 1 ? COL_ENDING1 : (q.activeEnding() == 2 ? COL_ENDING2 : COL_GOLD_DIM);
            String endTitle;
            String endDesc;
            if (q.activeEnding() == 1) {
                endTitle = "★ 命运分支与结局史册 · 已铭刻结局一（" + unlockedCount + "/2）";
                endDesc = "你挥剑护下了疯狂大鸟，并肩击溃暴怒村民，获赠「回旋舞的遗羽」。";
            } else if (q.activeEnding() == 2) {
                endTitle = "★ 命运分支与结局史册 · 已铭刻结局二（" + unlockedCount + "/2）";
                endDesc = "你选择了袖手旁观，大鸟命丧案板，村民赠予你丰盛烤鸟晚宴谢礼。";
            } else {
                endTitle = "◇ 命运分支与结局史册 · 尚未揭晓（" + unlockedCount + "/2）";
                endDesc = "在案板前的最终抉择，将永久改写这段支线的结局并铭刻于此。";
            }
            List<FormattedCharSequence> descLines = this.font.split(Component.literal(endDesc), bodyW - 12);
            int cardH = 15 + descLines.size() * 10 + 6;
            g.fill(rx, cy, rx + bodyW, cy + cardH, borderCol);
            g.fill(rx + 1, cy + 1, rx + bodyW - 1, cy + cardH - 1, 0xFF141926);
            g.drawString(this.font, endTitle, rx + 6, cy + 4, borderCol, false);
            int dy = cy + 16;
            for (FormattedCharSequence seq : descLines) {
                g.drawString(this.font, seq, rx + 6, dy, COL_TEXT_MAIN, false);
                dy += 10;
            }
            cy += cardH + 8;
        }

        // C. ▍ 冒险手记
        g.drawString(this.font, "▍ 冒险手记", rx, cy, COL_GOLD_BRIGHT, true);
        cy += 12;
        for (QuestCatalog.ChronicleEntry entry : q.chronicles()) {
            g.drawString(this.font, "— " + entry.heading() + " —", rx + 2, cy, 0xFFD9C07A, false);
            cy += 11;
            List<FormattedCharSequence> lines = this.font.split(Component.literal(entry.body()), bodyW - 8);
            for (FormattedCharSequence seq : lines) {
                g.drawString(this.font, seq, rx + 4, cy, COL_TEXT_MAIN, false);
                cy += 10;
            }
            cy += 6;
        }

        // D. ▍ 任务奖励与关键物品
        g.drawString(this.font, "▍ 任务奖励与关键物品", rx, cy, COL_GOLD_BRIGHT, true);
        cy += 13;
        int sx = rx + 2;
        for (ItemStack st : q.rewards()) {
            g.fill(sx - 1, cy - 1, sx + 17, cy + 17, COL_GOLD_DIM);
            g.fill(sx, cy, sx + 16, cy + 16, 0xFF111520);
            g.renderItem(st, sx, cy);
            g.renderItemDecorations(this.font, st, sx, cy);
            // 仅当槽位可见于 scissor 区域内时注册 tooltip 命中框
            if (cy + 16 >= bodyTop && cy <= bodyBot) {
                activeRewardSlots.add(new RewardSlot(sx, cy, st));
            }
            sx += 22;
        }

        g.disableScissor();

        // 右侧细滚动条
        if (rightMaxScroll > 0) {
            drawScrollbar(g, rx + rw - 1, bodyTop, viewH, (int) rightScroll, rightMaxScroll, contentH);
        }
    }

    private int measureRightContentHeight(QuestCatalog.QuestView q, int bodyW) {
        int h = 12; // ◆ 任务目标
        for (QuestCatalog.ObjectiveLine line : q.objectives()) {
            if (line.active()) {
                int n = this.font.split(Component.literal("◆ " + line.text()), bodyW - 12).size();
                h += n * 10 + 8 + 4;
            }
        }
        for (QuestCatalog.ObjectiveLine line : q.objectives()) {
            if (!line.active()) {
                String prefix = line.done() ? "✔ " : "○ ";
                h += this.font.split(Component.literal(prefix + line.text()), bodyW - 8).size() * 10 + 2;
            }
        }
        h += 6;
        if (q.hasBranchingEnding()) {
            String endDesc = q.activeEnding() == 1
                    ? "你挥剑护下了疯狂大鸟，并肩击溃暴怒村民，获赠「回旋舞的遗羽」。"
                    : (q.activeEnding() == 2
                    ? "你选择了袖手旁观，大鸟命丧案板，村民赠予你丰盛烤鸟晚宴谢礼。"
                    : "在案板前的最终抉择，将永久改写这段支线的结局并铭刻于此。");
            int n = this.font.split(Component.literal(endDesc), bodyW - 12).size();
            h += 15 + n * 10 + 6 + 8;
        }
        h += 12; // ▍ 冒险手记
        for (QuestCatalog.ChronicleEntry entry : q.chronicles()) {
            h += 11;
            h += this.font.split(Component.literal(entry.body()), bodyW - 8).size() * 10 + 6;
        }
        h += 13 + 22; // ▍ 任务奖励与关键物品
        return h;
    }

    private void drawCornerBracket(GuiGraphics g, int x, int y, int dx, int dy) {
        int len = 8;
        int xEnd = x + dx * len;
        int yEnd = y + dy * len;
        g.fill(Math.min(x, xEnd), y, Math.max(x, xEnd) + 1, y + 1, COL_GOLD_BRIGHT);
        g.fill(x, Math.min(y, yEnd), x + 1, Math.max(y, yEnd) + 1, COL_GOLD_BRIGHT);
    }

    private void drawScrollbar(GuiGraphics g, int x, int top, int viewH, int scroll, int maxScroll, int totalH) {
        g.fill(x, top, x + 3, top + viewH, 0xFF1A1F2E);
        int thumbH = Math.max(16, (int) ((viewH / (float) Math.max(1, totalH)) * viewH));
        int thumbTravel = Math.max(1, viewH - thumbH);
        int thumbY = top + (int) ((scroll / (float) Math.max(1, maxScroll)) * thumbTravel);
        g.fill(x, thumbY, x + 3, thumbY + thumbH, COL_GOLD_DIM);
    }

    private void toggleTrackSelected() {
        if (selectedQuestId != null && !selectedQuestId.isEmpty()) {
            toggleTrackQuest(selectedQuestId);
        }
    }

    private void toggleTrackQuest(String questId) {
        String current = ClientQuestData.getSnapshot().trackedQuestId();
        String next = questId.equals(current) ? "" : questId;
        ClientQuestData.setTrackedQuestLocal(next);
        ModNetwork.sendToServer(new TrackQuestPacket(next));
    }

    private void moveSelection(int dir) {
        List<QuestCatalog.QuestView> visible = new ArrayList<>();
        for (LeftRow row : renderedLeftRows) {
            if (!row.isHeader && row.quest != null) visible.add(row.quest);
        }
        if (visible.isEmpty()) return;
        int idx = 0;
        for (int i = 0; i < visible.size(); i++) {
            if (visible.get(i).id().equals(selectedQuestId)) {
                idx = i;
                break;
            }
        }
        int nextIdx = Math.max(0, Math.min(visible.size() - 1, idx + dir));
        selectedQuestId = visible.get(nextIdx).id();
        rightScroll = 0;
    }

    private static List<QuestCatalog.QuestView> filterByCategory(List<QuestCatalog.QuestView> all, QuestCategory cat, boolean includeDone) {
        List<QuestCatalog.QuestView> out = new ArrayList<>();
        for (QuestCatalog.QuestView q : all) {
            if (q.category() == cat && (includeDone || q.status() != QuestStatus.COMPLETED)) {
                out.add(q);
            }
        }
        return out;
    }

    private static List<QuestCatalog.QuestView> filterCompleted(List<QuestCatalog.QuestView> all) {
        List<QuestCatalog.QuestView> out = new ArrayList<>();
        for (QuestCatalog.QuestView q : all) {
            if (q.status() == QuestStatus.COMPLETED) out.add(q);
        }
        return out;
    }

    private static QuestCatalog.QuestView findQuest(List<QuestCatalog.QuestView> all, String id) {
        if (id == null) return null;
        for (QuestCatalog.QuestView q : all) {
            if (q.id().equals(id)) return q;
        }
        return null;
    }

    private static double clampScroll(double val, int max) {
        if (val < 0) return 0;
        if (val > max) return max;
        return val;
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
