package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * 赫拉克勒斯的 12 试炼 · 独立 RPG 冒险任务日志界面（按 J 键或右键《十二试炼日志》打开）
 * 支持完整章节时间轴、实时任务状态、双结局史册铭刻与奖励物品悬停预览。
 */
public class TrialJournalScreen extends Screen {
    private static final int ENTRY_COUNT = 6;

    // 暗黑金纹 RPG 配色板
    private static final int COL_BG_OUTER = 0xF4121521;
    private static final int COL_BG_LEFT = 0xEE181C2C;
    private static final int COL_BG_RIGHT = 0xEE1C2032;
    private static final int COL_BG_CALLOUT = 0xCC25221A;
    private static final int COL_GOLD_BRIGHT = 0xFFE6C25A;
    private static final int COL_GOLD_DIM = 0xFF8C6B23;
    private static final int COL_GOLD_DARK = 0xFF4A3812;
    private static final int COL_TEXT_MAIN = 0xFFF2EDE0;
    private static final int COL_TEXT_SUB = 0xFFB8B0A0;
    private static final int COL_TEXT_MUTED = 0xFF72788A;
    private static final int COL_DONE = 0xFF4CE08A;
    private static final int COL_ACTIVE = 0xFFFFD452;
    private static final int COL_ENDING1 = 0xFF5CE8FF;
    private static final int COL_ENDING2 = 0xFF6EF08E;

    private int guiX, guiY, guiW, guiH;
    private int leftW;
    private int selectedEntry = 0;
    private int viewedEnding = 0; // 若解锁了双结局，可切换查看 1 或 2

    private final List<RewardSlot> activeRewardSlots = new ArrayList<>();

    private record RewardSlot(int x, int y, ItemStack stack) {}

    public TrialJournalScreen() {
        super(Component.literal("十二试炼 · 冒险任务日志"));
    }

