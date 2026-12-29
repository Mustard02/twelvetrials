package com.twelvetrials.bosses.client;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.registry.ModEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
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
        event.registerEntityRenderer(ModEntities.CRAZY_BIRD.get(), CrazyBirdRenderer::new);
        event.registerEntityRenderer(ModEntities.CRAZY_CHICK.get(), CrazyChickRenderer::new);
        event.registerEntityRenderer(ModEntities.CRAZY_EGG.get(), CrazyEggRenderer::new);
        event.registerEntityRenderer(ModEntities.BIRD_DROPPINGS.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.35F, false));
        event.registerEntityRenderer(ModEntities.THUNDER_SCALE_GUARDIAN.get(), ThunderScaleGuardianRenderer::new);
        event.registerEntityRenderer(ModEntities.ABYSSAL_WARDEN.get(), AbyssalWardenRenderer::new);
        event.registerEntityRenderer(ModEntities.NETHER_WRAITH.get(), NetherWraithRenderer::new);
        event.registerEntityRenderer(ModEntities.NEMEAN_LION.get(), NemeanLionRenderer::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("quest_tracker", QuestTrackerHud.OVERLAY);
    }

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer playerRenderer) {
                playerRenderer.addLayer(new PlayerCorruptionLayer(playerRenderer));
            }
        }
    }
}
