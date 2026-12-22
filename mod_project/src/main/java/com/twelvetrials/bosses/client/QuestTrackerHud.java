package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.quest.QuestCatalog;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * 屏幕常驻 RPG 任务追踪 HUD 与顶部提示横幅（模仿《巫师 3》与《上古卷轴》）。
 */
public class QuestTrackerHud {
    private static final long TOAST_DURATION_MS = 4500L;
    private static final long TOAST_FADE_IN_MS = 400L;
    private static final long TOAST_FADE_OUT_MS = 700L;

    public static final IGuiOverlay OVERLAY = (gui, g, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;

        Font font = mc.font;
        QuestSnapshot snap = ClientQuestData.getSnapshot();

        // A. 右上角追踪任务面板（仅在游戏画面无打开界面时显示）
        if (mc.screen == null && snap.trackedQuestId() != null && !snap.trackedQuestId().isEmpty()) {
            QuestCatalog.QuestView tracked = QuestCatalog.findById(snap, snap.trackedQuestId(), 0);
            if (tracked != null) {
                renderTracker(g, font, screenWidth, tracked);
            }
        }

        // B. 顶部中央任务提示横幅（上古卷轴 / 巫师 3 风格）
        renderToast(g, font, screenWidth);
    };

    private static void renderTracker(GuiGraphics g, Font font, int screenWidth, QuestCatalog.QuestView q) {
        int boxW = 162;
        int rightEdge = screenWidth - 8;
        int x = rightEdge - boxW;
        int y = 10;

        QuestCatalog.ObjectiveLine obj = q.getPrimaryActiveObjective();
        String objText = obj != null ? "◆ " + obj.text() : "◆ 已完成";
        List<FormattedCharSequence> objLines = font.split(Component.literal(objText), boxW - 16);
        int shownObjLines = Math.min(2, objLines.size());

        int boxH = 18 + shownObjLines * 10 + 12;

        // 半透明黑曜石底色 + 右侧分类色条 + 顶底金线
        g.fill(x, y, rightEdge, y + boxH, 0x9A0E1119);
        g.fill(x, y, rightEdge, y + 1, 0x88CFA84F);
        g.fill(x, y + boxH - 1, rightEdge, y + boxH, 0x558C6B23);
        int accent = q.category().getAccentColor();
        g.fill(rightEdge - 2, y, rightEdge, y + boxH, accent);

        // 标题行
        String title = q.category().getSymbol() + " " + q.title();
        String trimmedTitle = font.plainSubstrByWidth(title, boxW - 16);
        g.drawString(font, trimmedTitle, x + 7, y + 5, 0xFFE6BE5A, true);

        // 当前目标（最多 2 行）
        int oy = y + 17;
        for (int i = 0; i < shownObjLines; i++) {
            g.drawString(font, objLines.get(i), x + 7, oy, 0xFFF0ECE2, true);
            oy += 10;
        }

        // 底部微提示
        g.drawString(font, "[J] 任务日志", x + 7, y + boxH - 10, 0xFF8C92A4, false);
    }

    private static void renderToast(GuiGraphics g, Font font, int screenWidth) {
        int type = ClientQuestData.toastType;
        if (type <= 0) return;

        long elapsed = System.currentTimeMillis() - ClientQuestData.toastStartMs;
        if (elapsed < 0 || elapsed >= TOAST_DURATION_MS) return;

        float factor;
        if (elapsed < TOAST_FADE_IN_MS) {
            factor = elapsed / (float) TOAST_FADE_IN_MS;
        } else if (elapsed > TOAST_DURATION_MS - TOAST_FADE_OUT_MS) {
            factor = (TOAST_DURATION_MS - elapsed) / (float) TOAST_FADE_OUT_MS;
        } else {
            factor = 1.0F;
        }
        int alpha = Math.max(0, Math.min(255, (int) (factor * 255.0F)));
        if (alpha < 10) return;

        String header;
        int accentRGB;
        if (type == 1) {
            header = "✦ 新任务接取 ✦";
            accentRGB = 0x56D4A0;
        } else if (type == 3) {
            header = "★ 任务完成 ★";
            accentRGB = 0xE6BE5A;
        } else {
            header = "❖ 任务进度更新 ❖";
            accentRGB = 0x62C9FF;
        }

        String title = ClientQuestData.toastTitle;
        String sub = ClientQuestData.toastSubtitle;

        int maxTextW = Math.max(font.width(header), Math.max(font.width(title), font.width(sub)));
        int bannerW = Math.max(196, Math.min(340, maxTextW + 52));
        int bannerH = sub.isEmpty() ? 32 : 42;
        int bx = (screenWidth - bannerW) / 2;
        int by = 38;

        int bgAlpha = Math.max(8, (int) (alpha * 0.78F));
        int lineAlpha = Math.max(8, Math.min(255, alpha));
        int bgCol = (bgAlpha << 24) | 0x0E1119;
        int lineCol = (lineAlpha << 24) | accentRGB;
        int dimGoldCol = (Math.max(8, (int) (alpha * 0.55F)) << 24) | 0xCFA84F;

        g.fill(bx, by, bx + bannerW, by + bannerH, bgCol);
        g.fill(bx, by, bx + bannerW, by + 1, lineCol);
        g.fill(bx, by + bannerH - 1, bx + bannerW, by + bannerH, lineCol);
        g.fill(bx + 12, by + 2, bx + bannerW - 12, by + 3, dimGoldCol);

        int cx = screenWidth / 2;
        int headerCol = (lineAlpha << 24) | accentRGB;
        int titleCol = (lineAlpha << 24) | 0xF5EFE0;
        int subCol = (lineAlpha << 24) | 0xB8B0A0;

        g.drawCenteredString(font, header, cx, by + 5, headerCol);
        g.drawCenteredString(font, font.plainSubstrByWidth(title, bannerW - 24), cx, by + 17, titleCol);
        if (!sub.isEmpty()) {
            g.drawCenteredString(font, font.plainSubstrByWidth(sub, bannerW - 24), cx, by + 29, subCol);
        }

        // 左右菱形徽记
        g.drawString(font, "◆", bx + 6, by + bannerH / 2 - 4, headerCol, false);
        g.drawString(font, "◆", bx + bannerW - 12, by + bannerH / 2 - 4, headerCol, false);
    }
}
