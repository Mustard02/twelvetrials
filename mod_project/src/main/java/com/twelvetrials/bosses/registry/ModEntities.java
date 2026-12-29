package com.twelvetrials.bosses.registry;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.AbyssalWardenEntity;
import com.twelvetrials.bosses.entity.BirdDroppingsEntity;
import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import com.twelvetrials.bosses.entity.CrazyChickEntity;
import com.twelvetrials.bosses.entity.CrazyEggEntity;
import com.twelvetrials.bosses.entity.GiantDoomSkullEntity;
import com.twelvetrials.bosses.entity.IllagerKingEntity;
import com.twelvetrials.bosses.entity.NemeanLionEntity;
import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import com.twelvetrials.bosses.entity.NetherWraithEntity;
import com.twelvetrials.bosses.entity.ThunderScaleGuardianEntity;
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

    public static final RegistryObject<EntityType<CrazyBirdEntity>> CRAZY_BIRD =
            ENTITIES.register("crazy_bird", () -> EntityType.Builder
                    .of(CrazyBirdEntity::new, MobCategory.MONSTER)
                    .sized(1.8F, 3.8F)
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .build("crazy_bird"));

    public static final RegistryObject<EntityType<CrazyChickEntity>> CRAZY_CHICK =
            ENTITIES.register("crazy_chick", () -> EntityType.Builder
                    .of(CrazyChickEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.85F)
                    .clientTrackingRange(48)
                    .updateInterval(2)
                    .build("crazy_chick"));

    public static final RegistryObject<EntityType<CrazyEggEntity>> CRAZY_EGG =
            ENTITIES.register("crazy_egg", () -> EntityType.Builder
                    .of(CrazyEggEntity::new, MobCategory.MISC)
                    .sized(0.65F, 0.8F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("crazy_egg"));

    public static final RegistryObject<EntityType<BirdDroppingsEntity>> BIRD_DROPPINGS =
            ENTITIES.register("bird_droppings", () -> EntityType.Builder
                    .<BirdDroppingsEntity>of(BirdDroppingsEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("bird_droppings"));

    public static final RegistryObject<EntityType<ThunderScaleGuardianEntity>> THUNDER_SCALE_GUARDIAN =
            ENTITIES.register("thunder_scale_guardian", () -> EntityType.Builder
                    .of(ThunderScaleGuardianEntity::new, MobCategory.MONSTER)
                    .sized(2.8F, 2.8F)
                    .clientTrackingRange(112)
                    .updateInterval(2)
                    .build("thunder_scale_guardian"));

    public static final RegistryObject<EntityType<AbyssalWardenEntity>> ABYSSAL_WARDEN =
            ENTITIES.register("abyssal_warden", () -> EntityType.Builder
                    .of(AbyssalWardenEntity::new, MobCategory.MONSTER)
                    .sized(1.6F, 3.6F)
                    .clientTrackingRange(96)
                    .updateInterval(2)
                    .build("abyssal_warden"));

    public static final RegistryObject<EntityType<NetherWraithEntity>> NETHER_WRAITH =
            ENTITIES.register("nether_wraith", () -> EntityType.Builder
                    .of(NetherWraithEntity::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.15F)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .updateInterval(2)
                    .build("nether_wraith"));

    public static final RegistryObject<EntityType<NemeanLionEntity>> NEMEAN_LION =
            ENTITIES.register("nemean_lion", () -> EntityType.Builder
                    .of(NemeanLionEntity::new, MobCategory.MONSTER)
                    .sized(1.7F, 3.9F)
                    .clientTrackingRange(112)
                    .updateInterval(2)
                    .build("nemean_lion"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(NETHER_SOVEREIGN.get(), NetherSovereignEntity.createAttributes().build());
        event.put(ILLAGER_KING.get(), IllagerKingEntity.createAttributes().build());
        event.put(TRIAL_SENTINEL.get(), TrialSentinelEntity.createAttributes().build());
        event.put(CRAZY_BIRD.get(), CrazyBirdEntity.createAttributes().build());
        event.put(CRAZY_CHICK.get(), CrazyChickEntity.createAttributes().build());
        event.put(CRAZY_EGG.get(), CrazyEggEntity.createAttributes().build());
        event.put(THUNDER_SCALE_GUARDIAN.get(), ThunderScaleGuardianEntity.createAttributes().build());
        event.put(ABYSSAL_WARDEN.get(), AbyssalWardenEntity.createAttributes().build());
        event.put(NETHER_WRAITH.get(), NetherWraithEntity.createAttributes().build());
        event.put(NEMEAN_LION.get(), NemeanLionEntity.createAttributes().build());
    }
}
