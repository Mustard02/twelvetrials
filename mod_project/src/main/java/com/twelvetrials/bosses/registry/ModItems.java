package com.twelvetrials.bosses.registry;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.client.ClientScreenHelper;
import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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

    public static final RegistryObject<Item> ABYSSAL_ECHO_HEART = ITEMS.register(
            "abyssal_echo_heart",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.abyssal_echo_heart.tooltip")
                            .withStyle(ChatFormatting.AQUA));
                }
            }
    );

    public static final RegistryObject<Item> ABYSSAL_WARDEN_SPAWN_EGG = ITEMS.register(
            "abyssal_warden_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ABYSSAL_WARDEN, 0x161920, 0x38D4F0, new Item.Properties())
    );

    public static final RegistryObject<Item> NEMEAN_GOLDEN_PELT = ITEMS.register(
            "nemean_golden_pelt",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide && level instanceof ServerLevel sl) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
                        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0));
                        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1));
                        player.getCooldowns().addCooldown(this, 360);
                        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.7, 0.6, 0.7, 0.06);
                        sl.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_GOLD, SoundSource.PLAYERS, 1.4F, 0.9F);
                        sl.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.1F, 1.2F);
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.nemean_golden_pelt.tooltip")
                            .withStyle(ChatFormatting.GOLD));
                }
            }
    );

    public static final RegistryObject<Item> NEMEAN_BROKEN_CLAW = ITEMS.register(
            "nemean_broken_claw",
            () -> new SwordItem(Tiers.NETHERITE, 5, -1.6F, new Item.Properties().durability(24).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.nemean_broken_claw.tooltip")
                            .withStyle(ChatFormatting.YELLOW));
                }
            }
    );

    public static final RegistryObject<Item> NEMEAN_LION_SPAWN_EGG = ITEMS.register(
            "nemean_lion_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.NEMEAN_LION, 0xD4AF37, 0xB8202A, new Item.Properties())
    );

    public static final RegistryObject<Item> BLOODIED_FEATHER = ITEMS.register(
            "bloodied_feather",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide && level instanceof ServerLevel sl) {
                        Vec3 look = player.getLookAngle().multiply(1, 0, 1);
                        Vec3 dir = look.lengthSqr() > 1e-4 ? look.normalize() : new Vec3(0, 0, 1);
                        CrazyBirdEntity bird = ModEntities.CRAZY_BIRD.get().create(sl);
                        if (bird != null) {
                            bird.moveTo(player.getX() + dir.x * 10.0, player.getY() + 0.5, player.getZ() + dir.z * 10.0,
                                    player.getYRot() + 180.0F, 0.0F);
                            bird.setTarget(player);
                            sl.addFreshEntity(bird);
                            sl.playSound(null, bird.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.5F, 1.2F);
                            if (!player.getAbilities().instabuild) {
                                stack.shrink(1);
                            }
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.bloodied_feather.tooltip")
                            .withStyle(ChatFormatting.RED));
                }
            }
    );

    public static final RegistryObject<Item> BIRD_BLESSING_CHARM = ITEMS.register(
            "bird_blessing_charm",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)) {
                @Override
                public boolean isFoil(ItemStack stack) {
                    return true;
                }

                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    Vec3 look = player.getLookAngle().normalize();
                    player.setDeltaMovement(look.x * 1.15, Math.max(0.65, look.y * 0.9 + 0.45), look.z * 1.15);
                    player.hurtMarked = true;
                    player.fallDistance = 0.0F;
                    if (!level.isClientSide && level instanceof ServerLevel sl) {
                        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1));
                        player.getCooldowns().addCooldown(this, 120);
                        sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 16, 0.5, 0.3, 0.5, 0.08);
                        sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 4, 0.5, 0.4, 0.5, 0.05);
                        sl.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.0F, 1.55F);
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.bird_blessing_charm.tooltip")
                            .withStyle(ChatFormatting.AQUA));
                }
            }
    );

    public static final RegistryObject<Item> VILLAGER_FEAST_BUNDLE = ITEMS.register(
            "villager_feast_bundle",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (!level.isClientSide) {
                        player.getInventory().placeItemBackInInventory(new ItemStack(Items.COOKED_CHICKEN, 24));
                        player.getInventory().placeItemBackInInventory(new ItemStack(Items.COOKED_BEEF, 16));
                        player.getInventory().placeItemBackInInventory(new ItemStack(Items.BREAD, 16));
                        player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, 12));
                        player.getInventory().placeItemBackInInventory(new ItemStack(Items.GOLDEN_APPLE, 2));
                        level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1.2F, 1.0F);
                        if (!player.getAbilities().instabuild) {
                            stack.shrink(1);
                        }
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.villager_feast_bundle.tooltip")
                            .withStyle(ChatFormatting.GREEN));
                }
            }
    );

    public static final RegistryObject<Item> TRIAL_JOURNAL = ITEMS.register(
            "trial_journal",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (level.isClientSide) {
                        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientScreenHelper::openTrialJournal);
                    }
                    return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
                }

                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.translatable("item.twelvetrials.trial_journal.tooltip")
                            .withStyle(ChatFormatting.GOLD));
                }
            }
    );
}
