package com.twelvetrials.bosses.registry;

import com.twelvetrials.bosses.TwelveTrialsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 自定义巴洛克教堂管风琴与音乐会三角钢琴多采样音源（4 个音区：C2 / C3 / C4 / C5）。
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, TwelveTrialsMod.MOD_ID);

    public static final RegistryObject<SoundEvent> ORGAN_SHORT_C2 = register("organ_short_c2");
    public static final RegistryObject<SoundEvent> ORGAN_SHORT_C3 = register("organ_short_c3");
    public static final RegistryObject<SoundEvent> ORGAN_SHORT_C4 = register("organ_short_c4");
    public static final RegistryObject<SoundEvent> ORGAN_SHORT_C5 = register("organ_short_c5");

    public static final RegistryObject<SoundEvent> ORGAN_LONG_C2 = register("organ_long_c2");
    public static final RegistryObject<SoundEvent> ORGAN_LONG_C3 = register("organ_long_c3");
    public static final RegistryObject<SoundEvent> ORGAN_LONG_C4 = register("organ_long_c4");
    public static final RegistryObject<SoundEvent> ORGAN_LONG_C5 = register("organ_long_c5");

    public static final RegistryObject<SoundEvent> ORGAN_HALO_C2 = register("organ_halo_c2");
    public static final RegistryObject<SoundEvent> ORGAN_HALO_C3 = register("organ_halo_c3");
    public static final RegistryObject<SoundEvent> ORGAN_HALO_C4 = register("organ_halo_c4");
    public static final RegistryObject<SoundEvent> ORGAN_HALO_C5 = register("organ_halo_c5");

    public static final RegistryObject<SoundEvent> PIANO_C2 = register("piano_c2");
    public static final RegistryObject<SoundEvent> PIANO_C3 = register("piano_c3");
    public static final RegistryObject<SoundEvent> PIANO_C4 = register("piano_c4");
    public static final RegistryObject<SoundEvent> PIANO_C5 = register("piano_c5");

    private ModSounds() {}

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(TwelveTrialsMod.MOD_ID, name)));
    }

    public static SoundEvent organShort(int zone) {
        return switch (clampZone(zone)) {
            case 0 -> ORGAN_SHORT_C2.get();
            case 1 -> ORGAN_SHORT_C3.get();
            case 2 -> ORGAN_SHORT_C4.get();
            default -> ORGAN_SHORT_C5.get();
        };
    }

    public static SoundEvent organLong(int zone) {
        return switch (clampZone(zone)) {
            case 0 -> ORGAN_LONG_C2.get();
            case 1 -> ORGAN_LONG_C3.get();
            case 2 -> ORGAN_LONG_C4.get();
            default -> ORGAN_LONG_C5.get();
        };
    }

    public static SoundEvent organHalo(int zone) {
        return switch (clampZone(zone)) {
            case 0 -> ORGAN_HALO_C2.get();
            case 1 -> ORGAN_HALO_C3.get();
            case 2 -> ORGAN_HALO_C4.get();
            default -> ORGAN_HALO_C5.get();
        };
    }

    public static SoundEvent piano(int zone) {
        return switch (clampZone(zone)) {
            case 0 -> PIANO_C2.get();
            case 1 -> PIANO_C3.get();
            case 2 -> PIANO_C4.get();
            default -> PIANO_C5.get();
        };
    }

    private static int clampZone(int zone) {
        return Math.max(0, Math.min(3, zone));
    }
}
