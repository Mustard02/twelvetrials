package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.network.FateActionPacket;
import com.twelvetrials.bosses.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * 击败试炼 Boss 后弹出的残骸抉择弹窗：【吞噬残骸 · 堕神】 vs 【净化超度 · 新神】。
 */
public class BossFateChoiceScreen extends Screen {
    private final BossFate fate;
    private int gx, gy, gw, gh;
    private int leftX, rightX, cardY, cardW, cardH;

    public BossFateChoiceScreen(int bossBit) {
        super(Component.literal("战后残骸抉择"));
        BossFate f = BossFate.byBit(bossBit);
        this.fate = f != null ? f : BossFate.CRAZY_BIRD;
    }

    @Override
    protected void init() {
        super.init();
        gw = Math.min(430, this.width - 24);
        gh = Math.min(220, this.height - 24);
        gx = (this.width - gw) / 2;
        gy = (this.height - gh) / 2;
        int gap = 14;
        cardW = (gw - 32 - gap) / 2;
        cardH = gh - 74;
        leftX = gx + 16;
        rightX = leftX + cardW + gap;
        cardY = gy + 46;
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
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            if (hit(mx, my, leftX, cardY, cardW, cardH)) {
                ModNetwork.sendToServer(new FateActionPacket(FateActionPacket.ACTION_DEVOUR, fate.bit));
                this.onClose();
                return true;
            }
            if (hit(mx, my, rightX, cardY, cardW, cardH)) {
                ModNetwork.sendToServer(new FateActionPacket(FateActionPacket.ACTION_PURIFY, fate.bit));
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        this.renderBackground(g);

        // 外框
        g.fill(gx - 2, gy - 2, gx + gw + 2, gy + gh + 2, 0xFF3E3018);
        g.fill(gx - 1, gy - 1, gx + gw + 1, gy + gh + 1, 0xFFCFA84F);
        g.fill(gx, gy, gx + gw, gy + gh, 0xF410131C);

        g.drawCenteredString(this.font, "§6§l❖ 战后残骸 · " + fate.bossName + " ❖", gx + gw / 2, gy + 12, 0xFFE6BE5A);
        g.drawCenteredString(this.font, "§7昔日旧神皆曾是勇者。它余温尚存的残骸，正等待你的处理……", gx + gw / 2, gy + 26, 0xFFB8B0A0);

        // 左卡：吞噬残骸 · 堕神
        boolean hovL = hit(mx, my, leftX, cardY, cardW, cardH);
        drawCard(g, leftX, cardY, cardW, cardH,
                hovL ? 0xFFFF5566 : 0xFF9C2E3E,
                hovL ? 0xFF2E161E : 0xFF1F1219,
                "【吞噬残骸 · 堕神】",
                0xFFFF6677,
                List.of(
                        "◆ 掠夺技：" + fate.skillName,
                        "  " + fate.skillDesc,
                        "◆ 不可逆兽化：" + fate.visualDesc,
                        "◆ 代价：" + fate.costDesc + "，并叠加兽性负荷"
                ),
                hovL ? "§c▶ 点击吞噬（堕化 +1）" : "§7点击吞噬（堕化 +1）"
        );

        // 右卡：净化超度 · 新神
        boolean hovR = hit(mx, my, rightX, cardY, cardW, cardH);
        drawCard(g, rightX, cardY, cardW, cardH,
                hovR ? 0xFF6EF08E : 0xFF8C6B23,
                hovR ? 0xFF182A2A : 0xFF131C24,
                "【净化超度 · 新神】",
                0xFFE6BE5A,
                List.of(
                        "◆ 馈赠：" + fate.purifyDesc,
                        "◆ 圣佑：解锁或强化自身职业神格天赋",
                        "◆ 保持人形，纯正新神头顶绽放金辉圣环",
                        "◆ 联机：可用 [R] 圣辉替堕神队友压制负荷"
                ),
                hovR ? "§e▶ 点击净化（神性 +1）" : "§7点击净化（神性 +1）"
        );

        g.drawCenteredString(this.font, "§8按 [ESC] 暂不决定（之后可在 [J] →「神格」页签随时抉择）",
                gx + gw / 2, gy + gh - 16, 0xFF72788A);
    }

    private void drawCard(GuiGraphics g, int x, int y, int w, int h,
                          int border, int bg, String title, int titleCol,
                          List<String> bullets, String footer) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
        g.drawCenteredString(this.font, title, x + w / 2, y + 10, titleCol);
        g.fill(x + 10, y + 23, x + w - 10, y + 24, border);

        int cy = y + 30;
        for (String line : bullets) {
            List<FormattedCharSequence> wrapped = this.font.split(Component.literal(line), w - 16);
            for (FormattedCharSequence seq : wrapped) {
                if (cy + 10 > y + h - 22) break;
                g.drawString(this.font, seq, x + 8, cy, 0xFFF2EDE0, false);
                cy += 10;
            }
            cy += 3;
        }
        g.drawCenteredString(this.font, footer, x + w / 2, y + h - 15, 0xFFFFFFFF);
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
