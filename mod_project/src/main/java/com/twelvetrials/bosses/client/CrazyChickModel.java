package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.CrazyChickEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CrazyChickModel extends GeoModel<CrazyChickEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/crazy_chick.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/crazy_chick.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/crazy_chick.animation.json");

    @Override
    public ResourceLocation getModelResource(CrazyChickEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(CrazyChickEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(CrazyChickEntity animatable) {
        return ANIMATIONS;
    }
}
