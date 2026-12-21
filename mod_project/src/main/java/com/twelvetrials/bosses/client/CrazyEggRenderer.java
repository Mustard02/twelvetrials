package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.CrazyEggEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrazyEggRenderer extends GeoEntityRenderer<CrazyEggEntity> {
    public CrazyEggRenderer(EntityRendererProvider.Context context) {
        super(context, new CrazyEggModel());
        this.shadowRadius = 0.4F;
    }
}
