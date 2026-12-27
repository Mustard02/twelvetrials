package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.NetherWraithEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class NetherWraithModel extends GeoModel<NetherWraithEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "geo/nether_wraith.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "textures/entity/nether_wraith.png");
    private static final ResourceLocation ANIMATIONS =
            new ResourceLocation(TwelveTrialsMod.MOD_ID, "animations/nether_wraith.animation.json");

    @Override
    public ResourceLocation getModelResource(NetherWraithEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(NetherWraithEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(NetherWraithEntity animatable) {
        return ANIMATIONS;
    }
}
