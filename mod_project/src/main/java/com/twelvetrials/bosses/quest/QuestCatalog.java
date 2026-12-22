package com.twelvetrials.bosses.quest;

import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * 十二试炼全量 RPG 任务目录：将任务快照组装为「主线 / 支线 / 试炼悬赏」视图数据。
 */
public final class QuestCatalog {

    private QuestCatalog() {}

    public record ObjectiveLine(String text, boolean done, boolean active) {}

    public record ChronicleEntry(String heading, String body) {}

    public record QuestView(
            String id,
            QuestCategory category,
            QuestStatus status,
            String title,
            String giver,
            String location,
            String recommendedGear,
            String shortProgress,
            ItemStack icon,
            List<ObjectiveLine> objectives,
            List<ChronicleEntry> chronicles,
            List<ItemStack> rewards,
            boolean hasBranchingEnding,
            int activeEnding,
            boolean ending1Unlocked,
            boolean ending2Unlocked
    ) {
        public ObjectiveLine getPrimaryActiveObjective() {
            for (ObjectiveLine line : objectives) {
                if (line.active()) return line;
            }
            for (ObjectiveLine line : objectives) {
                if (!line.done()) return line;
            }
            return objectives.isEmpty() ? null : objectives.get(objectives.size() - 1);
        }
    }

    public static List<QuestView> buildAll(QuestSnapshot s, int crazyBirdViewedEnding) {
        List<QuestView> list = new ArrayList<>();
        // 主线任务
        list.add(buildMainIllagerKing(s));
        list.add(buildMainNetherSovereign(s));
        list.add(buildMainThunderScale(s));
        list.add(buildMainAscension(s));
        // 支线任务
        list.add(buildSideCrazyBird(s, crazyBirdViewedEnding));
        // 试炼悬赏
        list.add(buildContractRelicVault(s));
        list.add(buildContractEggBuster(s));
        list.add(buildContractDualFate(s));
        return list;
    }

    public static QuestView findById(QuestSnapshot s, String id, int viewedEnding) {
        if (id == null || id.isEmpty()) return null;
        for (QuestView q : buildAll(s, viewedEnding)) {
            if (q.id().equals(id)) return q;
        }
        return null;
    }

