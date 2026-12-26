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

    public record QuestWaypoint(int x, int y, int z, String label) {}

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

    public static QuestWaypoint getWaypointFor(QuestSnapshot s, QuestView q) {
        if (q == null) return null;
        int st = s.mainStoryStage();
        return switch (q.id()) {
            case "main_act1" -> switch (st) {
                case 0, 1 -> new QuestWaypoint(-56, 75, 22, "铁匠铺 · 艾瑞克");
                case 2 -> new QuestWaypoint(-31, 75, 21, "主角之家 · 父母");
                case 3 -> new QuestWaypoint(-34, 69, 80, "老周养猪场");
                case 4 -> new QuestWaypoint(-46, 65, 146, "野湖采药点");
                case 5 -> new QuestWaypoint(-82, 64, 143, "西侧森林 · 坠落点");
                default -> null;
            };
            case "main_act2" -> switch (st) {
                case 6 -> new QuestWaypoint(31, 75, 20, "曙光医馆 · 梅琳达");
                case 7 -> new QuestWaypoint(-28, 75, -25, "星辉法师塔 · 塞勒涅");
                case 8 -> new QuestWaypoint(-32, 72, -63, "北坡侵蚀洞穴 · 晶石");
                case 9 -> new QuestWaypoint(-28, 75, -25, "星辉法师塔 · 塞勒涅");
                default -> st < 6 ? new QuestWaypoint(31, 75, 20, "曙光医馆") : null;
            };
            case "main_act3" -> switch (st) {
                case 10 -> new QuestWaypoint(0, 75, 46, "曙光广场外缘");
                case 11 -> new QuestWaypoint(-38, 75, 20, "主角之家 · 西后门");
                case 12 -> new QuestWaypoint(-35, 75, 17, "主角之家 · 龙娘病床");
                case 13 -> new QuestWaypoint(0, 65, 115, "南凯旋门 · 代行者");
                default -> st < 10 ? new QuestWaypoint(0, 75, 46, "曙光广场") : null;
            };
            case "main_act4" -> st <= 14 ? new QuestWaypoint(0, 65, 120, "南凯旋门 · 龙娘") : null;
            default -> null;
        };
    }

    public static List<QuestView> buildAll(QuestSnapshot s, int crazyBirdViewedEnding) {
        List<QuestView> list = new ArrayList<>();
        // 全新四幕起始城镇主线（已替换旧版主线）
        list.add(buildMainAct1(s));
        list.add(buildMainAct2(s));
        list.add(buildMainAct3(s));
        list.add(buildMainAct4(s));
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

    private static QuestView buildMainAct1(QuestSnapshot s) {
        int st = s.mainStoryStage();
        boolean done = st >= 6;
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("在铁匠铺补给箱 (-59, 75, 18) 拿剑并于铁砧修复，交给客人艾瑞克", st >= 2, st <= 1),
                new ObjectiveLine("回主角之家 (-31, 75, 21) 向父母道别并收下「温热的干粮」", st >= 3, st == 2),
                new ObjectiveLine("前往南谷老周养猪场 (-34, 69, 80) 接取采药委托", st >= 4, st == 3),
                new ObjectiveLine("出南门至野湖 (-46, 65, 146) 击败守怪并采摘疗猪草药", st >= 5, st == 4),
                new ObjectiveLine("循巨响进入西侧森林坠落点 (-82, 64, 143)，救回重伤的龙娘", st >= 6, st == 5)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("序章 · 平静日常",
                        "你在赫拉圣城的铁匠铺打工，帮客人艾瑞克修复钝掉的铁剑；看着你长大的铁匠巴洛赠予了你一把新剑。临行前，母亲把两块温热的干粮塞进你的行囊，叮嘱你早点回家吃饭。"),
                new ChronicleEntry(st >= 5 ? "异变 · 林中坠星" : "委托 · 野湖采药",
                        st >= 5
                                ? "刚采下疗猪草药，西侧森林深处骤然响起震耳巨响。你在焦黑的陨坑中发现了一位化为人形、重伤昏迷的龙娘，她只留下了断续气音：「……别去……宫殿……」。"
                                : "养猪的老周急需南门外野湖边的蓝色草药来治病猪。一路留神湖边出没的腐化怪物。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(Items.IRON_SWORD),
                new ItemStack(Items.BREAD, 2),
                new ItemStack(Items.BLACKSTONE)
        );
        String prog = done ? "已达成" : (st == 0 ? "待开启" : "步骤 " + Math.min(5, st) + "/5");
        return new QuestView(
                "main_act1",
                QuestCategory.MAIN,
                status,
                "第一幕：平静日常与林中坠星",
                "铁匠巴洛 / 养猪老周",
                "铁匠铺 · 主角之家 · 野湖 · 森林",
                "初始铁剑 + 干粮",
                prog,
                new ItemStack(Items.IRON_SWORD),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainAct2(QuestSnapshot s) {
        int st = s.mainStoryStage();
        boolean done = st >= 10;
        QuestStatus status = done ? QuestStatus.COMPLETED : (st >= 6 ? QuestStatus.ACTIVE : QuestStatus.UNDISCOVERED);
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("前往曙光医馆 (31, 75, 20) 请村医梅琳达诊断龙娘伤势", st >= 7, st == 6),
                new ObjectiveLine("前往星辉法师塔 (-28, 75, -25) 求助大法师塞勒涅", st >= 8, st == 7),
                new ObjectiveLine("进入北坡侵蚀洞穴 (入口 -32, 75, -47) 击退变异怪并调查晶石 (-32, 72, -63)", st >= 9, st == 8),
                new ObjectiveLine("携晶髓材料返回星辉法师塔合成「治愈水晶」", st >= 10, st == 9)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("卷一 · 无法治愈之伤",
                        "龙娘体表掺杂着古怪的黑色侵蚀力量，村医梅琳达的普通草药毫无作用，她指引你前往北侧的星辉法师塔求助大法师塞勒涅。"),
                new ChronicleEntry(st >= 9 ? "线索 · 被催熟的晶蚀" : "探索 · 北坡侵蚀洞穴",
                        st >= 9
                                ? "洞穴深处的怪物并非自然变异，体表附着着渗出黑雾的异常晶石碎片——像是被某种外来能量强行催熟侵蚀了。"
                                : "大法师要求你清理塔旁北坡洞穴中的变异魔物并采集晶髓，用以炼制驱散侵蚀的「治愈水晶」。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(Items.AMETHYST_SHARD),
                new ItemStack(Items.NETHER_STAR)
        );
        String prog = done ? "已达成" : (st < 6 ? "未解锁" : "步骤 " + (st - 5) + "/4");
        return new QuestView(
                "main_act2",
                QuestCategory.MAIN,
                status,
                "第二幕：求医问药与侵蚀谜团",
                "村医梅琳达 / 大法师塞勒涅",
                "曙光医馆 · 星辉法师塔 · 侵蚀洞穴",
                "铁套 + 盾牌 + 火把",
                prog,
                new ItemStack(Items.AMETHYST_SHARD),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainAct3(QuestSnapshot s) {
        int st = s.mainStoryStage();
        boolean done = st >= 14;
        QuestStatus status = done ? QuestStatus.COMPLETED : (st >= 10 ? QuestStatus.ACTIVE : QuestStatus.UNDISCOVERED);
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("火速赶回曙光广场外缘 (0, 75, 46) 查看袭村异变", st >= 11, st == 10),
                new ObjectiveLine("避开广场守卫！贴西侧小巷 (X=-45) 潜行至主角之家西后门 (-38, 75, 20)", st >= 12, st == 11),
                new ObjectiveLine("在病床 (-35, 75, 17) 使用「治愈水晶」唤醒重伤的龙娘", st >= 13, st == 12),
                new ObjectiveLine("与龙娘在南凯旋门 (0, 65, 115) 击退灾厄代行者", st >= 14, st == 13)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("暗夜 · 广场盘问与惨剧",
                        "带着治愈水晶刚赶回村口，雷暴已笼罩全城。灾厄之王率兵将村民驱赶至广场逐个盘问龙娘下落——你的父母为掩护众人而倒下，地上只滚落出一块沾尘的温热干粮。"),
                new ChronicleEntry(st >= 13 ? "反击 · 南门交锋" : "潜行 · 西巷回家",
                        st >= 13
                                ? "龙娘终于彻底清醒，告知灾厄之王毁灭宫殿的始末。她在南门与你并肩迎击代行者，灾厄之王冷笑一声后暂时退去。"
                                : "请沿着罗盘与青色光粒指引绕开广场中央的守卫，贴着西侧墙根从后门悄然回家唤醒龙娘。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(Items.SHIELD),
                new ItemStack(Items.GOLDEN_APPLE, 2)
        );
        String prog = done ? "已达成" : (st < 10 ? "未解锁" : "步骤 " + (st - 9) + "/4");
        return new QuestView(
                "main_act3",
                QuestCategory.MAIN,
                status,
                "第三幕：暗夜袭村与潜行救人",
                "龙娘",
                "曙光广场 · 西巷 · 主角之家 · 南凯旋门",
                "治愈水晶 + 铁剑/盾牌",
                prog,
                new ItemStack(Items.SHIELD),
                obj, ch, rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainAct4(QuestSnapshot s) {
        int st = s.mainStoryStage();
        boolean done = st >= 15;
        QuestStatus status = done ? QuestStatus.COMPLETED : (st >= 14 ? QuestStatus.ACTIVE : QuestStatus.UNDISCOVERED);
        List<ObjectiveLine> obj = List.of(
                new ObjectiveLine("黎明余波：在南凯旋门 (0, 65, 120) 与龙娘核对异常侵蚀晶石碎片", done, st == 14),
                new ObjectiveLine("立下誓言，与龙娘离开赫拉圣城踏上追查真相的旅途", done, false)
        );
        List<ChronicleEntry> ch = List.of(
                new ChronicleEntry("尾声 · 隐隐共鸣的晶石",
                        "黎明照亮残破的街巷。灾厄之王为何突然暴涨力量，龙娘同样不知情；当你掏出洞穴里捡到的异常侵蚀晶石碎片时，它竟与村口残留的暗影气息隐隐共鸣！"),
                new ChronicleEntry("启程 · 复仇与谜团",
                        done
                                ? "为了替父母报仇、查明晶石侵蚀的幕后推手，你与龙娘正式踏上了十二试炼的征程！"
                                : "回到南凯旋门与龙娘对话，开启接下来的试炼冒险。")
        );
        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.TRIAL_JOURNAL.get()),
                new ItemStack(Items.TOTEM_OF_UNDYING)
        );
        String prog = done ? "已完结" : (st < 14 ? "未解锁" : "进行中");
        return new QuestView(
                "main_act4",
                QuestCategory.MAIN,
                status,
                "第四幕：黎明余波与踏上旅途",
                "绯金战神龙姬",
                "南凯旋门",
                "任意",
                prog,
                new ItemStack(Items.TOTEM_OF_UNDYING),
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
