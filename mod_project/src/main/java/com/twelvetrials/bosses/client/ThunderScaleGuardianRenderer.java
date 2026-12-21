package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.ThunderScaleGuardianEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class ThunderScaleGuardianRenderer extends GeoEntityRenderer<ThunderScaleGuardianEntity> {
    public ThunderScaleGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new ThunderScaleGuardianModel());
        this.shadowRadius = 1.6F;
        // 自动加载 thunder_scale_guardian_glowmask.png 发光贴图（电青龙目、龙须、背鳍电脉、尾鳍脉冲纹）
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
