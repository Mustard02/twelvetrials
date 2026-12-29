package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.CrazyChickEntity;
import com.twelvetrials.bosses.entity.CrazyEggEntity;
import com.twelvetrials.bosses.entity.IllagerKingEntity;
import com.twelvetrials.bosses.entity.NetherSovereignEntity;
import com.twelvetrials.bosses.entity.ThunderScaleGuardianEntity;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 监听主线首领击杀、狂蛋/狂躁小鸟清理与试炼信物拾取，自动同步 RPG 任务日志与弹出横幅提示。
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class QuestProgressEvents {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !(entity.level() instanceof ServerLevel sl)) return;

        // 1. 主线试炼首领击杀检测（击杀者 + 同维度 56 格内所有玩家）
        String flagKey = null;
        String questTitle = null;
        int fateBossBit = -1;
        if (entity instanceof IllagerKingEntity && !entity.getTags().contains("tt_raid_boss")) {
            flagKey = CrazyBirdStoryEvents.NBT_KILLED_ILLAGER_KING;
            questTitle = "第一试炼：守护守望者与灾厄之王";
            fateBossBit = 0;
        } else if (entity instanceof NetherSovereignEntity) {
            flagKey = CrazyBirdStoryEvents.NBT_KILLED_NETHER_SOVEREIGN;
            questTitle = "幽冥圣骸：净化大贤者";
            fateBossBit = 2;
        } else if (entity instanceof ThunderScaleGuardianEntity) {
            flagKey = CrazyBirdStoryEvents.NBT_KILLED_THUNDER_SCALE;
            questTitle = "深海雷鸣：雷鳞守卫者";
            fateBossBit = 3;
        }

        if (flagKey != null) {
            Set<ServerPlayer> recipients = new LinkedHashSet<>();
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                recipients.add(killer);
            }
            for (ServerPlayer nearby : sl.getPlayers(p -> p.distanceToSqr(entity) <= 56.0 * 56.0)) {
                recipients.add(nearby);
            }
            for (ServerPlayer p : recipients) {
                CompoundTag data = p.getPersistentData();
                if (!data.getBoolean(flagKey)) {
                    data.putBoolean(flagKey, true);
                    CrazyBirdStoryEvents.syncQuestToPlayer(p, 3, questTitle, "试炼完成 · 史册已铭刻");
                }
                if (fateBossBit >= 0) {
                    FateSystemEvents.markPendingFate(p, fateBossBit, true);
                }
            }
            return;
        }

        // 2. 猎魔委托：清理狂蛋 / 狂躁小鸟
        if (entity instanceof CrazyEggEntity || entity instanceof CrazyChickEntity) {
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                CompoundTag data = killer.getPersistentData();
                int count = data.getInt(CrazyBirdStoryEvents.NBT_EGGS_CLEARED) + 1;
                data.putInt(CrazyBirdStoryEvents.NBT_EGGS_CLEARED, count);
                if (count == 5) {
                    CrazyBirdStoryEvents.syncQuestToPlayer(killer, 3, "猎魔委托：清除狂蛋危机", "委托完成 · 已清理 5 个狂蛋/小鸟");
                } else {
                    CrazyBirdStoryEvents.syncQuestToPlayer(killer);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onItemPickup(PlayerEvent.ItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getStack();
        if (isTrialRelic(stack)) {
            if (CrazyBirdStoryEvents.refreshRelicMask(player)) {
                QuestSnapshot snap = CrazyBirdStoryEvents.buildSnapshot(player);
                int count = snap.relicCount();
                if (count >= 4) {
                    CrazyBirdStoryEvents.syncQuestToPlayer(player, 3, "神域悬赏：试炼信物图鉴", "委托完成 · 现世试炼信物 4/4 已集齐");
                } else {
                    CrazyBirdStoryEvents.syncQuestToPlayer(player, 2, "神域悬赏：试炼信物图鉴",
                            "收集进度 · 现世试炼信物 " + count + "/4");
                }
            }
        }
    }

    private static boolean isTrialRelic(ItemStack stack) {
        return stack.is(ModItems.WAR_GOD_BELT.get())
                || stack.is(ModItems.NETHER_STAR_REMNANT.get())
                || stack.is(ModItems.THUNDER_SCALE_CORE.get())
                || stack.is(ModItems.CRAZY_BIRD_FEATHER.get());
    }
}
