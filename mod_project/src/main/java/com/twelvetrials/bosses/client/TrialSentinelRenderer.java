package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TrialSentinelRenderer extends GeoEntityRenderer<TrialSentinelEntity> {
    public TrialSentinelRenderer(EntityRendererProvider.Context context) {
        super(context, new TrialSentinelModel());
        this.shadowRadius = 0.5F;
    }
}
