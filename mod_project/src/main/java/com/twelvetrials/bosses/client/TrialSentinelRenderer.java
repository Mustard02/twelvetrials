package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TrialSentinelRenderer extends GeoEntityRenderer<TrialSentinelEntity> {
    public TrialSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new TrialSentinelModel());
        this.shadowRadius = 0.5F;
        // 自动加载 trial_sentinel_glowmask.png 发光贴图（祖母绿双瞳、额饰宝石、腰带宝石、长矛与圆盾核心）
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
