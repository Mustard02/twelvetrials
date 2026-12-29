package com.twelvetrials.bosses.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.quest.VillageQuests;
import com.twelvetrials.bosses.world.CrazyBirdVillageBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 模组指令集：
 *  - /twelvetrials build_village              一键生成疯狂大鸟剧情村庄「翠羽村」
 *  - /twelvetrials spawn_farmer               在面前召唤老农福伯
 *  - /twelvetrials reset_bird_story           重置疯狂大鸟剧情进度与结局
 *  - /twelvetrials fate_choice <bird|illager|nether|thunder|warden|lion>  直接弹出对应 Boss 的堕神/新神抉择
 *  - /twelvetrials fallen_duel                切换「堕落新王」PvP 裁决模式（需堕化 ≥3）
 *  - /twelvetrials reset_fate                 重置双路线堕化/神性进度
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("twelvetrials")
                .then(Commands.literal("build_village")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            CrazyBirdVillageBuilder.buildStoryVillage(player.serverLevel(), player.blockPosition(), player);
                            return 1;
                        }))
                .then(Commands.literal("spawn_farmer")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
                            CrazyBirdVillageBuilder.spawnQuestFarmer(
                                    player.serverLevel(),
                                    pos.getX() + 0.5,
                                    pos.getY() + 0.1,
                                    pos.getZ() + 0.5,
                                    player.getYRot() + 180.0F
                            );
                            player.sendSystemMessage(Component.literal("[十二试炼] ")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                    .append(Component.literal("已召唤无敌驻守的「焦急的老农 · 福伯」！右键他即可开启疯狂大鸟剧情。")
                                            .withStyle(ChatFormatting.GREEN)));
                            return 1;
                        }))
                .then(Commands.literal("reset_bird_story")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            CompoundTag data = player.getPersistentData();
                            data.putInt(CrazyBirdStoryEvents.NBT_BIRD_STORY_STAGE, 0);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_INSPECTED_POT, false);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_TALKED_LI, false);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_TALKED_ZHAO, false);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_TALKED_WANG, false);
                            data.putInt(CrazyBirdStoryEvents.NBT_BIRD_ENDING, 0);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_ENDING1_UNLOCKED, false);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_ENDING2_UNLOCKED, false);
                            CrazyBirdStoryEvents.syncQuestToPlayer(player);
                            player.sendSystemMessage(Component.literal("[十二试炼] ")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                    .append(Component.literal("疯狂大鸟剧情进度与双结局记录已重置！按 [J] 查看日志，右键老农福伯即可重新体验。")
                                            .withStyle(ChatFormatting.YELLOW)));
                            return 1;
                        }))
                .then(Commands.literal("fate_choice")
                        .then(Commands.argument("boss", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String key = StringArgumentType.getString(ctx, "boss");
                                    BossFate fate = BossFate.byCmdKey(key);
                                    if (fate == null) {
                                        player.sendSystemMessage(Component.literal("§c用法：/twelvetrials fate_choice <bird|illager|nether|thunder|warden|lion>"));
                                        return 0;
                                    }
                                    // 若已抉择过，先允许重新测试该 Boss
                                    CompoundTag data = player.getPersistentData();
                                    int bit = 1 << fate.bit;
                                    data.putInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK, data.getInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK) & ~bit);
                                    data.putInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK, data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) & ~bit);
                                    FateSystemEvents.markPendingFate(player, fate.bit, true);
                                    return 1;
                                })))
                .then(Commands.literal("fallen_duel")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            FateSystemEvents.handleAction(player, com.twelvetrials.bosses.network.FateActionPacket.ACTION_TOGGLE_FALLEN_DUEL, 0);
                            return 1;
                        }))
                .then(Commands.literal("set_main_stage")
                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 15))
                                .executes(ctx -> {
                                    int st = IntegerArgumentType.getInteger(ctx, "stage");
                                    if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
                                        CrazyBirdStoryEvents.setMainStoryStage(player, st, true);
                                    } else {
                                        for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                                            CrazyBirdStoryEvents.setMainStoryStage(p, st, true);
                                        }
                                    }
                                    return 1;
                                })))
                .then(Commands.literal("side_quest")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("questId", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            String qid = StringArgumentType.getString(ctx, "questId");
                                            return VillageQuests.interact(target, qid) ? 1 : 0;
                                        })))
                        .then(Commands.argument("questId", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String qid = StringArgumentType.getString(ctx, "questId");
                                    return VillageQuests.interact(player, qid) ? 1 : 0;
                                })))
                .then(Commands.literal("scene")
                        .then(Commands.argument("action", StringArgumentType.word())
                                .executes(ctx -> {
                                    String action = StringArgumentType.getString(ctx, "action");
                                    return StorySceneDirector.executeAction(ctx.getSource().getLevel(), action) ? 1 : 0;
                                })))
                .then(Commands.literal("reset_village_quests")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            CompoundTag data = player.getPersistentData();
                            data.putInt(CrazyBirdStoryEvents.NBT_VILLAGE_ACCEPTED_MASK, 0);
                            data.putInt(CrazyBirdStoryEvents.NBT_VILLAGE_COMPLETED_MASK, 0);
                            CrazyBirdStoryEvents.syncQuestToPlayer(player);
                            player.sendSystemMessage(Component.literal("[十二试炼] ")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                    .append(Component.literal("城镇支线委托进度已重置！").withStyle(ChatFormatting.YELLOW)));
                            return 1;
                        }))
                .then(Commands.literal("reset_fate")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            CompoundTag data = player.getPersistentData();
                            data.putInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK, 0);
                            data.putInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK, 0);
                            data.putInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK, 0);
                            data.putInt(CrazyBirdStoryEvents.NBT_BEAST_LOAD, 0);
                            data.putInt(CrazyBirdStoryEvents.NBT_EQUIPPED_BOSS_BIT, -1);
                            data.putInt(CrazyBirdStoryEvents.NBT_DIVINITY_TREE_MASK, 0);
                            data.putBoolean(CrazyBirdStoryEvents.NBT_FALLEN_DUEL_MODE, false);
                            CrazyBirdStoryEvents.syncQuestToPlayer(player);
                            player.sendSystemMessage(Component.literal("[十二试炼] ")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                                    .append(Component.literal("双路线（堕神/新神）全部状态与兽化外观已重置！")
                                            .withStyle(ChatFormatting.YELLOW)));
                            return 1;
                        }))
        );
    }
}
