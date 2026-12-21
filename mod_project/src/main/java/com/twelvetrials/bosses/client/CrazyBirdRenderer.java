package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class CrazyBirdRenderer extends GeoEntityRenderer<CrazyBirdEntity> {
    public CrazyBirdRenderer(EntityRendererProvider.Context context) {
        super(context, new CrazyBirdModel());
        this.shadowRadius = 1.25F;
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
