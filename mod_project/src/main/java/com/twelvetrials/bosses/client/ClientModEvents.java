package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.NETHER_SOVEREIGN.get(), NetherSovereignRenderer::new);
        event.registerEntityRenderer(ModEntities.GIANT_DOOM_SKULL.get(), GiantDoomSkullRenderer::new);
        event.registerEntityRenderer(ModEntities.ILLAGER_KING.get(), IllagerKingRenderer::new);
        event.registerEntityRenderer(ModEntities.TRIAL_SENTINEL.get(), TrialSentinelRenderer::new);
    }
}
