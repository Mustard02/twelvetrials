package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.AbyssalWardenEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class AbyssalWardenModel extends GeoModel<AbyssalWardenEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/abyssal_warden.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/abyssal_warden.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/abyssal_warden.animation.json");

    @Override
    public ResourceLocation getModelResource(AbyssalWardenEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(AbyssalWardenEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(AbyssalWardenEntity animatable) {
        return ANIMATIONS;
    }
}
