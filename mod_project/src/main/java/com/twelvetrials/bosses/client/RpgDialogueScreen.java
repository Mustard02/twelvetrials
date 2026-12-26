package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.network.DialogueChoicePacket;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.network.OpenDialoguePacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * 自研《巫师 3》/《上古卷轴》风黑曜石古铜金分支对话框。
 * - 不遮暗顶部画面，玩家可清晰看到 NPC 与场景演出
 * - 原生 Font.split 中文自动折行（兼容 en_us 与 zh_cn）
 * - 平滑打字机逐字显示（点击文本区或按空格瞬间显示全文）
 * - 支持鼠标点击及键盘 1-4 / 上下键 / 回车 / ESC 交互
 */
public class RpgDialogueScreen extends Screen {
    private static final int COL_BG_PANEL = 0xEE10141E;
    private static final int COL_BG_NAMEPLATE = 0xFF1A1F2E;
    private static final int COL_BORDER_OUTER = 0xFF3E3018;
    private static final int COL_GOLD_BORDER = 0xFFCFA84F;
    private static final int COL_GOLD_BRIGHT = 0xFFE6BE5A;
    private static final int COL_GOLD_DIM = 0xFF8C6B23;
    private static final int COL_TEXT_BODY = 0xFFF2EDE0;
    private static final int COL_STYLE_MAIN = 0xFFFFD84D;
    private static final int COL_STYLE_SIDE = 0xFF5CE8FF;
    private static final int COL_STYLE_NORMAL = 0xFFF2EDE0;
    private static final int COL_STYLE_LEAVE = 0xFF8C92A4;

    private static final float CHARS_PER_SEC = 52.0F;

    private OpenDialoguePacket packet;
    private long nodeStartMs;
    private boolean fullyRevealed = false;
    private int selectedIndex = 0;

    // 渲染帧命中测试缓存
    private final List<OptionBox> optionBoxes = new ArrayList<>();
    private int bodyBoxX, bodyBoxY, bodyBoxW, bodyBoxH;

    private record OptionBox(int x, int y, int w, int h, int index, OpenDialoguePacket.OptionEntry entry) {}

    public RpgDialogueScreen(OpenDialoguePacket packet) {
        super(Component.literal(packet.speakerName));
        updateContent(packet);
    }

