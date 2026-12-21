package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class NetherSovereignRenderer extends GeoEntityRenderer<NetherSovereignEntity> {
    public NetherSovereignRenderer(EntityRendererProvider.Context context) {
        super(context, new NetherSovereignModel());
        this.shadowRadius = 0.85F;
        // Uses nether_sovereign_glowmask.png automatically for glowing eyes, core, blade rune & skull fissures!
        this.addRenderLayer(new AutoGlowingGeoLayer<>(this));
        // Renders 3D rotating cyan anti-projectile barrier & golden-cyan greatsword parry light shield!
        this.addRenderLayer(new NetherSovereignShieldLayer(this));
    }
}
