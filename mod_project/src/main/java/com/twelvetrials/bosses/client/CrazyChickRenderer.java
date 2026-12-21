package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.CrazyChickEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CrazyChickRenderer extends GeoEntityRenderer<CrazyChickEntity> {
    public CrazyChickRenderer(EntityRendererProvider.Context context) {
        super(context, new CrazyChickModel());
        this.shadowRadius = 0.35F;
    }
}