    @Override
    protected void init() {
        super.init();
        this.guiW = Math.min(420, this.width - 20);
        this.guiH = Math.min(258, this.height - 20);
        this.guiX = (this.width - this.guiW) / 2;
        this.guiY = (this.height - this.guiH) / 2;
        this.leftW = Math.max(132, (int) (this.guiW * 0.35));

        // 自动聚焦到玩家当前进行中的节点（若已通关则聚焦最终结局页）
        int st = ClientQuestData.birdStage;
        this.selectedEntry = Math.max(0, Math.min(ENTRY_COUNT - 1, st));
        if (ClientQuestData.birdEnding == 1 || ClientQuestData.birdEnding == 2) {
            this.viewedEnding = ClientQuestData.birdEnding;
        } else if (ClientQuestData.ending1Unlocked) {
            this.viewedEnding = 1;
        } else if (ClientQuestData.ending2Unlocked) {
            this.viewedEnding = 2;
        } else {
            this.viewedEnding = 0;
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
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int listX = guiX + 8;
            int listY = guiY + 52;
            int itemH = 29;
            int itemW = leftW - 16;
            for (int i = 0; i < ENTRY_COUNT; i++) {
                int iy = listY + i * (itemH + 3);
                if (mouseX >= listX && mouseX <= listX + itemW && mouseY >= iy && mouseY <= iy + itemH) {
                    this.selectedEntry = i;
                    return true;
                }
            }
            // 双结局切换按钮点击检测
            if (selectedEntry == 5 && ClientQuestData.ending1Unlocked && ClientQuestData.ending2Unlocked) {
                int btnX = guiX + guiW - 102;
                int btnY = guiY + 42;
                if (mouseX >= btnX && mouseX <= btnX + 92 && mouseY >= btnY && mouseY <= btnY + 16) {
                    this.viewedEnding = (this.viewedEnding == 1) ? 2 : 1;
                    return true;
                }
            }
            // 关闭按钮点击检测
            int closeX = guiX + guiW - 22;
            int closeY = guiY + 9;
            if (mouseX >= closeX && mouseX <= closeX + 14 && mouseY >= closeY && mouseY <= closeY + 14) {
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        activeRewardSlots.clear();

        // 1. 外框与暗金双层边框
        g.fill(guiX - 2, guiY - 2, guiX + guiW + 2, guiY + guiH + 2, COL_GOLD_DARK);
        g.fill(guiX - 1, guiY - 1, guiX + guiW + 1, guiY + guiH + 1, COL_GOLD_BRIGHT);
        g.fill(guiX, guiY, guiX + guiW, guiY + guiH, COL_BG_OUTER);

        // 四角古希腊金纹装饰点
        drawCornerGem(g, guiX + 2, guiY + 2);
        drawCornerGem(g, guiX + guiW - 5, guiY + 2);
        drawCornerGem(g, guiX + 2, guiY + guiH - 5);
        drawCornerGem(g, guiX + guiW - 5, guiY + guiH - 5);

        // 2. 顶部标题栏
        int headerH = 32;
        g.fill(guiX + 1, guiY + 1, guiX + guiW - 1, guiY + headerH, 0xFF1D2235);
        g.fill(guiX + 1, guiY + headerH, guiX + guiW - 1, guiY + headerH + 1, COL_GOLD_DIM);

        g.renderItem(new ItemStack(ModItems.TRIAL_JOURNAL.get()), guiX + 8, guiY + 8);
        g.drawString(this.font, "§6§l赫拉克勒斯的 12 试炼 §7· §f冒险任务日志", guiX + 28, guiY + 8, COL_TEXT_MAIN, true);

        // 进度条与当前结局徽章
        int completedNodes = Math.min(ENTRY_COUNT, ClientQuestData.birdStage);
        int pct = (int) ((completedNodes / (float) ENTRY_COUNT) * 100);
        String badge = getEndingHeaderBadge();
        g.drawString(this.font, "§7进度 " + completedNodes + "/" + ENTRY_COUNT + " (" + pct + "%)  " + badge, guiX + 28, guiY + 19, COL_TEXT_SUB, false);

        // 右上角关闭按钮
        int closeX = guiX + guiW - 22;
        int closeY = guiY + 9;
        boolean hoverClose = mouseX >= closeX && mouseX <= closeX + 14 && mouseY >= closeY && mouseY <= closeY + 14;
        g.fill(closeX, closeY, closeX + 14, closeY + 14, hoverClose ? 0xFF8C2424 : 0xFF2B3046);
        g.drawCenteredString(this.font, "×", closeX + 7, closeY + 3, 0xFFFFFFFF);

        // 3. 左侧章节时间轴面板
        int contentTop = guiY + headerH + 1;
        int contentBot = guiY + guiH - 16;
        g.fill(guiX + 1, contentTop, guiX + leftW, contentBot, COL_BG_LEFT);
        g.fill(guiX + leftW, contentTop, guiX + leftW + 1, contentBot, COL_GOLD_DIM);

        g.drawString(this.font, "§e✦ 第二试炼：疯狂大鸟", guiX + 10, contentTop + 6, COL_GOLD_BRIGHT, true);

        int listX = guiX + 8;
        int listY = guiY + 52;
        int itemH = 29;
        int itemW = leftW - 16;

        // 竖向时间轴连线
        g.fill(listX + 10, listY + 14, listX + 11, listY + (ENTRY_COUNT - 1) * (itemH + 3) + 14, 0xFF3E4663);

        for (int i = 0; i < ENTRY_COUNT; i++) {
            int iy = listY + i * (itemH + 3);
            boolean hovered = mouseX >= listX && mouseX <= listX + itemW && mouseY >= iy && mouseY <= iy + itemH;
            boolean selected = (i == this.selectedEntry);
            int status = getNodeStatus(i); // 0=locked, 1=active, 2=done

            int bgCol = selected ? 0xFF28304C : (hovered ? 0xFF21273D : 0xFF171B2A);
            int borderCol = selected ? COL_GOLD_BRIGHT : (status == 1 ? COL_GOLD_DIM : 0xFF2B324B);
            g.fill(listX, iy, listX + itemW, iy + itemH, borderCol);
            g.fill(listX + 1, iy + 1, listX + itemW - 1, iy + itemH - 1, bgCol);

            // 状态圆点 / 图标
            String dot;
            int dotCol;
            if (i == 5 && ClientQuestData.birdEnding > 0) {
                dot = "★";
                dotCol = (ClientQuestData.birdEnding == 1) ? COL_ENDING1 : COL_ENDING2;
            } else if (status == 2) {
                dot = "✔";
                dotCol = COL_DONE;
            } else if (status == 1) {
                dot = "▶";
                dotCol = COL_ACTIVE;
            } else {
                dot = "●";
                dotCol = COL_TEXT_MUTED;
            }
            g.drawString(this.font, dot, listX + 6, iy + 6, dotCol, true);

            String shortTitle = getEntryShortTitle(i, status);
            String subTag = getEntrySubTag(i, status);
            int titleCol = (status == 0) ? COL_TEXT_MUTED : (selected ? 0xFFFFFFFF : COL_TEXT_MAIN);
            g.drawString(this.font, shortTitle, listX + 18, iy + 5, titleCol, false);
            g.drawString(this.font, subTag, listX + 18, iy + 16, status == 1 ? COL_ACTIVE : COL_TEXT_MUTED, false);
        }

        // 4. 右侧详情日志页
        int rightX = guiX + leftW + 1;
        int rightW = guiW - leftW - 2;
        g.fill(rightX, contentTop, guiX + guiW - 1, contentBot, COL_BG_RIGHT);
        renderDetailPage(g, rightX + 10, contentTop + 8, rightW - 20, contentBot - contentTop - 16, mouseX, mouseY);

        // 5. 底部快捷提示栏
        g.fill(guiX + 1, contentBot, guiX + guiW - 1, contentBot + 1, 0xFF2B324B);
        g.fill(guiX + 1, contentBot + 1, guiX + guiW - 1, guiY + guiH - 1, 0xFF151826);
        g.drawString(this.font, "§7点击左侧节点翻阅历史日志  |  按 §e[J] §7或 §e[ESC] §7关闭", guiX + 10, contentBot + 4, COL_TEXT_MUTED, false);

        // 6. 悬停物品原生 Tooltip
        for (RewardSlot slot : activeRewardSlots) {
            if (mouseX >= slot.x && mouseX <= slot.x + 16 && mouseY >= slot.y && mouseY <= slot.y + 16) {
                g.renderTooltip(this.font, slot.stack, mouseX, mouseY);
            }
        }
    }

    private void renderDetailPage(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY) {
        int idx = this.selectedEntry;
        int status = getNodeStatus(idx);

        // 顶部图标与标题
        ItemStack icon = getEntryIcon(idx);
        g.fill(x, y, x + 22, y + 22, COL_GOLD_DIM);
        g.fill(x + 1, y + 1, x + 21, y + 21, 0xFF121624);
        g.renderItem(icon, x + 3, y + 3);

        String title = getEntryFullTitle(idx, status);
        g.drawString(this.font, title, x + 28, y + 2, COL_GOLD_BRIGHT, true);

        String pill = getStatusPill(idx, status);
        g.drawString(this.font, pill, x + 28, y + 13, COL_TEXT_SUB, false);

        // 若双结局都已解锁且正在查看结局页，显示切换按钮
        if (idx == 5 && ClientQuestData.ending1Unlocked && ClientQuestData.ending2Unlocked) {
            int btnX = guiX + guiW - 102;
            int btnY = guiY + 42;
            boolean hov = mouseX >= btnX && mouseX <= btnX + 92 && mouseY >= btnY && mouseY <= btnY + 16;
            g.fill(btnX, btnY, btnX + 92, btnY + 16, COL_GOLD_DIM);
            g.fill(btnX + 1, btnY + 1, btnX + 91, btnY + 15, hov ? 0xFF343E63 : 0xFF212842);
            g.drawCenteredString(this.font, "§e切换查看另一结局", btnX + 46, btnY + 4, 0xFFFFFFFF);
        }

        int curY = y + 28;
        g.fill(x, curY, x + w, curY + 1, 0xFF333A54);
        curY += 6;

        // 醒目的【当前目标 / 史册铭刻】框
        String objective = getEntryObjective(idx, status);
        List<FormattedCharSequence> objLines = this.font.split(Component.literal(objective), w - 12);
        int objBoxH = Math.max(20, objLines.size() * 10 + 10);
        int boxBorder = (idx == 5 && ClientQuestData.birdEnding == 1) ? COL_ENDING1
                : (idx == 5 && ClientQuestData.birdEnding == 2) ? COL_ENDING2 : COL_GOLD_DIM;
        g.fill(x, curY, x + w, curY + objBoxH, boxBorder);
        g.fill(x + 1, curY + 1, x + w - 1, curY + objBoxH - 1, COL_BG_CALLOUT);
        int oy = curY + 5;
        for (FormattedCharSequence line : objLines) {
            g.drawString(this.font, line, x + 6, oy, COL_TEXT_MAIN, false);
            oy += 10;
        }
        curY += objBoxH + 8;

        // 【冒险日志 · 剧情纪实】正文
        g.drawString(this.font, "§6▍ 冒险日志 · 剧情纪实", x, curY, COL_GOLD_BRIGHT, false);
        curY += 12;

        String body = getEntryJournalText(idx, status);
        List<FormattedCharSequence> bodyLines = this.font.split(Component.literal(body), w - 4);
        int maxBodyY = y + h - 30;
        for (FormattedCharSequence line : bodyLines) {
            if (curY + 10 > maxBodyY) break;
            g.drawString(this.font, line, x + 2, curY, status == 0 ? COL_TEXT_MUTED : COL_TEXT_MAIN, false);
            curY += 10;
        }

        // 底部【关键物品 / 奖励预览】栏
        int footY = y + h - 24;
        g.fill(x, footY - 4, x + w, footY - 3, 0xFF2B324B);
        g.drawString(this.font, "§7关键物品 / 奖励：", x, footY + 4, COL_TEXT_SUB, false);
        List<ItemStack> rewards = getEntryRewards(idx);
        int rx = x + 86;
        for (ItemStack st : rewards) {
            g.fill(rx - 1, footY - 1, rx + 17, footY + 17, 0xFF474F6E);
            g.fill(rx, footY, rx + 16, footY + 16, 0xFF141824);
            g.renderItem(st, rx, footY);
            g.renderItemDecorations(this.font, st, rx, footY);
            activeRewardSlots.add(new RewardSlot(rx, footY, st));
            rx += 22;
        }
    }

    private void drawCornerGem(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 3, y + 3, COL_GOLD_BRIGHT);
    }

    private int getNodeStatus(int idx) {
        int st = ClientQuestData.birdStage;
        if (idx < st) return 2; // 已完成
        if (idx == st) return 1; // 当前进行中
        return 0; // 未解锁
    }

    private String getEndingHeaderBadge() {
        if (ClientQuestData.ending1Unlocked && ClientQuestData.ending2Unlocked) {
            return "§b✦ 双结局全收集";
        }
        if (ClientQuestData.birdEnding == 1) return "§b★ 已达成：结局一·救赎";
        if (ClientQuestData.birdEnding == 2) return "§a★ 已达成：结局二·晚宴";
        return "§8○ 结局尚未揭晓";
    }

    private String getEntryShortTitle(int idx, int status) {
        return switch (idx) {
            case 0 -> "01 到达村庄";
            case 1 -> "02 搜集线索";
            case 2 -> "03 与大鸟对峙";
            case 3 -> "04 大鸟的忏悔";
            case 4 -> "05 案板求救";
            default -> {
                if (ClientQuestData.birdEnding == 1) yield "结局一：救下大鸟";
                if (ClientQuestData.birdEnding == 2) yield "结局二：村庄晚宴";
                yield "06 命运分叉";
            }
        };
    }

    private String getEntrySubTag(int idx, int status) {
        if (idx == 5 && ClientQuestData.birdEnding > 0) {
            return ClientQuestData.birdEnding == 1 ? "§b已铭刻 · 复仇友军线" : "§a已铭刻 · 村民馈赠线";
        }
        return switch (status) {
            case 2 -> "§a已完成";
            case 1 -> "§e进行中";
            default -> "§8未解锁";
        };
    }

    private ItemStack getEntryIcon(int idx) {
        return switch (idx) {
            case 0 -> new ItemStack(Items.CAULDRON);
            case 1 -> new ItemStack(ModItems.BLOODIED_FEATHER.get());
            case 2 -> new ItemStack(ModItems.CRAZY_BIRD_SPAWN_EGG.get());
            case 3 -> new ItemStack(Items.FEATHER);
            case 4 -> new ItemStack(Items.IRON_AXE);
            default -> {
                int show = viewedEnding > 0 ? viewedEnding : ClientQuestData.birdEnding;
                if (show == 1) yield new ItemStack(ModItems.BIRD_BLESSING_CHARM.get());
                if (show == 2) yield new ItemStack(ModItems.VILLAGER_FEAST_BUNDLE.get());
                yield new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get());
            }
        };
    }

