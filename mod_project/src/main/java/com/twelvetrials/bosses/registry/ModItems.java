package com.twelvetrials.bosses.registry;

import com.twelvetrials.bosses.TwelveTrialsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TwelveTrialsMod.MOD_ID);

    public static final RegistryObject<Item> NETHER_STAR_REMNANT = ITEMS.register(
            "nether_star_remnant",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.nether_star_remnant.tooltip")
                            .withStyle(ChatFormatting.AQUA));
                }
            }
    );

    public static final RegistryObject<Item> NETHER_SOVEREIGN_SPAWN_EGG = ITEMS.register(
            "nether_sovereign_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NETHER_SOVEREIGN, 0x22262E, 0x3AD4F2, new Item.Properties())
    );

    public static final RegistryObject<Item> WAR_GOD_BELT = ITEMS.register(
            "war_god_belt",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.war_god_belt.tooltip")
                            .withStyle(ChatFormatting.GOLD));
                }
            }
    );

    public static final RegistryObject<Item> ILLAGER_KING_SPAWN_EGG = ITEMS.register(
            "illager_king_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ILLAGER_KING, 0x383A42, 0x30D67A, new Item.Properties())
    );

    public static final RegistryObject<Item> TRIAL_SENTINEL_SPAWN_EGG = ITEMS.register(
            "trial_sentinel_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TRIAL_SENTINEL, 0xECE4D0, 0x2E9B70, new Item.Properties())
    );

    public static final RegistryObject<Item> CRAZY_BIRD_FEATHER = ITEMS.register(
            "crazy_bird_feather",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.crazy_bird_feather.tooltip")
                            .withStyle(ChatFormatting.YELLOW));
                }
            }
    );

    public static final RegistryObject<Item> BIRD_DROPPINGS = ITEMS.register(
            "bird_droppings",
            () -> new Item(new Item.Properties().stacksTo(16))
    );

    public static final RegistryObject<Item> CRAZY_BIRD_SPAWN_EGG = ITEMS.register(
            "crazy_bird_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CRAZY_BIRD, 0xD4AF37, 0xDA7D18, new Item.Properties())
    );

    public static final RegistryObject<Item> CRAZY_CHICK_SPAWN_EGG = ITEMS.register(
            "crazy_chick_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CRAZY_CHICK, 0xEFE07A, 0xC4731E, new Item.Properties())
    );

    public static final RegistryObject<Item> THUNDER_SCALE_CORE = ITEMS.register(
            "thunder_scale_core",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.thunder_scale_core.tooltip")
                            .withStyle(ChatFormatting.AQUA));
                }
            }
    );

    public static final RegistryObject<Item> THUNDER_SCALE_GUARDIAN_SPAWN_EGG = ITEMS.register(
            "thunder_scale_guardian_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.THUNDER_SCALE_GUARDIAN, 0x214D4C, 0x6EEFFF, new Item.Properties())
    );
}
