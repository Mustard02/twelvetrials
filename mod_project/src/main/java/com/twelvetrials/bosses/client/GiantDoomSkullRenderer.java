package com.twelvetrials.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.GiantDoomSkullEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Renders the 3-tier golden hexagram magic circles + towering sky light pillar
 * + sculpted menacing multi-face doom skull (cranium + recessed jaw + horn crests, NO cartoon eyes on sides!).
 */
public class GiantDoomSkullRenderer extends EntityRenderer<GiantDoomSkullEntity> {
    private static final ResourceLocation CIRCLE_TEX =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/magic_circle.png");
    private static final ResourceLocation SKULL_FRONT =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/doom_skull_front.png");
    private static final ResourceLocation SKULL_SIDE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/doom_skull_side.png");
    private static final ResourceLocation SKULL_TOP =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/doom_skull_top.png");

    public GiantDoomSkullRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 5.5F;
    }

    @Override
    public boolean shouldRender(GiantDoomSkullEntity entity, Frustum camera, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(GiantDoomSkullEntity entity) {
        return SKULL_FRONT;
    }

    @Override
    public void render(GiantDoomSkullEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float time = entity.tickCount + partialTick;
        int fullBright = 0xF000F0;

        float groundOffsetY = (float) (entity.getTargetY() - entity.getY());
        float grow = Math.min(1.0F, 0.25F + (entity.getSyncedAge() + partialTick) / 14.0F * 0.75F);
        float alpha = entity.getFadeAlpha();
        if (alpha <= 0.02F) return;

        VertexConsumer circleVc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(CIRCLE_TEX));

        // 1. Three coaxial golden magic circles
        poseStack.pushPose();
        poseStack.translate(0.0D, groundOffsetY + 0.18D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 0.85F));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        drawQuad(poseStack, circleVc, (float) GiantDoomSkullEntity.BLAST_RADIUS, (float) GiantDoomSkullEntity.BLAST_RADIUS,
                1.0F, 0.86F, 0.36F, 0.82F * alpha, fullBright);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0D, groundOffsetY + 9.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-time * 2.2F));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        drawQuad(poseStack, circleVc, 10.0F, 10.0F, 1.0F, 0.90F, 0.48F, 0.78F * alpha, fullBright);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.0D, groundOffsetY + 22.0D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.4F));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        drawQuad(poseStack, circleVc, 18.0F, 18.0F, 1.0F, 0.92F, 0.56F, 0.88F * alpha, fullBright);
        poseStack.popPose();

        // 2. Towering vertical golden light pillar
        float beamW = entity.isDetonated() ? 4.8F : 1.7F + (float) Math.sin(time * 0.35F) * 0.25F;
        poseStack.pushPose();
        poseStack.translate(0.0D, groundOffsetY + 14.0D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.5F));
        drawBeamQuad(poseStack, circleVc, beamW, 15.0F, 1.0F, 0.92F, 0.55F, 0.70F * alpha, fullBright);
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
        drawBeamQuad(poseStack, circleVc, beamW, 15.0F, 1.0F, 0.92F, 0.55F, 0.70F * alpha, fullBright);
        poseStack.popPose();

        // 3. Sculpted multi-part menacing doom skull (cranium + narrow jaw + twin swept horns!)
        poseStack.pushPose();
        poseStack.translate(0.0D, 3.8D, 0.0D);
        poseStack.scale(grow, grow, grow);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.8F));
        poseStack.mulPose(Axis.XP.rotationDegrees(20.0F));

        // Main cranium with distinct FRONT / SIDE / TOP textures (no eyes on sides!)
        drawSculptedBox(poseStack, bufferSource, 3.2F, 2.7F, 3.0F, alpha, fullBright, true);

        // Recessed narrower jaw underneath
        poseStack.pushPose();
        poseStack.translate(0.0D, -3.5D, 0.35D);
        drawSculptedBox(poseStack, bufferSource, 2.2F, 1.1F, 2.2F, alpha, fullBright, false);
        poseStack.popPose();

        // Swept dark obsidian horns crowning both temples!
        VertexConsumer hornVc = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(SKULL_TOP));
        for (int sgn : new int[]{-1, 1}) {
            poseStack.pushPose();
            poseStack.translate(sgn * 3.1D, 2.9D, -0.3D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(-sgn * 28.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(-18.0F));
            drawUniformBox(poseStack, hornVc, 0.65F, 2.2F, 0.65F, 0.42F, 0.38F, 0.44F, alpha, fullBright);
            poseStack.translate(sgn * 0.4D, 2.1D, 0.25D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(sgn * 22.0F));
            drawUniformBox(poseStack, hornVc, 0.42F, 1.6F, 0.42F, 0.85F, 0.72F, 0.38F, alpha, fullBright);
            poseStack.popPose();
        }
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private static void drawSculptedBox(PoseStack ps, MultiBufferSource buf, float hx, float hy, float hz,
                                        float a, int light, boolean showFrontFace) {
        VertexConsumer vf = buf.getBuffer(RenderType.entityTranslucentEmissive(showFrontFace ? SKULL_FRONT : SKULL_TOP));
        VertexConsumer vs = buf.getBuffer(RenderType.entityTranslucentEmissive(SKULL_SIDE));
        VertexConsumer vt = buf.getBuffer(RenderType.entityTranslucentEmissive(SKULL_TOP));

        // Front (+Z)
        ps.pushPose(); ps.translate(0, 0, hz); drawQuad(ps, vf, hx, hy, 1, 1, 1, a, light); ps.popPose();
        // Back (-Z)
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(180)); ps.translate(0, 0, hz); drawQuad(ps, vt, hx, hy, 1, 1, 1, a, light); ps.popPose();
        // Right (+X)
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(90)); ps.translate(0, 0, hx); drawQuad(ps, vs, hz, hy, 1, 1, 1, a, light); ps.popPose();
        // Left (-X)
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(-90)); ps.translate(0, 0, hx); drawQuad(ps, vs, hz, hy, 1, 1, 1, a, light); ps.popPose();
        // Top (+Y)
        ps.pushPose(); ps.mulPose(Axis.XP.rotationDegrees(-90)); ps.translate(0, 0, hy); drawQuad(ps, vt, hx, hz, 1, 1, 1, a, light); ps.popPose();
        // Bottom (-Y)
        ps.pushPose(); ps.mulPose(Axis.XP.rotationDegrees(90)); ps.translate(0, 0, hy); drawQuad(ps, vt, hx, hz, 0.7F, 0.7F, 0.7F, a, light); ps.popPose();
    }

    private static void drawUniformBox(PoseStack ps, VertexConsumer vc, float hx, float hy, float hz,
                                       float r, float g, float b, float a, int light) {
        ps.pushPose(); ps.translate(0, 0, hz); drawQuad(ps, vc, hx, hy, r, g, b, a, light); ps.popPose();
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(180)); ps.translate(0, 0, hz); drawQuad(ps, vc, hx, hy, r, g, b, a, light); ps.popPose();
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(90)); ps.translate(0, 0, hx); drawQuad(ps, vc, hz, hy, r, g, b, a, light); ps.popPose();
        ps.pushPose(); ps.mulPose(Axis.YP.rotationDegrees(-90)); ps.translate(0, 0, hx); drawQuad(ps, vc, hz, hy, r, g, b, a, light); ps.popPose();
        ps.pushPose(); ps.mulPose(Axis.XP.rotationDegrees(-90)); ps.translate(0, 0, hy); drawQuad(ps, vc, hx, hz, r, g, b, a, light); ps.popPose();
        ps.pushPose(); ps.mulPose(Axis.XP.rotationDegrees(90)); ps.translate(0, 0, hy); drawQuad(ps, vc, hx, hz, r, g, b, a, light); ps.popPose();
    }

    private static void drawBeamQuad(PoseStack ps, VertexConsumer vc, float hw, float hh,
                                     float r, float g, float b, float a, int light) {
        PoseStack.Pose p = ps.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        float u0 = 0.44F, u1 = 0.56F, v0 = 0.44F, v1 = 0.56F;
        vc.vertex(m, -hw, -hh, 0).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m,  hw, -hh, 0).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m,  hw,  hh, 0).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, -hw,  hh, 0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, -hw,  hh, 0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m,  hw,  hh, 0).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m,  hw, -hh, 0).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, -hw, -hh, 0).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
    }

    private static void drawQuad(PoseStack ps, VertexConsumer vc, float hw, float hh,
                                 float r, float g, float b, float a, int light) {
        PoseStack.Pose p = ps.last();
        Matrix4f m = p.pose();
        Matrix3f n = p.normal();
        vc.vertex(m, -hw, -hh, 0).color(r, g, b, a).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m,  hw, -hh, 0).color(r, g, b, a).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m,  hw,  hh, 0).color(r, g, b, a).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, -hw,  hh, 0).color(r, g, b, a).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, -hw,  hh, 0).color(r, g, b, a).uv(0.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m,  hw,  hh, 0).color(r, g, b, a).uv(1.0F, 0.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m,  hw, -hh, 0).color(r, g, b, a).uv(1.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, -hw, -hh, 0).color(r, g, b, a).uv(0.0F, 1.0F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0, 0, -1).endVertex();
    }
}
