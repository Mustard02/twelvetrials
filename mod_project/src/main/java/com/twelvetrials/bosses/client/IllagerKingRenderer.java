package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.IllagerKingEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class IllagerKingRenderer extends GeoEntityRenderer<IllagerKingEntity> {
    public IllagerKingRenderer(EntityRendererProvider.Context context) {
        super(context, new IllagerKingModel());
        this.shadowRadius = 0.8F;
        // 自动加载 illager_king_glowmask.png 发光贴图（祖母绿双瞳、王冠宝石、战旗菱纹与战戟刃锋）
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
