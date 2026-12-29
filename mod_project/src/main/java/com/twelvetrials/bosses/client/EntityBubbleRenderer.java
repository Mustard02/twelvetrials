package com.twelvetrials.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.AbyssalWardenEntity;
import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import com.twelvetrials.bosses.entity.IllagerKingEntity;
import com.twelvetrials.bosses.entity.NemeanLionEntity;
import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import com.twelvetrials.bosses.entity.ThunderScaleGuardianEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.List;

/**
 * 方案一：客户端自定义渲染实体头顶 RPG 对话气泡。
 * 特性：自动朝向玩家、多行换行、打字机逐字弹出、平滑淡出、细金/主题色边框与底部指向小尖角。
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class EntityBubbleRenderer {
    private static final double MAX_RENDER_DIST_SQ = 48.0 * 48.0;
    private static final double BOSS_MAX_RENDER_DIST_SQ = 64.0 * 64.0;
    private static final int MAX_WRAP_WIDTH = 156;
    private static final float FADE_IN_MS = 180.0F;
    private static final float FADE_OUT_MS = 500.0F;

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<LivingEntity, ?> event) {
        LivingEntity entity = event.getEntity();
        ClientBubbleManager.BubbleEntry entry = ClientBubbleManager.getActive(entity.getId());
        if (entry == null) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        double maxDistSq = isBossEntity(entity) ? BOSS_MAX_RENDER_DIST_SQ : MAX_RENDER_DIST_SQ;
        if (mc.getEntityRenderDispatcher().distanceToSqr(entity) > maxDistSq) return;

        long elapsed = System.currentTimeMillis() - entry.startMs();
        long remaining = entry.durationMs() - elapsed;
        if (elapsed < 0 || remaining <= 0) return;

        float fade = 1.0F;
        if (elapsed < FADE_IN_MS) {
            fade = elapsed / FADE_IN_MS;
        } else if (remaining < FADE_OUT_MS) {
            fade = remaining / FADE_OUT_MS;
        }
        int alpha = Math.max(0, Math.min(255, (int) (fade * 255.0F)));
        if (alpha < 10) return;

        // 打字机逐字显现（总显现时间上限 850ms，避免长句等太久）
        String full = entry.text();
        int totalChars = full.length();
        long revealWindow = Math.min(850L, Math.max(180L, totalChars * 22L));
        int visibleChars = (elapsed >= revealWindow)
                ? totalChars
                : Math.max(1, (int) Math.ceil((elapsed / (double) revealWindow) * totalChars));
        String shown = visibleChars >= totalChars ? full : full.substring(0, visibleChars);

        Font font = mc.font;
        // 先按全文排版固定气泡宽度，避免打字机显现时边框不断抖动伸缩
        List<FormattedCharSequence> fullLines = font.split(Component.literal(full), MAX_WRAP_WIDTH);
        List<FormattedCharSequence> shownLines = font.split(Component.literal(shown), MAX_WRAP_WIDTH);
        if (fullLines.isEmpty()) return;

        int maxLineW = 0;
        for (FormattedCharSequence line : fullLines) {
            int w = font.width(line);
            if (w > maxLineW) maxLineW = w;
        }

        float padX = 6.0F;
        float padY = 4.0F;
        float lineH = 10.0F;
        float boxW = maxLineW + padX * 2.0F;
        float boxH = fullLines.size() * lineH + padY * 2.0F - 1.0F;
        float x0 = -boxW / 2.0F;
        float x1 = boxW / 2.0F;
        float y1 = 0.0F;
        float y0 = -boxH;

        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        ps.pushPose();

        // 悬浮于实体原版名字上方（Boss 实体采用更高偏移与更大字号以适配 Boss 战距离）
        float yOffset = entity.getBbHeight() + getExtraYOffset(entity);
        ps.translate(0.0, yOffset, 0.0);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float scale = getBubbleScale(entity);
        ps.scale(-scale, -scale, scale);

        Matrix4f mat = ps.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackground());

        int bgA = Math.max(8, (int) (alpha * 0.84F));
        int bdA = Math.max(8, (int) (alpha * 0.95F));
        int bR = (entry.borderRgb() >> 16) & 0xFF;
        int bG = (entry.borderRgb() >> 8) & 0xFF;
        int bB = entry.borderRgb() & 0xFF;
        float t = 1.0F; // 边框厚度
        float zBg = -0.01F;

        // 1. 黑曜石半透明主底板
        drawQuad(vc, mat, x0, y0, x1, y1, zBg, 14, 17, 26, bgA);

        // 2. 四边非重叠主题色细边框
        drawQuad(vc, mat, x0 - t, y0 - t, x1 + t, y0, zBg, bR, bG, bB, bdA);
        drawQuad(vc, mat, x0 - t, y1, x1 + t, y1 + t, zBg, bR, bG, bB, bdA);
        drawQuad(vc, mat, x0 - t, y0, x0, y1, zBg, bR, bG, bB, bdA);
        drawQuad(vc, mat, x1, y0, x1 + t, y1, zBg, bR, bG, bB, bdA);

        // 3. 底部中央气泡小尖角
        drawQuad(vc, mat, -3.5F, y1 + t, 3.5F, y1 + t + 2.0F, zBg, 14, 17, 26, bgA);
        drawQuad(vc, mat, -2.0F, y1 + t + 2.0F, 2.0F, y1 + t + 3.5F, zBg, bR, bG, bB, bdA);

        // 4. 逐行绘制文字（alpha 已 clamped >= 10，避开 Minecraft <4 不透明 bug）
        int textArgb = (alpha << 24) | 0xF5EFE0;
        float ty = y0 + padY;
        for (int i = 0; i < shownLines.size(); i++) {
            FormattedCharSequence line = shownLines.get(i);
            float lw = font.width(line);
            font.drawInBatch(line, -lw / 2.0F, ty, textArgb, true, mat, buffers,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            ty += lineH;
        }

        ps.popPose();
    }

    private static boolean isBossEntity(LivingEntity entity) {
        return entity instanceof CrazyBirdEntity
                || entity instanceof NetherSovereignEntity
                || entity instanceof IllagerKingEntity
                || entity instanceof ThunderScaleGuardianEntity
                || entity instanceof AbyssalWardenEntity
                || entity instanceof NemeanLionEntity;
    }

    private static float getExtraYOffset(LivingEntity entity) {
        if (entity instanceof NemeanLionEntity) return 1.35F;
        if (entity instanceof ThunderScaleGuardianEntity) return 1.25F;
        if (entity instanceof AbyssalWardenEntity) return 1.20F;
        if (entity instanceof IllagerKingEntity) return 1.20F;
        if (entity instanceof NetherSovereignEntity) return 1.15F;
        if (entity instanceof CrazyBirdEntity) return 1.05F;
        return 0.88F;
    }

    private static float getBubbleScale(LivingEntity entity) {
        if (entity instanceof NemeanLionEntity) return 0.026F;
        if (entity instanceof ThunderScaleGuardianEntity) return 0.026F;
        if (entity instanceof AbyssalWardenEntity) return 0.024F;
        if (isBossEntity(entity)) return 0.024F;
        return 0.020F;
    }

    private static void drawQuad(VertexConsumer vc, Matrix4f mat,
                                 float x0, float y0, float x1, float y1, float z,
                                 int r, int g, int b, int a) {
        // 逆时针绕序 (x0,y0) -> (x0,y1) -> (x1,y1) -> (x1,y0)
        vc.vertex(mat, x0, y0, z).color(r, g, b, a).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x0, y1, z).color(r, g, b, a).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x1, y1, z).color(r, g, b, a).uv2(LightTexture.FULL_BRIGHT).endVertex();
        vc.vertex(mat, x1, y0, z).color(r, g, b, a).uv2(LightTexture.FULL_BRIGHT).endVertex();
    }
}
