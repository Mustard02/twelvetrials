package com.twelvetrials.bosses.quest;

import com.twelvetrials.bosses.event.CrazyBirdStoryEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * 统一归入《十二试炼 · 冒险日志》([J]) 的城镇支线委托系统（彻底替代 CustomNPCs 原生任务）。
 * CustomNPCs 仅负责 NPC 外观与对话界面，对话按钮通过 /twelvetrials side_quest @dp <id> 接取/交付。
 */
public enum VillageQuests {
    BLACKSMITH_ORE(
            0,
            "blacksmith_ore",
            "铁匠委托：收集熔炉原料",
            "铁锤 · 巴洛",
            "炽焰锻造坊",
            -62, 75, 20, "铁匠 · 巴洛",
            "石镐 / 铁镐",
            Items.IRON_PICKAXE,
            List.of(
                    new ItemReq(Items.RAW_IRON, "粗铁", 4, 0),
                    new ItemReq(Items.COAL, "煤炭", 8, 1)
            ),
            List.of(
                    new ItemStack(Items.IRON_SWORD, 1),
                    new ItemStack(Items.EMERALD, 3)
            ),
            120,
            "首席锻造师巴洛的高炉需要补充燃料与铁矿。收集 4 块粗铁和 8 块煤炭后回来找我！",
            "巴洛还在炽焰锻造坊等着你的熔炉原料。",
            "干得漂亮！拿着这把铁剑和绿宝石，下次带稀有素材回来，我给你锻造神兵！",
            "铁锤巴洛的高炉急需补充原料，答应他收集 4 块粗铁与 8 块煤炭。",
            "你将粗铁与煤炭交给了巴洛，获得了他精心锻造的铁剑与绿宝石酬谢。"
    ),
    CARPENTER_WOOD(
            1,
            "carpenter_wood",
            "木匠委托：修缮圣城木材",
            "老林 · 托姆",
            "大匠木工坊",
            -70, 75, -18, "木匠 · 托姆",
            "石斧 / 铁斧",
            Items.IRON_AXE,
            List.of(
                    new ItemReq(Items.OAK_LOG, "橡木原木", 16, 2)
            ),
            List.of(
                    new ItemStack(Items.SHIELD, 1),
                    new ItemStack(Items.COOKED_BEEF, 6)
            ),
            100,
            "城里的风车与北坡圣廊急需修缮！帮我砍 16 根橡木原木送过来吧。",
            "托姆还在大匠木工坊等着橡木原木修缮建筑。",
            "上好的橡木！收下这面盾牌和熟牛肉，随时欢迎回来接新的建设计划！",
            "大匠木工师托姆正在修缮风车与圣廊，请带给他 16 根橡木原木。",
            "你将橡木原木交给了托姆，获得了防身盾牌与熟牛肉作为谢礼。"
    ),
    FARMER_WHEAT(
            2,
            "farmer_wheat",
            "农夫委托：新麦收割",
            "老麦穗 · 格雷",
            "西南梯田农庄",
            -60, 69, 78, "老麦穗 · 格雷",
            "任意",
            Items.WHEAT,
            List.of(
                    new ItemReq(Items.WHEAT, "小麦", 12, 3)
            ),
            List.of(
                    new ItemStack(Items.BREAD, 12),
                    new ItemStack(Items.EMERALD, 2)
            ),
            90,
            "磨坊那头催着要新麦，方便帮老汉割 12 捆上好的小麦送回来吗？",
            "老麦穗格雷还在梯田农庄盼着 12 捆新收的小麦。",
            "真是金灿灿的好收成！这篮面包和绿宝石是全村的一点心意。",
            "梯田老农格雷需要 12 捆小麦送到磨坊，答应帮他收割并交付。",
            "你将新收的小麦交给了格雷，收获了一篮热腾腾的面包和绿宝石。"
    );

    public record ItemReq(Item item, String name, int count, int progressSlot) {}

    public final int bit;
    public final String id;
    public final String questId;
    public final String title;
    public final String giver;
    public final String location;
    public final int waypointX;
    public final int waypointY;
    public final int waypointZ;
    public final String waypointLabel;
    public final String recommendedGear;
    public final Item iconItem;
    public final List<ItemReq> requirements;
    public final List<ItemStack> rewards;
    public final int rewardXp;
    public final String acceptMsg;
    public final String progressPrompt;
    public final String completeMsg;
    public final String chronicleAccepted;
    public final String chronicleCompleted;

    VillageQuests(int bit, String id, String title, String giver, String location,
                  int waypointX, int waypointY, int waypointZ, String waypointLabel,
                  String recommendedGear, Item iconItem,
                  List<ItemReq> requirements, List<ItemStack> rewards, int rewardXp,
                  String acceptMsg, String progressPrompt, String completeMsg,
                  String chronicleAccepted, String chronicleCompleted) {
        this.bit = bit;
        this.id = id;
        this.questId = "village_" + id;
        this.title = title;
        this.giver = giver;
        this.location = location;
        this.waypointX = waypointX;
        this.waypointY = waypointY;
        this.waypointZ = waypointZ;
        this.waypointLabel = waypointLabel;
        this.recommendedGear = recommendedGear;
        this.iconItem = iconItem;
        this.requirements = requirements;
        this.rewards = rewards;
        this.rewardXp = rewardXp;
        this.acceptMsg = acceptMsg;
        this.progressPrompt = progressPrompt;
        this.completeMsg = completeMsg;
        this.chronicleAccepted = chronicleAccepted;
        this.chronicleCompleted = chronicleCompleted;
    }

