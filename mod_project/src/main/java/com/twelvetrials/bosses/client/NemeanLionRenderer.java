package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.NemeanLionEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class NemeanLionRenderer extends GeoEntityRenderer<NemeanLionEntity> {
    public NemeanLionRenderer(EntityRendererProvider.Context context) {
        super(context, new NemeanLionModel());
        this.shadowRadius = 1.25F;
        // 自发光层：炽烈金瞳、吼叫口腔猩红弱点、背脊金脉与锐爪锋芒
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
