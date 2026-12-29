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
        VillageQuests vq = VillageQuests.byId(q.id());
        if (vq != null) {
            return s.isVillageCompleted(vq.bit)
                    ? null
                    : new QuestWaypoint(vq.waypointX, vq.waypointY, vq.waypointZ, vq.waypointLabel);
        }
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
                case 12 -> new QuestWaypoint(-35, 75, 17, "主角之家 · 守望者病床");
                case 13 -> new QuestWaypoint(0, 65, 115, "南凯旋门 · 代行者");
                default -> st < 10 ? new QuestWaypoint(0, 75, 46, "曙光广场") : null;
            };
            case "main_act4" -> st <= 14 ? new QuestWaypoint(0, 65, 120, "南凯旋门 · 守望者") : null;
            default -> null;
        };
    }

    public static List<QuestView> buildAll(QuestSnapshot s, int crazyBirdViewedEnding) {
        List<QuestView> list = new ArrayList<>();
        int st = s.mainStoryStage();
        // 全新四幕起始城镇主线（逐步解锁、逐步书写）
        list.add(buildMainAct1(s));
        if (st >= 6) {
            list.add(buildMainAct2(s));
        }
        if (st >= 10) {
            list.add(buildMainAct3(s));
        }
        if (st >= 14) {
            list.add(buildMainAct4(s));
        }
        // 支线任务（接取后才写入日志）
        if (s.birdStage() >= 1) {
            list.add(buildSideCrazyBird(s, crazyBirdViewedEnding));
        }
        for (VillageQuests vq : VillageQuests.values()) {
            if (s.isVillageAccepted(vq.bit) || s.isVillageCompleted(vq.bit)) {
                list.add(buildVillageQuest(s, vq));
            }
        }
        // 试炼悬赏（触发前置进度后才写入日志）
        if (st >= 15 || s.relicCount() > 0) {
            list.add(buildContractRelicVault(s));
        }
        if (s.birdStage() >= 2 || s.eggsCleared() > 0) {
            list.add(buildContractEggBuster(s));
        }
        if (s.ending1Unlocked() || s.ending2Unlocked()) {
            list.add(buildContractDualFate(s));
        }
        return list;
    }

    public static QuestView findById(QuestSnapshot s, String id, int viewedEnding) {
        if (id == null || id.isEmpty()) return null;
        for (QuestView q : buildAll(s, viewedEnding)) {
            if (q.id().equals(id)) return q;
        }
        return null;
    }

    private static QuestView buildVillageQuest(QuestSnapshot s, VillageQuests vq) {
        boolean done = s.isVillageCompleted(vq.bit);
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;

        List<ObjectiveLine> obj = new ArrayList<>();
        boolean allMet = true;
        int totalHave = 0;
        int totalNeed = 0;
        for (VillageQuests.ItemReq req : vq.requirements) {
            int have = done ? req.count() : s.villageProgressForSlot(req.progressSlot());
            int shown = Math.min(have, req.count());
            boolean met = done || have >= req.count();
            if (!met) allMet = false;
            totalHave += shown;
            totalNeed += req.count();
            String line = met
                    ? "已收集" + req.name() + " (" + req.count() + "/" + req.count() + ")"
                    : "收集" + req.name() + "：" + shown + "/" + req.count();
            obj.add(new ObjectiveLine(line, met, !met));
        }
        obj.add(new ObjectiveLine(
                "返回" + vq.location + " (" + vq.waypointX + ", " + vq.waypointY + ", " + vq.waypointZ + ") 交给" + vq.giver,
                done,
                !done && allMet
        ));

        List<ChronicleEntry> ch = new ArrayList<>();
        ch.add(new ChronicleEntry("壹 · 接取委托", vq.chronicleAccepted));
        if (done) {
            ch.add(new ChronicleEntry("贰 · 圆满交付", vq.chronicleCompleted));
        }

        String prog = done ? "已完成" : (allMet ? "可交付" : totalHave + "/" + totalNeed);
        return new QuestView(
                vq.questId,
                QuestCategory.SIDE,
                status,
                vq.title,
                vq.giver,
                vq.location,
                vq.recommendedGear,
                prog,
                new ItemStack(vq.iconItem),
                obj, ch, vq.rewards,
                false, 0, false, false
        );
    }

    private static QuestView buildMainAct1(QuestSnapshot s) {
        int st = s.mainStoryStage();
        boolean done = st >= 6;
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;

        String title = st >= 5 ? "第一幕：平静日常与林中坠星" : "第一幕：赫拉圣城的清晨";
        String giver = st <= 1 ? "铁匠巴洛"
                : (st == 2 ? "父母"
                : (st == 3 || st == 4 ? "养猪老周" : "铁匠巴洛 · 养猪老周"));
        String location = st <= 1 ? "炽焰锻造坊"
                : (st == 2 ? "主角之家"
                : (st == 3 ? "南谷养猪场"
                : (st == 4 ? "南门外野湖" : "西侧森林坠落点")));

        List<ObjectiveLine> obj = new ArrayList<>();
        obj.add(new ObjectiveLine("在铁匠铺补给箱 (-59, 75, 18) 拿剑并于铁砧修复，交给客人艾瑞克", st >= 2, st <= 1));
        if (st >= 2) {
            obj.add(new ObjectiveLine("回主角之家 (-31, 75, 21) 向父母道别", st >= 3, st == 2));
        }
        if (st >= 3) {
            obj.add(new ObjectiveLine("前往南谷老周养猪场 (-34, 69, 80) 接取委托", st >= 4, st == 3));
        }
        if (st >= 4) {
            obj.add(new ObjectiveLine("出南门至野湖 (-46, 65, 146) 击败守怪并采摘疗猪草药", st >= 5, st == 4));
        }
        if (st >= 5) {
            obj.add(new ObjectiveLine("循巨响进入西侧森林坠落点 (-82, 64, 143)，查探林中异变", st >= 6, st == 5));
        }

        List<ChronicleEntry> ch = new ArrayList<>();
        ch.add(new ChronicleEntry("序 · 铁匠铺打工",
                st >= 2
                        ? "你在赫拉圣城的铁匠铺打工，帮客人艾瑞克修复了钝掉的铁剑；看着你长大的铁匠巴洛赠予了你一把初始铁剑。"
                        : "清晨的铁匠铺里炉火正旺，客人艾瑞克正抱怨他的铁剑钝了。先从补给箱拿剑，在铁砧上修好交给他吧。"));
        if (st >= 2) {
            ch.add(new ChronicleEntry("壹 · 临行道别",
                    st >= 3
                            ? "临行前，母亲把两块温热的干粮塞进你的行囊，叮嘱你早点回家吃饭。"
                            : "忙完铁匠铺的活计，先回主角之家向父母打个招呼再出门吧。"));
        }
        if (st >= 3) {
            ch.add(new ChronicleEntry("贰 · 老周的委托",
                    st >= 4
                            ? "养猪的老周急需南门外野湖边的蓝色草药来治病猪，他再三叮嘱你留神湖边出没的怪物。"
                            : "南谷养猪场的老周似乎有急事找你，过去问问看吧。"));
        }
        if (st >= 5) {
            ch.add(new ChronicleEntry("叁 · 林中巨响",
                    st >= 6
                            ? "刚采下疗猪草药，西侧森林深处骤然响起震耳巨响。你在焦黑的陨坑中发现了一位重伤昏迷的龙人守望者，他只留下了断续气音：「……别去……宫殿……」，身边掉落着焦黑龙鳞。你连忙将他背回了家。"
                            : "刚采下疗猪草药，西侧森林深处骤然传来一声震耳巨响！快去坠落点看看发生了什么。"));
        }

        List<ItemStack> rewards = new ArrayList<>();
        rewards.add(new ItemStack(Items.IRON_SWORD));
        if (st >= 3) rewards.add(new ItemStack(Items.BREAD, 2));
        if (st >= 6) rewards.add(new ItemStack(Items.BLACKSTONE));

        String prog = done ? "已达成" : (st == 0 ? "进行中" : "步骤 " + Math.min(5, st) + "/5");
        return new QuestView(
                "main_act1",
                QuestCategory.MAIN,
                status,
                title,
                giver,
                location,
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
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;

        String title = st >= 8 ? "第二幕：求医问药与侵蚀谜团" : "第二幕：求医问药";
        String giver = st == 6 ? "村医梅琳达" : "大法师塞勒涅";
        String location = st == 6 ? "曙光医馆"
                : (st == 7 ? "星辉法师塔" : "星辉法师塔 · 北坡洞穴");

        List<ObjectiveLine> obj = new ArrayList<>();
        obj.add(new ObjectiveLine("前往曙光医馆 (31, 75, 20) 请村医梅琳达诊断伤势", st >= 7, st == 6));
        if (st >= 7) {
            obj.add(new ObjectiveLine("前往星辉法师塔 (-28, 75, -25) 求助大法师塞勒涅", st >= 8, st == 7));
        }
        if (st >= 8) {
            obj.add(new ObjectiveLine("进入北坡洞穴 (入口 -32, 75, -47) 清理变异魔物并采集晶髓 (-32, 72, -63)", st >= 9, st == 8));
        }
        if (st >= 9) {
            obj.add(new ObjectiveLine("携晶髓材料返回星辉法师塔合成「治愈水晶」", st >= 10, st == 9));
        }

        List<ChronicleEntry> ch = new ArrayList<>();
        ch.add(new ChronicleEntry("壹 · 古怪的伤势",
                st >= 7
                        ? "龙人守望者体表掺杂着古怪的黑色侵蚀力量，村医梅琳达的普通草药毫无作用，她指引你前往北侧的星辉法师塔求助大法师塞勒涅。"
                        : "龙人守望者重伤昏迷在家中床上，伤口周围泛着诡异的气息。快去曙光医馆请村医梅琳达来诊断。"));
        if (st >= 7) {
            ch.add(new ChronicleEntry("贰 · 法师塔之托",
                    st >= 8
                            ? "大法师要求你清理塔旁北坡洞穴中的变异魔物并采集晶髓，用以炼制驱散侵蚀的「治愈水晶」。"
                            : "梅琳达也对这种古怪的伤势束手无策，只得前往星辉法师塔求助大法师塞勒涅。"));
        }
        if (st >= 9) {
            ch.add(new ChronicleEntry("叁 · 洞穴里的异常晶石",
                    "洞穴深处的怪物并非自然变异，体表附着着渗出黑雾的异常晶石碎片——这里的怪物像是被某种外来能量强行催熟、侵蚀了。"));
        }
        if (st >= 10) {
            ch.add(new ChronicleEntry("肆 · 治愈水晶到手",
                    "大法师塞勒涅以晶髓炼出了「治愈水晶」。就在此时，天空骤然阴沉雷鸣，圣城方向隐隐传来不祥的号角声……"));
        }

        List<ItemStack> rewards = new ArrayList<>();
        rewards.add(new ItemStack(Items.AMETHYST_SHARD));
        if (st >= 10) rewards.add(new ItemStack(Items.NETHER_STAR));

        String prog = done ? "已达成" : "步骤 " + (st - 5) + "/4";
        return new QuestView(
                "main_act2",
                QuestCategory.MAIN,
                status,
                title,
                giver,
                location,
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
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;

        String title = st >= 11 ? "第三幕：暗夜袭村与潜行救人" : "第三幕：村口异变";
        String giver = st == 10 ? "紧急异变"
                : (st == 11 ? "危机潜行" : "守望者");
        String location = st == 10 ? "曙光广场外缘"
                : (st == 11 ? "西侧小巷 · 主角之家"
                : (st == 12 ? "主角之家" : "南凯旋门"));

        List<ObjectiveLine> obj = new ArrayList<>();
        obj.add(new ObjectiveLine("火速赶回曙光广场外缘 (0, 75, 46) 查看异变", st >= 11, st == 10));
        if (st >= 11) {
            obj.add(new ObjectiveLine("避开广场守卫！贴西侧小巷 (X=-45) 潜行至主角之家西后门 (-38, 75, 20)", st >= 12, st == 11));
        }
        if (st >= 12) {
            obj.add(new ObjectiveLine("在病床 (-35, 75, 17) 使用「治愈水晶」唤醒重伤的守望者", st >= 13, st == 12));
        }
        if (st >= 13) {
            obj.add(new ObjectiveLine("与守望者在南凯旋门 (0, 65, 115) 击退灾厄代行者", st >= 14, st == 13));
        }

        List<ChronicleEntry> ch = new ArrayList<>();
        ch.add(new ChronicleEntry("壹 · 雷暴笼罩圣城",
                st >= 11
                        ? "灾厄之王率兵将村民驱赶至广场逐个盘问守望者下落——你的父母为掩护众人而倒下，地上只滚落出一块沾尘的温热干粮。"
                        : "带着治愈水晶刚赶回，雷暴与不祥号角已笼罩圣城。快赶往曙光广场外缘查看发生了什么！"));
        if (st >= 11) {
            ch.add(new ChronicleEntry("贰 · 潜行归家",
                    st >= 12
                            ? "你沿着西侧小巷避开守卫潜回了家中，快用治愈水晶唤醒病床上的守望者。"
                            : "广场中央已被灾厄守卫封锁。请沿着罗盘与青色光粒指引绕开守卫，贴着西侧墙根从后门悄然回家。"));
        }
        if (st >= 13) {
            ch.add(new ChronicleEntry("叁 · 守望者苏醒与南门交锋",
                    st >= 14
                            ? "守望者在南门与你并肩击退了灾厄代行者，灾厄之王冷笑一声后暂时退去。"
                            : "守望者彻底清醒，告知灾厄之王毁灭宫殿的始末。他决定与你并肩前往南凯旋门迎击敌人！"));
        }

        List<ItemStack> rewards = new ArrayList<>();
        rewards.add(new ItemStack(Items.SHIELD));
        if (st >= 14) rewards.add(new ItemStack(Items.GOLDEN_APPLE, 2));

        String prog = done ? "已达成" : "步骤 " + (st - 9) + "/4";
        return new QuestView(
                "main_act3",
                QuestCategory.MAIN,
                status,
                title,
                giver,
                location,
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
        QuestStatus status = done ? QuestStatus.COMPLETED : QuestStatus.ACTIVE;

        List<ObjectiveLine> obj = new ArrayList<>();
        obj.add(new ObjectiveLine("黎明余波：在南凯旋门 (0, 65, 120) 与守望者核对异常侵蚀晶石碎片", done, st == 14));
        if (done) {
            obj.add(new ObjectiveLine("立下誓言，与守望者离开赫拉圣城踏上追查真相的旅途", true, false));
        }

        List<ChronicleEntry> ch = new ArrayList<>();
        ch.add(new ChronicleEntry("壹 · 隐隐共鸣的晶石",
                "黎明照亮残破的街巷。灾厄之王为何突然暴涨力量，守望者同样不知情；当你掏出洞穴里捡到的异常侵蚀晶石碎片时，它竟与村口残留的暗影气息隐隐共鸣！"));
        if (done) {
            ch.add(new ChronicleEntry("贰 · 踏上复仇与追查之途",
                    "为了替父母报仇、查明晶石侵蚀的幕后推手，你与守望者正式踏上了十二试炼的征程！"));
        }

        List<ItemStack> rewards = List.of(
                new ItemStack(ModItems.TRIAL_JOURNAL.get()),
                new ItemStack(Items.TOTEM_OF_UNDYING)
        );
        String prog = done ? "已完结" : "进行中";
        return new QuestView(
                "main_act4",
                QuestCategory.MAIN,
                status,
                "第四幕：黎明余波与踏上旅途",
                "圣裔守望者",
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
                new ChronicleEntry("悬赏布告 · 守望者档案",
                        "圣裔守望者委托你妥善收集并登记散落于四方的现世试炼信物。每当你拾取或获得一枚信物，试炼档案都会自动为你点亮铭印。"),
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
                "守望者 · 试炼档案",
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
