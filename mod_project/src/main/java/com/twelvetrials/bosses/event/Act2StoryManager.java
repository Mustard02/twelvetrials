package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.IllagerKingEntity;
import com.twelvetrials.bosses.entity.NemeanLionEntity;
import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
import com.twelvetrials.bosses.world.Act2WorldBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 第二大幕《焦土与金鬃——血仇的试金石》（tt_stage 20..35）全流程核心控制器：
 *  - 剧情道具工厂（塞勒涅密信、巴洛砥石、狮王晶石残片、碎裂银龙徽记、瓦伦残页、龙鳞护符、魂灯、海图残页）
 *  - 场景交互（灰烬驿道熄灭篝火、裂谷暗石祭坛、断翼军营遗物石匣）
 *  - 战前演出节奏（§4.3 瓦伦两拍对峙、堕化动态分岐台词、受击即时解锁）
 *  - 战后命运回调（涅墨亚狮王 / 灾厄之王 / 疯狂大鸟镜像）与守望者气泡情绪演变
 *  - 防软锁机制与进度跳转
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Act2StoryManager {
    public static final String TAG_SCOUT = "tt_act2_scout";
    public static final String TAG_LION = "tt_act2_lion";
    public static final String TAG_GUARD = "tt_act2_guard";
    public static final String TAG_VALEN = "tt_act2_valen";
    public static final String TAG_VALEN_GUARD = "tt_act2_valen_guard";

    public static final String NBT_ITEM_ID = "tt_item_id";
    public static final String NBT_PARENTS_RATION = "tt_parents_ration";

    private static final Map<UUID, Long> LAST_AMBIENT_BUBBLE_MS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> LAST_LION_TIP_TICK = new ConcurrentHashMap<>();
    private static final Set<UUID> BIRD_ENTRY_BUBBLE_SENT = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> CANYON_WARN_SENT = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> SCOUTS_CLEAR_NOTIFIED = ConcurrentHashMap.newKeySet();

    private static volatile boolean scoutsSpawned = false;
    private static volatile boolean guardsSpawned = false;
    private static volatile int valenIntroState = 0; // 0=待机, 1=演播中, 2=已开战
    private static volatile int valenIntroTick = 0;

    private Act2StoryManager() {}

    // ===================== 1. 剧情道具工厂 =====================

    private static ItemStack taggedItem(ItemStack stack, String ttItemId, String nameJson, String... loreLines) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(NBT_ITEM_ID, ttItemId);
        CompoundTag display = new CompoundTag();
        display.putString("Name", nameJson);
        if (loreLines.length > 0) {
            ListTag lore = new ListTag();
            for (String line : loreLines) {
                lore.add(StringTag.valueOf(line));
            }
            display.put("Lore", lore);
        }
        tag.put("display", display);
        return stack;
    }

    public static ItemStack createSeleneLetter() {
        return taggedItem(
                new ItemStack(Items.PAPER),
                "selene_letter",
                "{\"text\":\"塞勒涅的密信\",\"color\":\"blue\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"蓝色蜡封的星辉信鸽卷轴\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"右键展阅\",\"color\":\"aqua\",\"italic\":false}"
        );
    }

    public static ItemStack createBarlowWhetstone() {
        return taggedItem(
                new ItemStack(Items.FLINT),
                "barlow_whetstone",
                "{\"text\":\"巴洛的淬火砥石\",\"color\":\"gold\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"破皮纸包着的磨刀石，附歪斜炭字：\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"「别给我把剑砍卷刃了，小子。」\",\"color\":\"yellow\",\"italic\":true}",
                "{\"text\":\"右键打磨主手/快捷栏最佳兵器\",\"color\":\"green\",\"italic\":false}"
        );
    }

    public static ItemStack createLionCrystalShard() {
        return taggedItem(
                new ItemStack(Items.AMETHYST_SHARD),
                "lion_crystal_shard",
                "{\"text\":\"涅墨亚晶石残片\",\"color\":\"dark_purple\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"从涅墨亚狮王胸口剥离的紫晶，与北坡洞穴同源。\",\"color\":\"gray\",\"italic\":false}"
        );
    }

    public static ItemStack createSilverDragonBadge() {
        return taggedItem(
                new ItemStack(Items.PRISMARINE_CRYSTALS),
                "silver_dragon_badge",
                "{\"text\":\"碎裂的银龙旧徽记\",\"color\":\"aqua\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"圣裔守望者曾赐予前代试炼者的披风徽记。\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"右键细看\",\"color\":\"aqua\",\"italic\":false}"
        );
    }

    public static ItemStack createValenPage() {
        return taggedItem(
                new ItemStack(Items.PAPER),
                "valen_page",
                "{\"text\":\"瓦伦的残页\",\"color\":\"red\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"字迹凌厉而焦黑，边缘残留着硫磺味。\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"右键展阅\",\"color\":\"yellow\",\"italic\":false}"
        );
    }

    public static ItemStack createDragonscaleCharm() {
        return taggedItem(
                new ItemStack(Items.PRISMARINE_SHARD),
                "dragonscale_charm",
                "{\"text\":\"龙鳞微光护符\",\"color\":\"aqua\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"纯净之路的馈赠 · 守望者亲手交付的护符\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"右键获得 10s 再生与护盾（45s 冷却）\",\"color\":\"green\",\"italic\":false}"
        );
    }

    public static ItemStack createNetherRiftLantern() {
        return taggedItem(
                new ItemStack(Items.SOUL_LANTERN),
                "nether_rift_lantern",
                "{\"text\":\"冥火裂隙魂灯\",\"color\":\"dark_aqua\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"第三大幕线索 · 指向幽冥骨皇与冥火裂隙\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"右键查阅\",\"color\":\"aqua\",\"italic\":false}"
        );
    }

    public static ItemStack createStormChartPage() {
        return taggedItem(
                new ItemStack(Items.MAP),
                "storm_chart_page",
                "{\"text\":\"风暴海图残页\",\"color\":\"aqua\",\"bold\":true,\"italic\":false}",
                "{\"text\":\"第三大幕线索 · 雷鳞守卫者 / 深渊监守者 / 牛粪山\",\"color\":\"gray\",\"italic\":false}",
                "{\"text\":\"右键查阅\",\"color\":\"aqua\",\"italic\":false}"
        );
    }

    public static ItemStack createParentsRation() {
        ItemStack bread = new ItemStack(Items.BREAD, 1);
        CompoundTag tag = bread.getOrCreateTag();
        tag.putBoolean(NBT_PARENTS_RATION, true);
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"温热的干粮\",\"color\":\"gold\",\"italic\":false}");
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf("{\"text\":\"母亲塞进你行囊里的面包，还带着麦香。\",\"color\":\"gray\",\"italic\":false}"));
        display.put("Lore", lore);
        tag.put("display", display);
        return bread;
    }

    public static boolean isParentsRation(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.BREAD)) return false;
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.getBoolean(NBT_PARENTS_RATION)) return true;
        String name = stack.getHoverName().getString();
        return name.contains("温热的干粮") || name.contains("沾尘的温热干粮");
    }

    public static boolean hasStoryItem(ServerPlayer sp, String ttItemId) {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack st = sp.getInventory().getItem(i);
            if (!st.isEmpty() && st.hasTag() && ttItemId.equals(st.getTag().getString(NBT_ITEM_ID))) {
                return true;
            }
        }
        return false;
    }

    public static void giveUniqueStoryItem(ServerPlayer sp, ItemStack stack, String ttItemId) {
        if (hasStoryItem(sp, ttItemId)) return;
        if (!sp.getInventory().add(stack)) {
            sp.drop(stack, false);
        }
    }

    public static int readStoryStage(MinecraftServer srv) {
        if (srv == null) return 0;
        Scoreboard sb = srv.getScoreboard();
        Objective obj = sb.getObjective("tt_stage");
        if (obj == null || !sb.hasPlayerScore("#stage", obj)) return 0;
        return sb.getOrCreatePlayerScore("#stage", obj).getScore();
    }

    private static void writeStoryStageScore(MinecraftServer srv, int stage) {
        Scoreboard sb = srv.getScoreboard();
        Objective obj = sb.getObjective("tt_stage");
        if (obj == null) {
            obj = sb.addObjective("tt_stage", ObjectiveCriteria.DUMMY,
                    Component.literal("主线阶段"), ObjectiveCriteria.RenderType.INTEGER);
        }
        sb.getOrCreatePlayerScore("#stage", obj).setScore(stage);
    }

    // ===================== 2. 道具右键交互 =====================

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !stack.hasTag()) return;
        String id = stack.getTag().getString(NBT_ITEM_ID);
        if (id.isEmpty()) return;

        switch (id) {
            case "selene_letter" -> {
                CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_READ_SELENE_LETTER);
                TownDialogueManager.openLoreReader(
                        sp,
                        "塞勒涅的密信",
                        "蓝色蜡封 · 星辉法师塔",
                        "旅人：\n你走后我连夜比对了北坡洞穴带回的那枚异常晶石。它绝非天然矿脉，而是能强行催熟、污染试炼古兽的「外来催蚀核心」。\n近来沿海雷暴骤增，地下矿脉也传来异常低鸣——若你在圣阳裂谷见到同样的紫晶，千万不要徒手触碰！另外，别太苛责那位银龙守望者……有些旧债，他背得太久了。\n——塞勒涅"
                );
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            case "barlow_whetstone" -> {
                useBarlowWhetstone(sp, stack);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            case "valen_page" -> {
                TownDialogueManager.openLoreReader(
                        sp,
                        "瓦伦的残页",
                        "裂谷暗石祭坛遗留 · 字迹焦黑",
                        "「银龙骑士教我屠兽，却没教我怎么压住心里的饥饿。\n家乡化成焦土那夜我就发誓，再也不做任人宰割的凡人……吞下第一颗魂核时，一切恐惧都消失了，连痛都不剩。\n若守望者不敢给我答案，我就亲手撕开这座圣殿。」"
                );
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9F, 0.85F);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            case "silver_dragon_badge" -> {
                sp.displayClientMessage(Component.literal("§b这枚碎裂的银龙旧徽记刻着旧日编号——回裂谷外营地 (-62, 65, 240) 当面问清楚守望者吧。"), true);
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            case "dragonscale_charm" -> {
                if (sp.getCooldowns().isOnCooldown(stack.getItem())) {
                    sp.displayClientMessage(Component.literal("§7龙鳞微光护符充能中……"), true);
                } else {
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0));
                    sp.getCooldowns().addCooldown(stack.getItem(), 900);
                    sp.serverLevel().sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.2, sp.getZ(), 18, 0.6, 0.6, 0.6, 0.05);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1F, 1.25F);
                    sp.displayClientMessage(Component.literal("§b✦ 龙鳞微光护符亮起：获得 10s 再生与伤害吸收！"), true);
                }
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            case "nether_rift_lantern" -> {
                TownDialogueManager.openLoreReader(
                        sp,
                        "冥火裂隙魂灯",
                        "第三大幕线索 · 幽冥维度",
                        "灯芯里跳动着不灭的青蓝冥火，指针隐隐朝向炽热的地底深处。\n瓦伦临终警告：「地下醒了。」那位曾经净化幽魂的大贤者「幽冥骨皇」，似乎也被同一批外来晶石腐蚀了执念。\n（可使用 /summon twelvetrials:nether_sovereign 或后续主线探索幽冥裂隙）"
                );
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            case "storm_chart_page" -> {
                TownDialogueManager.openLoreReader(
                        sp,
                        "风暴海图残页",
                        "第三大幕线索 · 自由试炼航路",
                        "残缺的海图上用朱笔圈出三处异动：\n1. 沿海风暴礁 ——「雷鳞守卫者」体内的古鳞正与紫晶共鸣，雷暴频发；\n2. 幽匿深处 —— 集齐共鸣残片后，第一阶段收官守门人「深渊监守者」正在苏醒；\n3. 高地河谷 —— 传闻「牛粪山」恶臭熏天，可作为第五试炼插曲调节旅途节奏。"
                );
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
            }
            default -> {}
        }
    }

    private static void useBarlowWhetstone(ServerPlayer sp, ItemStack whetstone) {
        ItemStack bestWeapon = ItemStack.EMPTY;
        ItemStack offhand = sp.getOffhandItem();
        if (offhand.getItem() instanceof SwordItem || offhand.getItem() instanceof AxeItem) {
            bestWeapon = offhand;
        }
        if (bestWeapon.isEmpty()) {
            for (int i = 0; i < 9; i++) {
                ItemStack candidate = sp.getInventory().getItem(i);
                if (candidate.getItem() instanceof SwordItem || candidate.getItem() instanceof AxeItem) {
                    bestWeapon = candidate;
                    break;
                }
            }
        }
        if (!bestWeapon.isEmpty()) {
            if (bestWeapon.isDamaged()) {
                bestWeapon.setDamageValue(Math.max(0, bestWeapon.getDamageValue() - 120));
            }
            if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, bestWeapon) <= 0) {
                bestWeapon.enchant(Enchantments.SHARPNESS, 1);
            }
        }
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 0));
        ServerLevel sl = sp.serverLevel();
        sl.playSound(null, sp.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 1.1F, 1.05F);
        sl.playSound(null, sp.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, 1.4F);
        sl.sendParticles(ParticleTypes.CRIT, sp.getX(), sp.getY() + 1.2, sp.getZ(), 18, 0.45, 0.4, 0.45, 0.14);
        sp.sendSystemMessage(Component.literal("§6[巴洛的淬火砥石] §f刃口焕然一新！（锋利 I 打磨 + 5 分钟力量 I）\n§7§o「别给我把剑砍卷刃了，小子。」"));
        CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_USED_WHETSTONE);
        if (!sp.getAbilities().instabuild) {
            whetstone.shrink(1);
        }
    }

    // ===================== 3. 场景方块右键交互 =====================

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        BlockPos pos = event.getPos();
        int st = readStoryStage(sp.getServer());

        // A. 灰烬驿道篝火
        if (pos.distManhattan(Act2WorldBuilder.ASH_CAMPFIRE_POS) <= 2
                && event.getLevel().getBlockState(pos).getBlock() instanceof CampfireBlock) {
            if (st == 21) {
                if (countAliveTagged(sp.serverLevel(), TAG_SCOUT) > 0) {
                    sp.displayClientMessage(Component.literal("§c先清理南边围堵盐车的灾厄斥候，再回来生火整备！"), true);
                    event.setCanceled(true);
                    return;
                }
                lightCampfire(sp.serverLevel(), pos);
                TownDialogueManager.openAct2CampfireDialogue(sp);
                event.setCanceled(true);
                return;
            }
            if (st == 22) {
                lightCampfire(sp.serverLevel(), pos);
                TrialSentinelEntity s = findStorySentinel(sp.serverLevel());
                TownDialogueManager.openNpcDialogue(sp, s != null ? s.getId() : -1, "dragon_girl", "圣裔守望者", "act2_fork");
                event.setCanceled(true);
                return;
            }
        }

        // B. 试炼碑林紫晶交互 (Stage 25)
        if (st == 25 && pos.distManhattan(Act2WorldBuilder.CANYON_ENTRANCE_POS) <= 10) {
            BlockState bs = event.getLevel().getBlockState(pos);
            if (bs.is(Blocks.AMETHYST_CLUSTER) || bs.is(Blocks.MEDIUM_AMETHYST_BUD)
                    || bs.is(Blocks.BUDDING_AMETHYST) || bs.is(Blocks.CRYING_OBSIDIAN)) {
                triggerStage25SteleInspection(sp);
                event.setCanceled(true);
                return;
            }
        }

        // C. 裂谷深处暗石祭坛 (Stage 28)
        if (st == 28 && pos.distManhattan(Act2WorldBuilder.CANYON_ALTAR_POS.above()) <= 2) {
            completeStage28Altar(sp);
            event.setCanceled(true);
            return;
        }

        // D. 断翼军营遗物石匣 (Stage 34)
        if (st == 34 && pos.distManhattan(Act2WorldBuilder.VALEN_COFFER_POS) <= 2) {
            completeStage34Coffer(sp);
            event.setCanceled(true);
        }
    }

    private static void triggerStage25SteleInspection(ServerPlayer sp) {
        if (readStoryStage(sp.getServer()) != 25) return;
        ServerLevel sl = sp.serverLevel();
        BlockPos entrance = Act2WorldBuilder.CANYON_ENTRANCE_POS;
        boolean already = CrazyBirdStoryEvents.hasAct2Flag(sp, QuestSnapshot.ACT2_INSPECTED_STELES);
        if (!already || CANYON_WARN_SENT.add(sp.getUUID())) {
            CANYON_WARN_SENT.add(sp.getUUID());
            CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_INSPECTED_STELES);
            sl.playSound(null, entrance, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 0.85F);
            sl.playSound(null, Act2WorldBuilder.LION_ARENA_CENTER, SoundEvents.RAVAGER_AMBIENT, SoundSource.HOSTILE, 0.9F, 0.65F);
            sl.sendParticles(ParticleTypes.PORTAL, entrance.getX() + 0.5, entrance.getY() + 1.0, entrance.getZ() + 0.5, 28, 1.6, 0.8, 1.6, 0.12);
            sl.sendParticles(ParticleTypes.FLAME, -74.0, 66.2, 258.0, 14, 0.8, 0.4, 0.8, 0.04);
            sp.sendSystemMessage(Component.literal("§b[圣裔守望者] §f「停下。别碰那些发紫的碎块……这里的金鬃古兽不该这么狂躁。握紧武器，它就在西南方的环形斗兽场 (-92, 65, 276) 里！」"));
            sp.displayClientMessage(Component.literal("§6§l✦ 已查探紫晶碑林！向西南步入环形斗兽场 (-92, 65, 276) 迎战涅墨亚狮王！"), true);
            CrazyBirdStoryEvents.syncQuestToPlayer(sp, 2, "2.3 圣阳裂谷：金鬃试炼", "已查探紫晶碑林 · 向西南步入斗兽场 (-92, 65, 276)");
            TrialSentinelEntity s = findStorySentinel(sl);
            if (s != null) {
                ModNetwork.sendSpeechBubble(s, "停下。别碰那些发紫的碎块……这里的金鬃古兽不该这么狂躁。", 0xFF8877, 115);
            }
        }
    }

    private static void lightCampfire(ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        if (state.hasProperty(CampfireBlock.LIT) && !state.getValue(CampfireBlock.LIT)) {
            sl.setBlock(pos, state.setValue(CampfireBlock.LIT, true), 3);
            sl.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.1F, 1.0F);
            sl.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.04);
        }
    }

    public static void completeStage28Altar(ServerPlayer sp) {
        if (readStoryStage(sp.getServer()) != 28) return;
        ServerLevel sl = sp.serverLevel();
        for (ServerPlayer p : sl.getPlayers(pl -> pl.distanceToSqr(
                Act2WorldBuilder.CANYON_ALTAR_POS.getX() + 0.5,
                Act2WorldBuilder.CANYON_ALTAR_POS.getY(),
                Act2WorldBuilder.CANYON_ALTAR_POS.getZ() + 0.5) <= 48.0 * 48.0 || pl == sp)) {
            giveUniqueStoryItem(p, createSilverDragonBadge(), "silver_dragon_badge");
            giveUniqueStoryItem(p, createValenPage(), "valen_page");
            CrazyBirdStoryEvents.setAct2Flag(p, QuestSnapshot.ACT2_FOUND_BADGE);
            p.sendSystemMessage(Component.literal("§b[暗石祭坛] §f你在碑林深处的黑石台座上检出 §b「碎裂的银龙旧徽记」§f 与 §c「瓦伦的残页」§f！\n§7（右键残页阅读，然后返营 (-62, 65, 240) 与圣裔守望者当面对质）"));
        }
        sl.sendParticles(ParticleTypes.PORTAL,
                Act2WorldBuilder.CANYON_ALTAR_POS.getX() + 0.5,
                Act2WorldBuilder.CANYON_ALTAR_POS.getY() + 1.5,
                Act2WorldBuilder.CANYON_ALTAR_POS.getZ() + 0.5,
                36, 0.7, 0.9, 0.7, 0.16);
        sl.playSound(null, Act2WorldBuilder.CANYON_ALTAR_POS, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.BLOCKS, 0.5F, 1.35F);
        enterAct2Stage(sp.getServer(), 29);
    }

    public static void completeStage34Coffer(ServerPlayer sp) {
        if (readStoryStage(sp.getServer()) != 34) return;
        ServerLevel sl = sp.serverLevel();
        for (ServerPlayer p : sl.players()) {
            giveUniqueStoryItem(p, createNetherRiftLantern(), "nether_rift_lantern");
            giveUniqueStoryItem(p, createStormChartPage(), "storm_chart_page");
            CrazyBirdStoryEvents.setAct2Flag(p, QuestSnapshot.ACT2_OPENED_COFFER);
            grantStoryAdvancement(p, "tt_story:act2_vengeance_done");
        }
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                Act2WorldBuilder.VALEN_COFFER_POS.getX() + 0.5,
                Act2WorldBuilder.VALEN_COFFER_POS.getY() + 1.3,
                Act2WorldBuilder.VALEN_COFFER_POS.getZ() + 0.5,
                36, 0.7, 0.8, 0.7, 0.08);
        sl.sendParticles(ParticleTypes.END_ROD,
                Act2WorldBuilder.VALEN_COFFER_POS.getX() + 0.5,
                Act2WorldBuilder.VALEN_COFFER_POS.getY() + 1.5,
                Act2WorldBuilder.VALEN_COFFER_POS.getZ() + 0.5,
                28, 0.6, 0.9, 0.6, 0.07);
        sl.playSound(null, Act2WorldBuilder.VALEN_COFFER_POS, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.1F, 1.0F);
        enterAct2Stage(sp.getServer(), 35);
    }

    // ===================== 4. 统一状态机入口 =====================

    public static void enterAct2Stage(MinecraftServer srv, int stage) {
        if (srv == null) return;
        ServerLevel sl = srv.getLevel(Level.OVERWORLD);
        if (sl == null) return;

        writeStoryStageScore(srv, stage);
        for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
            CrazyBirdStoryEvents.setMainStoryStage(p, stage, true);
        }

        switch (stage) {
            case 20 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                Act2WorldBuilder.spawnHorsemanHode(sl);
                ensureStorySentinel(sl, new BlockPos(0, 65, 166));
                sl.setDayTime(23800L);
                sl.setWeatherParameters(6000, 0, false, false);
                scoutsSpawned = false;
                SCOUTS_CLEAR_NOTIFIED.clear();
                broadcastTitle(srv, "§6§l第二大幕：焦土与金鬃", "§e2.1 灰烬驿道 · 追踪先锋与受挫");
                broadcastChat(srv, "§6[灰烬驿道] §f出南门沿官道向南，前方翻倒的盐车旁似乎站着一名幸存马夫（-3, 65, 181）。");
            }
            case 21 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                spawnScouts(sl);
                broadcastChat(srv, "§c[驿道斥候] §f南侧坡道冲出几名灾厄斥候！击退他们后，回到熄灭篝火 (7, 65, 186) 整备。");
            }
            case 22 -> {
                broadcastChat(srv, "§6[篝火休整] §f随时可向西南前往 §e圣阳裂谷 (-68, 65, 252)§f，或绕道东侧 §b翠羽村 (92, 65, 192) §f查看霍德说的怪鸟传闻。");
            }
            case 23 -> {
                Act2WorldBuilder.ensureCrazyBirdVillage(sl);
                ensureStorySentinel(sl, new BlockPos(82, 65, 192));
                BIRD_ENTRY_BUBBLE_SENT.clear();
                broadcastTitle(srv, "§b§l2.2 翠羽余音（可选）", "§f复仇的荒诞镜像");
                broadcastChat(srv, "§b[翠羽村] §f已抵达东侧翠羽村 (92, 65, 192)。右键老农福伯开始调查；随时也能直奔西南的圣阳裂谷。");
            }
            case 24 -> {
                broadcastChat(srv, "§e[翠羽余音] §f直面疯狂大鸟，并在案板前作出你的选择。");
            }
            case 25 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                ensureStorySentinel(sl, Act2WorldBuilder.CANYON_CAMP_POS.east(2));
                CANYON_WARN_SENT.clear();
                sl.setDayTime(11800L);
                sl.setWeatherParameters(6000, 0, false, false);
                broadcastTitle(srv, "§6§l2.3 圣阳裂谷", "§e第一试炼：涅墨亚狮王");
                broadcastChat(srv, "§6[圣阳裂谷] §f前往西南试炼碑林入口 (-68, 65, 252)，再步入环形斗兽场 (-92, 65, 276) 迎战涅墨亚狮王。");
                for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
                    grantStoryAdvancement(p, "tt_story:act2_ash_road");
                }
            }
            case 26 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                spawnAct2Lion(sl);
                broadcastChat(srv, "§6§l[第一试炼 · 涅墨亚狮王] §e金皮刀枪不入！引它撞碎裂隙石柱 / 盾反飞扑 / 咆哮口部打断；晕眩后【空手右键锁喉】！");
            }
            case 27 -> {
                for (ServerPlayer p : sl.players()) {
                    FateSystemEvents.markPendingFate(p, BossFate.NEMEAN_LION.bit, true);
                }
                broadcastChat(srv, "§d[首次抉择] §f狮王倒地，胸口浮出裂纹状的紫色侵蚀晶石。此刻决定它的黄金魂核——【吞噬】还是【净化】？");
            }
            case 28 -> {
                for (ServerPlayer p : sl.players()) {
                    giveUniqueStoryItem(p, createLionCrystalShard(), "lion_crystal_shard");
                    grantStoryAdvancement(p, "tt_story:act2_nemean_lion");
                    if (CrazyBirdStoryEvents.buildSnapshot(p).corruptionCount() >= 1) {
                        p.sendSystemMessage(Component.literal("§4§o……胸口好像燃着一阵莫名的焦渴。要是饿了，不妨咬一口母亲留下的温热干粮吧。"));
                    }
                }
                broadcastTitle(srv, "§d§l2.4 旧债裂痕", "§7苦味干粮与银龙往事");
                broadcastChat(srv, "§b[圣阳裂谷] §f前往斗兽场西南的暗石祭坛 (-114, 65, 294)，查探祭坛上的旧日遗物。");
            }
            case 29 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                TrialSentinelEntity s = ensureStorySentinel(sl, Act2WorldBuilder.CANYON_CAMP_POS.offset(2, 0, 1));
                if (s != null) {
                    ModNetwork.sendSpeechBubble(s, "……那枚徽记，拿过来吧。", 0xB8C8DF, 95);
                }
                broadcastChat(srv, "§b[旧债裂痕] §f携「碎裂的银龙旧徽记」返营 (-62, 65, 240)，右键圣裔守望者当面对质！");
            }
            case 30 -> {
                for (ServerPlayer p : sl.players()) {
                    grantStoryAdvancement(p, "tt_story:act2_old_debt");
                    QuestSnapshot snap = CrazyBirdStoryEvents.buildSnapshot(p);
                    if (snap.corruptionCount() == 0 && !snap.hasAct2Flag(QuestSnapshot.ACT2_SENTINEL_CHARM_GIVEN)) {
                        giveUniqueStoryItem(p, createDragonscaleCharm(), "dragonscale_charm");
                        CrazyBirdStoryEvents.setAct2Flag(p, QuestSnapshot.ACT2_SENTINEL_CHARM_GIVEN);
                        p.sendSystemMessage(Component.literal("§b[圣裔守望者] §f「收好这片 §b龙鳞微光护符§f……这一战，我不会再退半步。」"));
                    } else if (snap.corruptionCount() >= 1) {
                        p.sendSystemMessage(Component.literal("§7[圣裔守望者] §o（他没有再说什么，只是默默拉开半个身位，握紧剑柄与你同行）"));
                    }
                    String routeHint = snap.hasAct2Flag(QuestSnapshot.ACT2_HELPED_HODE)
                            ? "你可沿霍德告知的 §a东侧运粮小路 (54, 65, 306) §f绕后奇袭断翼军营，或直接从正门 (28, 65, 286) 强攻！"
                            : "向东南进发至 §e断翼军营正门 (28, 65, 286)§f。";
                    p.sendSystemMessage(Component.literal("§6[进军断翼军营] §f" + routeHint));
                }
            }
            case 31 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                spawnCampGuards(sl);
                sl.setDayTime(13200L);
                sl.setWeatherParameters(0, 6000, true, true);
                broadcastTitle(srv, "§4§l2.5 断翼军营", "§c血仇清算与真凶线索");
                broadcastChat(srv, "§c§l[战术提醒] §f灾厄之王身边存活 §e≥ 3 名灾厄精锐§f 时享有 §c75% 王旗护卫减伤§f！先清理外环护卫！");
            }
            case 32 -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                spawnValenEncounter(sl);
                broadcastChat(srv, "§4[旧圣殿前阶] §f铁誓者 · 瓦伦站在上方台阶 (28, 68, 334)，踏上阶梯直面宿命对峙！");
            }
            case 33 -> {
                for (ServerPlayer p : sl.players()) {
                    FateSystemEvents.markPendingFate(p, BossFate.ILLAGER_KING.bit, true);
                }
                broadcastChat(srv, "§d[第二次抉择] §f瓦伦单膝跪地，黑曜王冠滚落阶前——【吞噬】他的残骸，还是【净化】他的执念？");
            }
            case 34 -> {
                broadcastChat(srv, "§4[瓦伦的临终警告] §f「……听着……那些紫晶……不是我造的……地下和海上，还有两个醒了……」");
                broadcastChat(srv, "§b[幕终收束] §f右键圣殿高台后方的 §e遗物石匣 (28, 68, 338)§f，检视瓦伦遗留的第三大幕线索！");
            }
            case 35 -> {
                sl.setWeatherParameters(6000, 0, false, false);
                sl.setDayTime(23500L);
                broadcastTitle(srv, "§6§l第二大幕 · 终", "§b第三大幕试炼航路已开放！");
                broadcastChat(srv, "§6══════ 第二大幕《焦土与金鬃》完结 ══════\n"
                        + "§f获得 §3「冥火裂隙魂灯」§f 与 §b「风暴海图残页」§f（右键物品查阅详情）！\n"
                        + "§7开放探索：§3幽冥骨皇 §7· §b雷鳞守卫者 §7· §9深渊监守者 §7· §e第五试炼牛粪山§7（按 [J] 查看日志）。");
            }
            default -> {}
        }
    }

    // ===================== 5. 实体与场景指令动作 =====================

    public static boolean executeSceneAction(ServerLevel sl, String action) {
        return switch (action) {
            case "ensure_act2_world" -> {
                Act2WorldBuilder.ensureBuilt(sl, false);
                yield true;
            }
            case "rebuild_act2_world" -> {
                Act2WorldBuilder.ensureBuilt(sl, true);
                yield true;
            }
            case "ensure_crazy_bird_village" -> {
                Act2WorldBuilder.ensureCrazyBirdVillage(sl);
                yield true;
            }
            case "spawn_act2_hode" -> {
                Act2WorldBuilder.spawnHorsemanHode(sl);
                yield true;
            }
            case "spawn_act2_scouts" -> {
                spawnScouts(sl);
                yield true;
            }
            case "spawn_act2_lion" -> {
                spawnAct2Lion(sl);
                yield true;
            }
            case "spawn_act2_camp_guards" -> {
                spawnCampGuards(sl);
                yield true;
            }
            case "spawn_act2_valen" -> {
                spawnValenEncounter(sl);
                yield true;
            }
            case "ensure_story_sentinel" -> {
                ensureStorySentinel(sl, Act2WorldBuilder.ASH_CAMPFIRE_POS.west(2));
                yield true;
            }
            case "clear_act2_mobs" -> {
                clearAct2Mobs(sl);
                yield true;
            }
            default -> false;
        };
    }

    public static void clearAct2Mobs(ServerLevel sl) {
        StorySceneDirector.discardTagged(sl, Set.of(
                TAG_SCOUT, TAG_LION, TAG_GUARD, TAG_VALEN, TAG_VALEN_GUARD, Act2WorldBuilder.TAG_HODE
        ), false);
        scoutsSpawned = false;
        guardsSpawned = false;
        valenIntroState = 0;
        valenIntroTick = 0;
    }

    public static TrialSentinelEntity findStorySentinel(ServerLevel sl) {
        for (Entity e : sl.getAllEntities()) {
            if (e instanceof TrialSentinelEntity s && s.isAlive()
                    && (s.isStoryNpc() || s.getTags().contains("tt_story_dragon") || s.getTags().contains("tt_wounded_dragon"))) {
                return s;
            }
        }
        return null;
    }

    public static TrialSentinelEntity ensureStorySentinel(ServerLevel sl, BlockPos nearPos) {
        TrialSentinelEntity existing = findStorySentinel(sl);
        if (existing != null) {
            existing.setStoryNpc(true);
            existing.setDowned(false);
            existing.setNoAi(false);
            if (existing.distanceToSqr(nearPos.getX() + 0.5, nearPos.getY(), nearPos.getZ() + 0.5) > 64.0 * 64.0) {
                existing.moveTo(nearPos.getX() + 0.5, nearPos.getY(), nearPos.getZ() + 0.5, 0.0F, 0.0F);
            }
            return existing;
        }
        TrialSentinelEntity dragon = ModEntities.TRIAL_SENTINEL.get().create(sl);
        if (dragon != null) {
            dragon.moveTo(nearPos.getX() + 0.5, nearPos.getY(), nearPos.getZ() + 0.5, 0.0F, 0.0F);
            dragon.setCustomName(Component.literal("§6§l圣裔守望者 · 银龙骑士"));
            dragon.setCustomNameVisible(true);
            dragon.addTag("tt_story_dragon");
            dragon.addTag("tt_wounded_dragon");
            dragon.setStoryNpc(true);
            dragon.setDowned(false);
            dragon.setFollowAlly(true);
            dragon.setPersistenceRequired();
            sl.addFreshEntity(dragon);
        }
        return dragon;
    }

    private static void spawnScouts(ServerLevel sl) {
        StorySceneDirector.discardTagged(sl, Set.of(TAG_SCOUT), false);
        BlockPos base = Act2WorldBuilder.ASH_SCOUT_POS;
        spawnTaggedMob(sl, EntityType.VINDICATOR, base.getX() + 0.5, base.getY(), base.getZ() + 0.5,
                "§c灾厄斥候队长", TAG_SCOUT, new ItemStack(Items.IRON_AXE));
        spawnTaggedMob(sl, EntityType.PILLAGER, base.getX() - 3.5, base.getY(), base.getZ() + 2.5,
                "§c灾厄弩手斥候", TAG_SCOUT, new ItemStack(Items.CROSSBOW));
        spawnTaggedMob(sl, EntityType.PILLAGER, base.getX() + 4.5, base.getY(), base.getZ() + 2.5,
                "§c灾厄弩手斥候", TAG_SCOUT, new ItemStack(Items.CROSSBOW));
        scoutsSpawned = true;
    }

    private static void spawnAct2Lion(ServerLevel sl) {
        StorySceneDirector.discardTagged(sl, Set.of(TAG_LION), false);
        NemeanLionEntity lion = ModEntities.NEMEAN_LION.get().create(sl);
        if (lion != null) {
            BlockPos c = Act2WorldBuilder.LION_ARENA_CENTER;
            lion.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 180.0F, 0.0F);
            lion.setCustomName(Component.literal("§6§l涅墨亚狮王 · 试炼古兽"));
            lion.setCustomNameVisible(true);
            lion.addTag(TAG_LION);
            lion.setPersistenceRequired();
            sl.addFreshEntity(lion);
            sl.sendParticles(ParticleTypes.FLAME, c.getX() + 0.5, c.getY() + 1.5, c.getZ() + 0.5, 30, 1.4, 1.2, 1.4, 0.08);
            sl.playSound(null, c, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.6F, 0.72F);
        }
    }

    private static void spawnCampGuards(ServerLevel sl) {
        StorySceneDirector.discardTagged(sl, Set.of(TAG_GUARD), false);
        BlockPos t = Act2WorldBuilder.CAMP_OUTER_TENTS;
        spawnTaggedMob(sl, EntityType.VINDICATOR, t.getX() - 6.5, t.getY(), t.getZ() + 0.5,
                "§c王旗斧卫", TAG_GUARD, new ItemStack(Items.IRON_AXE));
        spawnTaggedMob(sl, EntityType.VINDICATOR, t.getX() + 6.5, t.getY(), t.getZ() + 0.5,
                "§c王旗斧卫", TAG_GUARD, new ItemStack(Items.IRON_AXE));
        spawnTaggedMob(sl, EntityType.PILLAGER, t.getX() - 4.5, t.getY(), t.getZ() + 6.5,
                "§c王旗弩卫", TAG_GUARD, new ItemStack(Items.CROSSBOW));
        spawnTaggedMob(sl, EntityType.PILLAGER, t.getX() + 4.5, t.getY(), t.getZ() + 6.5,
                "§c王旗弩卫", TAG_GUARD, new ItemStack(Items.CROSSBOW));
        spawnTaggedMob(sl, EntityType.WITCH, t.getX() + 0.5, t.getY(), t.getZ() + 9.5,
                "§5军营巫医", TAG_GUARD, ItemStack.EMPTY);
        guardsSpawned = true;
    }

    private static void spawnValenEncounter(ServerLevel sl) {
        StorySceneDirector.discardTagged(sl, Set.of(TAG_VALEN, TAG_VALEN_GUARD), false);
        BlockPos vt = Act2WorldBuilder.VALEN_THRONE_POS;
        IllagerKingEntity valen = ModEntities.ILLAGER_KING.get().create(sl);
        if (valen != null) {
            valen.moveTo(vt.getX() + 0.5, vt.getY(), vt.getZ() + 0.5, 180.0F, 0.0F);
            valen.setCustomName(Component.literal("§4§l灾厄之王 · 铁誓者瓦伦"));
            valen.setCustomNameVisible(true);
            valen.addTag(TAG_VALEN);
            valen.setNoAi(true);
            valen.setInvulnerable(true);
            valen.setPersistenceRequired();
            sl.addFreshEntity(valen);
        }
        spawnFrozenGuard(sl, 24.5, 66.0, 328.5, "§c禁卫铁斧手");
        spawnFrozenGuard(sl, 32.5, 66.0, 328.5, "§c禁卫铁斧手");
        valenIntroState = 0;
        valenIntroTick = 0;
    }

    private static void spawnFrozenGuard(ServerLevel sl, double x, double y, double z, String name) {
        Vindicator v = spawnTaggedMob(sl, EntityType.VINDICATOR, x, y, z, name, TAG_VALEN_GUARD, new ItemStack(Items.IRON_AXE));
        if (v != null) {
            v.setNoAi(true);
            v.setInvulnerable(true);
            v.setYRot(180.0F);
            v.setYHeadRot(180.0F);
        }
    }

    private static <T extends Mob> T spawnTaggedMob(ServerLevel sl, EntityType<T> type, double x, double y, double z,
                                                    String name, String tag, ItemStack weapon) {
        T mob = type.create(sl);
        if (mob == null) return null;
        mob.moveTo(x, y, z, 180.0F, 0.0F);
        mob.setCustomName(Component.literal(name));
        mob.setCustomNameVisible(true);
        mob.addTag(tag);
        mob.setPersistenceRequired();
        if (!weapon.isEmpty()) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        }
        sl.addFreshEntity(mob);
        return mob;
    }

    public static int countAliveTagged(ServerLevel sl, String tag) {
        int count = 0;
        for (Entity e : sl.getAllEntities()) {
            if (e.isAlive() && e.getTags().contains(tag)) count++;
        }
        return count;
    }

    private static Entity findFirstTagged(ServerLevel sl, String tag) {
        for (Entity e : sl.getAllEntities()) {
            if (e.isAlive() && e.getTags().contains(tag)) return e;
        }
        return null;
    }

    // ===================== 6. Boss 死亡与战后抉择回调 =====================

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        // 玩家若直接攻击战前演出中的瓦伦或禁卫，立即解锁 AI 开战，绝不卡死
        if (valenIntroState < 2 && event.getSource().getEntity() instanceof ServerPlayer
                && (event.getEntity().getTags().contains(TAG_VALEN) || event.getEntity().getTags().contains(TAG_VALEN_GUARD))) {
            unlockValenBattle(sl);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        int st = readStoryStage(sl.getServer());

        // 玩家阵亡时立刻把随行守望者召回重生点，防止滞留在未加载的死亡区块中
        if (event.getEntity() instanceof ServerPlayer deadPlayer && st >= 13 && sl.getServer() != null) {
            ServerLevel overworld = sl.getServer().getLevel(Level.OVERWORLD);
            if (overworld != null) {
                TrialSentinelEntity sentinel = findStorySentinel(overworld);
                if (sentinel != null && sentinel.isFollowAlly() && !sentinel.isDowned()) {
                    BlockPos respawn = (deadPlayer.getRespawnPosition() != null && Level.OVERWORLD.equals(deadPlayer.getRespawnDimension()))
                            ? deadPlayer.getRespawnPosition()
                            : overworld.getSharedSpawnPos();
                    sentinel.teleportTo(respawn.getX() + 2.5, respawn.getY() + 0.1, respawn.getZ() + 0.5);
                    sentinel.setHealth(sentinel.getMaxHealth());
                    sentinel.getNavigation().stop();
                    sentinel.setTarget(null);
                }
            }
            return;
        }

        if (event.getEntity() instanceof NemeanLionEntity lion && lion.getTags().contains(TAG_LION) && st == 26) {
            sl.sendParticles(ParticleTypes.PORTAL, lion.getX(), lion.getY() + 1.5, lion.getZ(), 42, 0.9, 0.9, 0.9, 0.2);
            sl.sendParticles(ParticleTypes.END_ROD, lion.getX(), lion.getY() + 1.5, lion.getZ(), 24, 0.8, 0.8, 0.8, 0.08);
            enterAct2Stage(sl.getServer(), 27);
            return;
        }

        if (event.getEntity() instanceof IllagerKingEntity valen && valen.getTags().contains(TAG_VALEN) && st == 32) {
            StorySceneDirector.discardTagged(sl, Set.of(TAG_VALEN_GUARD), true);
            AABB area = valen.getBoundingBox().inflate(48.0);
            for (Vex vex : sl.getEntitiesOfClass(Vex.class, area, Entity::isAlive)) {
                vex.discard();
            }
            broadcastChat(sl.getServer(), "§4[铁誓者 · 瓦伦] §7「……咳……银龙……他果然也挥下这一戟了……」");
            enterAct2Stage(sl.getServer(), 33);
        }
    }

    public static void onBossFateResolved(ServerPlayer player, int bossBit, boolean devoured) {
        MinecraftServer srv = player.getServer();
        if (srv == null) return;
        ServerLevel sl = player.serverLevel();
        int st = readStoryStage(srv);
        TrialSentinelEntity sentinel = findStorySentinel(sl);

        if (bossBit == BossFate.NEMEAN_LION.bit && st == 27) {
            if (devoured) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
                if (sentinel != null) {
                    ModNetwork.sendSpeechBubble(sentinel, "……", 0x99A4B8, 95);
                }
                player.sendSystemMessage(Component.literal("§c[吞噬之渴] §f金狮蛮力涌入血脉（30s 力量 II 与护盾）……但你总觉得有什么被悄悄改变了。"));
            } else {
                if (sentinel != null) {
                    ModNetwork.sendSpeechBubble(sentinel, "……你守住了自己的心。收好这件金皮吧。", 0xFFE6BE5A, 100);
                }
            }
            enterAct2Stage(srv, 28);
            return;
        }

        if (bossBit == BossFate.ILLAGER_KING.bit && st == 33) {
            if (devoured) {
                if (sentinel != null) {
                    ModNetwork.sendSpeechBubble(sentinel, "……", 0x99A4B8, 100);
                }
                player.sendSystemMessage(Component.literal("§4[旧债回响] §7守望者沉默地收起剑，背过身去，没有再看你的眼睛。"));
            } else {
                if (sentinel != null) {
                    ModNetwork.sendSpeechBubble(sentinel, "……谢谢你，让他以人的身份安息。这枚战神腰带属于你了。", 0xFFE6BE5A, 110);
                }
            }
            enterAct2Stage(srv, 34);
            return;
        }

        if (bossBit == BossFate.CRAZY_BIRD.bit && st == 24) {
            if (sentinel != null) {
                String line = devoured ? "……连它的残羽也没放过吗。" : "……愿这只执拗的鸟儿安息。该去圣阳裂谷了。";
                ModNetwork.sendSpeechBubble(sentinel, line, devoured ? 0xFF7766 : 0xFFE6BE5A, 100);
            }
            enterAct2Stage(srv, 25);
        }
    }

    public static void onCrazyBirdStageChanged(ServerPlayer player, int newBirdStage) {
        MinecraftServer srv = player.getServer();
        if (srv == null) return;
        int st = readStoryStage(srv);
        if (st == 23 && newBirdStage >= 3) {
            enterAct2Stage(srv, 24);
        }
    }

    public static void onCrazyBirdEnding(ServerPlayer player, int ending) {
        MinecraftServer srv = player.getServer();
        if (srv == null) return;
        int st = readStoryStage(srv);
        if (ending == 1 && (st == 23 || st == 24)) {
            TrialSentinelEntity sentinel = findStorySentinel(player.serverLevel());
            if (sentinel != null) {
                ModNetwork.sendSpeechBubble(sentinel, "……你救下它，也是在救你自己吧。走，去圣阳裂谷。", 0x56D4A0, 110);
            }
            enterAct2Stage(srv, 25);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.getServer() == null) return;
        if (readStoryStage(sp.getServer()) < 13) return;
        ServerLevel overworld = sp.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return;
        TrialSentinelEntity sentinel = findStorySentinel(overworld);
        if (sentinel != null && sentinel.isFollowAlly() && !sentinel.isDowned()) {
            sentinel.teleportTo(sp.getX() + 2.5, sp.getY() + 0.1, sp.getZ() + 1.5);
            sentinel.setHealth(sentinel.getMaxHealth());
            sentinel.getNavigation().stop();
            sentinel.setTarget(null);
            ModNetwork.sendSpeechBubble(sentinel, "……慢一点，先喘口气。我们重新整备。", 0xFFE6BE5A, 100);
        }
    }

    // ===================== 7. 动态节奏、气泡与防软锁轮询 =====================

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        if (sp.tickCount % 10 != 0 || sp.getServer() == null) return;
        ServerLevel sl = sp.serverLevel();
        if (!sl.dimension().equals(Level.OVERWORLD)) return;

        int st = readStoryStage(sp.getServer());
        if (st < 20 || st > 34) return;

        // 兜底：若守望者被甩出 36 格以外，自动平稳折跃回到玩家身旁
        if (sp.tickCount % 20 == 0) {
            TrialSentinelEntity s = findStorySentinel(sl);
            if (s != null && s.isFollowAlly() && !s.isDowned() && s.distanceToSqr(sp) > 36.0 * 36.0) {
                s.teleportTo(sp.getX() + 3.0, sp.getY() + 0.1, sp.getZ() + 2.0);
                s.getNavigation().stop();
                s.setTarget(null);
            }
        }

        switch (st) {
            case 20 -> {
                tickAmbientRoadBubble(sp, sl, 20);
                if (distSq(sp, Act2WorldBuilder.HODE_POS) <= 8.0 * 8.0) {
                    sp.displayClientMessage(Component.literal("§e右键面前的「驿站马夫 · 霍德」对话领取来信与砥石"), true);
                }
            }
            case 21 -> {
                if (scoutsSpawned && countAliveTagged(sl, TAG_SCOUT) == 0) {
                    if (SCOUTS_CLEAR_NOTIFIED.add(sp.getUUID())) {
                        if (sl.getDayTime() % 24000L < 12000L) {
                            sl.setDayTime(12800L);
                        }
                        sp.sendSystemMessage(Component.literal("§6[斥候已清] §f远方北坡泛起翡翠色烟柱——回到熄灭的篝火 (7, 65, 186) 右键生火整备！"));
                        TrialSentinelEntity s = findStorySentinel(sl);
                        if (s != null) {
                            ModNetwork.sendSpeechBubble(s, "先过来烤烤火。你现在冲上去，只是白白送死。", 0xFFE6BE5A, 100);
                        }
                    }
                    if (distSq(sp, Act2WorldBuilder.ASH_CAMPFIRE_POS) <= 8.0 * 8.0) {
                        sp.displayClientMessage(Component.literal("§6右键「熄灭的篝火」生火整备（或右键守望者对话）"), true);
                    }
                }
            }
            case 22 -> {
                if (distSq(sp, Act2WorldBuilder.CANYON_ENTRANCE_POS) <= 14.0 * 14.0) {
                    enterAct2Stage(sp.getServer(), 25);
                } else if (distSq(sp, Act2WorldBuilder.CRAZY_BIRD_VILLAGE_CENTER) <= 24.0 * 24.0) {
                    enterAct2Stage(sp.getServer(), 23);
                }
            }
            case 23 -> {
                if (distSq(sp, Act2WorldBuilder.CRAZY_BIRD_VILLAGE_CENTER) <= 24.0 * 24.0
                        && BIRD_ENTRY_BUBBLE_SENT.add(sp.getUUID())) {
                    TrialSentinelEntity s = findStorySentinel(sl);
                    if (s != null) {
                        ModNetwork.sendSpeechBubble(s, "……为一只死去的鸟发疯，听着很可笑？可你看村民的眼神，也未必全是无辜。", 0xFFE6BE5A, 130);
                    }
                }
                if (distSq(sp, Act2WorldBuilder.CANYON_ENTRANCE_POS) <= 14.0 * 14.0) {
                    enterAct2Stage(sp.getServer(), 25);
                }
            }
            case 24 -> {
                if (distSq(sp, Act2WorldBuilder.CANYON_ENTRANCE_POS) <= 14.0 * 14.0) {
                    enterAct2Stage(sp.getServer(), 25);
                }
            }
            case 25 -> {
                tickAmbientRoadBubble(sp, sl, 25);
                if (distSq(sp, Act2WorldBuilder.CANYON_ENTRANCE_POS) <= 12.0 * 12.0) {
                    triggerStage25SteleInspection(sp);
                }
                if (distSq(sp, Act2WorldBuilder.LION_ARENA_CENTER) <= 20.0 * 20.0) {
                    if (!CrazyBirdStoryEvents.hasAct2Flag(sp, QuestSnapshot.ACT2_INSPECTED_STELES)) {
                        CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_INSPECTED_STELES);
                    }
                    enterAct2Stage(sp.getServer(), 26);
                }
            }
            case 26 -> {
                int last = LAST_LION_TIP_TICK.getOrDefault(sp.getUUID(), 0);
                if (sp.tickCount - last >= 360) {
                    Entity lionEnt = findFirstTagged(sl, TAG_LION);
                    if (lionEnt instanceof NemeanLionEntity lion && lion.getStagger() < 50) {
                        LAST_LION_TIP_TICK.put(sp.getUUID(), sp.tickCount);
                        TrialSentinelEntity s = findStorySentinel(sl);
                        if (s != null) {
                            ModNetwork.sendSpeechBubble(s, "寻常刀剑伤不了金皮——引它撞碎裂隙石柱，或趁它张口咆哮打断它！", 0xFFE6BE5A, 105);
                        }
                    }
                }
            }
            case 27 -> {
                sp.displayClientMessage(Component.literal("§d按 [J] →「神格」页签（或右键守望者）完成狮王魂核抉择"), true);
            }
            case 28 -> {
                BlockPos altar = Act2WorldBuilder.CANYON_ALTAR_POS.above();
                sl.sendParticles(ParticleTypes.PORTAL, altar.getX() + 0.5, altar.getY() + 1.0, altar.getZ() + 0.5, 4, 0.3, 0.5, 0.3, 0.06);
                sl.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.4, altar.getZ() + 0.5, 1, 0.2, 0.4, 0.2, 0.02);
                if (distSq(sp, altar) <= 5.0 * 5.0) {
                    completeStage28Altar(sp);
                }
            }
            case 29 -> {
                if (distSq(sp, Act2WorldBuilder.CANYON_CAMP_POS) <= 8.0 * 8.0) {
                    ensureStorySentinel(sl, Act2WorldBuilder.CANYON_CAMP_POS.offset(2, 0, 1));
                    sp.displayClientMessage(Component.literal("§b右键「圣裔守望者」展开旧债摊牌对质"), true);
                }
            }
            case 30 -> {
                tickAmbientRoadBubble(sp, sl, 30);
                if (distSq(sp, Act2WorldBuilder.CAMP_FLANK_BREACH) <= 10.0 * 10.0) {
                    CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_CAMP_FLANK_USED);
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 0));
                    sp.sendSystemMessage(Component.literal("§a[运粮侧道奇袭] §f你顺着霍德指点的侧道摸进断翼军营，抢得先机！（20s 迅捷与抗性 I）"));
                    enterAct2Stage(sp.getServer(), 31);
                } else if (distSq(sp, Act2WorldBuilder.CAMP_FRONT_GATE) <= 15.0 * 15.0) {
                    enterAct2Stage(sp.getServer(), 31);
                }
            }
            case 31 -> {
                if (guardsSpawned && countAliveTagged(sl, TAG_GUARD) == 0) {
                    enterAct2Stage(sp.getServer(), 32);
                }
            }
            case 32 -> tickValenIntro(sp, sl);
            case 33 -> {
                sp.displayClientMessage(Component.literal("§d按 [J] →「神格」页签（或右键守望者）完成瓦伦残骸抉择"), true);
            }
            case 34 -> {
                BlockPos cof = Act2WorldBuilder.VALEN_COFFER_POS;
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cof.getX() + 0.5, cof.getY() + 1.2, cof.getZ() + 0.5, 3, 0.3, 0.4, 0.3, 0.02);
                sl.sendParticles(ParticleTypes.END_ROD, cof.getX() + 0.5, cof.getY() + 1.6, cof.getZ() + 0.5, 2, 0.25, 0.5, 0.25, 0.02);
                if (distSq(sp, cof) <= 6.0 * 6.0) {
                    sp.displayClientMessage(Component.literal("§b右键面前的「遗物石匣」开启第三大幕线索"), true);
                }
            }
            default -> {}
        }
    }

    private static void tickValenIntro(ServerPlayer sp, ServerLevel sl) {
        if (valenIntroState >= 2) return;
        Entity valenEnt = findFirstTagged(sl, TAG_VALEN);
        if (valenEnt == null) return;

        if (valenIntroState == 0) {
            if (distSq(sp, Act2WorldBuilder.SANCTUM_STEPS_POS) > 20.0 * 20.0) return;
            valenIntroState = 1;
            valenIntroTick = 0;
            String opener = "哟，银龙。又找了把新刀？\n小朋友，他有没有告诉你——上一把替他砍杀旧神、最后被他亲手折断的人，此刻就站在你面前？";
            ModNetwork.sendSpeechBubble(valenEnt, "哟，银龙。又找了把新刀？", 0xFFFF5566, 95);
            broadcastChat(sl.getServer(), "§4§l[灾厄之王 · 铁誓者瓦伦] §f「" + opener + "」");
            return;
        }

        // 每 10 tick 推进一次计数
        valenIntroTick += 10;
        if (valenIntroTick == 50) {
            boolean corrupted = CrazyBirdStoryEvents.buildSnapshot(sp).corruptionCount() >= 1;
            if (!corrupted) {
                ModNetwork.sendSpeechBubble(valenEnt, "全军——斩首号令，先折了银龙的翅膀！", 0x30D67A, 90);
                broadcastChat(sl.getServer(), "§4§l[灾厄之王 · 瓦伦] §f（冷笑一声，战戟砸地激起翠火）\n「哼，还装得一脸干净？等你在下一座神殿里快死了，我看你忍不忍得住那口甜味！全军——§c斩首号令，先折了银龙的翅膀！§f」");
            } else {
                ModNetwork.sendSpeechBubble(valenEnt, "闻到了吗，银龙？！他已经在尝那口血了！", 0xFFFF4455, 90);
                broadcastChat(sl.getServer(), "§4§l[灾厄之王 · 瓦伦] §f（瞳孔骤缩，随即放声狂笑）\n「哈哈哈哈！闻到了吗，银龙？！他已经在尝那口血了！来吧，让我看看你的爪子是不是比我的更利！」");
            }
            sl.playSound(null, valenEnt.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.5F, 0.85F);
            sl.sendParticles(ParticleTypes.FLAME, valenEnt.getX(), valenEnt.getY() + 1.0, valenEnt.getZ(), 24, 1.0, 0.5, 1.0, 0.08);
        } else if (valenIntroTick >= 70) {
            unlockValenBattle(sl);
        }
    }

    private static void unlockValenBattle(ServerLevel sl) {
        valenIntroState = 2;
        List<Entity> snapshot = new ArrayList<>();
        for (Entity e : sl.getAllEntities()) {
            snapshot.add(e);
        }
        for (Entity e : snapshot) {
            if (e instanceof Mob m && (m.getTags().contains(TAG_VALEN) || m.getTags().contains(TAG_VALEN_GUARD))) {
                m.setNoAi(false);
                m.setInvulnerable(false);
            }
        }
    }

    private static void tickAmbientRoadBubble(ServerPlayer sp, ServerLevel sl, int stage) {
        long now = System.currentTimeMillis();
        long prev = LAST_AMBIENT_BUBBLE_MS.getOrDefault(sp.getUUID(), 0L);
        if (now - prev < 28_000L) return;
        TrialSentinelEntity s = findStorySentinel(sl);
        if (s == null || s.distanceToSqr(sp) > 18.0 * 18.0) return;
        LAST_AMBIENT_BUBBLE_MS.put(sp.getUUID(), now);

        boolean corrupted = CrazyBirdStoryEvents.buildSnapshot(sp).corruptionCount() >= 1;
        String text = switch (stage) {
            case 20 -> "……焦痕还很新。灾厄先锋刚过这里没多久。";
            case 25 -> "风里有股沙砾和铁锈味……圣阳裂谷就在前面了。";
            case 30 -> corrupted ? "……" : "无论等下看见什么，别放手。我护着你的侧翼。";
            default -> "跟紧我。";
        };
        int rgb = corrupted && stage == 30 ? 0x99A4B8 : 0xFFE6BE5A;
        ModNetwork.sendSpeechBubble(s, text, rgb, 90);
    }

    private static double distSq(ServerPlayer sp, BlockPos pos) {
        return sp.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
    }

    private static void broadcastTitle(MinecraftServer srv, String title, String subtitle) {
        if (srv == null) return;
        srv.getCommands().performPrefixedCommand(
                srv.createCommandSourceStack().withSuppressedOutput(),
                "title @a times 10 55 15"
        );
        srv.getCommands().performPrefixedCommand(
                srv.createCommandSourceStack().withSuppressedOutput(),
                "title @a title " + Component.Serializer.toJson(Component.literal(title))
        );
        srv.getCommands().performPrefixedCommand(
                srv.createCommandSourceStack().withSuppressedOutput(),
                "title @a subtitle " + Component.Serializer.toJson(Component.literal(subtitle))
        );
    }

    private static void broadcastChat(MinecraftServer srv, String msg) {
        if (srv == null) return;
        srv.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
    }

    public static void grantStoryAdvancement(ServerPlayer sp, String idStr) {
        if (sp.getServer() == null) return;
        ResourceLocation rl = ResourceLocation.tryParse(idStr);
        if (rl == null) return;
        Advancement adv = sp.getServer().getAdvancements().getAdvancement(rl);
        if (adv == null) return;
        AdvancementProgress prog = sp.getAdvancements().getOrStartProgress(adv);
        if (!prog.isDone()) {
            for (String c : prog.getRemainingCriteria()) {
                sp.getAdvancements().award(adv, c);
            }
        }
    }
}
