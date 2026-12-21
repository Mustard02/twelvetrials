package com.twelvetrials.bosses.registry;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.GiantDoomSkullEntity;
import com.twelvetrials.bosses.entity.IllagerKingEntity;
import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, TwelveTrialsMod.MOD_ID);

    public static final RegistryObject<EntityType<NetherSovereignEntity>> NETHER_SOVEREIGN =
            ENTITIES.register("nether_sovereign", () -> EntityType.Builder
                    .of(NetherSovereignEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 4.0F)
                    .fireImmune()
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .build("nether_sovereign"));

    public static final RegistryObject<EntityType<GiantDoomSkullEntity>> GIANT_DOOM_SKULL =
            ENTITIES.register("giant_doom_skull", () -> EntityType.Builder
                    .of(GiantDoomSkullEntity::new, MobCategory.MISC)
                    .sized(5.5F, 5.5F)
                    .fireImmune()
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build("giant_doom_skull"));

    public static final RegistryObject<EntityType<IllagerKingEntity>> ILLAGER_KING =
            ENTITIES.register("illager_king", () -> EntityType.Builder
                    .of(IllagerKingEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 3.1F)
                    .clientTrackingRange(80)
                    .updateInterval(2)
                    .build("illager_king"));

    public static final RegistryObject<EntityType<TrialSentinelEntity>> TRIAL_SENTINEL =
            ENTITIES.register("trial_sentinel", () -> EntityType.Builder
                    .of(TrialSentinelEntity::new, MobCategory.MISC)
                    .sized(0.75F, 2.0F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("trial_sentinel"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(NETHER_SOVEREIGN.get(), NetherSovereignEntity.createAttributes().build());
        event.put(ILLAGER_KING.get(), IllagerKingEntity.createAttributes().build());
        event.put(TRIAL_SENTINEL.get(), TrialSentinelEntity.createAttributes().build());
    }
}
