package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.fate.BossFate;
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

        // A. 右上角追踪任务面板 + 顶部中央罗盘指引条（仅在游戏画面无打开界面时显示）
        if (mc.screen == null && snap.trackedQuestId() != null && !snap.trackedQuestId().isEmpty()) {
            QuestCatalog.QuestView tracked = QuestCatalog.findById(snap, snap.trackedQuestId(), 0);
            if (tracked != null) {
                QuestCatalog.QuestWaypoint wp = QuestCatalog.getWaypointFor(snap, tracked);
                renderTracker(g, font, screenWidth, tracked, wp, mc);
                if (wp != null) {
                    renderCompassBar(g, font, screenWidth, wp, mc);
                }
            }
        }

        // A2. 右下角堕神/新神主动技与「兽性负荷」条（觉醒任一路线后显示）
        if (mc.screen == null && (snap.corruptionCount() > 0 || snap.divinityCount() > 0)) {
            renderFateHud(g, font, screenWidth, screenHeight, snap);
        }

        // B. 顶部中央任务提示横幅（上古卷轴 / 巫师 3 风格）
        renderToast(g, font, screenWidth);
    };

    private static void renderFateHud(GuiGraphics g, Font font, int screenWidth, int screenHeight, QuestSnapshot snap) {
        int boxW = 148;
        int x = screenWidth - boxW - 8;
        int hasCorr = snap.corruptionCount() > 0 ? 1 : 0;
        int boxH = hasCorr > 0 ? 38 : 26;
        int y = screenHeight - boxH - 10;

        int eq = snap.equippedBossBit();
        String skillLabel;
        int accent;
        if (eq >= 0 && snap.hasDevoured(eq) && BossFate.byBit(eq) != null) {
            BossFate f = BossFate.byBit(eq);
            skillLabel = "[R] " + f.skillName;
            accent = 0xFF000000 | f.accentRgb;
        } else if (snap.divinityCount() > 0) {
            skillLabel = "[R] 圣辉净化脉冲";
            accent = 0xFFE6BE5A;
        } else {
            skillLabel = "[G] 切换技能槽";
            accent = 0xFF8C92A4;
        }

        g.fill(x, y, x + boxW, y + boxH, 0xAA0E1119);
        g.fill(x, y, x + boxW, y + 1, accent);
        g.fill(x, y + boxH - 1, x + boxW, y + boxH, 0x668C6B23);
        g.fill(x + boxW - 2, y, x + boxW, y + boxH, accent);

        g.drawString(font, font.plainSubstrByWidth(skillLabel, boxW - 14), x + 6, y + 5, accent, true);
        String hint = snap.fallenDuelMode() ? "§c新王裁决中" : "[G]切换 [J]神格";
        g.drawString(font, hint, x + 6, y + 15, 0xFFB8B0A0, false);

        if (hasCorr > 0) {
            int barX = x + 6;
            int barY = y + 27;
            int barW = boxW - 14;
            int load = Math.max(0, Math.min(100, snap.beastLoad()));
            int fillW = (int) (barW * (load / 100.0F));
            boolean high = load >= 75;
            int barCol = high ? 0xFFFF3344 : 0xFFC94458;
            g.fill(barX, barY, barX + barW, barY + 5, 0xFF23161B);
            if (fillW > 0) {
                g.fill(barX, barY, barX + fillW, barY + 5, barCol);
            }
            g.drawString(font, "负荷 " + load + "%", barX + 2, barY - 1, high ? 0xFFFFEEEE : 0xFFD9C0C4, false);
        }
    }

    private static void renderCompassBar(GuiGraphics g, Font font, int screenWidth, QuestCatalog.QuestWaypoint wp, Minecraft mc) {
        if (mc.player == null) return;
        int barW = 216;
        int barH = 14;
        int bx = (screenWidth - barW) / 2;
        int by = 6;
        int cx = bx + barW / 2;

        g.fill(bx, by, bx + barW, by + barH, 0x990C1018);
        g.fill(bx, by, bx + barW, by + 1, 0x88CFA84F);
        g.fill(bx, by + barH - 1, bx + barW, by + barH, 0x668C6B23);
        // Center tick notch
        g.fill(cx, by + 1, cx + 1, by + 4, 0xFFE6BE5A);

        // Minecraft yaw: 0=South, 90=West, 180/-180=North, -90=East
        float yaw = mc.player.getYRot();
        String[] dirs = {"南", "西南", "西", "西北", "北", "东北", "东", "东南"};
        float[] dirYaws = {0f, 45f, 90f, 135f, 180f, -135f, -90f, -45f};
        float fovHalf = 85.0f;

        for (int i = 0; i < dirs.length; i++) {
            float diff = wrapDegrees(dirYaws[i] - yaw);
            if (Math.abs(diff) <= fovHalf) {
                int tx = cx + (int) ((diff / fovHalf) * (barW / 2.0f - 12));
                int col = dirs[i].length() == 1 ? 0xFFE8E2D2 : 0xFF8C92A4;
                g.drawString(font, dirs[i], tx - font.width(dirs[i]) / 2, by + 3, col, false);
            }
        }

        // Waypoint bearing & distance
        double dx = (wp.x() + 0.5) - mc.player.getX();
        double dy = wp.y() - mc.player.getY();
        double dz = (wp.z() + 0.5) - mc.player.getZ();
        int dist = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
        float targetYaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float rel = wrapDegrees(targetYaw - yaw);
        boolean clamped = Math.abs(rel) > fovHalf;
        float clampedRel = Math.max(-fovHalf, Math.min(fovHalf, rel));
        int mx = cx + (int) ((clampedRel / fovHalf) * (barW / 2.0f - 8));
        String marker = clamped ? (rel < 0 ? "◀◆" : "◆▶") : "◆";
        g.drawString(font, marker, mx - font.width(marker) / 2, by + 3, 0xFFFFD84D, true);

        String elev = dy > 4 ? " ▲" : (dy < -4 ? " ▼" : "");
        String distText = wp.label() + " · " + dist + "m" + elev;
        int dw = font.width(distText);
        g.fill(cx - dw / 2 - 4, by + barH + 1, cx + dw / 2 + 4, by + barH + 11, 0x800C1018);
        g.drawString(font, distText, cx - dw / 2, by + barH + 2, 0xFFFFE58A, true);
    }

    private static float wrapDegrees(float deg) {
        float d = deg % 360.0f;
        if (d >= 180.0f) d -= 360.0f;
        if (d < -180.0f) d += 360.0f;
        return d;
    }

    private static void renderTracker(GuiGraphics g, Font font, int screenWidth, QuestCatalog.QuestView q,
                                      QuestCatalog.QuestWaypoint wp, Minecraft mc) {
        int boxW = 166;
        int rightEdge = screenWidth - 8;
        int x = rightEdge - boxW;
        int y = 10;

        QuestCatalog.ObjectiveLine obj = q.getPrimaryActiveObjective();
        String objText = obj != null ? "◆ " + obj.text() : "◆ 已完成";
        List<FormattedCharSequence> objLines = font.split(Component.literal(objText), boxW - 16);
        int shownObjLines = Math.min(2, objLines.size());

        int wpExtra = wp != null ? 11 : 0;
        int boxH = 18 + shownObjLines * 10 + wpExtra + 12;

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

        // 任务指引坐标与实时方向距离
        if (wp != null && mc.player != null) {
            double dx = (wp.x() + 0.5) - mc.player.getX();
            double dy = wp.y() - mc.player.getY();
            double dz = (wp.z() + 0.5) - mc.player.getZ();
            int dist = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
            float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float rel = wrapDegrees(targetYaw - mc.player.getYRot());
            String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            int idx = Math.floorMod(Math.round(rel / 45.0f), 8);
            String wpLine = arrows[idx] + " " + dist + "m (" + wp.x() + "," + wp.y() + "," + wp.z() + ")";
            g.drawString(font, font.plainSubstrByWidth(wpLine, boxW - 14), x + 7, oy, 0xFF62E6FF, false);
        }

        // 底部微提示
        g.drawString(font, "[J]日志 [M]世界地图 [B]标点", x + 7, y + boxH - 10, 0xFF8C92A4, false);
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
        int by = 42;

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