    private static QuestView buildMainIllagerKing(QuestSnapshot s) {
        boolean done = s.killedIllagerKing() || s.hasRelic(QuestSnapshot.RELIC_WAR_GOD_BELT);
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("寻访龙娘与圣裔守望者，接受试炼指引", done, !done),
                new ObjectiveLine("击败「灾厄之王」并获赠「希波吕忒的战神腰带」", done, !done)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("序章 · 龙娘的呼唤",
                        "灾厄之王率领掠夺者侵袭圣裔之地，龙娘委托你挺身而出守护圣裔守望者。这是十二试炼的第一道门槛，也是你踏上英雄之路的起点。"),
                new ChronicleEntry(done ? "铭刻 · 战神腰带易主" : "备战 · 迎战王者",
                        done
                                ? "你在激烈的交锋中击退了灾厄之王，守住了圣裔的防线。「希波吕忒的战神腰带」见证了你的第一场荣耀胜利。"
                                : "灾厄之王身披重甲、统御群敌。准备好铁套或钻石套、盾牌与治疗补给，在龙娘的指引下直面这位强敌吧。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.WAR_GOD_BELT.get()),
                new ItemStack(Items.GOLDEN_APPLE, 2)
        );
        return new QuestView(
                "main_illager_king",
                QuestCategory.MAIN,
                status,
                "第一试炼：守护龙娘与灾厄之王",
                "龙娘",
                "主世界试炼之地",
                "铁套 / 钻石套",
                done ? "已达成" : "进行中",
                new ItemStack(ModItems.WAR_GOD_BELT.get()),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainNetherSovereign(QuestSnapshot s) {
        boolean done = s.killedNetherSovereign() || s.hasRelic(QuestSnapshot.RELIC_NETHER_STAR);
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("依龙娘开启的幽冥传送指引，踏入炽热维度", done, !done),
                new ObjectiveLine("净化被夺舍的「幽冥骨皇」并夺回「冥焰星骸」", done, !done)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("卷一 · 陨落的大贤者",
                        "曾有一位无畏的大贤者孤身前往幽冥净化游荡的幽魂，却在最终仪式中力竭陨落。失去主人的圣骸反被滔天怨魂夺舍，化作了统御亡者的「幽冥骨皇」。"),
                new ChronicleEntry(done ? "铭刻 · 圣骸安息" : "卷二 · 准备抗火之物",
                        done
                                ? "随着最后一道幽魂之焰熄灭，大贤者的圣骸终于重归宁静。你取回了散发寒光的「冥焰星骸」，龙娘为你的勇气深深颔首。"
                                : "幽冥骨皇栖身于烈焰与亡魂交织的疆域，善用巨型骸骨与护盾法术。强烈建议携带钻石装备与抗火药水再行挑战。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.NETHER_STAR_REMNANT.get())
        );
        return new QuestView(
                "main_nether_sovereign",
                QuestCategory.MAIN,
                status,
                "幽冥圣骸：净化大贤者",
                "龙娘",
                "幽冥维度 / 下界祭坛",
                "钻石套 + 抗火药水",
                done ? "已达成" : "待讨伐",
                new ItemStack(ModItems.NETHER_STAR_REMNANT.get()),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainThunderScale(QuestSnapshot s) {
        boolean done = s.killedThunderScale() || s.hasRelic(QuestSnapshot.RELIC_THUNDER_CORE);
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("航行至无尽深海的雷暴海域，潜入水下寻踪", done, !done),
                new ObjectiveLine("击溃「雷鳞守卫者」并取得「雷鳞风暴核」", done, !done)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("卷一 · 雷暴海渊",
                        "深海之下并非死寂——远古巨兽「雷鳞守卫者」盘踞在风暴眼中，周身鳞片蓄满狂雷。水下作战对呼吸与机动是极大的考验。"),
                new ChronicleEntry(done ? "铭刻 · 潮汐平息" : "卷二 · 水下备战",
                        done
                                ? "雷光散去，海面重归湛蓝。「雷鳞风暴核」在你掌心微微共鸣，十二试炼又向前迈出坚实一步。"
                                : "建议提前附魔水下呼吸、深海探索者并携带水肺药水，在深海迎击这位电光缭绕的霸主。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.THUNDER_SCALE_CORE.get())
        );
        return new QuestView(
                "main_thunder_scale",
                QuestCategory.MAIN,
                status,
                "深海雷鸣：雷鳞守卫者",
                "龙娘",
                "无尽深海雷暴区",
                "水下呼吸 + 附魔钻石套",
                done ? "已达成" : "待讨伐",
                new ItemStack(ModItems.THUNDER_SCALE_CORE.get()),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainAscension(QuestSnapshot s) {
        int count = s.relicCount();
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("收集现世试炼信物 (" + count + "/4)", count >= 4, count < 4),
                new ObjectiveLine("探寻远古城市遗迹中央传送门（传闻需两件监守者遗物开启，直面神话巨猪 — 待后续章节开放）", false, false),
                new ObjectiveLine("集齐十二试炼信物，迎战终焉西方巨龙并登临神座", false, count >= 4)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("神谕 · 赫拉克勒斯之途",
                        "十二道试炼横亘在凡人与神明之间。每击败一位试炼守护者，你便能铭刻一枚象征权柄的信物。当所有试炼尽数跨越，终焉之门将为你敞开。"),
                new ChronicleEntry("传闻 · 古城巨猪与西方巨龙",
                        "据古卷记载，远古城市遗迹中央沉睡着一座尘封的传送门，唯有以监守者的两件遗物方能唤醒，门后盘踞着神话中的狂暴巨猪。而在所有试炼的终点，一头遮天蔽日的西方巨龙正静待弑神者的到来。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.WAR_GOD_BELT.get()),
                new ItemStack(ModItems.NETHER_STAR_REMNANT.get()),
                new ItemStack(ModItems.THUNDER_SCALE_CORE.get()),
                new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get())
        );
        return new QuestView(
                "main_ascension",
                QuestCategory.MAIN,
                QuestStatus.ACTIVE,
                "终章之路：十二试炼与弑龙成神",
                "命运神谕",
                "远古城市 / 世界尽头",
                "全套神装",
                "信物 " + count + "/4",
                new ItemStack(ModItems.TRIAL_JOURNAL.get()),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildSideCrazyBird(QuestSnapshot s, int viewedEnding) {
        int st = s.birdStage();
        QuestStatus status;
        if (st <= 0) {
            status = QuestStatus.UNDISCOVERED;
        } else if (st >= 6) {
            status = QuestStatus.COMPLETED;
        } else {
            status = QuestStatus.ACTIVE;
        }

        int showEnding = viewedEnding > 0 ? viewedEnding : s.birdEnding();
        if (showEnding == 0) {
            if (s.ending1Unlocked()) showEnding = 1;
            else if (s.ending2Unlocked()) showEnding = 2;
        }

        List<ObjectiveLine> obj = new ArrayList<>();
        if (st == 0) {
            obj.add(new ObjectiveLine("前往翠羽村（或任意村庄），右键「焦急的老农 · 福伯」打听怪鸟捣乱异象", false, true));
            obj.add(new ObjectiveLine("顺藤摸瓜调查线索，揭开村庄与山林间隐藏的真相", false, false));
        } else {
            obj.add(new ObjectiveLine("听取福伯关于锅里排泄物、被毁庄稼与拆散鸡圈的投诉", st >= 1, false));

            if (st == 1) {
                boolean pot = s.inspectedPot();
                boolean li = s.talkedLi();
                boolean zhao = s.talkedZhao();
                boolean wang = s.talkedWang();
                boolean allDone = pot && li && zhao && wang;
                obj.add(new ObjectiveLine("调查福伯门前冒烟的炼药锅", pot, !pot));
                obj.add(new ObjectiveLine("询问麦田旁的农妇 · 李婶（听取麦田线索）", li, !li));
                obj.add(new ObjectiveLine("询问村口的木匠 · 赵叔（听取鸡圈与弹弓线索）", zhao, !zhao));
                obj.add(new ObjectiveLine("询问广场案板旁的村民 · 老王（听取烤鸟线索）", wang, !wang));
                obj.add(new ObjectiveLine("向农舍门前的老农 · 福伯回报调查结果", false, allDone));
            } else {
                obj.add(new ObjectiveLine("拼凑众村民证词，质问福伯后取得「沾血的飞羽」", st >= 2, false));
            }

            if (st >= 2) {
                obj.add(new ObjectiveLine(
                        st >= 3 ? "直面疯狂大鸟，听完它失去鸟妹的悲愤独白并展开激战" : "找一片空地，右键使用「沾血的飞羽」引出疯狂大鸟并击败它",
                        st >= 3, st == 2));
            }
            if (st >= 3) {
                obj.add(new ObjectiveLine(
                        st >= 4 ? "见证力竭倒地的疯狂大鸟回忆往昔、深深忏悔" : "将疯狂大鸟的生命值打至 1 点，触发濒死忏悔独白",
                        st >= 4, st == 3));
            }
            if (st >= 4) {
                obj.add(new ObjectiveLine(
                        st >= 6 ? "已在案板前做出你的命运抉择" : "案板前的命运抉择：攻击村民拯救大鸟，还是袖手旁观？",
                        st >= 6, st == 4 || st == 5));
            }
            if (st >= 6) {
                String endLine = showEnding == 1
                        ? "已铭刻【结局一】：挥剑救下大鸟，并肩击溃暴怒村民，获赠「回旋舞的遗羽」"
                        : "已铭刻【结局二】：袖手旁观，大鸟命丧案板，收下「村民的丰盛谢礼」";
                obj.add(new ObjectiveLine(endLine, true, false));
            }
        }

        List<ChronicleEntry> ch = new ArrayList<>();
        if (st == 0) {
            ch.add(new ChronicleEntry("引子 · 传闻中的疯鸟",
                    "听说翠羽村最近鸡飞狗跳，农人们叫苦连天——一只怪鸟频频往锅里丢排泄物、啄烂庄稼、拆散鸡圈。或许去找村里的老农福伯聊聊，能揭开这场荒诞闹剧背后的隐情。"));
        }
        if (st >= 1) {
            ch.add(new ChronicleEntry("壹 · 翠羽村的鸡飞狗跳",
                    "踏入村庄时，农人们正气急败坏地围着一口冒着白烟的炼药锅叫骂。锅里不知被什么怪鸟丢了一大坨排泄物，地里的庄稼被啄得七零八落，连鸡圈栅栏都被撞得散了架。村民恳请你帮他们找出罪魁祸首。"));
        }
        if (st >= 2) {
            ch.add(new ChronicleEntry("贰 · 拼凑的证词与沾血飞羽",
                    "走访完李婶、赵叔与老王，再查验过冒烟的炼药锅，碎片终于拼出了尴尬的真相：村里的年轻人拿着赵叔做的硬木弹弓上山打伤了一只鸟妹，老王还在广场案板上烤得满村飘香。面对铁证，心虚的福伯终于交出了压在锅底的那根「沾血的飞羽」。"));
        }
        if (st >= 3) {
            ch.add(new ChronicleEntry("叁 · 绝望的回旋舞",
                    "举起沾血的飞羽，疯狂大鸟携着漫天羽暴从天而降！面对你的质问，它嘶哑着吐露真相：它曾是山中无忧无虑的快乐小鸟，每日向钟情的鸟妹高歌、跳起独创的「轻灵回旋舞」；直到村民上山用弹弓打伤了鸟妹，带回村子当了晚饭。绝望与愤怒彻底吞噬了它。"));
        }
        if (st >= 4) {
            ch.add(new ChronicleEntry("肆 · 昔日山林记忆",
                    "激战过后，疯狂大鸟终于精疲力竭地垂下双翼。眼中的疯癫散去，它轻声回忆起曾经啄野果、喝露水、在晨光中梳理羽毛的快乐日子，对自己发疯迁怒整个村庄的所作所为发出了最后的忏悔。"));
        }
        if (st >= 5) {
            ch.add(new ChronicleEntry("伍 · 案板前的微弱求救",
                    "闻讯赶来的村民们兴奋地围住倒下的大鸟，摩拳擦掌准备把它架上案板、今晚全村大快朵颐！就在屠刀即将落下的一瞬，大鸟突然睁开眼向你发出微弱的求救——此刻，决定它生死的剑握在你手中。"));
        }
        if (st >= 6) {
            if (showEnding == 1) {
                ch.add(new ChronicleEntry("终 · 结局一：重获自由的轻灵回旋舞",
                        "你没有让悲剧重演，挥剑指向了贪婪的村民！围观村民暴怒拔斧扑来，而疯狂大鸟满血挣脱束缚，化作你最可靠的友军，施展回旋舞与你并肩清光了所有暴怒村民。战后它深深鞠躬致谢，留下珍藏秘宝「回旋舞的遗羽」，展翅重返自由的天空。"));
            } else if (showEnding == 2) {
                ch.add(new ChronicleEntry("终 · 结局二：村庄的丰盛烤鸟晚宴",
                        "你收起武器，选择了袖手旁观。疯狂大鸟在最后一声悲鸣中倒在了案板上。欢欣鼓舞的村民们为你献上了装满烤鸡肉、绿宝石与丰厚粮食的谢礼。村庄恢复了往日的宁静，只是山林间再也听不到那只快乐小鸟的歌声了……"));
            }
        }

        List<ItemStack> rewards;
        if (st >= 6 && showEnding == 1) {
            rewards = List.of(
                    new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()),
                    new ItemStack(ModItems.BIRD_BLESSING_CHARM.get())
            );
        } else if (st >= 6 && showEnding == 2) {
            rewards = List.of(
                    new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()),
                    new ItemStack(ModItems.VILLAGER_FEAST_BUNDLE.get()),
                    new ItemStack(Items.COOKED_CHICKEN, 16)
            );
        } else {
            rewards = List.of(
                    new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()),
                    new ItemStack(ModItems.BIRD_BLESSING_CHARM.get()),
                    new ItemStack(ModItems.VILLAGER_FEAST_BUNDLE.get())
            );
        }

        String shortProg;
        if (st == 0) shortProg = "可接取";
        else if (st >= 6) shortProg = s.birdEnding() == 1 ? "结局一" : (s.birdEnding() == 2 ? "结局二" : "已完结");
        else shortProg = "第 " + st + "/5 步";

        return new QuestView(
                "side_crazy_bird",
                QuestCategory.SIDE,
                status,
                "翠羽村的疯鸟传说",
                "焦急的老农 · 福伯",
                "翠羽村与周边山林",
                "铁套 + 盾牌 + 水桶",
                shortProg,
                new ItemStack(ModItems.BLOODIED_FEATHER.get()),
                obj, ch, rewards,
                true, showEnding, s.ending1Unlocked(), s.ending2Unlocked()
        );
    }

    private static QuestView buildContractRelicVault(QuestSnapshot s) {
        int c = s.relicCount();
        boolean done = c >= 4;
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("希波吕忒的战神腰带", s.hasRelic(QuestSnapshot.RELIC_WAR_GOD_BELT), !s.hasRelic(QuestSnapshot.RELIC_WAR_GOD_BELT)),
                new ObjectiveLine("冥焰星骸", s.hasRelic(QuestSnapshot.RELIC_NETHER_STAR), !s.hasRelic(QuestSnapshot.RELIC_NETHER_STAR)),
                new ObjectiveLine("雷鳞风暴核", s.hasRelic(QuestSnapshot.RELIC_THUNDER_CORE), !s.hasRelic(QuestSnapshot.RELIC_THUNDER_CORE)),
                new ObjectiveLine("狂禽金羽", s.hasRelic(QuestSnapshot.RELIC_BIRD_FEATHER), !s.hasRelic(QuestSnapshot.RELIC_BIRD_FEATHER))
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("悬赏布告 · 龙娘档案",
                        "龙娘委托你妥善收集并登记散落于四方的现世试炼信物。每当你拾取或获得一枚信物，试炼档案都会自动为你点亮铭印。"),
                new ChronicleEntry("当前进度",
                        done
                                ? "四枚现世信物已尽数收录！它们会在你的背包与档案中永久见证你的战绩。"
                                : "已收录 " + c + "/4 枚现世信物。继续挑战主线试炼与支线首领，补全整套图鉴。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.WAR_GOD_BELT.get()),
                new ItemStack(ModItems.NETHER_STAR_REMNANT.get()),
                new ItemStack(ModItems.THUNDER_SCALE_CORE.get()),
                new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get())
        );
        return new QuestView(
                "contract_relic_vault",
                QuestCategory.CONTRACT,
                done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE,
                "神域悬赏：试炼信物图鉴",
                "龙娘 · 试炼档案",
                "世界各地",
                "任意",
                c + "/4 枚",
                new ItemStack(Items.NETHER_STAR),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildContractEggBuster(QuestSnapshot s) {
        int c = Math.min(5, s.eggsCleared());
        boolean done = c >= 5;
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("已清理狂蛋或狂躁小鸟：" + c + "/5", done, !done)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("村庄告示 · 蛋壳危机",
                        "疯狂大鸟每次施展「硬核父爱·借蛋连发！」都会抛下从伙伴窝里借来的巨型狂蛋。若不在 10 秒内敲碎，它们就会孵出满地扑啄的狂躁小鸟。"),
                new ChronicleEntry("讨伐诀窍",
                        done
                                ? "你已干净利落地化解了狂蛋危机，翠羽村的农人们终于能睡个安稳觉了！"
                                : "狂蛋仅有 6 点生命值，看到大鸟下蛋立刻冲上去敲碎，既安全又能迅速推进委托进度。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.CRAZY_BIRD_FEATHER.get()),
                new ItemStack(Items.EMERALD, 4)
        );
        return new QuestView(
                "contract_egg_buster",
                QuestCategory.CONTRACT,
                done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE,
                "猎魔委托：清除狂蛋危机",
                "翠羽村农人们",
                "翠羽村周边",
                "利剑 / 弓箭",
                c + "/5",
                new ItemStack(Items.EGG),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildContractDualFate(QuestSnapshot s) {
        boolean e1 = s.ending1Unlocked();
        boolean e2 = s.ending2Unlocked();
        boolean done = e1 && e2;
        int count = (e1 ? 1 : 0) + (e2 ? 1 : 0);
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("结局一：重获自由的回旋舞（在案板前挥剑救下大鸟）", e1, !e1),
                new ObjectiveLine("结局二：村庄的丰盛晚宴（选择袖手旁观交给村民）", e2, !e2)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("史官寄语 · 命运的两面",
                        "同一段故事，在不同的选择下会走向截然不同的终点。十二试炼史官邀请你亲眼见证疯狂大鸟的两种命运，并将两段记忆同时铭刻进冒险日志。"),
                new ChronicleEntry("重温提示",
                        done
                                ? "双结局已全部解锁！打开支线「翠羽村的疯鸟传说」即可随时点击右上角切换重温两种结局。"
                                : "完成其中一种结局后，可在聊天栏执行 /twelvetrials reset_bird_story 重置剧情进度以体验另一条分支。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.BIRD_BLESSING_CHARM.get()),
                new ItemStack(ModItems.VILLAGER_FEAST_BUNDLE.get())
        );
        return new QuestView(
                "contract_dual_fate",
                QuestCategory.CONTRACT,
                done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE,
                "史官委托：命运双面见证",
                "十二试炼史官",
                "翠羽村",
                "无",
                count + "/2 结局",
                new ItemStack(Items.WRITABLE_BOOK),
                obj, ch, rewards,
                false, 0, e1, e2
        );
    }
}
