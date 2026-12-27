package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.NetherWraithEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class NetherWraithRenderer extends GeoEntityRenderer<NetherWraithEntity> {
    public NetherWraithRenderer(EntityRendererProvider.Context context) {
        super(context, new NetherWraithModel());
        this.shadowRadius = 0.35F;
        // 自动加载 nether_wraith_glowmask.png 发光层（魂青双瞳、胸腔核心与镰刃锋芒）
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
