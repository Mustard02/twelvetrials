package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import com.twelvetrials.bosses.music.CathedralScores;
import com.twelvetrials.bosses.music.PipeOrganMusicManager;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.network.OpenDialoguePacket;
import com.twelvetrials.bosses.network.OpenDialoguePacket.OptionEntry;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import com.twelvetrials.bosses.quest.VillageQuests;
import com.twelvetrials.bosses.registry.ModItems;
import com.twelvetrials.bosses.world.Act2WorldBuilder;
import com.twelvetrials.bosses.world.PipeOrganBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 统一《巫师 3》风分支对话控制器：
 *  - 拦截 19 位起始圣城 CustomNPCs 及剧情守望者（龙人）的右键交互
 *  - 根据当前 tt_stage 与支线状态动态切换多轮分支对话
 *  - 所有 NPC 剧情推进均由对话选项触发，彻底取代靠近自动推进与聊天栏快捷按钮
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class TownDialogueManager {
    private static final Map<String, String> NAME_TO_KEY = Map.ofEntries(
            Map.entry("艾琳", "temple_acolyte"),
            Map.entry("铁锤 · 巴洛", "blacksmith"),
            Map.entry("老林 · 托姆", "carpenter"),
            Map.entry("老麦穗 · 格雷", "elder_farmer"),
            Map.entry("玛莎婶", "farmwife"),
            Map.entry("塞勒涅", "alchemist"),
            Map.entry("酒桶 · 汉克", "tavern_keeper"),
            Map.entry("菲奥娜", "bard"),
            Map.entry("奥古斯都", "scholar"),
            Map.entry("雷昂", "guard_captain"),
            Map.entry("加雷斯", "gate_guard"),
            Map.entry("老磨坊主 · 科林", "miller"),
            Map.entry("独眼 · 哈维", "fisherman"),
            Map.entry("薇薇安", "merchant"),
            Map.entry("剑客 · 艾瑞克", "bs_customer"),
            Map.entry("父亲 · 亚瑟", "father"),
            Map.entry("母亲 · 克拉拉", "mother"),
            Map.entry("养猪的 · 老周", "pig_farmer"),
            Map.entry("村医 · 梅琳达", "doctor")
    );

    private static final Map<String, String> KEY_TO_TITLE = Map.ofEntries(
            Map.entry("temple_acolyte", "圣殿侍女"),
            Map.entry("blacksmith", "首席锻造师"),
            Map.entry("carpenter", "大匠木工师"),
            Map.entry("elder_farmer", "梯田老农"),
            Map.entry("farmwife", "牧场与烘焙娘子"),
            Map.entry("alchemist", "星辉大法师"),
            Map.entry("tavern_keeper", "「金杯龙翼」酒馆老板"),
            Map.entry("bard", "游吟诗人"),
            Map.entry("scholar", "大档案馆馆长"),
            Map.entry("guard_captain", "圣卫军团长"),
            Map.entry("gate_guard", "南门守卫"),
            Map.entry("miller", "水车磨坊主"),
            Map.entry("fisherman", "溪畔渔夫"),
            Map.entry("merchant", "晨曦商会会长"),
            Map.entry("bs_customer", "铁匠铺客人"),
            Map.entry("father", "主角的父亲"),
            Map.entry("mother", "主角的母亲"),
            Map.entry("pig_farmer", "猪场主人"),
            Map.entry("doctor", "曙光医馆医师"),
            Map.entry("dragon_girl", "圣裔守望者"),
            Map.entry("hode", "驿站幸存马夫"),
            Map.entry("act2_lore", "冒险手记"),
            Map.entry("organist", "圣殿管风琴师")
    );

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Entity target = event.getTarget();

        // 第二大幕：灰烬驿道幸存马夫霍德
        if (target instanceof Villager v && v.getTags().contains(Act2WorldBuilder.TAG_HODE)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
            if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer sp) {
                openNpcDialogue(sp, v.getId(), "hode", "驿站马夫 · 霍德", "root");
            }
            return;
        }

        // 圣殿管风琴师 · 塞巴斯蒂安（3D 立体声管风琴/钢琴点歌台）
        if (target instanceof Villager v && v.getTags().contains(PipeOrganBuilder.TAG_ORGANIST)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
            if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer sp) {
                openOrganistDialogue(sp, v.getId(), v.blockPosition());
            }
            return;
        }

        if (!StorySceneDirector.isCustomNpc(target)) return;

        // 创造模式手持 NPC 魔杖时放行，方便团队可视化调整站位或皮肤
        if (event.getEntity().isCreative()) {
            ItemStack held = event.getEntity().getMainHandItem();
            ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(held.getItem());
            if (itemKey != null && "customnpcs".equals(itemKey.getNamespace())) {
                return;
            }
        }

        String name = StorySceneDirector.getCustomNpcName(target);
        String npcKey = NAME_TO_KEY.get(name);
        if (npcKey == null) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer sp) {
            openNpcDialogue(sp, target.getId(), npcKey, name, "root");
        }
    }

    public static void openDragonDialogue(ServerPlayer sp, TrialSentinelEntity dragon, String nodeId) {
        int stage = readStoryStage(sp);
        String name = stage >= 13 ? "圣裔守望者" : (stage >= 6 ? "昏迷的守望者" : "重伤的守望者");
        openNpcDialogue(sp, dragon.getId(), "dragon_girl", name, nodeId);
    }

    public static void openAct2CampfireDialogue(ServerPlayer sp) {
        TrialSentinelEntity sentinel = Act2StoryManager.findStorySentinel(sp.serverLevel());
        openNpcDialogue(sp, sentinel != null ? sentinel.getId() : -1, "dragon_girl", "圣裔守望者", "act2_campfire_night");
    }

    public static void openLoreReader(ServerPlayer sp, String title, String subtitle, String body) {
        send(sp, -1, "act2_lore", title, subtitle, "lore", body,
                List.of(new OptionEntry("close", "收起卷轴", 3)));
    }

    public static void openOrganistDialogue(ServerPlayer sp, int speakerId, BlockPos nearPos) {
        openNpcDialogue(sp, speakerId, "organist", "圣殿风琴师 · 塞巴斯蒂安", "root");
    }

    public static void handleChoice(ServerPlayer sp, int speakerId, String npcKey, String nodeId, String optionId) {
        if ("close".equals(optionId)) {
            ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
            return;
        }
        String speakerName = resolveSpeakerName(sp, speakerId, npcKey);
        int st = readStoryStage(sp);

        // ---- 1. 主线守望者（龙人）分支推进 ----
        if ("dragon_girl".equals(npcKey)) {
            if ("carry_home".equals(optionId) && st == 5) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                if (readStoryBusy(sp) != 1) {
                    runFunction(sp, "tt_story:cutscene_carry_0");
                }
                return;
            }
            if ("to_doctor".equals(optionId) && st == 5) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                runFunction(sp, "tt_story:enter_stage_6");
                return;
            }
            if ("use_crystal".equals(optionId) && st == 12) {
                openNpcDialogue(sp, speakerId, npcKey, "圣裔守望者", "awake");
                return;
            }
            if ("go_south_gate".equals(optionId) && st == 12) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                runFunction(sp, "tt_story:enter_stage_13");
                return;
            }
            if ("show_shard".equals(optionId) && st == 14) {
                openNpcDialogue(sp, speakerId, npcKey, "圣裔守望者", "shard_resonates");
                return;
            }
            if ("finish_prologue".equals(optionId) && st == 14) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                runFunction(sp, "tt_story:finish_act4");
                return;
            }
            if ("start_act2".equals(optionId) && st == 15) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                Act2StoryManager.enterAct2Stage(sp.getServer(), 20);
                return;
            }
            if ("campfire_to_22".equals(optionId) && st == 21) {
                Act2StoryManager.enterAct2Stage(sp.getServer(), 22);
                openNpcDialogue(sp, speakerId, npcKey, "圣裔守望者", "act2_fork");
                return;
            }
            if ("act2_go_canyon".equals(optionId) && (st >= 22 && st <= 24)) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                Act2StoryManager.enterAct2Stage(sp.getServer(), 25);
                return;
            }
            if ("act2_choose_bird".equals(optionId) && st == 22) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_CHOSE_BIRD_DETOUR);
                Act2StoryManager.enterAct2Stage(sp.getServer(), 23);
                return;
            }
            if ("confront_opt3".equals(optionId) && st == 29) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                Entity ent = sp.serverLevel().getEntity(speakerId);
                if (ent instanceof TrialSentinelEntity dragon) {
                    ModNetwork.sendSpeechBubble(dragon, "……我欠你的，会在那一战里还清。", 0xB8C8DF, 110);
                }
                sp.sendSystemMessage(Component.literal("§7[圣裔守望者] §o（沉默良久，默默跟在你身后三步远……）"));
                Act2StoryManager.enterAct2Stage(sp.getServer(), 30);
                return;
            }
            if ("confront_to_30".equals(optionId) && st == 29) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                Act2StoryManager.enterAct2Stage(sp.getServer(), 30);
                return;
            }
            if ("open_pending_fate".equals(optionId)) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                int bit = st == 27 ? 5 : (st == 33 ? 0 : -1);
                if (bit >= 0) {
                    ModNetwork.sendOpenFateChoice(sp, bit);
                }
                return;
            }
            if ("toggle_follow".equals(optionId)) {
                Entity ent = sp.serverLevel().getEntity(speakerId);
                if (ent instanceof TrialSentinelEntity dragon && !dragon.isDowned()) {
                    boolean next = !dragon.isFollowAlly();
                    dragon.setFollowAlly(next);
                    openNpcDialogue(sp, speakerId, npcKey, "圣裔守望者", next ? "follow_on" : "follow_off");
                    return;
                }
            }
        }

        // ---- 1.6 圣殿管风琴师点歌交互 ----
        if ("organist".equals(npcKey)) {
            PipeOrganMusicManager.OrganInstance inst = resolveNearestOrgan(sp, speakerId);
            if (inst == null) {
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "no_organ");
                return;
            }
            if (optionId.startsWith("organ_play:")) {
                String songId = optionId.substring(11);
                CathedralScores.Song song = CathedralScores.byId(songId);
                PipeOrganMusicManager.playSong(sp.serverLevel(), inst, songId);
                Entity npc = sp.serverLevel().getEntity(speakerId);
                if (npc != null) {
                    ModNetwork.sendSpeechBubble(npc, "请欣赏——《" + song.title() + "》！", 0xFFE6BE5A, 100);
                }
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "root");
                return;
            }
            if ("organ_toggle_mode".equals(optionId)) {
                PipeOrganMusicManager.setMode(sp.serverLevel(), inst, inst.mode.next());
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "root");
                return;
            }
            if ("organ_toggle_loop".equals(optionId)) {
                PipeOrganMusicManager.setLoopMode(sp.serverLevel(), inst, inst.loopMode.next());
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "root");
                return;
            }
            if ("organ_toggle_play".equals(optionId)) {
                PipeOrganMusicManager.setPlaying(sp.serverLevel(), inst, !inst.playing);
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "root");
                return;
            }
        }

        // ---- 1.5 第二大幕马夫霍德分支推进 ----
        if ("hode".equals(npcKey)) {
            if ("hode_take_mail".equals(optionId)) {
                Act2StoryManager.giveUniqueStoryItem(sp, Act2StoryManager.createSeleneLetter(), "selene_letter");
                Act2StoryManager.giveUniqueStoryItem(sp, Act2StoryManager.createBarlowWhetstone(), "barlow_whetstone");
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0F, 1.1F);
                if (st == 20) {
                    Act2StoryManager.enterAct2Stage(sp.getServer(), 21);
                }
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "hode_mail_given");
                return;
            }
            if ("hode_give_bread".equals(optionId)) {
                int slot = findBreadSlotForHode(sp);
                if (slot >= 0) {
                    sp.getInventory().getItem(slot).shrink(1);
                    CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_HELPED_HODE);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.05F);
                    openNpcDialogue(sp, speakerId, npcKey, speakerName, "hode_flank_tip");
                } else {
                    openNpcDialogue(sp, speakerId, npcKey, speakerName, "hode_no_bread");
                }
                return;
            }
            if ("hode_cleared_scouts".equals(optionId)) {
                if (Act2StoryManager.countAliveTagged(sp.serverLevel(), Act2StoryManager.TAG_SCOUT) == 0) {
                    CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_HELPED_HODE);
                    openNpcDialogue(sp, speakerId, npcKey, speakerName, "hode_flank_tip");
                } else {
                    openNpcDialogue(sp, speakerId, npcKey, speakerName, "hode_scouts_left");
                }
                return;
            }
            if ("act2_choose_bird".equals(optionId)) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                CrazyBirdStoryEvents.setAct2Flag(sp, QuestSnapshot.ACT2_CHOSE_BIRD_DETOUR);
                Act2StoryManager.enterAct2Stage(sp.getServer(), 23);
                return;
            }
        }

        // ---- 2. 主线 NPC 分支推进 ----
        if (("blacksmith".equals(npcKey) || "bs_customer".equals(npcKey)) && "deliver_sword".equals(optionId) && st == 1) {
            runFunction(sp, "tt_story:enter_stage_2");
            openNpcDialogue(sp, speakerId, "blacksmith", "铁锤 · 巴洛", "sword_done");
            return;
        }
        if (("father".equals(npcKey) || "mother".equals(npcKey)) && "farewell_done".equals(optionId) && st == 2) {
            runFunction(sp, "tt_story:enter_stage_3");
            openNpcDialogue(sp, speakerId, "mother", "母亲 · 克拉拉", "gave_ration");
            return;
        }
        if ("pig_farmer".equals(npcKey) && "accept_herb".equals(optionId) && st == 3) {
            runFunction(sp, "tt_story:enter_stage_4");
            openNpcDialogue(sp, speakerId, npcKey, speakerName, "herb_accepted");
            return;
        }
        if ("doctor".equals(npcKey) && "go_mage".equals(optionId) && st == 6) {
            runFunction(sp, "tt_story:enter_stage_7");
            openNpcDialogue(sp, speakerId, npcKey, speakerName, "doctor_sent");
            return;
        }
        if ("alchemist".equals(npcKey)) {
            if ("accept_cave".equals(optionId) && st == 7) {
                runFunction(sp, "tt_story:enter_stage_8");
                openNpcDialogue(sp, speakerId, npcKey, speakerName, "cave_accepted");
                return;
            }
            if ("trigger_raid".equals(optionId) && st == 9) {
                ModNetwork.sendOpenDialogue(sp, OpenDialoguePacket.close());
                runFunction(sp, "tt_story:enter_stage_10");
                return;
            }
        }

        // ---- 3. 统一城镇支线委托（VillageQuests） ----
        if (optionId.startsWith("vq:")) {
            String qid = optionId.substring(3);
            VillageQuests.interact(sp, qid);
            openNpcDialogue(sp, speakerId, npcKey, speakerName, "vq_after_" + qid);
            return;
        }

        // ---- 4. 补领《冒险日志》 ----
        if ("give_journal".equals(optionId)) {
            ItemStack journal = new ItemStack(ModItems.TRIAL_JOURNAL.get());
            if (!sp.getInventory().add(journal)) {
                sp.drop(journal, false);
            }
            openNpcDialogue(sp, speakerId, npcKey, speakerName, "gave_journal");
            return;
        }

        // 默认：跳转到指定子节点
        openNpcDialogue(sp, speakerId, npcKey, speakerName, optionId);
    }

    public static void openNpcDialogue(ServerPlayer sp, int speakerId, String npcKey, String speakerName, String nodeId) {
        int st = readStoryStage(sp);
        String title = KEY_TO_TITLE.getOrDefault(npcKey, "");
        List<OptionEntry> opts = new ArrayList<>();
        String body;

        // 支线交互后的实时反馈节点
        if (nodeId.startsWith("vq_after_")) {
            VillageQuests vq = VillageQuests.byId(nodeId.substring(9));
            if (vq != null) {
                CompoundTag data = sp.getPersistentData();
                boolean done = (data.getInt(CrazyBirdStoryEvents.NBT_VILLAGE_COMPLETED_MASK) & (1 << vq.bit)) != 0;
                body = done ? vq.completeMsg : vq.acceptMsg;
                opts.add(new OptionEntry("root", "还有别的事想问你", 0));
                opts.add(new OptionEntry("close", "我明白了，先告辞。", 3));
                send(sp, speakerId, npcKey, speakerName, title, nodeId, body, opts);
                return;
            }
        }

        // 父母在第三幕袭村后遇害倒卧广场
        if (("father".equals(npcKey) || "mother".equals(npcKey)) && st >= 11) {
            send(sp, speakerId, npcKey, "倒下的父母", "冰冷的石板广场", "fallen",
                    "石板上静静倒卧着再无回应的身影，身旁只余一块沾满灰尘的温热干粮。你攥紧双拳，指节发白——这笔血债，绝不能就此算了。",
                    List.of(new OptionEntry("close", "沉默起身", 3)));
            return;
        }

        // 第三幕袭村期间（stage 10-12），被集结在广场上的其他存活村民低声惊恐回应
        if (st >= 10 && st <= 12 && !"dragon_girl".equals(npcKey) && !"alchemist".equals(npcKey)
                && !"gate_guard".equals(npcKey) && !"guard_captain".equals(npcKey)) {
            send(sp, speakerId, npcKey, speakerName, title, "raid_fear",
                    "（他压低声音颤抖着）……嘘！别靠太近！那个灾厄之王已经把广场围死了！快绕西侧小巷走，千万别被搜查卫兵发现……",
                    List.of(new OptionEntry("close", "我这就悄声离开", 3)));
            return;
        }

        switch (npcKey) {
            case "organist" -> {
                PipeOrganMusicManager.OrganInstance inst = resolveNearestOrgan(sp, speakerId);
                if (inst == null || "no_organ".equals(nodeId)) {
                    body = "「管风琴风箱似乎还没接通……请用 /twelvetrials build_organ 或前往大圣殿后殿。」";
                    opts.add(new OptionEntry("close", "我这就去看看。", 3));
                } else if ("organ_list".equals(nodeId)) {
                    body = "「挑一首你想听的乐章吧——这架单区块管风琴自带 3D 立体声分轨与彩色音符共鸣，即使你远行也不会断掉。」";
                    for (CathedralScores.Song song : CathedralScores.ALL_SONGS) {
                        String tag = song.preferPiano() ? " [推荐钢琴]" : " [管风琴]";
                        String cur = song.id().equals(inst.songId) ? " ★" : "";
                        opts.add(new OptionEntry("organ_play:" + song.id(),
                                "《" + song.title() + "》· " + song.composer() + tag + cur,
                                song.id().equals(inst.songId) ? 1 : 0));
                    }
                    opts.add(new OptionEntry("root", "返回点歌台菜单", 2));
                } else {
                    CathedralScores.Song cur = CathedralScores.byId(inst.songId);
                    String playState = inst.playing ? "正在演奏" : "已暂停";
                    body = "「欢迎来到圣殿音乐席！当前状态：" + playState
                            + "\n曲目：《" + cur.title() + "》（" + cur.composer() + "）"
                            + "\n音色：" + inst.mode.label + "  ｜  模式：" + inst.loopMode.label
                            + "\n" + cur.description() + "」";
                    opts.add(new OptionEntry("organ_list", "点播曲目（巴赫 G小调小赋格 / 托卡塔 / 月光 / 卡农 / 晨曦）", 1));
                    opts.add(new OptionEntry("organ_toggle_mode", "切换音色：" + inst.mode.label + " ⇄ " + inst.mode.next().label, 2));
                    opts.add(new OptionEntry("organ_toggle_loop", "切换循环：" + inst.loopMode.label + " ⇄ " + inst.loopMode.next().label, 2));
                    opts.add(new OptionEntry("organ_toggle_play", inst.playing ? "暂停演奏" : "继续演奏", 0));
                    opts.add(new OptionEntry("close", "静静聆听", 3));
                }
            }
            case "hode" -> {
                QuestSnapshot snap = CrazyBirdStoryEvents.buildSnapshot(sp);
                boolean helped = snap.hasAct2Flag(QuestSnapshot.ACT2_HELPED_HODE);
                boolean scoutsDead = Act2StoryManager.countAliveTagged(sp.serverLevel(), Act2StoryManager.TAG_SCOUT) == 0;
                if ("hode_mail_given".equals(nodeId)) {
                    body = "（霍德把蓝色蜡封的信鸽卷轴和破皮纸包着的磨刀石塞进你手里）\n「差点忘了！赫拉圣城那位法师小姐和巴洛铁匠托我顺路带给你的！南边坡道刚冲过来几个绿光怪人，小心点！」";
                    if (!helped) {
                        opts.add(new OptionEntry("hode_give_bread", "分一块面包给霍德包扎充饥", 2));
                    }
                    opts.add(new OptionEntry("hode_bird_rumor", "顺口问问附近有没有别的异动？", 0));
                    opts.add(new OptionEntry("close", "我这就去清掉那些斥候。", 3));
                } else if ("hode_flank_tip".equals(nodeId)) {
                    body = "「哎哟，你真是个好人！这秘密我本来不想讲的——灾厄王军营东面有条以前运粮用的小路，穿过木栅缺口能直接摸到 §a(54, 65, 306)§f 侧翼，少挨好多暗箭！」";
                    opts.add(new OptionEntry("hode_bird_rumor", "对了，刚才听你提东边有个村子？", 0));
                    opts.add(new OptionEntry("close", "谢了，霍德！照看好你的盐袋。", 3));
                } else if ("hode_no_bread".equals(nodeId)) {
                    body = "「呃……你兜里好像也没带多余面包。没事儿，要是能帮我把南坡那几个斥候赶跑，我也把小路告诉你！」";
                    opts.add(new OptionEntry("close", "我先去处理斥候。", 3));
                } else if ("hode_scouts_left".equals(nodeId)) {
                    body = "「南边坡道还有几个绿眼怪人晃悠呢！帮我赶跑他们，咱再细聊！」";
                    opts.add(new OptionEntry("close", "这就去。", 3));
                } else if ("hode_bird_rumor".equals(nodeId)) {
                    body = "「嘿，你往东边山脚走，有个叫『翠羽村』的地方 (92, 65, 192)，最近闹疯鸟复仇——往老农汤锅里拉屎、撞散鸡圈，鸡飞狗跳的！要是嫌赶路太闷，倒可以去瞧瞧热闹。」";
                    if (st == 22) {
                        opts.add(new OptionEntry("act2_choose_bird", "先去东边翠羽村看看（可选支线）", 2));
                    }
                    opts.add(new OptionEntry("close", "记下了，多谢。", 3));
                } else if (st == 20) {
                    body = "「大爷，别踩我盐袋！这车翻了，全家冬天就得吃土……你要问那些绿光怪人？刚往南坡去了！对了，我还替圣城里的塞勒涅和巴洛给你带了两样东西。」";
                    opts.add(new OptionEntry("hode_take_mail", "接过「塞勒涅的密信」与「巴洛的淬火砥石」", 1));
                    opts.add(new OptionEntry("close", "我先看看四周。", 3));
                } else {
                    body = "「盐袋总算保住了大半……南边那伙黑曜旗帜的人凶得很，大爷千万当心！巴洛的磨刀石拿右键使，剑刃马上锃亮。」";
                    if (!helped) {
                        opts.add(new OptionEntry("hode_give_bread", "分一块面包给霍德", 2));
                        if (st >= 21 && scoutsDead) {
                            opts.add(new OptionEntry("hode_cleared_scouts", "斥候已经清理干净了", 2));
                        }
                    }
                    opts.add(new OptionEntry("hode_bird_rumor", "打听东边翠羽村的怪鸟传闻", 0));
                    opts.add(new OptionEntry("close", "保重。", 3));
                }
            }
            case "dragon_girl" -> {
                QuestSnapshot snap = CrazyBirdStoryEvents.buildSnapshot(sp);
                boolean corrupted = snap.corruptionCount() >= 1;
                if (st == 5) {
                    Entity ent = sp.serverLevel().getEntity(speakerId);
                    boolean atHome = ent != null && ent.blockPosition().distSqr(new BlockPos(-35, 75, 17)) < 100.0D;
                    if (atHome) {
                        body = "他仍紧闭双眼、呼吸急促，眉心残留着诡异的暗灰气息。必须尽快请曙光医馆的梅琳达来看看！";
                        opts.add(new OptionEntry("to_doctor", "先去请村医梅琳达诊断（推进至第二幕）", 1));
                    } else {
                        body = "焦黑的陨坑里，银甲龙人守望者勉强掀开半阖的竖瞳，声音微弱得几乎被风吹散：\n「……别去……宫殿……他……追来了……」";
                        opts.add(new OptionEntry("carry_home", "坚持住！我这就背你回村里", 1));
                    }
                    opts.add(new OptionEntry("close", "先观察一下四周", 3));
                } else if (st >= 6 && st <= 11) {
                    body = "「……好冷……宫殿……」\n他仍在昏睡中发着低烧。请按 [J] 查看冒险日志，尽快带回治愈水晶。";
                    opts.add(new OptionEntry("close", "轻手轻脚退出房间", 3));
                } else if (st == 12) {
                    if ("awake".equals(nodeId)) {
                        body = "微光散去，龙人守望者缓缓撑起身子，竖瞳重新燃起清亮锋芒：\n「是你救了我……灾厄之王不知从何获得了暴涨的力量，毁灭了整座圣殿。我听见外面响起了号角——我们去南凯旋门迎击他！」";
                        opts.add(new OptionEntry("go_south_gate", "走，我们并肩去南凯旋门迎敌！", 1));
                    } else {
                        body = "治愈水晶在你掌心轻轻震颤，似乎感应到了他体内盘踞的黑色侵蚀力量。";
                        opts.add(new OptionEntry("use_crystal", "取出「治愈水晶」，驱散他体内的侵蚀", 1));
                        opts.add(new OptionEntry("close", "稍等片刻", 3));
                    }
                } else if (st == 13) {
                    body = "「别分神！先击退南门这几个灾厄代行者，我会替你护住侧翼！」";
                    opts.add(new OptionEntry("close", "继续战斗！", 3));
                } else if (st == 14) {
                    if ("shard_resonates".equals(nodeId)) {
                        body = "你从行囊掏出北坡洞穴里捡到的「异常侵蚀晶石碎片」——刹那间，碎片竟与村口残留的暗影气息发出低鸣共振！\n守望者脸色骤变：「果然……他的力量不是凭空来的，背后另有推手！」";
                        opts.add(new OptionEntry("finish_prologue", "为了父母和真相——我们一起踏上旅途！", 1));
                    } else {
                        body = "黎明照亮残破的南凯旋门。守望者凝望着灾厄之王退去的方向，沉声道：\n「他为何能突然拥有毁灭宫殿的力量？……我也毫无头绪。」";
                        opts.add(new OptionEntry("show_shard", "掏出洞穴里捡到的异常侵蚀晶石碎片", 1));
                        opts.add(new OptionEntry("close", "再静静站一会儿", 3));
                    }
                } else if ("act2_campfire_night".equals(nodeId)
                        || (st == 21 && "root".equals(nodeId) && Act2StoryManager.countAliveTagged(sp.serverLevel(), Act2StoryManager.TAG_SCOUT) == 0)) {
                    body = "「你那招劈砍的发力习惯……是跟着铁匠铺抡锤学的吧？」\n（略微停顿）「难看。破绽也大。但很沉。」\n（望向远处翡翠烟柱，压低声音）「瓦伦——那个戴黑曜王冠的灾厄之王——就在山后。可你现在冲上去，连他身边的王旗护卫都砍不开，不过是去陪你父母。」";
                    opts.add(new OptionEntry("campfire_reply1", "“那你说怎么办？让我在这里干等？”", 1));
                    opts.add(new OptionEntry("campfire_reply2", "“你早就认识他，对吗？刚才你看他旗帜时的眼神不对。”", 0));
                    opts.add(new OptionEntry("campfire_reply3", "（把塞勒涅的密信递给守望者，一言不发）", 0));
                } else if ("campfire_reply1".equals(nodeId)) {
                    body = "「不是干等。去圣阳裂谷，斩落第一道试炼的涅墨亚狮王。你连一头古兽的金皮都撬不开，就别谈向旧神之力讨债。」";
                    opts.add(new OptionEntry("campfire_to_22", "我明白了——先休整片刻再定去向", 1));
                } else if ("campfire_reply2".equals(nodeId)) {
                    body = "（翼羽微微收紧，沉默片刻）\n「……先把眼前这一仗打赢。活着回来，你想问什么，我都告诉你。」";
                    opts.add(new OptionEntry("campfire_to_22", "好。那接下来怎么走？", 1));
                } else if ("campfire_reply3".equals(nodeId)) {
                    body = "（扫过蓝色蜡封，目光沉了下去）\n「星辉法师说得没错……这股紫晶的催蚀气息，和我记忆里那场火一模一样。跟我走，先去圣阳裂谷。」";
                    opts.add(new OptionEntry("campfire_to_22", "好。整备完就出发", 1));
                } else if ("act2_fork".equals(nodeId) || (st == 22 && "root".equals(nodeId))) {
                    body = "篝火噼啪作响。西南是涅墨亚圣阳裂谷；东边山脚则是霍德提到的翠羽村。\n「……别急着拔剑，我不想再亲手埋葬第二个试炼者。」";
                    opts.add(new OptionEntry("act2_go_canyon", "直奔西南方的涅墨亚圣阳裂谷，直面第一试炼！", 1));
                    opts.add(new OptionEntry("act2_choose_bird", "先绕道东边翠羽村看看‘怪鸟复仇’（可选支线）", 2));
                    opts.add(new OptionEntry("close", "我先整理一下装备和信件", 3));
                } else if ((st == 23 || st == 24) && "root".equals(nodeId)) {
                    body = "「……为一只死去的鸟发疯，听着很可笑？可你看村民的眼神，也未必全是无辜。」\n（随时也可直接前往圣阳裂谷继续主线。）";
                    opts.add(new OptionEntry("act2_go_canyon", "直接动身前往涅墨亚圣阳裂谷", 1));
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "再在这里查探一会儿", 3));
                } else if (st == 25 && "root".equals(nodeId)) {
                    body = "「停下。别碰那些发紫的碎块……圣阳裂谷的涅墨亚狮王就在前面环形斗兽场 (-92, 65, 276)。记住：金皮刀枪不入，引它撞碎石柱、或趁咆哮时打断口腔，晕眩后空手锁喉！」";
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "明白。", 3));
                } else if (st == 26 && "root".equals(nodeId)) {
                    body = "「稳住呼吸！诱它撞裂隙石柱、盾反飞扑，或者咆哮时直击口腔——眩晕时立刻空手右键锁喉！」";
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "继续迎战！", 3));
                } else if (st == 27 && "root".equals(nodeId)) {
                    body = "狮王胸口浮出的紫晶正在跳动。你的决定，将塑造你走上的第一条道路。";
                    opts.add(new OptionEntry("open_pending_fate", "处置涅墨亚狮王的黄金魂核", 1));
                    opts.add(new OptionEntry("close", "稍等片刻", 3));
                } else if (st == 28 && "root".equals(nodeId)) {
                    body = corrupted
                            ? "（他瞥了你掌心残留的紫烟一眼，语气骤冷）「……去斗兽场西南的暗石祭坛 (-114, 65, 294) 查探吧。」"
                            : "「你守住了心神。斗兽场西南有座暗石祭坛 (-114, 65, 294)，去比对一下狮王体内脱落的晶石刻纹吧。」";
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "这就去。", 3));
                } else if ("act2_confront".equals(nodeId) || (st == 29 && "root".equals(nodeId))) {
                    body = "「……是的。这枚徽记，是我亲手别在瓦伦披风上的。」\n「当年他和你一样，家乡遭了灾，拿着一把卷刃的铁剑来求我指引。我告诉他，只要通过试炼就能拯救更多人。」\n（下颌微张，气音发哑）「但我没告诉他，试炼残骸里藏着令人上瘾的饥渴。为了赢下下一战，他吞了一只，又吞了一只……直到他反过来烧了我的宫殿，笑着说这才是守护。」";
                    opts.add(new OptionEntry("confront_reply1", "“所以你在赫拉圣城倒地时，说‘别去宫殿’，是怕我变成下一个他？”", 1));
                    opts.add(new OptionEntry("confront_reply2", "“他变成怪物是他自己的选择，我不会重蹈覆辙。”", 0));
                    opts.add(new OptionEntry("confront_opt3", "（冷冷盯着他，捡起徽记收进怀里，转身走向断翼军营）", 2));
                } else if ("confront_reply1".equals(nodeId)) {
                    body = "（缓缓点头）「……是。我把你卷进来了，这是我的罪。如果你现在要走，我不拦你。」";
                    opts.add(new OptionEntry("confront_to_30", "不会走。该去断翼军营清算这笔账了", 1));
                } else if ("confront_reply2".equals(nodeId)) {
                    body = !corrupted
                            ? "「……但愿如此。若你守得住这把剑的干净，我这一回绝不退后半步。」"
                            : "「……希望如此。但你自己闻一闻，刚刚你手里那股紫烟，是不是还没散干净？」";
                    opts.add(new OptionEntry("confront_to_30", "走吧，去断翼军营", 1));
                } else if ((st >= 30 && st <= 32) && "root".equals(nodeId)) {
                    String extra = snap.hasAct2Flag(QuestSnapshot.ACT2_HELPED_HODE)
                            ? "\n记得霍德提过的东侧运粮小路 (54, 65, 306)，可以绕开正门箭雨。"
                            : "";
                    body = (corrupted
                            ? "「……先拆散他身边的王旗护卫，再打断斩首号令。」"
                            : "「王旗护卫在场时瓦伦几乎刀枪不入——先清外围，再近战打断他的斩首号令。我护着你。」") + extra;
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "上吧。", 3));
                } else if (st == 33 && "root".equals(nodeId)) {
                    body = "瓦伦的黑曜王冠滚落在石阶前。做出你的最终抉择吧。";
                    opts.add(new OptionEntry("open_pending_fate", "处置灾厄之王瓦伦的残骸", 1));
                    opts.add(new OptionEntry("close", "稍等片刻", 3));
                } else if (st == 34 && "root".equals(nodeId)) {
                    body = "「……去开启圣殿高台后方的遗物石匣 (28, 68, 338) 吧。他临终说‘地下和海上还有两个醒了’——我们必须查清源头。」";
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "这就去。", 3));
                } else if (st >= 35 && "root".equals(nodeId)) {
                    body = "「第三大幕的试炼航路已经展开：幽冥骨皇、雷鳞守卫者、深渊监守者，还有高地河谷的牛粪山传闻。按你自己的节奏去准备吧，我一直在你身侧。」";
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "保重。", 3));
                } else if (st == 15 && "root".equals(nodeId)) {
                    body = "「十二试炼之路漫长而凶险，南门外的灰烬驿道已经能看见灾厄先锋的火光了。准备好了吗？」";
                    opts.add(new OptionEntry("start_act2", "启程踏入第二大幕《焦土与金鬃》！", 1));
                    addFollowOption(sp, speakerId, opts);
                    opts.add(new OptionEntry("close", "再整备一会儿。", 3));
                } else if ("follow_on".equals(nodeId)) {
                    body = "「放心吧，我的剑与羽翼永远护在你身侧！发现敌对魔物我会自动迎击。」";
                    opts.add(new OptionEntry("close", "好，我们走！", 3));
                } else if ("follow_off".equals(nodeId)) {
                    body = "「明白，我就在这里休整守候。需要我并肩作战时随时来叫我。」";
                    opts.add(new OptionEntry("close", "你先歇着。", 3));
                } else {
                    Entity ent = sp.serverLevel().getEntity(speakerId);
                    boolean following = !(ent instanceof TrialSentinelEntity d) || d.isFollowAlly();
                    body = following
                            ? "「十二试炼之路漫长而凶险，我会一直跟随在你身边、与你并肩作战。」"
                            : "「我正在此处休整待命。准备好继续出发时，随时告诉我。」";
                    opts.add(new OptionEntry("toggle_follow",
                            following ? "你先在这里休整驻守" : "请继续与我并肩作战！", 2));
                    opts.add(new OptionEntry("close", "保重。", 3));
                }
            }
            case "bs_customer" -> {
                if ("ask_anvil".equals(nodeId)) {
                    body = "去旁边巴洛的铁匠补给箱（-59, 75, 18）拿受损铁剑和铁锭，在铁砧上敲打修好就行。巴洛已经提前给你准备好了锻造经验！";
                    opts.add(new OptionEntry("deliver_sword", "剑已经修好了，请过目！", 1));
                    opts.add(new OptionEntry("close", "我这就去修。", 3));
                } else if (st == 1) {
                    body = "啧，这把老伙计的刃口卷得不成样子了！听巴洛说你今天在店里帮工，能替我重新锻利索吗？";
                    opts.add(new OptionEntry("ask_anvil", "修剑的工具和材料在哪儿？", 0));
                    opts.add(new OptionEntry("deliver_sword", "剑已经修好了，请过目！", 1));
                    opts.add(new OptionEntry("close", "我这就去准备。", 3));
                } else {
                    body = "多亏你的手艺，这把剑现在削铁如泥！以后行走四方，可别怠慢了自己的兵刃。";
                    opts.add(new OptionEntry("close", "多谢夸奖。", 3));
                }
            }
            case "blacksmith" -> {
                if ("sword_done".equals(nodeId)) {
                    body = "哈哈，好手艺！艾瑞克刚才一直夸你稳当呢。这把新打的铁剑归你了——出门前记得回家跟你爹娘打声招呼，早点回来吃饭。";
                    opts.add(new OptionEntry("close", "谢谢巴洛叔，我这就回家！", 3));
                } else if ("ask_anvil".equals(nodeId)) {
                    body = "补给箱就在旁边（-59, 75, 18），里面放着艾瑞克的受损铁剑、铁锭和几块干粮。修完直接交给我或艾瑞克都行！";
                    opts.add(new OptionEntry("deliver_sword", "剑已经修好了，请看！", 1));
                    opts.add(new OptionEntry("close", "我去箱子那儿拿。", 3));
                } else if (st == 1) {
                    body = "小子，来得正好！客人艾瑞克嫌剑钝了，我先塞给你 5 级锻造经验，练练手吧。";
                    opts.add(new OptionEntry("ask_anvil", "材料放在哪儿？", 0));
                    opts.add(new OptionEntry("deliver_sword", "剑已经修好了，请过目！", 1));
                    addVillageQuestOption(sp, opts, "blacksmith_ore");
                    opts.add(new OptionEntry("close", "我先忙活。", 3));
                } else {
                    body = "铿——！看准点，火花溅到眼睛我可不管！这镇子看着和平，城外深山里的妖魔却一年比一年躁动。";
                    addVillageQuestOption(sp, opts, "blacksmith_ore");
                    opts.add(new OptionEntry("close", "不打扰您锻造了。", 3));
                }
            }
            case "father" -> {
                if ("chat_work".equals(nodeId)) {
                    body = "哈，巴洛夸你稳当，我就放心了。对了，南谷养猪的老周刚托人带话，说猪圈里几头宝贝生病了，正急着找你帮忙呢。";
                    opts.add(new OptionEntry("farewell_done", "爹，我这就出门去老周那儿！（领走温热干粮）", 1));
                    opts.add(new OptionEntry("close", "我再陪你们坐会儿。", 3));
                } else if (st == 2) {
                    body = "在铁匠铺干完活啦？你这孩子，总算像个大人模样了。今天累不累？";
                    opts.add(new OptionEntry("chat_work", "挺顺利的，巴洛叔还送了我一把新剑！", 0));
                    opts.add(new OptionEntry("farewell_done", "我得去老周养猪场帮忙了", 1));
                    opts.add(new OptionEntry("close", "晚点再聊。", 3));
                } else {
                    body = "不管走到哪儿，天黑前记得回家吃饭啊。";
                    opts.add(new OptionEntry("close", "嗯，知道了。", 3));
                }
            }
            case "mother" -> {
                if ("gave_ration".equals(nodeId)) {
                    body = "趁热把这两块干粮揣进兜里。不管外面风多大，家里永远有热饭等你……早点回来吃饭啊。";
                    opts.add(new OptionEntry("close", "谢谢娘，我一定早点回来！", 3));
                } else if (st == 2) {
                    body = "回来啦？快过来让我瞧瞧——脸上还沾着煤灰呢。听说你要帮老周出门跑一趟？";
                    opts.add(new OptionEntry("farewell_done", "嗯，这就动身了（收下温热的干粮）", 1));
                    opts.add(new OptionEntry("close", "我再歇一小会儿。", 3));
                } else {
                    body = "出门别硬撑，饿了就吃点东西。";
                    opts.add(new OptionEntry("close", "放心吧娘。", 3));
                }
            }
            case "pig_farmer" -> {
                if ("herb_accepted".equals(nodeId)) {
                    body = "太好了！这两块熟猪肉你先拿着防身。出南门往西走就能看见野湖（-46, 65, 146），清完湖边的怪物把蓝草药采回来！";
                    opts.add(new OptionEntry("close", "马上出发！", 3));
                } else if ("ask_danger".equals(nodeId)) {
                    body = "前几天去采药的樵夫说，野湖边不知怎么多了几只腐化行尸和骨弓手。你拿着巴洛给你的铁剑小心些，别硬拼！";
                    opts.add(new OptionEntry("accept_herb", "包在我身上，我这就去野湖采药！", 1));
                    opts.add(new OptionEntry("close", "我先准备一下。", 3));
                } else if (st == 3) {
                    body = "哎哟可算把你盼来了！猪圈里那几头宝贝病得水米不进，只有出南门往西野湖边的蓝色草药能治！";
                    opts.add(new OptionEntry("ask_danger", "野湖那边最近有危险吗？", 0));
                    opts.add(new OptionEntry("accept_herb", "包在我身上，我这就出发！", 1));
                    opts.add(new OptionEntry("close", "等我一会儿。", 3));
                } else {
                    body = "野湖就在南门外面往西（-46, 65, 146），路上千万留神僵尸和小白！";
                    opts.add(new OptionEntry("close", "明白。", 3));
                }
            }
            case "doctor" -> {
                if ("doctor_sent".equals(nodeId)) {
                    body = "北坡的「星辉法师塔」（-28, 75, -25）就在镇子北面。告诉塞勒涅，这位龙人守望者身上缠着古怪的侵蚀咒力，她一定有办法！";
                    opts.add(new OptionEntry("close", "谢了梅琳达，我这就赶去！", 3));
                } else if ("ask_cure".equals(nodeId)) {
                    body = "我试遍了金疮药与安神草，全被那层暗灰色的气息弹开了……这不是凡间伤口，唯有大法师塞勒涅掌握着炼制「治愈水晶」的秘法。";
                    opts.add(new OptionEntry("go_mage", "我这就去星辉法师塔求助塞勒涅！", 1));
                    opts.add(new OptionEntry("close", "我记下了。", 3));
                } else if (st == 6) {
                    body = "你从林子里背回来的那位龙人……伤势太古怪了！他的伤口里掺杂着某种从未见过的黑色侵蚀力量。";
                    opts.add(new OptionEntry("ask_cure", "普通的草药真的没办法吗？", 0));
                    opts.add(new OptionEntry("go_mage", "那该去找谁求救？", 1));
                    opts.add(new OptionEntry("close", "我再想想。", 3));
                } else {
                    body = "一定要快去快回，守望者的体温越来越低了……";
                    opts.add(new OptionEntry("close", "嗯！", 3));
                }
            }
            case "alchemist" -> {
                if ("cave_accepted".equals(nodeId)) {
                    body = "北坡「侵蚀洞穴」入口就在（-32, 75, -47）。带好火把和盾牌——要是看见不正常的晶石，务必仔细查探！";
                    opts.add(new OptionEntry("close", "交给我吧。", 3));
                } else if ("ask_cave".equals(nodeId)) {
                    body = "那座洞穴在法师塔北边的山崖下，原本只是废弃矿洞。但最近里面涌出了许多狂躁畸变的怪物，连我都不敢轻易靠近……";
                    opts.add(new OptionEntry("accept_cave", "我去洞穴收集晶髓材料！", 1));
                    opts.add(new OptionEntry("close", "我先整备一下装备。", 3));
                } else if ("crystal_clue".equals(nodeId)) {
                    body = "（塞勒涅接过不断渗出黑雾的晶石碎片，脸色微变）……这不是天然矿脉！这里的魔物是被某种外来能量强行催熟、侵蚀的。\n我立刻替你凝结「治愈水晶」——等等！你听见南边传来的号角声了吗？！";
                    opts.add(new OptionEntry("trigger_raid", "糟了！我必须立刻拿着水晶赶回村口！", 1));
                } else if (st == 7) {
                    body = "嘘……这锅星辉试剂正到凝晶的火候。你是为了那位重伤的龙人守望者而来吧？普通的草药救不了他。";
                    opts.add(new OptionEntry("ask_cave", "炼制「治愈水晶」需要什么材料？", 0));
                    opts.add(new OptionEntry("accept_cave", "直接告诉我洞穴位置，我这就去！", 1));
                    opts.add(new OptionEntry("close", "稍后我再来。", 3));
                } else if (st == 8) {
                    body = "北坡侵蚀洞穴入口在（-32, 75, -47），找到最深处的发光晶石祭坛（-32, 72, -63）采集线索与晶髓！";
                    opts.add(new OptionEntry("close", "明白。", 3));
                } else if (st == 9) {
                    body = "你终于平安回来了！快把洞穴里找到的东西给我看看。";
                    opts.add(new OptionEntry("crystal_clue", "递上「异常侵蚀晶石碎片」与暗影晶髓", 1));
                    opts.add(new OptionEntry("close", "再等我一下。", 3));
                } else if (st >= 10 && st <= 12) {
                    body = "快回曙光广场看看！千万小心灾厄之王和他的守卫，实在不行就贴着西侧小巷（X=-45）潜行摸回你家后门！";
                    opts.add(new OptionEntry("close", "我这就回去！", 3));
                } else {
                    body = "那块异常侵蚀晶石背后一定隐藏着更大的阴谋……务必小心保管。";
                    opts.add(new OptionEntry("close", "谢了，塞勒涅。", 3));
                }
            }
            case "carpenter" -> {
                body = "哈，别踩着我刚刨好的橡木龙骨！城里风车、水车和北坡圣廊都要赶在庆典前修缮，忙得脚不沾地呢。";
                addVillageQuestOption(sp, opts, "carpenter_wood");
                opts.add(new OptionEntry("close", "您忙，我先逛逛。", 3));
            }
            case "elder_farmer" -> {
                body = "瞧瞧这三层石砌梯田，都是咱镇子祖祖辈辈攒下的命根子。可最近山谷里的庄稼总被怪鸟和野兔糟蹋，磨坊那头又催着交新麦……";
                addVillageQuestOption(sp, opts, "farmer_wheat");
                opts.add(new OptionEntry("close", "保重身体，老丈。", 3));
            }
            case "temple_acolyte" -> {
                if ("gave_journal".equals(nodeId)) {
                    body = "已为你补发了一本《十二试炼 · 冒险日志》。随时按 [J] 键即可翻阅你的主线与委托记录。";
                    opts.add(new OptionEntry("close", "谢谢你，艾琳。", 3));
                } else {
                    body = "欢迎来到「赫拉圣城 · 曙光试炼镇」，旅人。圣殿高台之上，圣裔守望者正守望着十二试炼的古老盟约。";
                    opts.add(new OptionEntry("give_journal", "请再给我一本《十二试炼 · 冒险日志》", 2));
                    opts.add(new OptionEntry("close", "告辞。", 3));
                }
            }
            case "farmwife" -> {
                body = "哎哟，风尘仆仆的，快歇歇脚！等新磨的面粉送过来，我就给你烤热乎乎的蜂蜜麦包。";
                opts.add(new OptionEntry("close", "多谢玛莎婶。", 3));
            }
            case "tavern_keeper" -> {
                body = "欢迎光临「金杯龙翼」酒馆！镇上大大小小的传闻、雇佣兵的悬赏、还有商队从北境带回来的秘闻，全都要先经过我这方橡木吧台。";
                opts.add(new OptionEntry("close", "改天再来喝一杯。", 3));
            }
            case "bard" -> {
                body = "♪ 曜白银翼掠过晨曦，十二盏灯塔等待归人……旅人，每一尊古老巨兽千年前都曾是试图拯救圣城的英雄。击败它们时，请慎重倾听内心。";
                opts.add(new OptionEntry("close", "好动听的歌谣。", 3));
            }
            case "scholar" -> {
                body = "西侧山巅的「十二试炼圣廊」共有十二座空白基座。每当你取回一件试炼信物，不妨带回来给我记录。";
                opts.add(new OptionEntry("close", "我记下了。", 3));
            }
            case "guard_captain" -> {
                body = "这座下沉式砂石演武场专供试炼候选者磨练身手。等你在巴洛那儿把兵器备齐，就来找我切磋吧！";
                opts.add(new OptionEntry("close", "明白，团长。", 3));
            }
            case "gate_guard" -> {
                body = "过前面那座石拱桥，沿着白石大道一路向北就是集市广场和圣殿高台。最近夜里桥外林子总有古怪声响，天黑前记得回城！";
                opts.add(new OptionEntry("close", "多谢提醒。", 3));
            }
            case "miller" -> {
                body = "只要星光溪不断流，全镇就有新鲜面粉！上游水闸偶尔会被枯木卡住，以后可能还要麻烦你顺路照看。";
                opts.add(new OptionEntry("close", "一定。", 3));
            }
            case "fisherman" -> {
                body = "顺着星光溪往东南入海口走，雷雨夜能看见海面闪着青白色的电光——老辈人都说那是「雷鳞守卫者」在深海神庙巡游！";
                opts.add(new OptionEntry("close", "我会留意的。", 3));
            }
            case "merchant" -> {
                body = "中层广场的四座商摊全归晨曦商会统筹。无论是想把战利品变现还是打听商队情报，都可以来找我！";
                opts.add(new OptionEntry("close", "回头再来光顾。", 3));
            }
            default -> {
                body = "愿曙光照耀你的旅途，旅人。";
                opts.add(new OptionEntry("close", "再会。", 3));
            }
        }

        send(sp, speakerId, npcKey, speakerName, title, nodeId, body, opts);
    }

    private static PipeOrganMusicManager.OrganInstance resolveNearestOrgan(ServerPlayer sp, int speakerId) {
        Entity npc = sp.serverLevel().getEntity(speakerId);
        BlockPos ref = npc != null ? npc.blockPosition() : sp.blockPosition();
        PipeOrganMusicManager.OrganInstance inst = PipeOrganMusicManager.findNearestOrgan(sp.serverLevel(), ref, 24.0);
        if (inst == null) {
            inst = PipeOrganMusicManager.findNearestOrgan(sp.serverLevel(), sp.blockPosition(), 64.0);
        }
        return inst;
    }

    private static void addFollowOption(ServerPlayer sp, int speakerId, List<OptionEntry> opts) {
        Entity ent = sp.serverLevel().getEntity(speakerId);
        if (ent instanceof TrialSentinelEntity d && !d.isDowned()) {
            boolean following = d.isFollowAlly();
            opts.add(new OptionEntry("toggle_follow",
                    following ? "你先在这里休整驻守" : "请继续与我并肩作战！", 2));
        }
    }

    private static int findBreadSlotForHode(ServerPlayer sp) {
        int rationFallback = -1;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack st = sp.getInventory().getItem(i);
            if (st.is(Items.BREAD)) {
                if (!Act2StoryManager.isParentsRation(st)) {
                    return i;
                }
                if (rationFallback < 0) {
                    rationFallback = i;
                }
            }
        }
        return rationFallback;
    }

    private static void addVillageQuestOption(ServerPlayer sp, List<OptionEntry> opts, String id) {
        VillageQuests vq = VillageQuests.byId(id);
        if (vq == null) return;
        CompoundTag data = sp.getPersistentData();
        int mask = 1 << vq.bit;
        if ((data.getInt(CrazyBirdStoryEvents.NBT_VILLAGE_COMPLETED_MASK) & mask) != 0) {
            return;
        }
        boolean accepted = (data.getInt(CrazyBirdStoryEvents.NBT_VILLAGE_ACCEPTED_MASK) & mask) != 0;
        String label = accepted
                ? "【委托】交付 / 查看进度：" + vq.title
                : "【委托】接取：" + vq.title;
        opts.add(new OptionEntry("vq:" + id, label, 2));
    }

    private static void send(ServerPlayer sp, int speakerId, String npcKey, String name, String title,
                             String nodeId, String body, List<OptionEntry> opts) {
        ModNetwork.sendOpenDialogue(sp, new OpenDialoguePacket(speakerId, npcKey, name, title, nodeId, body, opts));
    }

    private static String resolveSpeakerName(ServerPlayer sp, int speakerId, String npcKey) {
        Entity e = sp.serverLevel().getEntity(speakerId);
        if (e != null) {
            String cname = StorySceneDirector.getCustomNpcName(e);
            if (!cname.isEmpty()) return cname;
        }
        for (var entry : NAME_TO_KEY.entrySet()) {
            if (entry.getValue().equals(npcKey)) return entry.getKey();
        }
        return "守望者";
    }

    private static int readStoryStage(ServerPlayer sp) {
        MinecraftServer srv = sp.getServer();
        if (srv == null) return 0;
        Scoreboard sb = srv.getScoreboard();
        Objective obj = sb.getObjective("tt_stage");
        if (obj == null || !sb.hasPlayerScore("#stage", obj)) return 0;
        return sb.getOrCreatePlayerScore("#stage", obj).getScore();
    }

    private static int readStoryBusy(ServerPlayer sp) {
        MinecraftServer srv = sp.getServer();
        if (srv == null) return 0;
        Scoreboard sb = srv.getScoreboard();
        Objective obj = sb.getObjective("tt_busy");
        if (obj == null || !sb.hasPlayerScore("#busy", obj)) return 0;
        return sb.getOrCreatePlayerScore("#busy", obj).getScore();
    }

    private static void runFunction(ServerPlayer sp, String fnName) {
        MinecraftServer srv = sp.getServer();
        if (srv == null) return;
        srv.getCommands().performPrefixedCommand(
                srv.createCommandSourceStack().withSuppressedOutput(),
                "function " + fnName
        );
    }
}
