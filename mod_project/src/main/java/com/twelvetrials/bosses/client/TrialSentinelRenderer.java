package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TrialSentinelRenderer extends GeoEntityRenderer<TrialSentinelEntity> {
    public TrialSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new TrialSentinelModel());
        this.shadowRadius = 0.85F;
        // 曜白圣蓝·星辉银龙骑士 v17.1（主体高 ~47.8u，按 1.15x 缩放 -> 头顶约 3.45 格、龙角顶约 3.90 格）
        this.withScale(1.15F);
        // 自动加载 trial_sentinel_glowmask.png 发光贴图（冰蓝龙瞳、皇家蓝宝石胸芯/腰带、苍穹翼脉与大剑刃槽）
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
