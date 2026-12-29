package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.NemeanLionEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class NemeanLionModel extends GeoModel<NemeanLionEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/nemean_lion.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/nemean_lion.png");
    private static final ResourceLocation ANIMATION =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/nemean_lion.animation.json");

    @Override
    public ResourceLocation getModelResource(NemeanLionEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(NemeanLionEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(NemeanLionEntity animatable) {
        return ANIMATION;
    }
}
