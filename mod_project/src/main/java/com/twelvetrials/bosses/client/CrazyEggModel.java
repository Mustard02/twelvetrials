package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.CrazyEggEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrazyEggModel extends GeoModel<CrazyEggEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/crazy_egg.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/crazy_egg.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/crazy_egg.animation.json");

    @Override
    public ResourceLocation getModelResource(CrazyEggEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CrazyEggEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CrazyEggEntity animatable) {
        return ANIMATIONS;
    }
}
