package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.network.QuestSyncPacket;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import com.twelvetrials.bosses.quest.VillageQuests;
import com.twelvetrials.bosses.registry.ModItems;
import com.twelvetrials.bosses.world.CrazyBirdVillageBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * 疯狂大鸟 · 翠羽村多村民群像调查剧情事件：
 *  - 四位性格鲜明、各有私心与生活烦恼的村民：
 *      · 焦急的老农 · 福伯（守锅端碗，护着全村面子，藏着压在锅底的沾血飞羽）
 *      · 翠羽村农妇 · 李婶（麦田旁捧麦，心疼三亩被啄毁的小麦，说漏了那晚的烤鸟香）
 *      · 翠羽村木匠 · 赵叔（村口拎斧，恼火鸡圈总被撞散，愧疚自己给小伙子削了硬木弹弓）
 *      · 翠羽村村民 · 老王（案板旁啃烤鸡，嘴馋直率，还念叨着柴火堆好了想再吃一顿）
 *  - 线索不再凭空掉在地上，而是通过逐个对话套出证词并亲手交出羽毛/小麦/鸡蛋；
 *  - 结局一 / 结局二达成后，四位村民的对话与立场会随玩家的选择产生明显变化！
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CrazyBirdStoryEvents {
    public static final String NBT_BIRD_STORY_STAGE = "twelvetrials_bird_story_stage";
    public static final String NBT_INSPECTED_POT = "twelvetrials_bird_inspected_pot";
    public static final String NBT_TALKED_LI = "twelvetrials_bird_talked_li";
    public static final String NBT_TALKED_ZHAO = "twelvetrials_bird_talked_zhao";
    public static final String NBT_TALKED_WANG = "twelvetrials_bird_talked_wang";
    public static final String NBT_BIRD_ENDING = "twelvetrials_bird_ending";
    public static final String NBT_ENDING1_UNLOCKED = "twelvetrials_bird_ending1";
    public static final String NBT_ENDING2_UNLOCKED = "twelvetrials_bird_ending2";
    public static final String NBT_GIVEN_JOURNAL = "twelvetrials_given_journal";
    public static final String NBT_TRACKED_QUEST = "twelvetrials_tracked_quest";
    public static final String NBT_KILLED_ILLAGER_KING = "twelvetrials_killed_illager_king";
    public static final String NBT_KILLED_NETHER_SOVEREIGN = "twelvetrials_killed_nether_sovereign";
    public static final String NBT_KILLED_THUNDER_SCALE = "twelvetrials_killed_thunder_scale";
    public static final String NBT_RELIC_MASK = "twelvetrials_relic_mask";
    public static final String NBT_EGGS_CLEARED = "twelvetrials_eggs_cleared";
    public static final String NBT_DEVOURED_MASK = "twelvetrials_devoured_mask";
    public static final String NBT_PURIFIED_MASK = "twelvetrials_purified_mask";
    public static final String NBT_PENDING_FATE_MASK = "twelvetrials_pending_fate_mask";
    public static final String NBT_BEAST_LOAD = "twelvetrials_beast_load";
    public static final String NBT_EQUIPPED_BOSS_BIT = "twelvetrials_equipped_boss_bit";
    public static final String NBT_DIVINITY_TREE_MASK = "twelvetrials_divinity_tree_mask";
    public static final String NBT_FALLEN_DUEL_MODE = "twelvetrials_fallen_duel_mode";
    public static final String NBT_MAIN_STORY_STAGE = "twelvetrials_main_story_stage";
    public static final String NBT_ACT2_FLAGS = "twelvetrials_act2_flags";
    public static final String NBT_VILLAGE_ACCEPTED_MASK = "twelvetrials_village_accepted_mask";
    public static final String NBT_VILLAGE_COMPLETED_MASK = "twelvetrials_village_completed_mask";
    private static final String NBT_VILLAGE_PROG_HASH = "twelvetrials_village_prog_hash";

    private enum Role { FU, LI, ZHAO, WANG, GENERIC }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (!data.contains(NBT_TRACKED_QUEST)) {
            data.putString(NBT_TRACKED_QUEST, QuestSnapshot.DEFAULT_TRACKED_QUEST);
        }
        if (!data.contains(NBT_EQUIPPED_BOSS_BIT)) {
            data.putInt(NBT_EQUIPPED_BOSS_BIT, -1);
        }
        if (!data.getBoolean(NBT_GIVEN_JOURNAL)) {
            data.putBoolean(NBT_GIVEN_JOURNAL, true);
            ItemStack journal = new ItemStack(ModItems.TRIAL_JOURNAL.get());
            if (!player.getInventory().add(journal)) {
                player.drop(journal, false);
            }
            sendLine(player, "[十二试炼] ", "已获得《十二试炼 · 冒险日志》！随时按 [J] 键或右键打开 RPG 任务日志面板！", ChatFormatting.GOLD, ChatFormatting.YELLOW);
        }
        refreshRelicMask(player);
        syncQuestToPlayer(player);
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncQuestToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        CompoundTag oldData = event.getOriginal().getPersistentData();
        CompoundTag newData = event.getEntity().getPersistentData();
        newData.putInt(NBT_BIRD_STORY_STAGE, oldData.getInt(NBT_BIRD_STORY_STAGE));
        newData.putBoolean(NBT_INSPECTED_POT, oldData.getBoolean(NBT_INSPECTED_POT));
        newData.putBoolean(NBT_TALKED_LI, oldData.getBoolean(NBT_TALKED_LI));
        newData.putBoolean(NBT_TALKED_ZHAO, oldData.getBoolean(NBT_TALKED_ZHAO));
        newData.putBoolean(NBT_TALKED_WANG, oldData.getBoolean(NBT_TALKED_WANG));
        newData.putInt(NBT_BIRD_ENDING, oldData.getInt(NBT_BIRD_ENDING));
        newData.putBoolean(NBT_ENDING1_UNLOCKED, oldData.getBoolean(NBT_ENDING1_UNLOCKED));
        newData.putBoolean(NBT_ENDING2_UNLOCKED, oldData.getBoolean(NBT_ENDING2_UNLOCKED));
        newData.putBoolean(NBT_GIVEN_JOURNAL, oldData.getBoolean(NBT_GIVEN_JOURNAL));
        if (oldData.contains(NBT_TRACKED_QUEST)) {
            newData.putString(NBT_TRACKED_QUEST, oldData.getString(NBT_TRACKED_QUEST));
        }
        newData.putBoolean(NBT_KILLED_ILLAGER_KING, oldData.getBoolean(NBT_KILLED_ILLAGER_KING));
        newData.putBoolean(NBT_KILLED_NETHER_SOVEREIGN, oldData.getBoolean(NBT_KILLED_NETHER_SOVEREIGN));
        newData.putBoolean(NBT_KILLED_THUNDER_SCALE, oldData.getBoolean(NBT_KILLED_THUNDER_SCALE));
        newData.putInt(NBT_RELIC_MASK, oldData.getInt(NBT_RELIC_MASK));
        newData.putInt(NBT_EGGS_CLEARED, oldData.getInt(NBT_EGGS_CLEARED));
        newData.putInt(NBT_DEVOURED_MASK, oldData.getInt(NBT_DEVOURED_MASK));
        newData.putInt(NBT_PURIFIED_MASK, oldData.getInt(NBT_PURIFIED_MASK));
        newData.putInt(NBT_PENDING_FATE_MASK, oldData.getInt(NBT_PENDING_FATE_MASK));
        newData.putInt(NBT_BEAST_LOAD, oldData.getInt(NBT_BEAST_LOAD));
        newData.putInt(NBT_EQUIPPED_BOSS_BIT, oldData.contains(NBT_EQUIPPED_BOSS_BIT) ? oldData.getInt(NBT_EQUIPPED_BOSS_BIT) : -1);
        newData.putInt(NBT_DIVINITY_TREE_MASK, oldData.getInt(NBT_DIVINITY_TREE_MASK));
        newData.putBoolean(NBT_FALLEN_DUEL_MODE, oldData.getBoolean(NBT_FALLEN_DUEL_MODE));
        newData.putInt(NBT_MAIN_STORY_STAGE, oldData.getInt(NBT_MAIN_STORY_STAGE));
        newData.putInt(NBT_ACT2_FLAGS, oldData.getInt(NBT_ACT2_FLAGS));
        newData.putInt(NBT_VILLAGE_ACCEPTED_MASK, oldData.getInt(NBT_VILLAGE_ACCEPTED_MASK));
        newData.putInt(NBT_VILLAGE_COMPLETED_MASK, oldData.getInt(NBT_VILLAGE_COMPLETED_MASK));
    }

    public static boolean refreshRelicMask(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int oldMask = data.getInt(NBT_RELIC_MASK);
        int newMask = oldMask;

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.isEmpty()) continue;
            if (st.is(ModItems.WAR_GOD_BELT.get())) newMask |= (1 << QuestSnapshot.RELIC_WAR_GOD_BELT);
            else if (st.is(ModItems.NETHER_STAR_REMNANT.get())) newMask |= (1 << QuestSnapshot.RELIC_NETHER_STAR);
            else if (st.is(ModItems.THUNDER_SCALE_CORE.get())) newMask |= (1 << QuestSnapshot.RELIC_THUNDER_CORE);
            else if (st.is(ModItems.CRAZY_BIRD_FEATHER.get())) newMask |= (1 << QuestSnapshot.RELIC_BIRD_FEATHER);
        }

        if ((newMask & (1 << QuestSnapshot.RELIC_WAR_GOD_BELT)) != 0) {
            data.putBoolean(NBT_KILLED_ILLAGER_KING, true);
        }
        if ((newMask & (1 << QuestSnapshot.RELIC_NETHER_STAR)) != 0) {
            data.putBoolean(NBT_KILLED_NETHER_SOVEREIGN, true);
        }
        if ((newMask & (1 << QuestSnapshot.RELIC_THUNDER_CORE)) != 0) {
            data.putBoolean(NBT_KILLED_THUNDER_SCALE, true);
        }

        if (newMask != oldMask) {
            data.putInt(NBT_RELIC_MASK, newMask);
            return true;
        }
        return false;
    }

    public static QuestSnapshot buildSnapshot(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        int mainStage = data.getInt(NBT_MAIN_STORY_STAGE);
        String tracked = data.contains(NBT_TRACKED_QUEST)
                ? data.getString(NBT_TRACKED_QUEST)
                : activeMainQuestId(mainStage);
        if ("main_illager_king".equals(tracked) || "main_nether_sovereign".equals(tracked)
                || "main_thunder_scale".equals(tracked) || "main_ascension".equals(tracked)) {
            tracked = activeMainQuestId(mainStage);
            data.putString(NBT_TRACKED_QUEST, tracked);
        }
        int[] vProg = VillageQuests.computeProgressArray(player);
        return new QuestSnapshot(
                data.getInt(NBT_BIRD_STORY_STAGE),
                data.getBoolean(NBT_INSPECTED_POT),
                data.getBoolean(NBT_TALKED_LI),
                data.getBoolean(NBT_TALKED_ZHAO),
                data.getBoolean(NBT_TALKED_WANG),
                data.getInt(NBT_BIRD_ENDING),
                data.getBoolean(NBT_ENDING1_UNLOCKED),
                data.getBoolean(NBT_ENDING2_UNLOCKED),
                tracked,
                data.getBoolean(NBT_KILLED_ILLAGER_KING),
                data.getBoolean(NBT_KILLED_NETHER_SOVEREIGN),
                data.getBoolean(NBT_KILLED_THUNDER_SCALE),
                data.getInt(NBT_RELIC_MASK),
                data.getInt(NBT_EGGS_CLEARED),
                data.getInt(NBT_DEVOURED_MASK),
                data.getInt(NBT_PURIFIED_MASK),
                data.getInt(NBT_PENDING_FATE_MASK),
                data.getInt(NBT_BEAST_LOAD),
                data.contains(NBT_EQUIPPED_BOSS_BIT) ? data.getInt(NBT_EQUIPPED_BOSS_BIT) : -1,
                data.getInt(NBT_DIVINITY_TREE_MASK),
                data.getBoolean(NBT_FALLEN_DUEL_MODE),
                mainStage,
                data.getInt(NBT_VILLAGE_ACCEPTED_MASK),
                data.getInt(NBT_VILLAGE_COMPLETED_MASK),
                vProg[0], vProg[1], vProg[2], vProg[3],
                data.getInt(NBT_ACT2_FLAGS)
        );
    }

    public static void setAct2Flag(ServerPlayer player, int bit) {
        CompoundTag data = player.getPersistentData();
        int next = data.getInt(NBT_ACT2_FLAGS) | (1 << bit);
        data.putInt(NBT_ACT2_FLAGS, next);
        syncQuestToPlayer(player);
    }

    public static boolean hasAct2Flag(ServerPlayer player, int bit) {
        return (player.getPersistentData().getInt(NBT_ACT2_FLAGS) & (1 << bit)) != 0;
    }

    public static String activeMainQuestId(int stage) {
        if (stage <= 5) return "main_act1";
        if (stage <= 9) return "main_act2";
        if (stage <= 13) return "main_act3";
        if (stage <= 19) return "main_act4";
        if (stage <= 22) return "main_act2_1";
        if (stage <= 24) return "main_act2_2";
        if (stage <= 27) return "main_act2_3";
        if (stage <= 30) return "main_act2_4";
        return "main_act2_5";
    }

    public static void setMainStoryStage(ServerPlayer player, int stage, boolean showToast) {
        int clamped = Math.max(0, Math.min(35, stage));
        CompoundTag data = player.getPersistentData();
        int prev = data.getInt(NBT_MAIN_STORY_STAGE);
        data.putInt(NBT_MAIN_STORY_STAGE, clamped);
        String nextQuest = activeMainQuestId(clamped);
        if (clamped > 0 && clamped <= 35) {
            data.putString(NBT_TRACKED_QUEST, nextQuest);
        }
        if (!showToast || clamped == prev) {
            syncQuestToPlayer(player);
            return;
        }
        int toastType = (clamped == 1 || clamped == 6 || clamped == 10 || clamped == 14
                || clamped == 20 || clamped == 23 || clamped == 25 || clamped == 28 || clamped == 31)
                ? 1 : ((clamped == 15 || clamped == 35) ? 3 : 2);
        String title = switch (nextQuest) {
            case "main_act1" -> "第一幕：平静日常与林中坠星";
            case "main_act2" -> "第二幕：求医问药与侵蚀谜团";
            case "main_act3" -> "第三幕：暗夜袭村与潜行救人";
            case "main_act4" -> "第四幕：黎明余波与踏上旅途";
            case "main_act2_1" -> "2.1 灰烬驿道：追猎与受挫";
            case "main_act2_2" -> "2.2 翠羽余音：复仇的镜像";
            case "main_act2_3" -> "2.3 圣阳裂谷：金鬃试炼";
            case "main_act2_4" -> "2.4 旧债裂痕：银龙往事";
            default -> "2.5 断翼军营：血仇清算";
        };
        String sub = switch (clamped) {
            case 1 -> "铁匠铺打工：修复受损铁剑并交给艾瑞克";
            case 2 -> "回主角之家向父母道别";
            case 3 -> "前往老周养猪场接取采药委托";
            case 4 -> "出南门去野湖击败守怪并采摘疗猪草药";
            case 5 -> "循巨响前往西侧森林查看坠落点";
            case 6 -> "前往曙光医馆请医生梅琳达诊断守望者";
            case 7 -> "前往星辉法师塔求助大法师塞勒涅";
            case 8 -> "探索北坡侵蚀洞穴并调查异常晶石";
            case 9 -> "回星辉法师塔炼制治愈水晶";
            case 10 -> "火速赶回曙光广场查看袭村异变";
            case 11 -> "贴西侧小巷潜行至主角之家西后门";
            case 12 -> "使用治愈水晶唤醒病床上的守望者";
            case 13 -> "与守望者在南凯旋门击退灾厄代行者";
            case 14 -> "黎明余波：核对侵蚀晶石碎片";
            case 15 -> "序章完结 · 踏上十二试炼征途";
            case 20 -> "沿南门外灰烬驿道寻找马夫霍德";
            case 21 -> "清理斥候后在熄灭篝火旁整备对话";
            case 22 -> "前往圣阳裂谷，或顺路探查翠羽村";
            case 23 -> "翠羽村多村民调查（可选镜像支线）";
            case 24 -> "直面疯狂大鸟并在案板前作出抉择";
            case 25 -> "查探圣阳裂谷试炼碑林与紫晶异状";
            case 26 -> "击败涅墨亚狮王（撞柱/盾反/锁喉）";
            case 27 -> "首次抉择：吞噬还是净化黄金魂核";
            case 28 -> "前往暗石祭坛比对晶石与刻纹";
            case 29 -> "携碎裂银龙徽记返营对质守望者";
            case 30 -> "带着真相与情谊向断翼军营进发";
            case 31 -> "突入断翼军营，瓦解王旗护卫";
            case 32 -> "旧圣殿前阶决战灾厄之王 · 瓦伦";
            case 33 -> "第二次抉择：吞噬还是净化瓦伦残骸";
            case 34 -> "开启圣殿后方遗物石匣获取第三幕线索";
            case 35 -> "第二大幕完结 · 第三大幕试炼航路已开放";
            default -> "主线状态已更新";
        };
        syncQuestToPlayer(player, toastType, title, sub);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 10 != 0 || player.getServer() == null) return;
        boolean needSync = false;
        CompoundTag data = player.getPersistentData();

        // 1. Live sync for accepted-but-incomplete village side quests
        int accepted = data.getInt(NBT_VILLAGE_ACCEPTED_MASK);
        int completed = data.getInt(NBT_VILLAGE_COMPLETED_MASK);
        if ((accepted & ~completed) != 0) {
            int hash = VillageQuests.progressHash(VillageQuests.computeProgressArray(player));
            if (!data.contains(NBT_VILLAGE_PROG_HASH) || data.getInt(NBT_VILLAGE_PROG_HASH) != hash) {
                data.putInt(NBT_VILLAGE_PROG_HASH, hash);
                needSync = true;
            }
        }

        // 2. Sync scoreboard-driven main story stage (twelvetrials_story datapack)
        Scoreboard sb = player.getServer().getScoreboard();
        Objective obj = sb.getObjective("tt_stage");
        if (obj != null && sb.hasPlayerScore("#stage", obj)) {
            int sbStage = sb.getOrCreatePlayerScore("#stage", obj).getScore();
            if (sbStage == 0) {
                Advancement fin = player.getServer().getAdvancements().getAdvancement(new ResourceLocation("tt_story", "act4_journey"));
                if (fin != null && player.getAdvancements().getOrStartProgress(fin).isDone()) {
                    sbStage = 15;
                }
            }
            int cur = data.getInt(NBT_MAIN_STORY_STAGE);
            if (sbStage != cur && (sbStage > 0 || cur == 0) && !(sbStage == 15 && cur >= 20)) {
                setMainStoryStage(player, sbStage, true);
                return;
            }
        }
        if (needSync) {
            syncQuestToPlayer(player);
        }
    }

    public static void syncQuestToPlayer(ServerPlayer player) {
        syncQuestToPlayer(player, 0, "", "");
    }

    public static void syncQuestToPlayer(ServerPlayer player, int toastType, String toastTitle, String toastSubtitle) {
        refreshRelicMask(player);
        ModNetwork.sendToPlayer(player, new QuestSyncPacket(buildSnapshot(player), toastType, toastTitle, toastSubtitle));
        ModNetwork.broadcastPlayerVisuals(player);
    }

    public static void advanceBirdStage(ServerPlayer player, int newStage) {
        CompoundTag data = player.getPersistentData();
        if (newStage > data.getInt(NBT_BIRD_STORY_STAGE)) {
            data.putInt(NBT_BIRD_STORY_STAGE, newStage);
            syncQuestToPlayer(player, 2, "翠羽村的疯鸟传说", stageSubtitle(newStage));
            sendLine(player, "[日志更新] ", "《十二试炼 · 冒险日志》已记录新章节！按 [J] 键查看详情。", ChatFormatting.GOLD, ChatFormatting.GRAY);
            Act2StoryManager.onCrazyBirdStageChanged(player, newStage);
        }
    }

    private static String stageSubtitle(int stage) {
        return switch (stage) {
            case 1 -> "新支线任务 · 查验炼药锅并走访村民";
            case 2 -> "目标更新 · 获得沾血的飞羽，引出疯狂大鸟";
            case 3 -> "目标更新 · 与疯狂大鸟对峙";
            case 4 -> "目标更新 · 见证大鸟的忏悔";
            case 5 -> "目标更新 · 案板前的命运抉择";
            default -> "支线进度更新";
        };
    }

    public static void recordBirdEnding(ServerPlayer player, int ending) {
        CompoundTag data = player.getPersistentData();
        data.putInt(NBT_BIRD_STORY_STAGE, 6);
        data.putInt(NBT_BIRD_ENDING, ending);
        if (ending == 1) data.putBoolean(NBT_ENDING1_UNLOCKED, true);
        if (ending == 2) data.putBoolean(NBT_ENDING2_UNLOCKED, true);
        String endSub = (ending == 1) ? "结局一 · 重获自由的回旋舞" : "结局二 · 村庄的丰盛晚宴";
        syncQuestToPlayer(player, 3, "翠羽村的疯鸟传说", endSub);
        sendLine(player, "[史册铭刻] ", "你已达成「" + endSub + "」！回翠羽村看看大家的反应，或按 [J] 键重温结局。", ChatFormatting.AQUA, ChatFormatting.YELLOW);
        Act2StoryManager.onCrazyBirdEnding(player, ending);
    }

    @SubscribeEvent
    public static void onInteractVillager(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof Villager villager)) return;
        // 案板剧情里的围观村民不走调查对话
        if (villager.getTags().contains(CrazyBirdEntity.TAG_STORY_VILLAGER)) return;

        Role role = identifyRole(villager);
        CompoundTag data = player.getPersistentData();
        int stage = data.getInt(NBT_BIRD_STORY_STAGE);
        int corruption = Integer.bitCount(data.getInt(NBT_DEVOURED_MASK) & BossFate.ALL_FATES_MASK);

        // 堕化度 >= 3：翠羽村村民惊恐躲避、拒绝对话（顶级 Show, Don't Tell 反馈）
        if (corruption >= 3 && role != Role.GENERIC && stage != 1) {
            switch (role) {
                case FU -> npcSpeak(player, villager, "[福伯]", "别、别过来！！你身上长的那是什么鬼东西……快离开翠羽村！！", 0xFF5566, ChatFormatting.RED, 130);
                case LI -> npcSpeak(player, villager, "[李婶]", "啊——！救命啊！你……你的眼睛和背后怎么变成怪物了！！", 0xFF5566, ChatFormatting.RED, 130);
                case ZHAO -> npcSpeak(player, villager, "[赵叔]", "站住！别再往前一步！我手里这把铁斧可不认昔日的恩人！", 0xFF5566, ChatFormatting.RED, 130);
                case WANG -> npcSpeak(player, villager, "[老王]", "咕、咕噜……连烤鸡腿都不香了，你比那只疯鸟还吓人……", 0xFF5566, ChatFormatting.RED, 130);
                default -> {}
            }
            event.getLevel().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.3F, 0.85F);
            event.setCanceled(true);
            return;
        }

        // 堕化度 1~2：在非关键调查阶段表现出眼神躲闪与不安
        if (corruption > 0 && corruption < 3 && role != Role.GENERIC && stage >= 2 && stage < 6) {
            switch (role) {
                case FU -> npcSpeak(player, villager, "[福伯]", "你身上的味儿……怎么有点像后山那只疯鸟？离我的锅远点。", 0xFF9F5A, ChatFormatting.GOLD, 125);
                case LI -> npcSpeak(player, villager, "[李婶]", "我……我不敢抬头看你。你刚才是不是吸收了什么不干净的东西？", 0xFF9F5A, ChatFormatting.GOLD, 125);
                case ZHAO -> npcSpeak(player, villager, "[赵叔]", "外乡人，那力量能不用就别用吧……村里老辈说过，吃下旧神的人回不了头。", 0xFF9F5A, ChatFormatting.GOLD, 135);
                case WANG -> npcSpeak(player, villager, "[老王]", "嘿、嘿嘿……你瞪着我的眼神，看得老王我心里发毛啊。", 0xFF9F5A, ChatFormatting.GOLD, 125);
                default -> {}
            }
            event.setCanceled(true);
            return;
        }

        // ========== Stage 0：尚未接取 ==========
        if (stage == 0) {
            if (role == Role.LI) {
                npcSpeak(player, villager, "[李婶]", "这三亩麦子全被那畜生啄秃了……唉，你要问详情，先去农舍锅边找福伯吧。", 0x6EF08E, ChatFormatting.GREEN, 120);
                event.setCanceled(true);
                return;
            }
            if (role == Role.ZHAO) {
                npcSpeak(player, villager, "[赵叔]", "钉一遍散一遍，这鸡圈木桩都快给我捶碎了。村里的烂摊子归福伯管，先问他吧。", 0xE6BE5A, ChatFormatting.YELLOW, 120);
                event.setCanceled(true);
                return;
            }
            if (role == Role.WANG) {
                npcSpeak(player, villager, "[老王]", "咕噜……早知道昨天就不把话放那么满了。找事儿？去西边找瞪着臭锅的福伯。", 0xFF9F5A, ChatFormatting.GOLD, 120);
                event.setCanceled(true);
                return;
            }

            // 福伯（或野外普通村民兜底）：开启支线任务！
            data.putInt(NBT_BIRD_STORY_STAGE, 1);
            data.putString(NBT_TRACKED_QUEST, "side_crazy_bird");
            grantAdvancement(player, "crazy_bird/root");
            grantAdvancement(player, "crazy_bird/step1_village");
            syncQuestToPlayer(player, 1, "翠羽村的疯鸟传说", "新支线任务 · 查验炼药锅并走访村民");

            String speaker = (role == Role.FU) ? "[福伯]" : "[焦急的村民]";
            npcSpeak(player, villager, speaker,
                    "外乡人，你瞅瞅我这锅汤——白哗哗一大坨！庄稼和鸡圈也遭了殃，你帮我去问问李婶、赵叔和老王吧！",
                    0x56D4A0, ChatFormatting.GREEN, 140);
            sendLine(player, "[调查指引] ", "右键门口冒烟的炼药锅，并分别询问李婶（麦田）、赵叔（村口）、老王（广场案板），凑齐证词再找福伯！", ChatFormatting.YELLOW, ChatFormatting.GRAY);

            // 若是野外村民而非翠羽村福伯，在旁边放一口临时炼药锅方便调查（不掉地上线索物品）
            if (role == Role.GENERIC && event.getLevel() instanceof ServerLevel sl) {
                BlockPos potPos = findNearbyAirSpot(sl, villager.blockPosition());
                if (potPos != null) {
                    sl.setBlockAndUpdate(potPos, Blocks.CAULDRON.defaultBlockState());
                    sl.sendParticles(ParticleTypes.CLOUD, potPos.getX() + 0.5, potPos.getY() + 1.0, potPos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.03);
                }
            }
            event.getLevel().playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.2F, 1.0F);
            event.setCanceled(true);
            return;
        }

        // ========== Stage 1：多村民调查收集线索 ==========
        if (stage == 1) {
            if (role == Role.LI) {
                if (!data.getBoolean(NBT_TALKED_LI)) {
                    data.putBoolean(NBT_TALKED_LI, true);
                    giveItem(player, new ItemStack(Items.FEATHER, 4));
                    giveItem(player, new ItemStack(Items.WHEAT, 4));
                    syncQuestToPlayer(player, 2, "翠羽村的疯鸟传说", "线索 +1 · 已听取李婶的证词");
                    npcSpeak(player, villager, "[李婶]",
                            "我一宿没合眼盯着麦田，就那只疯鸟老来撒气……咦，前几天村里明明飘过一股烤鸟香？别、别提了，这几根羽毛和麦穗你拿着当证据！",
                            0x6EF08E, ChatFormatting.GREEN, 160);
                    event.getLevel().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0F, 1.1F);
                } else {
                    npcSpeak(player, villager, "[李婶]",
                            "小点声……福伯最护村里脸面。你再去问问村口的赵叔和广场啃鸡腿的老王吧。",
                            0x6EF08E, ChatFormatting.GREEN, 120);
                }
                event.setCanceled(true);
                return;
            }

            if (role == Role.ZHAO) {
                if (!data.getBoolean(NBT_TALKED_ZHAO)) {
                    data.putBoolean(NBT_TALKED_ZHAO, true);
                    giveItem(player, new ItemStack(Items.EGG, 2));
                    syncQuestToPlayer(player, 2, "翠羽村的疯鸟传说", "线索 +1 · 已听取赵叔的证词");
                    npcSpeak(player, villager, "[赵叔]",
                            "我这手艺钉啥都牢靠，偏偏这鸡圈天天散架！……实话说吧，前两天村里小伙子央我削了把硬木弹弓上山。这两颗蛋壳你拿去，别说是我给的。",
                            0xE6BE5A, ChatFormatting.YELLOW, 165);
                    event.getLevel().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0F, 1.0F);
                } else {
                    npcSpeak(player, villager, "[赵叔]",
                            "唉，木头能补，打出去的石子收不回来……那鸟来撞鸡圈，八成是有冤情。",
                            0xE6BE5A, ChatFormatting.YELLOW, 120);
                }
                event.setCanceled(true);
                return;
            }

            if (role == Role.WANG) {
                if (!data.getBoolean(NBT_TALKED_WANG)) {
                    data.putBoolean(NBT_TALKED_WANG, true);
                    syncQuestToPlayer(player, 2, "翠羽村的疯鸟传说", "线索 +1 · 已听取老王的证词");
                    npcSpeak(player, villager, "[老王]",
                            "嗝——外乡人你也馋了？那天小伙子们弹弓打下来那只小山鸟，肉真香啊！我连案板底下的柴火都码好了，正等这只大的落网呢！",
                            0xFF9F5A, ChatFormatting.GOLD, 165);
                    event.getLevel().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 0.9F, 1.0F);
                } else {
                    npcSpeak(player, villager, "[老王]",
                            "怎么，你也想分一条大鸟腿？先帮我们把案板腾出来再说嘛！",
                            0xFF9F5A, ChatFormatting.GOLD, 120);
                }
                event.setCanceled(true);
                return;
            }

            // 福伯 / 野外普通村民：检查调查进度
            boolean pot = data.getBoolean(NBT_INSPECTED_POT);
            boolean li = data.getBoolean(NBT_TALKED_LI);
            boolean zhao = data.getBoolean(NBT_TALKED_ZHAO);
            boolean wang = data.getBoolean(NBT_TALKED_WANG);

            if (role == Role.GENERIC) {
                if (!pot) {
                    npcSpeak(player, villager, "[焦急的村民]", "先去看看旁边冒热气的那口炼药锅吧！", 0x56D4A0, ChatFormatting.GREEN, 110);
                    event.setCanceled(true);
                    return;
                }
            } else if (!(pot && li && zhao && wang)) {
                List<String> missing = new ArrayList<>();
                if (!pot) missing.add("门口炼药锅");
                if (!li) missing.add("麦田李婶");
                if (!zhao) missing.add("村口赵叔");
                if (!wang) missing.add("广场老王");
                npcSpeak(player, villager, "[福伯]",
                        "急啥，话还没问全呢！还差：" + String.join("、", missing) + "，问完再来跟我说。",
                        0x56D4A0, ChatFormatting.GREEN, 130);
                event.setCanceled(true);
                return;
            }

            // 全部证词齐备：福伯心虚交出「沾血的飞羽」，推进到 Stage 2！
            data.putInt(NBT_BIRD_STORY_STAGE, 2);
            grantAdvancement(player, "crazy_bird/step2_clues");
            syncQuestToPlayer(player, 2, "翠羽村的疯鸟传说", "目标更新 · 获得沾血的飞羽，引出疯狂大鸟");
            String speaker = (role == Role.FU) ? "[福伯]" : "[村民]";
            npcSpeak(player, villager, speaker,
                    "行、行了！别念叨弹弓和烤肉了！那晚小伙子打鸟掉下来的这根带血羽毛压在锅底……你拿去后山林子，自己掂量吧！",
                    0xFF6B6B, ChatFormatting.RED, 165);
            sendLine(player, "[线索齐备] ", "获得「沾血的飞羽」！找一片空地（或村后林间空地）右键使用它，即可引出疯狂大鸟！", ChatFormatting.GOLD, ChatFormatting.AQUA);

            giveItem(player, new ItemStack(ModItems.BLOODIED_FEATHER.get()));
            event.getLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.2F, 1.1F);
            event.setCanceled(true);
            return;
        }

        // ========== Stage 2..5：对峙中 ==========
        if (stage >= 2 && stage < 6) {
            switch (role) {
                case FU -> npcSpeak(player, villager, "[福伯]", "锅我刷干净了……要是那疯鸟真冲进来，全村可就全指望你了。", 0x56D4A0, ChatFormatting.GREEN, 120);
                case LI -> npcSpeak(player, villager, "[李婶]", "你真要去见它？唉……其实那鸟以前早上在山头叫得还挺好听的。", 0x6EF08E, ChatFormatting.GREEN, 120);
                case ZHAO -> npcSpeak(player, villager, "[赵叔]", "我把弹弓劈了当柴烧了。要是还有机会……别闹得太难看。", 0xE6BE5A, ChatFormatting.YELLOW, 120);
                case WANG -> npcSpeak(player, villager, "[老王]", "怎么样，打赢没？柴火都烧得旺旺的，就等下锅啦！", 0xFF9F5A, ChatFormatting.GOLD, 120);
                default -> {
                    return; // 野外普通村民恢复正常交易
                }
            }
            event.setCanceled(true);
            return;
        }

        // ========== Stage 6：双结局后，世界与村民态度随之变化 ==========
        if (stage >= 6) {
            int ending = data.getInt(NBT_BIRD_ENDING);
            if (ending == 1) {
                // 结局一：玩家救下大鸟，联手打跑了暴怒村民
                switch (role) {
                    case FU -> npcSpeak(player, villager, "[福伯]", "……你竟然为了只畜生跟我们撕破脸。行吧，以后井水不犯河水。", 0xA8B0C2, ChatFormatting.GRAY, 130);
                    case LI -> npcSpeak(player, villager, "[李婶]", "别看我，那天我也没动弹弓……它不再糟蹋麦子，也算两清了。", 0x5CE8FF, ChatFormatting.AQUA, 130);
                    case ZHAO -> npcSpeak(player, villager, "[赵叔]", "你小子挺硬气。那只鸟临走前没拆鸡圈，欠它的……也算还上了。", 0x5CE8FF, ChatFormatting.AQUA, 135);
                    case WANG -> npcSpeak(player, villager, "[老王]", "切，到嘴的烤鸟飞了……不过你剑法挺狠，老王我可不敢惹你。", 0xA8B0C2, ChatFormatting.GRAY, 130);
                    default -> {
                        return;
                    }
                }
            } else {
                // 结局二：大鸟命丧案板，村民欢庆烤鸟晚宴
                switch (role) {
                    case FU -> npcSpeak(player, villager, "[福伯]", "总算太平了！锅能熬汤，面子也保住了，外乡人你真是翠羽村的大恩人！", 0x6EF08E, ChatFormatting.GREEN, 135);
                    case LI -> npcSpeak(player, villager, "[李婶]", "麦田终于能安心长了……只是早上山里安静得有点发慌。", 0xB8B0A0, ChatFormatting.YELLOW, 135);
                    case ZHAO -> npcSpeak(player, villager, "[赵叔]", "鸡圈修结实了。昨晚大家吃得热闹，我倒有点吃不下……", 0xB8B0A0, ChatFormatting.YELLOW, 135);
                    case WANG -> npcSpeak(player, villager, "[老王]", "哈哈！香！太香了！这辈子没吃过这么肥的大鸟，下次有这好事还叫我！", 0xFF9F5A, ChatFormatting.GOLD, 135);
                    default -> {
                        return;
                    }
                }
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInspectCauldron(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        CompoundTag data = player.getPersistentData();
        if (data.getInt(NBT_BIRD_STORY_STAGE) != 1) return;

        if (event.getLevel().getBlockState(event.getPos()).is(Blocks.CAULDRON)) {
            if (!data.getBoolean(NBT_INSPECTED_POT)) {
                data.putBoolean(NBT_INSPECTED_POT, true);
                giveItem(player, new ItemStack(ModItems.BIRD_DROPPINGS.get()));
                syncQuestToPlayer(player, 2, "翠羽村的疯鸟传说", "线索 +1 · 已查验炼药锅");
                sendLine(player, "[调查现场] ", "锅里正冒着白烟，一大坨白色鸟排泄物精准落进汤里——像是蓄意挑衅。", ChatFormatting.AQUA, ChatFormatting.WHITE);
            } else {
                sendLine(player, "[调查现场] ", "这口遭殃的炼药锅已经查验过了，去问问村里的其他几位吧。", ChatFormatting.AQUA, ChatFormatting.GRAY);
            }
            if (event.getLevel() instanceof ServerLevel sl) {
                BlockPos p = event.getPos();
                sl.sendParticles(ParticleTypes.SNEEZE, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 14, 0.3, 0.25, 0.3, 0.04);
                sl.playSound(null, p, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1.1F, 0.9F);
            }
            event.setCanceled(true);
        }
    }

    private static Role identifyRole(Villager v) {
        if (v.getTags().contains(CrazyBirdVillageBuilder.TAG_NPC_FU)) return Role.FU;
        if (v.getTags().contains(CrazyBirdVillageBuilder.TAG_NPC_LI)) return Role.LI;
        if (v.getTags().contains(CrazyBirdVillageBuilder.TAG_NPC_ZHAO)) return Role.ZHAO;
        if (v.getTags().contains(CrazyBirdVillageBuilder.TAG_NPC_WANG)) return Role.WANG;
        if (v.hasCustomName()) {
            String n = v.getCustomName().getString();
            if (n.contains("福伯")) return Role.FU;
            if (n.contains("李婶")) return Role.LI;
            if (n.contains("赵叔")) return Role.ZHAO;
            if (n.contains("老王")) return Role.WANG;
        }
        return Role.GENERIC;
    }

    private static void npcSpeak(ServerPlayer player, Villager villager, String speakerTag,
                                 String line, int bubbleRgb, ChatFormatting nameColor, int durationTicks) {
        sendLine(player, speakerTag + " ", "「" + line + "」", nameColor, ChatFormatting.WHITE);
        ModNetwork.sendSpeechBubble(villager, line, bubbleRgb, durationTicks);
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static BlockPos findNearbyAirSpot(ServerLevel level, BlockPos center) {
        int[][] offsets = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {1, 0}, {-1, 0}};
        for (int[] off : offsets) {
            BlockPos pos = center.offset(off[0], 0, off[1]);
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) {
                return pos;
            }
        }
        return null;
    }

    public static void grantAdvancement(ServerPlayer player, String path) {
        if (player.getServer() == null) return;
        Advancement adv = player.getServer().getAdvancements()
                .getAdvancement(new ResourceLocation(TwelveTrialsMod.MOD_ID, path));
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(adv, criterion);
            }
        }
    }

    private static void sendLine(ServerPlayer player, String prefix, String text, ChatFormatting pColor, ChatFormatting tColor) {
        player.sendSystemMessage(Component.literal(prefix).withStyle(pColor, ChatFormatting.BOLD)
                .append(Component.literal(text).withStyle(tColor)));
    }
}