    public static VillageQuests byId(String id) {
        if (id == null) return null;
        for (VillageQuests q : values()) {
            if (q.id.equals(id) || q.questId.equals(id)) return q;
        }
        return null;
    }

    public static int countPlayerItem(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!st.isEmpty() && st.is(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    public static void consumePlayerItem(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!st.isEmpty() && st.is(item)) {
                int take = Math.min(remaining, st.getCount());
                st.shrink(take);
                remaining -= take;
            }
        }
    }

    /** Returns [rawIron, coal, oakLog, wheat] counts capped at 999 for compact snapshot sync. */
    public static int[] computeProgressArray(ServerPlayer player) {
        return new int[]{
                Math.min(999, countPlayerItem(player, Items.RAW_IRON)),
                Math.min(999, countPlayerItem(player, Items.COAL)),
                Math.min(999, countPlayerItem(player, Items.OAK_LOG)),
                Math.min(999, countPlayerItem(player, Items.WHEAT))
        };
    }

    public static int progressHash(int[] prog) {
        return (prog[0] * 31 + prog[1]) * 31 + prog[2] * 31 + prog[3] * 17;
    }

    public static boolean interact(ServerPlayer player, String questId) {
        VillageQuests q = byId(questId);
        if (q == null) {
            player.sendSystemMessage(Component.literal("§c未知的城镇委托：" + questId));
            return false;
        }
        CompoundTag data = player.getPersistentData();
        int accepted = data.getInt(CrazyBirdStoryEvents.NBT_VILLAGE_ACCEPTED_MASK);
        int completed = data.getInt(CrazyBirdStoryEvents.NBT_VILLAGE_COMPLETED_MASK);
        int mask = 1 << q.bit;

        if ((completed & mask) != 0) {
            player.sendSystemMessage(Component.literal("[" + q.giver + "] ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("「" + q.title + "」已经圆满完成了，多谢你的帮助！")
                            .withStyle(ChatFormatting.YELLOW)));
            return true;
        }

        if ((accepted & mask) == 0) {
            data.putInt(CrazyBirdStoryEvents.NBT_VILLAGE_ACCEPTED_MASK, accepted | mask);
            data.putString(CrazyBirdStoryEvents.NBT_TRACKED_QUEST, q.questId);
            player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.8F, 1.15F);
            CrazyBirdStoryEvents.syncQuestToPlayer(player, 1, q.title, "已接取 · 按 [J] 查看冒险日志");
            player.sendSystemMessage(Component.literal("[" + q.giver + "] ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(q.acceptMsg).withStyle(ChatFormatting.WHITE)));
            player.sendSystemMessage(Component.literal("[冒险日志] ")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                    .append(Component.literal("已记录支线「" + q.title + "」并设为当前追踪，按 [J] 查看详情。")
                            .withStyle(ChatFormatting.GRAY)));
            return true;
        }

        // Check requirements
        boolean allMet = true;
        StringBuilder progSb = new StringBuilder();
        for (int i = 0; i < q.requirements.size(); i++) {
            ItemReq req = q.requirements.get(i);
            int have = countPlayerItem(player, req.item());
            if (have < req.count()) allMet = false;
            if (i > 0) progSb.append("、");
            progSb.append(req.name()).append(" ").append(Math.min(have, req.count())).append("/").append(req.count());
            if (have < req.count()) {
                progSb.append("（还差 ").append(req.count() - have).append("）");
            }
        }

        if (!allMet) {
            data.putString(CrazyBirdStoryEvents.NBT_TRACKED_QUEST, q.questId);
            CrazyBirdStoryEvents.syncQuestToPlayer(player);
            player.sendSystemMessage(Component.literal("[" + q.giver + "] ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(q.progressPrompt + " 当前进度：" + progSb)
                            .withStyle(ChatFormatting.YELLOW)));
            return true;
        }

        // Complete quest: consume items, grant rewards + XP
        for (ItemReq req : q.requirements) {
            consumePlayerItem(player, req.item(), req.count());
        }
        for (ItemStack reward : q.rewards) {
            ItemStack copy = reward.copy();
            if (!player.getInventory().add(copy)) {
                player.drop(copy, false);
            }
        }
        if (q.rewardXp > 0) {
            player.giveExperiencePoints(q.rewardXp);
        }
        data.putInt(CrazyBirdStoryEvents.NBT_VILLAGE_COMPLETED_MASK, completed | mask);
        if (q.questId.equals(data.getString(CrazyBirdStoryEvents.NBT_TRACKED_QUEST))) {
            data.putString(CrazyBirdStoryEvents.NBT_TRACKED_QUEST,
                    CrazyBirdStoryEvents.activeMainQuestId(data.getInt(CrazyBirdStoryEvents.NBT_MAIN_STORY_STAGE)));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS, 0.9F, 1.0F);
        CrazyBirdStoryEvents.syncQuestToPlayer(player, 3, q.title, "委托已完成 · 奖励已发放");
        player.sendSystemMessage(Component.literal("[" + q.giver + "] ")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal(q.completeMsg).withStyle(ChatFormatting.GREEN)));
        return true;
    }
}
