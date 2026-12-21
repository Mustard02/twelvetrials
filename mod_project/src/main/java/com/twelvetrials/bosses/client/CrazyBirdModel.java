package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrazyBirdModel extends GeoModel<CrazyBirdEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/crazy_bird.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/crazy_bird.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/crazy_bird.animation.json");

    @Override
    public ResourceLocation getModelResource(CrazyBirdEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CrazyBirdEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CrazyBirdEntity animatable) {
        return ANIMATIONS;
    }
}