    private String getEntryFullTitle(int idx, int status) {
        return switch (idx) {
            case 0 -> "第一章 · 到达村庄：鸡飞狗跳的惨状";
            case 1 -> "第二章 · 搜集线索：林中沾血的飞羽";
            case 2 -> "第三章 · 与大鸟对峙：绝望的回旋舞";
            case 3 -> "第四章 · 大鸟的忏悔：昔日山林记忆";
            case 4 -> "第五章 · 回报村民：案板上的求救";
            default -> {
                int show = viewedEnding > 0 ? viewedEnding : ClientQuestData.birdEnding;
                if (show == 1) yield "最终结局一 · 重获自由的轻灵回旋舞";
                if (show == 2) yield "最终结局二 · 村庄的丰盛烤鸟晚宴";
                yield "最终章 · 命运的分叉路口（未揭晓）";
            }
        };
    }

    private String getStatusPill(int idx, int status) {
        if (idx == 5 && ClientQuestData.birdEnding > 0) {
            int show = viewedEnding > 0 ? viewedEnding : ClientQuestData.birdEnding;
            return show == 1 ? "§b【已载入史册 · 结局一：救下大鸟】" : "§a【已载入史册 · 结局二：村民谢礼】";
        }
        return switch (status) {
            case 2 -> "§a● 状态：已记录入日志";
            case 1 -> "§e▶ 状态：当前活跃目标";
            default -> "§8○ 状态：尚未抵达此剧情节点";
        };
    }

