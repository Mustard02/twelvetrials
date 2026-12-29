package com.twelvetrials.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.twelvetrials.bosses.fate.BossFate;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 玩家不可逆 3D 兽化 / 神圣化渲染层（联机队友互相可见！）：
 *  - bit 0 (灾厄之王): 头部暗绿灾厄额冠与双角
 *  - bit 1 (疯狂大鸟): 背后不对称畸形残羽双翼（随呼吸轻扇）
 *  - bit 2 (幽冥骨皇): 肩背凸出幽蓝发光骨刺
 *  - bit 3 (雷鳞守卫者): 双臂外侧覆满青色电光雷鳞鳍
 *  - bit 4 (深渊监守者): 头部弯曲黑曜魂青骨角 + 双臂黑曜象牙骨刃虚影
 *  - 纯正新神 (divinity >= 1 && devoured == 0): 头顶浮动金色神圣光环
 *  - 堕落新王对决模式 (fallenDuelMode): 头顶脉动绯红王冠光环
 */
public class PlayerCorruptionLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/misc/white.png");

    public PlayerCorruptionLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        ClientFateVisuals.VisualState vs = ClientFateVisuals.get(player.getId());
        if (vs == null) return;
        int mask = vs.devouredMask();
        int div = vs.divinityCount();
        boolean duel = vs.fallenDuelMode();
        if (mask == 0 && div == 0 && !duel) return;

        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentCull(WHITE_TEX));
        float t = ageInTicks;

        // 1. 灾厄之王：暗绿灾厄额冠与双角（挂载在 head）
        if ((mask & (1 << BossFate.ILLAGER_KING.bit)) != 0) {
            ps.pushPose();
            this.getParentModel().head.translateAndRotate(ps);
            // 额头暗绿宝石
            drawBox(vc, ps, -0.10F, -0.44F, -0.28F, 0.10F, -0.34F, -0.22F, 48, 214, 122, 240, LightTexture.FULL_BRIGHT);
            // 左右双角
            ps.pushPose();
            ps.translate(-0.22F, -0.46F, -0.05F);
            ps.mulPose(Axis.ZP.rotationDegrees(-28.0F));
            drawBox(vc, ps, -0.04F, -0.22F, -0.04F, 0.04F, 0.04F, 0.04F, 52, 58, 66, 255, packedLight);
            ps.popPose();

            ps.pushPose();
            ps.translate(0.22F, -0.46F, -0.05F);
            ps.mulPose(Axis.ZP.rotationDegrees(28.0F));
            drawBox(vc, ps, -0.04F, -0.22F, -0.04F, 0.04F, 0.04F, 0.04F, 52, 58, 66, 255, packedLight);
            ps.popPose();
            ps.popPose();
        }

        // 2. 疯狂大鸟：背后不对称畸形残羽双翼（挂载在 body）
        if ((mask & (1 << BossFate.CRAZY_BIRD.bit)) != 0) {
            float flap = Mth.sin(t * 0.14F) * 14.0F;
            ps.pushPose();
            this.getParentModel().body.translateAndRotate(ps);
            // 左畸翼（更长且下垂残缺）
            ps.pushPose();
            ps.translate(-0.14F, 0.14F, 0.16F);
            ps.mulPose(Axis.YP.rotationDegrees(-28.0F - flap));
            ps.mulPose(Axis.ZP.rotationDegrees(-16.0F));
            drawBox(vc, ps, -0.78F, -0.06F, -0.03F, 0.02F, 0.07F, 0.04F, 196, 152, 52, 255, packedLight);
            drawBox(vc, ps, -0.70F, 0.06F, -0.02F, -0.08F, 0.28F, 0.02F, 130, 96, 38, 255, packedLight);
            drawBox(vc, ps, -0.88F, 0.02F, -0.02F, -0.52F, 0.18F, 0.02F, 224, 186, 86, 255, packedLight);
            drawBox(vc, ps, -0.46F, 0.24F, -0.02F, -0.18F, 0.40F, 0.02F, 102, 74, 30, 255, packedLight);
            ps.popPose();

            // 右畸翼（略短且微翘，体现不对称畸变）
            ps.pushPose();
            ps.translate(0.14F, 0.12F, 0.16F);
            ps.mulPose(Axis.YP.rotationDegrees(24.0F + flap * 0.85F));
            ps.mulPose(Axis.ZP.rotationDegrees(8.0F));
            drawBox(vc, ps, -0.02F, -0.06F, -0.03F, 0.62F, 0.06F, 0.04F, 188, 144, 48, 255, packedLight);
            drawBox(vc, ps, 0.06F, 0.05F, -0.02F, 0.56F, 0.24F, 0.02F, 140, 102, 40, 255, packedLight);
            drawBox(vc, ps, 0.36F, 0.18F, -0.02F, 0.68F, 0.34F, 0.02F, 214, 174, 78, 255, packedLight);
            ps.popPose();
            ps.popPose();
        }

        // 3. 幽冥骨皇：肩背凸出幽蓝发光骨刺（挂载在 body）
        if ((mask & (1 << BossFate.NETHER_SOVEREIGN.bit)) != 0) {
            ps.pushPose();
            this.getParentModel().body.translateAndRotate(ps);
            for (int i = -1; i <= 1; i++) {
                ps.pushPose();
                ps.translate(i * 0.20F, 0.06F + Math.abs(i) * 0.08F, 0.15F);
                ps.mulPose(Axis.XP.rotationDegrees(-32.0F - Math.abs(i) * 6.0F));
                ps.mulPose(Axis.ZP.rotationDegrees(i * 18.0F));
                drawBox(vc, ps, -0.04F, -0.34F, -0.04F, 0.04F, 0.04F, 0.04F, 212, 224, 232, 255, packedLight);
                drawBox(vc, ps, -0.025F, -0.46F, -0.025F, 0.025F, -0.30F, 0.025F, 58, 212, 242, 235, LightTexture.FULL_BRIGHT);
                ps.popPose();
            }
            ps.popPose();
        }

        // 4. 雷鳞守卫者：双臂覆满电光青色雷鳞鳍（挂载在 leftArm / rightArm）
        if ((mask & (1 << BossFate.THUNDER_SCALE.bit)) != 0) {
            ps.pushPose();
            this.getParentModel().rightArm.translateAndRotate(ps);
            drawBox(vc, ps, -0.24F, 0.04F, -0.06F, -0.17F, 0.36F, 0.06F, 33, 98, 96, 255, packedLight);
            drawBox(vc, ps, -0.27F, 0.10F, -0.03F, -0.22F, 0.30F, 0.03F, 110, 239, 255, 240, LightTexture.FULL_BRIGHT);
            ps.popPose();

            ps.pushPose();
            this.getParentModel().leftArm.translateAndRotate(ps);
            drawBox(vc, ps, 0.17F, 0.04F, -0.06F, 0.24F, 0.36F, 0.06F, 33, 98, 96, 255, packedLight);
            drawBox(vc, ps, 0.22F, 0.10F, -0.03F, 0.27F, 0.30F, 0.03F, 110, 239, 255, 240, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        // 5. 深渊监守者：黑曜魂青双弯角 + 双臂黑曜象牙骨刃虚影（挂载在 head / leftArm / rightArm）
        if ((mask & (1 << BossFate.ABYSSAL_WARDEN.bit)) != 0) {
            // 头部：弯曲黑曜古金双角 + 面甲魂青竖芒
            ps.pushPose();
            this.getParentModel().head.translateAndRotate(ps);
            // 面甲中央克制魂青竖缝
            drawBox(vc, ps, -0.025F, -0.36F, -0.275F, 0.025F, -0.14F, -0.255F, 56, 212, 240, 235, LightTexture.FULL_BRIGHT);
            // 左黑曜弯角
            ps.pushPose();
            ps.translate(-0.24F, -0.44F, -0.02F);
            ps.mulPose(Axis.ZP.rotationDegrees(-36.0F));
            ps.mulPose(Axis.XP.rotationDegrees(-16.0F));
            drawBox(vc, ps, -0.045F, -0.24F, -0.045F, 0.045F, 0.03F, 0.045F, 24, 28, 36, 255, packedLight);
            drawBox(vc, ps, -0.05F, -0.06F, -0.05F, 0.05F, -0.01F, 0.05F, 196, 158, 74, 255, packedLight);
            drawBox(vc, ps, -0.03F, -0.38F, -0.03F, 0.03F, -0.22F, 0.03F, 56, 212, 240, 235, LightTexture.FULL_BRIGHT);
            ps.popPose();
            // 右黑曜弯角
            ps.pushPose();
            ps.translate(0.24F, -0.44F, -0.02F);
            ps.mulPose(Axis.ZP.rotationDegrees(36.0F));
            ps.mulPose(Axis.XP.rotationDegrees(-16.0F));
            drawBox(vc, ps, -0.045F, -0.24F, -0.045F, 0.045F, 0.03F, 0.045F, 24, 28, 36, 255, packedLight);
            drawBox(vc, ps, -0.05F, -0.06F, -0.05F, 0.05F, -0.01F, 0.05F, 196, 158, 74, 255, packedLight);
            drawBox(vc, ps, -0.03F, -0.38F, -0.03F, 0.03F, -0.22F, 0.03F, 56, 212, 240, 235, LightTexture.FULL_BRIGHT);
            ps.popPose();
            ps.popPose();

            // 右臂外侧黑曜象牙骨刃
            ps.pushPose();
            this.getParentModel().rightArm.translateAndRotate(ps);
            ps.translate(-0.21F, 0.34F, 0.02F);
            ps.mulPose(Axis.XP.rotationDegrees(18.0F));
            drawBox(vc, ps, -0.04F, -0.10F, -0.05F, 0.04F, 0.06F, 0.05F, 196, 158, 74, 255, packedLight);
            drawBox(vc, ps, -0.035F, 0.04F, -0.04F, 0.035F, 0.42F, 0.03F, 22, 26, 34, 255, packedLight);
            drawBox(vc, ps, -0.02F, 0.06F, 0.025F, 0.02F, 0.56F, 0.085F, 218, 224, 232, 235, packedLight);
            drawBox(vc, ps, -0.015F, 0.10F, 0.005F, 0.015F, 0.48F, 0.035F, 56, 212, 240, 235, LightTexture.FULL_BRIGHT);
            ps.popPose();

            // 左臂外侧黑曜象牙骨刃
            ps.pushPose();
            this.getParentModel().leftArm.translateAndRotate(ps);
            ps.translate(0.21F, 0.34F, 0.02F);
            ps.mulPose(Axis.XP.rotationDegrees(18.0F));
            drawBox(vc, ps, -0.04F, -0.10F, -0.05F, 0.04F, 0.06F, 0.05F, 196, 158, 74, 255, packedLight);
            drawBox(vc, ps, -0.035F, 0.04F, -0.04F, 0.035F, 0.42F, 0.03F, 22, 26, 34, 255, packedLight);
            drawBox(vc, ps, -0.02F, 0.06F, 0.025F, 0.02F, 0.56F, 0.085F, 218, 224, 232, 235, packedLight);
            drawBox(vc, ps, -0.015F, 0.10F, 0.005F, 0.015F, 0.48F, 0.035F, 56, 212, 240, 235, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        // 6. 涅墨亚巨狮：肩颈绯红狮鬃领环 + 双手黄金锐爪尖（挂载在 body / leftArm / rightArm）
        if ((mask & (1 << BossFate.NEMEAN_LION.bit)) != 0) {
            ps.pushPose();
            this.getParentModel().body.translateAndRotate(ps);
            drawBox(vc, ps, -0.34F, -0.04F, -0.18F, 0.34F, 0.14F, 0.22F, 168, 24, 34, 255, packedLight);
            drawBox(vc, ps, -0.28F, -0.08F, 0.12F, 0.28F, 0.26F, 0.28F, 212, 46, 52, 255, packedLight);
            drawBox(vc, ps, -0.20F, 0.10F, -0.22F, 0.20F, 0.18F, -0.14F, 242, 198, 66, 255, LightTexture.FULL_BRIGHT);
            ps.popPose();

            ps.pushPose();
            this.getParentModel().rightArm.translateAndRotate(ps);
            drawBox(vc, ps, -0.20F, 0.52F, -0.14F, -0.02F, 0.68F, -0.08F, 245, 200, 75, 255, LightTexture.FULL_BRIGHT);
            ps.popPose();

            ps.pushPose();
            this.getParentModel().leftArm.translateAndRotate(ps);
            drawBox(vc, ps, 0.02F, 0.52F, -0.14F, 0.20F, 0.68F, -0.08F, 245, 200, 75, 255, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }

        // 7. 头顶光环：纯正新神（金辉圣环） / 堕落新王裁决模式（绯红王环）
        if (duel || (div >= 1 && mask == 0)) {
            ps.pushPose();
            this.getParentModel().head.translateAndRotate(ps);
            float bob = Mth.sin(t * 0.10F) * 0.04F;
            ps.translate(0.0F, -0.68F + bob, 0.0F);
            ps.mulPose(Axis.YP.rotationDegrees(t * (duel ? 2.8F : 1.1F)));
            int r = duel ? 255 : 235;
            int g = duel ? 68 : 202;
            int b = duel ? 85 : 98;
            float rad = duel ? 0.34F : 0.28F;
            float bar = 0.035F;
            drawBox(vc, ps, -rad, -bar, -rad, rad, bar, -rad + bar * 2, r, g, b, 225, LightTexture.FULL_BRIGHT);
            drawBox(vc, ps, -rad, -bar, rad - bar * 2, rad, bar, rad, r, g, b, 225, LightTexture.FULL_BRIGHT);
            drawBox(vc, ps, -rad, -bar, -rad, -rad + bar * 2, bar, rad, r, g, b, 225, LightTexture.FULL_BRIGHT);
            drawBox(vc, ps, rad - bar * 2, -bar, -rad, rad, bar, rad, r, g, b, 225, LightTexture.FULL_BRIGHT);
            ps.popPose();
        }
    }

    private static void drawBox(VertexConsumer vc, PoseStack ps,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int r, int g, int b, int a, int light) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        int ov = OverlayTexture.NO_OVERLAY;
        // Front (+Z)
        v(vc, m, n, x0, y1, z1, 0, 0, 1, r, g, b, a, light, ov);
        v(vc, m, n, x1, y1, z1, 0, 0, 1, r, g, b, a, light, ov);
        v(vc, m, n, x1, y0, z1, 0, 0, 1, r, g, b, a, light, ov);
        v(vc, m, n, x0, y0, z1, 0, 0, 1, r, g, b, a, light, ov);
        // Back (-Z)
        v(vc, m, n, x1, y1, z0, 0, 0, -1, r, g, b, a, light, ov);
        v(vc, m, n, x0, y1, z0, 0, 0, -1, r, g, b, a, light, ov);
        v(vc, m, n, x0, y0, z0, 0, 0, -1, r, g, b, a, light, ov);
        v(vc, m, n, x1, y0, z0, 0, 0, -1, r, g, b, a, light, ov);
        // Top (-Y in player-local space)
        v(vc, m, n, x0, y0, z0, 0, -1, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y0, z0, 0, -1, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y0, z1, 0, -1, 0, r, g, b, a, light, ov);
        v(vc, m, n, x0, y0, z1, 0, -1, 0, r, g, b, a, light, ov);
        // Bottom (+Y)
        v(vc, m, n, x0, y1, z1, 0, 1, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y1, z1, 0, 1, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y1, z0, 0, 1, 0, r, g, b, a, light, ov);
        v(vc, m, n, x0, y1, z0, 0, 1, 0, r, g, b, a, light, ov);
        // Right (+X)
        v(vc, m, n, x1, y1, z1, 1, 0, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y1, z0, 1, 0, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y0, z0, 1, 0, 0, r, g, b, a, light, ov);
        v(vc, m, n, x1, y0, z1, 1, 0, 0, r, g, b, a, light, ov);
        // Left (-X)
        v(vc, m, n, x0, y1, z0, -1, 0, 0, r, g, b, a, light, ov);
        v(vc, m, n, x0, y1, z1, -1, 0, 0, r, g, b, a, light, ov);
        v(vc, m, n, x0, y0, z1, -1, 0, 0, r, g, b, a, light, ov);
        v(vc, m, n, x0, y0, z0, -1, 0, 0, r, g, b, a, light, ov);
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n,
                          float x, float y, float z, float nx, float ny, float nz,
                          int r, int g, int b, int a, int light, int overlay) {
        vc.vertex(m, x, y, z).color(r, g, b, a).uv(0.0F, 0.0F)
                .overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
