package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TrialSentinelModel extends GeoModel<TrialSentinelEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/trial_sentinel.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/trial_sentinel.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/trial_sentinel.animation.json");

    @Override
    public ResourceLocation getModelResource(TrialSentinelEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(TrialSentinelEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(TrialSentinelEntity animatable) {
        return ANIMATIONS;
    }
}