    private String getEntryObjective(int idx, int status) {
        return switch (idx) {
            case 0 -> status >= 2
                    ? "§a✔ 已听取村民关于锅里排泄物、被毁庄稼与拆散鸡圈的投诉。"
                    : "§e▶ 目标：寻找任意村庄（或村民），右键与村民对话打听捣乱异象。";
            case 1 -> {
                if (status >= 2) yield "§a✔ 已查明真相并从羽毛堆里找到「沾血的飞羽」！";
                String potMark = ClientQuestData.inspectedPot ? "§a[✔]" : "§e[ ]";
                yield "§e▶ 目标：" + potMark + " §f右键调查村民旁的炼药锅（或集齐羽毛×4、鸡蛋×2、小麦/种子×4），再次右键村民回报！";
            }
            case 2 -> status >= 2
                    ? "§a✔ 已直面疯狂大鸟，听完它失去鸟妹的悲愤独白并展开激战！"
                    : "§e▶ 目标：找一片空地，右键使用「沾血的飞羽」引出疯狂大鸟并击败它！";
            case 3 -> status >= 2
                    ? "§a✔ 见证了力竭倒地的疯狂大鸟回忆往昔、深深忏悔。"
                    : "§7将疯狂大鸟的生命值打至 1 点，触发它的濒死忏悔独白。";
            case 4 -> status >= 2
                    ? "§a✔ 你已在案板前做出了自己的命运抉择！"
                    : "§e▶ 命运抉择：§a攻击围观村民 = 救下大鸟(结局一) §7| §c右键大鸟/等20秒 = 交给村民(结局二)";
            default -> {
                int show = viewedEnding > 0 ? viewedEnding : ClientQuestData.birdEnding;
                if (show == 1) yield "§b★ 你的选择已改写命运：你挥剑救下了大鸟，与它并肩击溃暴怒村民，获赠「回旋舞的遗羽」！";
                if (show == 2) yield "§a★ 你的选择已定格结局：你选择了袖手旁观，大鸟命丧案板，村民赠予你「村民的丰盛谢礼」。";
                yield "§8？ 根据你在案板前的选择，这里将永久铭刻你实际打出的专属结局！";
            }
        };
    }

