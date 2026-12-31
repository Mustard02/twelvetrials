package com.twelvetrials.bosses.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.music.CathedralScores;
import com.twelvetrials.bosses.music.PipeOrganMusicManager;
import com.twelvetrials.bosses.quest.VillageQuests;
import com.twelvetrials.bosses.world.Act2WorldBuilder;
import com.twelvetrials.bosses.world.CrazyBirdVillageBuilder;
import com.twelvetrials.bosses.world.PipeOrganBuilder;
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
                .then(Commands.literal("build_organ")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            var dir = player.getDirection();
                            BlockPos consolePos = player.blockPosition().relative(dir, 5);
                            PipeOrganBuilder.buildOrganAt(player.serverLevel(), consolePos, dir.getOpposite(), true);
                            player.sendSystemMessage(Component.literal("§6[圣殿管风琴] §a已在面前建成单区块 3D 立体声管风琴并召唤「圣殿风琴师 · 塞巴斯蒂安」！\n§7默认循环演奏：§e巴赫《G小调小赋格》BWV 578§7（右键风琴师或谱架即可点歌、切钢琴/管风琴音色！）"));
                            return 1;
                        }))
                .then(Commands.literal("organ")
                        .then(Commands.literal("sanctuary")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    BlockPos p = PipeOrganBuilder.buildInHeliosSanctuary(ctx.getSource().getLevel());
                                    ctx.getSource().sendSuccess(() -> Component.literal("§6[圣殿管风琴] §a已在赫拉圣城主圣殿后殿 (" + p.getX() + ", " + p.getY() + ", " + p.getZ() + ") 建成管风琴并开始演奏 BWV 578！"), false);
                                    return 1;
                                }))
                        .then(Commands.literal("play")
                                .then(Commands.argument("song", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                            PipeOrganMusicManager.OrganInstance inst = PipeOrganMusicManager.findNearestOrgan(sp.serverLevel(), sp.blockPosition(), 96.0);
                                            if (inst == null) {
                                                sp.sendSystemMessage(Component.literal("§c附近未找到管风琴，请先执行 /twelvetrials build_organ。"));
                                                return 0;
                                            }
                                            CathedralScores.Song song = CathedralScores.byId(StringArgumentType.getString(ctx, "song"));
                                            PipeOrganMusicManager.playSong(sp.serverLevel(), inst, song.id());
                                            sp.sendSystemMessage(Component.literal("§6[圣殿管风琴] §f开始演奏：§e《" + song.title() + "》§7（" + song.composer() + "）"));
                                            return 1;
                                        })))
                        .then(Commands.literal("stop").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            PipeOrganMusicManager.OrganInstance inst = PipeOrganMusicManager.findNearestOrgan(sp.serverLevel(), sp.blockPosition(), 96.0);
                            if (inst == null) return 0;
                            PipeOrganMusicManager.setPlaying(sp.serverLevel(), inst, false);
                            sp.sendSystemMessage(Component.literal("§7[圣殿管风琴] 已暂停演奏。"));
                            return 1;
                        }))
                        .then(Commands.literal("mode")
                                .then(Commands.argument("timbre", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                            PipeOrganMusicManager.OrganInstance inst = PipeOrganMusicManager.findNearestOrgan(sp.serverLevel(), sp.blockPosition(), 96.0);
                                            if (inst == null) return 0;
                                            String t = StringArgumentType.getString(ctx, "timbre");
                                            var mode = "piano".equalsIgnoreCase(t) ? PipeOrganMusicManager.InstrumentMode.PIANO : PipeOrganMusicManager.InstrumentMode.ORGAN;
                                            PipeOrganMusicManager.setMode(sp.serverLevel(), inst, mode);
                                            sp.sendSystemMessage(Component.literal("§6[圣殿管风琴] §f音色已切换为：§e" + mode.label));
                                            return 1;
                                        })))
                        .then(Commands.literal("loop")
                                .then(Commands.argument("mode", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                            PipeOrganMusicManager.OrganInstance inst = PipeOrganMusicManager.findNearestOrgan(sp.serverLevel(), sp.blockPosition(), 96.0);
                                            if (inst == null) return 0;
                                            String m = StringArgumentType.getString(ctx, "mode");
                                            var loop = "playlist".equalsIgnoreCase(m) ? PipeOrganMusicManager.LoopMode.PLAYLIST : PipeOrganMusicManager.LoopMode.SINGLE;
                                            PipeOrganMusicManager.setLoopMode(sp.serverLevel(), inst, loop);
                                            sp.sendSystemMessage(Component.literal("§6[圣殿管风琴] §f循环模式已切换为：§e" + loop.label));
                                            return 1;
                                        }))))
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
                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 35))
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
                .then(Commands.literal("act2")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("build").executes(ctx -> {
                            boolean built = Act2WorldBuilder.ensureBuilt(ctx.getSource().getLevel(), false);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    built ? "§a[第二大幕] 灰烬驿道、圣阳裂谷与断翼军营已构建完成！"
                                            : "§e[第二大幕] 场景地标已存在（如需重建请用 /twelvetrials act2 rebuild）。"), false);
                            return 1;
                        }))
                        .then(Commands.literal("rebuild").executes(ctx -> {
                            Act2WorldBuilder.ensureBuilt(ctx.getSource().getLevel(), true);
                            ctx.getSource().sendSuccess(() -> Component.literal("§a[第二大幕] 全部场景地标已强制重建！"), false);
                            return 1;
                        }))
                        .then(Commands.literal("start").executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            if (p.getInventory().countItem(net.minecraft.world.item.Items.BREAD) == 0) {
                                p.getInventory().add(Act2StoryManager.createParentsRation());
                            }
                            p.teleportTo(0.5, 65.1, 166.5);
                            p.setYRot(0.0F);
                            Act2StoryManager.enterAct2Stage(ctx.getSource().getServer(), 20);
                            return 1;
                        }))
                        .then(Commands.literal("goto_1").executes(ctx -> jumpAct2(ctx.getSource(), 20, 0.5, 65.1, 166.5, 0.0F)))
                        .then(Commands.literal("goto_2").executes(ctx -> jumpAct2(ctx.getSource(), 23, 76.5, 65.1, 192.5, -90.0F)))
                        .then(Commands.literal("goto_3").executes(ctx -> jumpAct2(ctx.getSource(), 25, -60.5, 65.1, 246.5, 45.0F)))
                        .then(Commands.literal("goto_4").executes(ctx -> jumpAct2(ctx.getSource(), 28, -106.5, 65.1, 286.5, 45.0F)))
                        .then(Commands.literal("goto_5").executes(ctx -> jumpAct2(ctx.getSource(), 31, 28.5, 65.1, 276.5, 0.0F)))
                        .then(Commands.literal("enter")
                                .then(Commands.argument("stage", IntegerArgumentType.integer(20, 35))
                                        .executes(ctx -> {
                                            int st = IntegerArgumentType.getInteger(ctx, "stage");
                                            Act2StoryManager.enterAct2Stage(ctx.getSource().getServer(), st);
                                            return 1;
                                        })))
                        .then(Commands.literal("reset").executes(ctx -> {
                            Act2StoryManager.clearAct2Mobs(ctx.getSource().getLevel());
                            for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                                p.getPersistentData().putInt(CrazyBirdStoryEvents.NBT_ACT2_FLAGS, 0);
                                CrazyBirdStoryEvents.setMainStoryStage(p, 15, false);
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("§e[第二大幕] 实体与标记已重置回序章完结状态。"), false);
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

    private static int jumpAct2(CommandSourceStack src, int stage, double x, double y, double z, float yaw) {
        try {
            ServerPlayer p = src.getPlayerOrException();
            if (p.getInventory().countItem(net.minecraft.world.item.Items.BREAD) == 0) {
                p.getInventory().add(Act2StoryManager.createParentsRation());
            }
            if (stage == 28) {
                Act2StoryManager.giveUniqueStoryItem(p, Act2StoryManager.createLionCrystalShard(), "lion_crystal_shard");
            } else if (stage == 31) {
                Act2StoryManager.giveUniqueStoryItem(p, Act2StoryManager.createSilverDragonBadge(), "silver_dragon_badge");
            }
            Act2WorldBuilder.ensureBuilt(p.serverLevel(), false);
            if (stage == 23) {
                Act2WorldBuilder.ensureCrazyBirdVillage(p.serverLevel());
            }
            p.teleportTo(x, y, z);
            p.setYRot(yaw);
            Act2StoryManager.enterAct2Stage(src.getServer(), stage);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }
}
