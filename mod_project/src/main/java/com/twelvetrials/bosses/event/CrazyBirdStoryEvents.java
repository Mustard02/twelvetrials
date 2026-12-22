package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.CrazyBirdEntity;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.network.QuestSyncPacket;
import com.twelvetrials.bosses.registry.ModItems;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 疯狂大鸟 · 村庄前置剧情事件（Step 1 到达村庄 -> Step 2 搜集线索获得「沾血的飞羽」）
 *
 * 玩家进度存于 player.getPersistentData() 中的 "twelvetrials_bird_story_stage"：
 *   0 = 尚未接取：右键任意普通村民 -> 触发村民投诉（锅里的鸟排泄物、被毁庄稼、拆散鸡圈），并在村旁生成可调查的炼药锅现场与线索
 *   1 = 调查阶段：右键调查锅里的排泄物或集齐线索（排泄物/羽毛/鸡蛋/小麦）后再次右键村民 -> 获得「沾血的飞羽」
 *   2 = 已获得「沾血的飞羽」：右键飞羽引出疯狂大鸟对峙 -> 忏悔 -> 案板求救 -> 双结局
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CrazyBirdStoryEvents {
    public static final String NBT_BIRD_STORY_STAGE = "twelvetrials_bird_story_stage";
    public static final String NBT_INSPECTED_POT = "twelvetrials_bird_inspected_pot";
    public static final String NBT_BIRD_ENDING = "twelvetrials_bird_ending";
    public static final String NBT_ENDING1_UNLOCKED = "twelvetrials_bird_ending1";
    public static final String NBT_ENDING2_UNLOCKED = "twelvetrials_bird_ending2";
    public static final String NBT_GIVEN_JOURNAL = "twelvetrials_given_journal";

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        if (!data.getBoolean(NBT_GIVEN_JOURNAL)) {
            data.putBoolean(NBT_GIVEN_JOURNAL, true);
            ItemStack journal = new ItemStack(ModItems.TRIAL_JOURNAL.get());
            if (!player.getInventory().add(journal)) {
                player.drop(journal, false);
            }
            sendLine(player, "[十二试炼] ", "已获得《十二试炼 · 冒险日志》！随时按 [J] 键或右键打开独立任务日志面板！", ChatFormatting.GOLD, ChatFormatting.YELLOW);
        }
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
        newData.putInt(NBT_BIRD_ENDING, oldData.getInt(NBT_BIRD_ENDING));
        newData.putBoolean(NBT_ENDING1_UNLOCKED, oldData.getBoolean(NBT_ENDING1_UNLOCKED));
        newData.putBoolean(NBT_ENDING2_UNLOCKED, oldData.getBoolean(NBT_ENDING2_UNLOCKED));
        newData.putBoolean(NBT_GIVEN_JOURNAL, oldData.getBoolean(NBT_GIVEN_JOURNAL));
    }

    public static void syncQuestToPlayer(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        ModNetwork.sendToPlayer(player, new QuestSyncPacket(
                data.getInt(NBT_BIRD_STORY_STAGE),
                data.getBoolean(NBT_INSPECTED_POT),
                data.getInt(NBT_BIRD_ENDING),
                data.getBoolean(NBT_ENDING1_UNLOCKED),
                data.getBoolean(NBT_ENDING2_UNLOCKED)
        ));
    }

    public static void advanceBirdStage(ServerPlayer player, int newStage) {
        CompoundTag data = player.getPersistentData();
        if (newStage > data.getInt(NBT_BIRD_STORY_STAGE)) {
            data.putInt(NBT_BIRD_STORY_STAGE, newStage);
            syncQuestToPlayer(player);
            sendLine(player, "[日志更新] ", "《十二试炼 · 冒险日志》已记录新章节！按 [J] 键查看详情。", ChatFormatting.GOLD, ChatFormatting.GRAY);
        }
    }

    public static void recordBirdEnding(ServerPlayer player, int ending) {
        CompoundTag data = player.getPersistentData();
        data.putInt(NBT_BIRD_STORY_STAGE, 6);
        data.putInt(NBT_BIRD_ENDING, ending);
        if (ending == 1) data.putBoolean(NBT_ENDING1_UNLOCKED, true);
        if (ending == 2) data.putBoolean(NBT_ENDING2_UNLOCKED, true);
        syncQuestToPlayer(player);
        String endName = (ending == 1) ? "结局一：重获自由的回旋舞" : "结局二：村庄的丰盛晚宴";
        sendLine(player, "[史册铭刻] ", "你已达成「" + endName + "」！按 [J] 键打开冒险日志永久重温你的结局！", ChatFormatting.AQUA, ChatFormatting.YELLOW);
    }

    @SubscribeEvent
    public static void onInteractVillager(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof Villager villager)) return;
        // 案板剧情里的围观村民不走前置投诉剧情
        if (villager.getTags().contains(CrazyBirdEntity.TAG_STORY_VILLAGER)) return;

        CompoundTag data = player.getPersistentData();
        int stage = data.getInt(NBT_BIRD_STORY_STAGE);

        if (stage == 0) {
            // Step 1: 到达村庄，村民投诉捣乱事件！
            data.putInt(NBT_BIRD_STORY_STAGE, 1);
            grantAdvancement(player, "crazy_bird/root");
            grantAdvancement(player, "crazy_bird/step1_village");
            syncQuestToPlayer(player);
            sendLine(player, "[焦急的村民] ", "「冒险者，你可算来了！最近村里老是有个怪东西在捣乱！」", ChatFormatting.GREEN, ChatFormatting.WHITE);
            sendLine(player, "[焦急的村民] ", "「农人的锅里被丢了鸟排泄物，地里的庄稼被啄得稀烂，连鸡圈都被拆散了！」", ChatFormatting.GREEN, ChatFormatting.WHITE);
            sendLine(player, "[剧情指引] ", "调查旁边冒热气的炼药锅，并搜集线索（羽毛×4、鸡蛋×2、小麦或小麦种子×4），集齐后再次右键村民回报！", ChatFormatting.YELLOW, ChatFormatting.GRAY);

            // 在村民附近放置一个可调查的“遭殃农人锅”并散落羽毛/鸡蛋线索（仅在空气位置放置，不破坏建筑）
            if (event.getLevel() instanceof ServerLevel sl) {
                BlockPos potPos = findNearbyAirSpot(sl, villager.blockPosition());
                if (potPos != null) {
                    sl.setBlockAndUpdate(potPos, Blocks.CAULDRON.defaultBlockState());
                    sl.sendParticles(ParticleTypes.CLOUD, potPos.getX() + 0.5, potPos.getY() + 1.0, potPos.getZ() + 0.5, 14, 0.3, 0.2, 0.3, 0.03);
                    sl.sendParticles(ParticleTypes.SNEEZE, potPos.getX() + 0.5, potPos.getY() + 1.1, potPos.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.02);
                    // 旁边散落现场线索（羽毛、鸡蛋、小麦）
                    sl.addFreshEntity(new ItemEntity(sl, potPos.getX() + 1.1, potPos.getY() + 0.4, potPos.getZ() + 0.5, new ItemStack(Items.FEATHER, 4)));
                    sl.addFreshEntity(new ItemEntity(sl, potPos.getX() - 0.6, potPos.getY() + 0.4, potPos.getZ() + 0.8, new ItemStack(Items.EGG, 2)));
                    sl.addFreshEntity(new ItemEntity(sl, potPos.getX() + 0.5, potPos.getY() + 0.4, potPos.getZ() - 0.8, new ItemStack(Items.WHEAT_SEEDS, 4)));
                }
                sl.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.2F, 1.0F);
            }
            event.setCanceled(true); // 首次对话不弹交易界面，专心看剧情
            return;
        }

        if (stage == 1) {
            boolean inspectedPot = data.getBoolean(NBT_INSPECTED_POT);
            boolean hasClues = countItem(player, Items.FEATHER) >= 4
                    && countItem(player, Items.EGG) >= 2
                    && (countItem(player, Items.WHEAT) + countItem(player, Items.WHEAT_SEEDS)) >= 4;

            if (!inspectedPot && !hasClues) {
                sendLine(player, "[焦急的村民] ", "「快去看看旁边那口被丢了排泄物的炼药锅，再把散落的羽毛、蛋壳（鸡蛋）和庄稼线索捡齐吧！」", ChatFormatting.GREEN, ChatFormatting.GRAY);
                event.setCanceled(true);
                return;
            }

            // Step 2 完成：顺着线索发现山林里的「沾血的飞羽」，解锁 Step 3 与大鸟对峙！
            data.putInt(NBT_BIRD_STORY_STAGE, 2);
            grantAdvancement(player, "crazy_bird/step2_clues");
            syncQuestToPlayer(player);
            sendLine(player, "[村民] ", "「这些巨大的羽毛、排泄物和蛋壳……果然是山里那只疯鸟干的！」", ChatFormatting.GREEN, ChatFormatting.WHITE);
            sendLine(player, "[线索发现] ", "你拨开沾满泥土的羽毛堆，竟在里面摸到了一根染血的飞羽……", ChatFormatting.RED, ChatFormatting.YELLOW);
            sendLine(player, "[剧情指引] ", "获得「沾血的飞羽」！找一片空地右键使用它，即可引出疯狂大鸟展开对峙！", ChatFormatting.GOLD, ChatFormatting.AQUA);

            ItemStack bloodiedFeather = new ItemStack(ModItems.BLOODIED_FEATHER.get());
            if (!player.getInventory().add(bloodiedFeather)) {
                player.drop(bloodiedFeather, false);
            }
            event.getLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.2F, 1.1F);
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
            data.putBoolean(NBT_INSPECTED_POT, true);
            syncQuestToPlayer(player);
            sendLine(player, "[调查现场] ", "「农人的锅里果然有一大坨白色鸟排泄物，还冒着热气！旁边散落着巨大的羽毛和被啄碎的庄稼……」", ChatFormatting.AQUA, ChatFormatting.WHITE);
            sendLine(player, "[剧情指引] ", "线索已收集！再次右键任意村民回报，即可顺藤摸瓜找到疯狂大鸟！", ChatFormatting.YELLOW, ChatFormatting.GRAY);

            ItemStack sample = new ItemStack(ModItems.BIRD_DROPPINGS.get());
            if (!player.getInventory().add(sample)) {
                player.drop(sample, false);
            }
            if (event.getLevel() instanceof ServerLevel sl) {
                BlockPos p = event.getPos();
                sl.sendParticles(ParticleTypes.SNEEZE, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 14, 0.3, 0.25, 0.3, 0.04);
                sl.playSound(null, p, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1.1F, 0.9F);
            }
            event.setCanceled(true);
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

    private static int countItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(item)) total += st.getCount();
        }
        return total;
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
