package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.IllagerKingEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class IllagerKingModel extends GeoModel<IllagerKingEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/illager_king.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/illager_king.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/illager_king.animation.json");

    @Override
    public ResourceLocation getModelResource(IllagerKingEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(IllagerKingEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(IllagerKingEntity animatable) {
        return ANIMATIONS;
    }
}
