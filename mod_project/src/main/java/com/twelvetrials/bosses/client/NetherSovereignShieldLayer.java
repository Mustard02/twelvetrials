package com.twelvetrials.bosses.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Renders two unmistakable 3D translucent energy shields on the Nether Sovereign:
 *   1. Staff Anti-Projectile Barrier (3s active): 4 rotating luminous cyan rune-shield panels around the boss
 *   2. Greatsword Melee Parry Flash (0.7s flash): a bright golden-cyan frontal light shield when blocking melee hits
 */
public class NetherSovereignShieldLayer extends GeoRenderLayer<NetherSovereignEntity> {
    private static final ResourceLocation SHIELD_TEX =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/energy_shield.png");

    public NetherSovereignShieldLayer(GeoRenderer<NetherSovereignEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, NetherSovereignEntity entity, BakedGeoModel bakedModel,
                       RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                       float partialTick, int packedLight, int packedOverlay) {
        boolean shieldOn = entity.isShieldActive();
        int parryTicks = entity.getParryFlashTicks();
        if (!shieldOn && parryTicks <= 0) {
            return;
        }

        RenderType rt = RenderType.entityTranslucentEmissive(SHIELD_TEX);
        VertexConsumer vc = bufferSource.getBuffer(rt);
        float time = entity.tickCount + partialTick;

        if (shieldOn) {
            // Color shifts from luminous cyan (full) -> pulsing warm amber (low HP < 35%)!
            float ratio = entity.getShieldRatio();
            float rCol = ratio < 0.35F ? 1.0F : 0.26F;
            float gCol = ratio < 0.35F ? 0.70F : 0.88F;
            float bCol = ratio < 0.35F ? 0.30F : 1.0F;
            float spinSpeed = ratio < 0.35F ? 8.5F : 4.5F;

            // 4 rotating translucent rune barriers encircling the boss
            poseStack.pushPose();
            poseStack.translate(0.0D, 2.25D, 0.0D);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * spinSpeed));
            float radius = 2.05F + (float) Math.sin(time * 0.25F) * 0.08F;
            float pulseAlpha = 0.60F + (float) Math.sin(time * (ratio < 0.35F ? 0.85F : 0.4F)) * 0.16F;

            for (int i = 0; i < 4; i++) {
                poseStack.pushPose();
                poseStack.mulPose(Axis.YP.rotationDegrees(i * 90.0F));
                poseStack.translate(0.0D, 0.0D, -radius);
                drawShieldQuad(poseStack, vc, 1.35F, 1.75F, rCol, gCol, bCol, pulseAlpha);
                poseStack.popPose();
            }
            // Subtle top cap ring
            poseStack.pushPose();
            poseStack.translate(0.0D, 1.75D, 0.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            drawShieldQuad(poseStack, vc, 1.45F, 1.45F, rCol, gCol, bCol, pulseAlpha * 0.55F);
            poseStack.popPose();
            poseStack.popPose();
        }

        if (parryTicks > 0) {
            // Crisp golden-cyan frontal light shield flashing on melee parry!
            float fade = Math.min(1.0F, parryTicks / 10.0F);
            float scale = 1.0F + (1.0F - fade) * 0.35F;
            poseStack.pushPose();
            poseStack.translate(0.0D, 2.05D, -1.55D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(time * 6.0F));
            drawShieldQuad(poseStack, vc, 1.45F * scale, 1.45F * scale, 1.0F, 0.88F, 0.42F, 0.82F * fade);
            poseStack.popPose();
            // Inner bright cyan cross-flash
            poseStack.pushPose();
            poseStack.translate(0.0D, 2.05D, -1.58D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(-time * 8.0F + 45.0F));
            drawShieldQuad(poseStack, vc, 1.05F * scale, 1.05F * scale, 0.55F, 0.96F, 1.0F, 0.72F * fade);
            poseStack.popPose();
        }
    }

    private static void drawShieldQuad(PoseStack poseStack, VertexConsumer vc,
                                       float halfW, float halfH,
                                       float r, float g, float b, float a) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        int fullBright = 0xF000F0;

        // Front face
        vc.vertex(m, -halfW, -halfH, 0.0F).color(r, g, b, a).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m,  halfW, -halfH, 0.0F).color(r, g, b, a).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m,  halfW,  halfH, 0.0F).color(r, g, b, a).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, -1).endVertex();
        vc.vertex(m, -halfW,  halfH, 0.0F).color(r, g, b, a).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, -1).endVertex();

        // Back face (double-sided visibility from all angles!)
        vc.vertex(m, -halfW,  halfH, 0.0F).color(r, g, b, a).uv(0.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m,  halfW,  halfH, 0.0F).color(r, g, b, a).uv(1.0F, 0.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m,  halfW, -halfH, 0.0F).color(r, g, b, a).uv(1.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, 1).endVertex();
        vc.vertex(m, -halfW, -halfH, 0.0F).color(r, g, b, a).uv(0.0F, 1.0F)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fullBright).normal(n, 0, 0, 1).endVertex();
    }
}