    private String getEntryJournalText(int idx, int status) {
        if (status == 0 && idx < 5) {
            return "这一页的羊皮纸仍是空白……随着你的调查深入，这段冒险记忆将被逐字铭刻于此。";
        }
        return switch (idx) {
            case 0 -> "踏入村庄时，农人们正气急败坏地围着一口冒着白烟的炼药锅叫骂。锅里不知被什么怪鸟丢了一大坨排泄物，地里的庄稼被啄得七零八落，连鸡圈栅栏都被撞得散了架。村民恳请你帮他们找出罪魁祸首。";
            case 1 -> "顺着锅里残留的排泄物、巨大的羽毛和碎蛋壳，线索直指村庄旁的大山林地。你在沾满泥土的羽毛堆里，意外摸到了一根染着暗红血迹的细小飞羽——这背后似乎藏着村民绝口不提的隐情。";
            case 2 -> "举起沾血的飞羽，疯狂大鸟携着漫天羽暴从天而降！面对你的质问，它嘶哑着吐露真相：它曾是山中无忧无虑的快乐小鸟，每日向钟情的鸟妹高歌、跳起独创的「轻灵回旋舞」；直到村民上山用弹弓打伤了鸟妹，带回村子当了晚饭。绝望与愤怒彻底吞噬了它。";
            case 3 -> "激战过后，疯狂大鸟终于精疲力竭地垂下双翼。眼中的疯癫散去，它轻声回忆起曾经啄野果、喝露水、在晨光中梳理羽毛的快乐日子，对自己发疯迁怒整个村庄的所作所为发出了最后的忏悔。";
            case 4 -> "闻讯赶来的村民们兴奋地围住倒下的大鸟，摩拳擦掌准备把它架上案板、今晚全村大快朵颐！就在屠刀即将落下的一瞬，大鸟突然睁开眼向你发出微弱的求救——此刻，决定它生死的剑握在你手中。";
            default -> {
                int show = viewedEnding > 0 ? viewedEnding : ClientQuestData.birdEnding;
                if (show == 1) {
                    yield "【结局一 · 救赎与复仇】你没有让悲剧重演，挥剑指向了贪婪的村民！围观村民暴怒拔斧扑来，而疯狂大鸟满血挣脱束缚，化作你最可靠的友军，施展回旋舞与你并肩清光了所有暴怒村民。战后它深深鞠躬致谢，留下珍藏秘宝「回旋舞的遗羽」，展翅重返自由的天空。";
                }
                if (show == 2) {
                    yield "【结局二 · 村庄的晚宴】你收起武器，选择了袖手旁观。疯狂大鸟在最后一声悲鸣中倒在了案板上。欢欣鼓舞的村民们为你献上了装满烤鸡肉、绿宝石与丰厚粮食的谢礼。村庄恢复了往日的宁静，只是山林间再也听不到那只快乐小鸟的歌声了……";
                }
                yield "疯狂大鸟的命运尚未落笔。它究竟会在你的剑下重获自由，还是沦为村庄案板上的烤肉？完成第五章「案板求救」后，你亲手打出的结局将永久铭刻在此页！";
            }
        };
    }

    private List<ItemStack> getEntryRewards(int idx) {
        return switch (idx) {
            case 0 -> List.of(new ItemStack(Items.CAULDRON), new ItemStack(ModItems.BIRD_DROPPINGS.get()));
            case 1 -> List.of(new ItemStack(ModItems.BLOODIED_FEATHER.get()), new ItemStack(Items.FEATHER, 4), new ItemStack(Items.EGG, 2));
            case 2 -> List.of(new ItemStack(Items.SHIELD), new ItemStack(Items.WATER_BUCKET));
            case 3 -> List.of(new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()));
            case 4 -> List.of(new ItemStack(ModItems.BIRD_BLESSING_CHARM.get()), new ItemStack(ModItems.VILLAGER_FEAST_BUNDLE.get()));
            default -> {
                int show = viewedEnding > 0 ? viewedEnding : ClientQuestData.birdEnding;
                if (show == 1) yield List.of(new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()), new ItemStack(ModItems.BIRD_BLESSING_CHARM.get()));
                if (show == 2) yield List.of(new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()), new ItemStack(ModItems.VILLAGER_FEAST_BUNDLE.get()), new ItemStack(Items.COOKED_CHICKEN, 16));
                yield List.of(new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()));
            }
        };
    }
}
