package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.AbyssalWardenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class AbyssalWardenRenderer extends GeoEntityRenderer<AbyssalWardenEntity> {
    public AbyssalWardenRenderer(EntityRendererProvider.Context context) {
        super(context, new AbyssalWardenModel());
        this.shadowRadius = 1.0F;
        // 自动加载 abyssal_warden_glowmask.png 发光层（面甲竖缝、胸/裙魂青符文与双骨刃锋芒脉络）
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