    public void updateContent(OpenDialoguePacket packet) {
        this.packet = packet;
        this.nodeStartMs = System.currentTimeMillis();
        this.fullyRevealed = false;
        this.selectedIndex = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_SPACE && !fullyRevealed) {
            revealAll();
            return true;
        }
        int optCount = packet.options.size();
        if (optCount > 0) {
            if (keyCode == GLFW.GLFW_KEY_UP) {
                selectedIndex = (selectedIndex - 1 + optCount) % optCount;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DOWN) {
                selectedIndex = (selectedIndex + 1) % optCount;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
                if (!fullyRevealed) {
                    revealAll();
                } else {
                    chooseOption(selectedIndex);
                }
                return true;
            }
            // 数字键 1..9 快捷选择
            if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
                int idx = keyCode - GLFW.GLFW_KEY_1;
                if (idx < optCount) {
                    chooseOption(idx);
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (OptionBox box : optionBoxes) {
                if (mouseX >= box.x && mouseX <= box.x + box.w && mouseY >= box.y && mouseY <= box.y + box.h) {
                    chooseOption(box.index);
                    return true;
                }
            }
            if (!fullyRevealed && mouseX >= bodyBoxX && mouseX <= bodyBoxX + bodyBoxW
                    && mouseY >= bodyBoxY && mouseY <= bodyBoxY + bodyBoxH) {
                revealAll();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void revealAll() {
        this.fullyRevealed = true;
    }

    private void chooseOption(int idx) {
        if (idx < 0 || idx >= packet.options.size()) return;
        OpenDialoguePacket.OptionEntry opt = packet.options.get(idx);
        if ("close".equals(opt.id())) {
            this.onClose();
            return;
        }
        ModNetwork.sendDialogueChoice(new DialogueChoicePacket(
                packet.speakerEntityId,
                packet.npcKey,
                packet.nodeId,
                opt.id()
        ));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        optionBoxes.clear();

        // 底部柔和暗角渐变，保持画面上方 NPC 与场景完全清晰
        int gradTop = (int) (this.height * 0.55F);
        g.fillGradient(0, gradTop, this.width, this.height, 0x00080A10, 0xBA080A10);

        int panelW = Math.min(460, this.width - 32);
        int innerW = panelW - 28;
        int panelX = (this.width - panelW) / 2;

        // 打字机逐字计算
        String fullText = packet.bodyText;
        int totalLen = fullText.length();
        String visibleText;
        if (fullyRevealed) {
            visibleText = fullText;
        } else {
            long elapsed = Math.max(0L, System.currentTimeMillis() - nodeStartMs);
            int shownChars = (int) ((elapsed / 1000.0F) * CHARS_PER_SEC);
            if (shownChars >= totalLen) {
                fullyRevealed = true;
                visibleText = fullText;
            } else {
                visibleText = fullText.substring(0, Math.max(1, shownChars));
            }
        }

        // 用完整文本计算稳定面板高度，避免打字过程中面板抖动
        List<FormattedCharSequence> fullBodyLines = this.font.split(Component.literal(fullText), innerW);
        List<FormattedCharSequence> visBodyLines = this.font.split(Component.literal(visibleText), innerW);
        int bodyH = Math.max(22, fullBodyLines.size() * 11);
        int optRowH = 15;
        int optsH = packet.options.size() * optRowH;
        int panelH = Math.min(this.height - 46, 16 + bodyH + 10 + 1 + 6 + optsH + 12);
        int panelY = this.height - panelH - 12;

        // 双层边框 + 黑曜石底板
        g.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, COL_BORDER_OUTER);
        g.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, COL_GOLD_BORDER);
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, COL_BG_PANEL);

        drawCornerBracket(g, panelX + 1, panelY + 1, 1, 1);
        drawCornerBracket(g, panelX + panelW - 2, panelY + 1, -1, 1);
        drawCornerBracket(g, panelX + 1, panelY + panelH - 2, 1, -1);
        drawCornerBracket(g, panelX + panelW - 2, panelY + panelH - 2, -1, -1);

        // 说话人铭牌（悬停在面板左上边缘）
        String nameLabel = packet.speakerTitle.isEmpty()
                ? "§6§l" + packet.speakerName
                : "§6§l" + packet.speakerName + "  §8│  §7" + packet.speakerTitle;
        int plateW = Math.min(panelW - 20, this.font.width(nameLabel) + 20);
        int plateX = panelX + 12;
        int plateY = panelY - 13;
        int plateH = 18;
        g.fill(plateX - 1, plateY - 1, plateX + plateW + 1, plateY + plateH + 1, COL_GOLD_BORDER);
        g.fill(plateX, plateY, plateX + plateW, plateY + plateH, COL_BG_NAMEPLATE);
        g.fill(plateX, plateY + plateH - 1, plateX + plateW, plateY + plateH, COL_GOLD_DIM);
        g.drawString(this.font, nameLabel, plateX + 10, plateY + 5, 0xFFFFFFFF, true);

        // 正文区域
        bodyBoxX = panelX + 14;
        bodyBoxY = panelY + 12;
        bodyBoxW = innerW;
        bodyBoxH = bodyH;
        int ty = bodyBoxY;
        for (FormattedCharSequence line : visBodyLines) {
            if (ty + 10 > panelY + panelH - optsH - 18) break;
            g.drawString(this.font, line, bodyBoxX, ty, COL_TEXT_BODY, false);
            ty += 11;
        }
        if (!fullyRevealed) {
            g.drawString(this.font, "§8[空格/点击跳过]", panelX + panelW - 88, bodyBoxY + bodyH - 8, 0xFF72788A, false);
        }

        // 古铜金分割线 + 中央菱形
        int divY = panelY + panelH - optsH - 14;
        int midX = panelX + panelW / 2;
        g.fill(panelX + 14, divY, midX - 8, divY + 1, COL_GOLD_DIM);
        g.fill(midX + 8, divY, panelX + panelW - 14, divY + 1, COL_GOLD_DIM);
        g.drawCenteredString(this.font, "◆", midX, divY - 3, COL_GOLD_BRIGHT);

        // 分支选项列表
        int oy = divY + 7;
        for (int i = 0; i < packet.options.size(); i++) {
            OpenDialoguePacket.OptionEntry opt = packet.options.get(i);
            int ox = panelX + 12;
            int ow = panelW - 24;
            boolean hov = mouseX >= ox && mouseX <= ox + ow && mouseY >= oy && mouseY <= oy + optRowH - 1;
            if (hov) {
                selectedIndex = i;
            }
            boolean sel = (i == selectedIndex);

            int baseCol = switch (opt.style()) {
                case 1 -> COL_STYLE_MAIN;
                case 2 -> COL_STYLE_SIDE;
                case 3 -> COL_STYLE_LEAVE;
                default -> COL_STYLE_NORMAL;
            };
            String icon = switch (opt.style()) {
                case 1 -> "◆ ";
                case 2 -> "◇ ";
                case 3 -> "× ";
                default -> "▸ ";
            };

            if (sel) {
                g.fill(ox, oy, ox + ow, oy + optRowH - 1, 0xCC282319);
                g.fill(ox, oy, ox + 2, oy + optRowH - 1, baseCol);
            }
            String text = (i + 1) + ". " + icon + opt.label();
            g.drawString(this.font, this.font.plainSubstrByWidth(text, ow - 14),
                    ox + 7, oy + 3, sel ? 0xFFFFFFFF : baseCol, sel);

            optionBoxes.add(new OptionBox(ox, oy, ow, optRowH - 1, i, opt));
            oy += optRowH;
        }
    }

    private void drawCornerBracket(GuiGraphics g, int x, int y, int dx, int dy) {
        int len = 7;
        int xEnd = x + dx * len;
        int yEnd = y + dy * len;
        g.fill(Math.min(x, xEnd), y, Math.max(x, xEnd) + 1, y + 1, COL_GOLD_BRIGHT);
        g.fill(x, Math.min(y, yEnd), x + 1, Math.max(y, yEnd) + 1, COL_GOLD_BRIGHT);
    }
}
