package com.twelvetrials.bosses.event;

import com.mojang.brigadier.CommandDispatcher;
import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.world.CrazyBirdVillageBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 模组指令集：
 *  - /twelvetrials build_village      一键生成疯狂大鸟剧情村庄「翠羽村」
 *  - /twelvetrials reset_bird_story   重置疯狂大鸟剧情进度与结局记录（便于重玩双结局）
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
        );
    }
}
