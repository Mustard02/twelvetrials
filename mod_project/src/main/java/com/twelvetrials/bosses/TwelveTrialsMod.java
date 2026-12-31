package com.twelvetrials.bosses;

import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
import com.twelvetrials.bosses.registry.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.GeckoLib;

@Mod(TwelveTrialsMod.MOD_ID)
public class TwelveTrialsMod {
    public static final String MOD_ID = "twelvetrials";

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<CreativeModeTab> TWELVE_TRIALS_TAB = CREATIVE_TABS.register(
            "twelvetrials_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.twelvetrials"))
                    .icon(() -> new ItemStack(ModItems.NETHER_STAR_REMNANT.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.TRIAL_JOURNAL.get());
                        output.accept(ModItems.NETHER_STAR_REMNANT.get());
                        output.accept(ModItems.WAR_GOD_BELT.get());
                        output.accept(ModItems.CRAZY_BIRD_FEATHER.get());
                        output.accept(ModItems.BLOODIED_FEATHER.get());
                        output.accept(ModItems.BIRD_BLESSING_CHARM.get());
                        output.accept(ModItems.VILLAGER_FEAST_BUNDLE.get());
                        output.accept(ModItems.THUNDER_SCALE_CORE.get());
                        output.accept(ModItems.ABYSSAL_ECHO_HEART.get());
                        output.accept(ModItems.NEMEAN_GOLDEN_PELT.get());
                        output.accept(ModItems.NEMEAN_BROKEN_CLAW.get());
                        output.accept(ModItems.NETHER_SOVEREIGN_SPAWN_EGG.get());
                        output.accept(ModItems.ILLAGER_KING_SPAWN_EGG.get());
                        output.accept(ModItems.TRIAL_SENTINEL_SPAWN_EGG.get());
                        output.accept(ModItems.CRAZY_BIRD_SPAWN_EGG.get());
                        output.accept(ModItems.CRAZY_CHICK_SPAWN_EGG.get());
                        output.accept(ModItems.THUNDER_SCALE_GUARDIAN_SPAWN_EGG.get());
                        output.accept(ModItems.ABYSSAL_WARDEN_SPAWN_EGG.get());
                        output.accept(ModItems.NEMEAN_LION_SPAWN_EGG.get());
                    })
                    .build()
    );

    public TwelveTrialsMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        GeckoLib.initialize();
        ModNetwork.register();
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(ModEntities::registerAttributes);
    }
}
