package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.ThunderScaleGuardianEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ThunderScaleGuardianModel extends GeoModel<ThunderScaleGuardianEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/thunder_scale_guardian.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/thunder_scale_guardian.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/thunder_scale_guardian.animation.json");

    @Override
    public ResourceLocation getModelResource(ThunderScaleGuardianEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ThunderScaleGuardianEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ThunderScaleGuardianEntity animatable) {
        return ANIMATIONS;
    }
}
