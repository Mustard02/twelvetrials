package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.entity.AbyssalWardenEntity;
import com.twelvetrials.bosses.entity.NemeanLionEntity;
import com.twelvetrials.bosses.fate.BossFate;
import com.twelvetrials.bosses.network.FateActionPacket;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.quest.QuestSnapshot;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 堕神线 × 新神线 服务端核心系统：
 *  - 战后【吞噬 / 净化】抉择处理
 *  - 4 大 Boss 掠夺主动技 + 新神「圣辉净化脉冲」（[R] 施放 / [G] 轮换）
 *  - 双层堕化反噬：常驻异化（味觉异化/粒子/癫狂潮汐）+ 主动「兽性负荷」过载反噬
 *  - 联机混队互动：
 *      · 「光暗双生」被动共鸣（10 格内同时有堕神与新神队友时：堕神负荷涨速 -20%、新神获迅捷）
 *      · 「圣辉镇魂」主动援护（新神 [R] 圣辉脉冲为附近堕神队友压制 -45 负荷并清除失明/反胃）
 *      · 「堕落新王」PvP 裁决模式（堕化 ≥3 可开启，新神对其造成 +25% 神圣破秽伤害）
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FateSystemEvents {
    private static final Map<UUID, Long> SKILL_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> MADNESS_TIMERS = new ConcurrentHashMap<>();

    public static void markPendingFate(ServerPlayer player, int bossBit, boolean openScreen) {
        CompoundTag data = player.getPersistentData();
        int bit = 1 << bossBit;
        if ((data.getInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK) & bit) != 0
                || (data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) & bit) != 0) {
            return;
        }
        data.putInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK,
                data.getInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK) | bit);
        CrazyBirdStoryEvents.syncQuestToPlayer(player);
        if (openScreen) {
            ModNetwork.sendOpenFateChoice(player, bossBit);
        }
    }

    public static void grantPurifySilent(ServerPlayer player, int bossBit) {
        CompoundTag data = player.getPersistentData();
        int bit = 1 << bossBit;
        if ((data.getInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK) & bit) != 0
                || (data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) & bit) != 0) {
            return;
        }
        data.putInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK, data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) | bit);
        data.putInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK, data.getInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK) & ~bit);
        BossFate fate = BossFate.byBit(bossBit);
        String title = fate != null ? fate.bossName : "试炼首领";
        CrazyBirdStoryEvents.syncQuestToPlayer(player, 3, "神性觉醒 · 宽恕" + title, "获得 1 点新神神格点（按 [J] → 神格查看）");
        player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.25F);
    }

    public static void handleAction(ServerPlayer player, int actionType, int param) {
        switch (actionType) {
            case FateActionPacket.ACTION_DEVOUR -> handleDevour(player, param);
            case FateActionPacket.ACTION_PURIFY -> handlePurify(player, param);
            case FateActionPacket.ACTION_CAST_SKILL -> handleCastSkill(player);
            case FateActionPacket.ACTION_CYCLE_SKILL -> handleCycleSkill(player);
            case FateActionPacket.ACTION_EQUIP_SKILL -> handleEquipSkill(player, param);
            case FateActionPacket.ACTION_UNLOCK_DIVINITY -> handleUnlockDivinity(player, param);
            case FateActionPacket.ACTION_TOGGLE_FALLEN_DUEL -> handleToggleFallenDuel(player);
        }
    }

    private static void handleDevour(ServerPlayer player, int bossBit) {
        BossFate fate = BossFate.byBit(bossBit);
        if (fate == null) return;
        CompoundTag data = player.getPersistentData();
        int mask = 1 << bossBit;
        if ((data.getInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK) & mask) != 0
                || (data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) & mask) != 0) {
            return;
        }
        data.putInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK, data.getInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK) | mask);
        data.putInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK, data.getInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK) & ~mask);
        data.putInt(CrazyBirdStoryEvents.NBT_EQUIPPED_BOSS_BIT, bossBit);

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.8, 0.8, 0.8, 0.15);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.6, 0.6, 0.6, 0.06);
        sl.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.1F, 0.7F);
        ModNetwork.sendSpeechBubble(player, "……" + fate.skillName + "，归我了。", 0xFF5566, 95);
        CrazyBirdStoryEvents.syncQuestToPlayer(player, 3, "吞噬残骸 · 堕化加深",
                "已掠夺「" + fate.skillName + "」并发生不可逆兽化（[R] 施放）");
        Act2StoryManager.onBossFateResolved(player, bossBit, true);
    }

    private static void handlePurify(ServerPlayer player, int bossBit) {
        BossFate fate = BossFate.byBit(bossBit);
        if (fate == null) return;
        CompoundTag data = player.getPersistentData();
        int mask = 1 << bossBit;
        if ((data.getInt(CrazyBirdStoryEvents.NBT_DEVOURED_MASK) & mask) != 0
                || (data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) & mask) != 0) {
            return;
        }
        data.putInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK, data.getInt(CrazyBirdStoryEvents.NBT_PURIFIED_MASK) | mask);
        data.putInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK, data.getInt(CrazyBirdStoryEvents.NBT_PENDING_FATE_MASK) & ~mask);

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 32, 0.7, 1.0, 0.7, 0.08);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.4, player.getZ(), 18, 0.6, 0.6, 0.6, 0.05);
        sl.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.2F, 1.3F);
        if (bossBit == BossFate.NEMEAN_LION.bit && !hasItem(player, ModItems.NEMEAN_GOLDEN_PELT.get())) {
            ItemStack pelt = new ItemStack(ModItems.NEMEAN_GOLDEN_PELT.get());
            if (!player.getInventory().add(pelt)) player.drop(pelt, false);
        } else if (bossBit == BossFate.ILLAGER_KING.bit && !hasItem(player, ModItems.WAR_GOD_BELT.get())) {
            ItemStack belt = new ItemStack(ModItems.WAR_GOD_BELT.get());
            if (!player.getInventory().add(belt)) player.drop(belt, false);
        }

        ModNetwork.sendSpeechBubble(player, "安息吧……" + fate.bossName + "。", 0xFFE6BE5A, 90);
        CrazyBirdStoryEvents.syncQuestToPlayer(player, 3, "净化超度 · 神性觉醒",
                "获得 1 点新神神格点（按 [J] → 神格加点）");
        Act2StoryManager.onBossFateResolved(player, bossBit, false);
    }

    private static boolean hasItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) return true;
        }
        return false;
    }

    private static void handleCycleSkill(ServerPlayer player) {
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        List<Integer> slots = new ArrayList<>();
        for (BossFate f : BossFate.values()) {
            if (s.hasDevoured(f.bit)) slots.add(f.bit);
        }
        if (s.divinityCount() > 0) {
            slots.add(-1); // 新神圣辉净化脉冲
        }
        if (slots.isEmpty()) {
            player.displayClientMessage(Component.literal("§7尚未觉醒任何异化或新神技能（击败试炼首领后抉择）"), true);
            return;
        }
        int cur = s.equippedBossBit();
        int idx = slots.indexOf(cur);
        int next = slots.get((idx + 1) % slots.size());
        player.getPersistentData().putInt(CrazyBirdStoryEvents.NBT_EQUIPPED_BOSS_BIT, next);
        CrazyBirdStoryEvents.syncQuestToPlayer(player);
        String name = (next == -1) ? "圣辉净化脉冲（新神）" : BossFate.byBit(next).skillName + "（堕神）";
        player.displayClientMessage(Component.literal("§6[技能切换] §f当前装备：§e" + name), true);
    }

    private static void handleEquipSkill(ServerPlayer player, int bossBit) {
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        if (bossBit == -1 && s.divinityCount() > 0) {
            player.getPersistentData().putInt(CrazyBirdStoryEvents.NBT_EQUIPPED_BOSS_BIT, -1);
        } else if (BossFate.byBit(bossBit) != null && s.hasDevoured(bossBit)) {
            player.getPersistentData().putInt(CrazyBirdStoryEvents.NBT_EQUIPPED_BOSS_BIT, bossBit);
        } else {
            return;
        }
        CrazyBirdStoryEvents.syncQuestToPlayer(player);
    }

    private static void handleUnlockDivinity(ServerPlayer player, int nodeBit) {
        if (nodeBit < 0 || nodeBit > 2) return;
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        if (s.hasDivinityNode(nodeBit) || s.availableDivinityPoints() <= 0) return;
        CompoundTag data = player.getPersistentData();
        data.putInt(CrazyBirdStoryEvents.NBT_DIVINITY_TREE_MASK,
                data.getInt(CrazyBirdStoryEvents.NBT_DIVINITY_TREE_MASK) | (1 << nodeBit));
        player.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.1F, 1.25F);
        CrazyBirdStoryEvents.syncQuestToPlayer(player, 2, "新神天赋觉醒",
                "已点亮「" + BossFate.divinityNodeName(nodeBit) + "」");
    }

    private static void handleToggleFallenDuel(ServerPlayer player) {
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        if (s.corruptionCount() < 3) {
            player.sendSystemMessage(Component.literal("§c[堕落新王] 需要至少吞噬 3 位旧神（堕化 ≥3）才能开启新王降临 PvP 裁决！"));
            return;
        }
        CompoundTag data = player.getPersistentData();
        boolean next = !data.getBoolean(CrazyBirdStoryEvents.NBT_FALLEN_DUEL_MODE);
        data.putBoolean(CrazyBirdStoryEvents.NBT_FALLEN_DUEL_MODE, next);
        ServerLevel sl = player.serverLevel();
        if (next) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 2));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0));
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 36, 1.2, 1.0, 1.2, 0.08);
            sl.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 1.0F, 0.85F);
            sl.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("§4§l【堕落新王】 §c" + player.getName().getString()
                            + " 解放了全部旧神权柄！新神队友对其造成 +25% 神圣裁决伤害！"), false);
            ModNetwork.sendSpeechBubble(player, "颤抖吧……新的旧神降临了！", 0xFF4455, 110);
        } else {
            player.sendSystemMessage(Component.literal("§7[堕落新王] 已收敛杀意，退出裁决对决状态。"));
        }
        CrazyBirdStoryEvents.syncQuestToPlayer(player);
    }

    private static void handleCastSkill(ServerPlayer player) {
        long now = System.currentTimeMillis();
        long readyAt = SKILL_COOLDOWNS.getOrDefault(player.getUUID(), 0L);
        if (now < readyAt) {
            double left = (readyAt - now) / 1000.0;
            player.displayClientMessage(Component.literal(String.format("§7技能冷却中 (%.1fs)", left)), true);
            return;
        }
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        int eq = s.equippedBossBit();

        // 若未装备堕神技且拥有新神资格 -> 释放「圣辉净化脉冲」
        if (eq == -1) {
            if (s.divinityCount() <= 0) {
                player.displayClientMessage(Component.literal("§7尚未拥有可释放的堕神或新神技能"), true);
                return;
            }
            castNewGodRadiance(player, s.hasDivinityNode(BossFate.DIV_RADIANCE));
            SKILL_COOLDOWNS.put(player.getUUID(), now + 9000L);
            return;
        }

        if (!s.hasDevoured(eq)) return;
        castDevouredBossSkill(player, eq, s);
        SKILL_COOLDOWNS.put(player.getUUID(), now + 5500L);
    }

    private static void castNewGodRadiance(ServerPlayer caster, boolean upgraded) {
        ServerLevel sl = caster.serverLevel();
        double range = upgraded ? 10.0 : 8.0;
        float healAmt = upgraded ? 8.0F : 5.0F;
        int suppressAmt = upgraded ? 45 : 25;

        sl.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.35F);
        for (int i = 0; i < 28; i++) {
            double a = (i / 28.0) * Math.PI * 2.0;
            sl.sendParticles(ParticleTypes.END_ROD,
                    caster.getX() + Math.cos(a) * range * 0.45, caster.getY() + 0.9, caster.getZ() + Math.sin(a) * range * 0.45,
                    1, 0, 0.2, 0, 0.05);
        }
        ModNetwork.sendSpeechBubble(caster, "「圣辉净化脉冲！」", 0xFFE6BE5A, 65);

        // 自身净化与微愈
        cleanseNegative(caster);
        caster.heal(healAmt);
        caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 0));

        // 附近队友：治疗 + 联机混队核心「圣辉镇魂」（帮堕神队友强压兽性负荷！）
        int calmedCount = 0;
        for (ServerPlayer ally : sl.getPlayers(p -> p != caster && p.distanceToSqr(caster) <= range * range)) {
            QuestSnapshot allySnap = CrazyBirdStoryEvents.buildSnapshot(ally);
            if (allySnap.fallenDuelMode()) {
                // 对开启「堕落新王」PvP 裁决的队友：神圣冲击！
                ally.hurt(caster.damageSources().playerAttack(caster), upgraded ? 12.0F : 8.0F);
                sl.sendParticles(ParticleTypes.FLASH, ally.getX(), ally.getY() + 1.0, ally.getZ(), 1, 0, 0, 0, 0);
                continue;
            }
            ally.heal(healAmt);
            cleanseNegative(ally);
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 0));
            if (allySnap.corruptionCount() > 0 && allySnap.beastLoad() > 0) {
                int newLoad = Math.max(0, allySnap.beastLoad() - suppressAmt);
                ally.getPersistentData().putInt(CrazyBirdStoryEvents.NBT_BEAST_LOAD, newLoad);
                CrazyBirdStoryEvents.syncQuestToPlayer(ally);
                spawnParticleBeam(sl, caster.position().add(0, 1.3, 0), ally.position().add(0, 1.3, 0));
                ModNetwork.sendSpeechBubble(ally, "唔……体内的兽性被压下去了！", 0xFF6EF08E, 80);
                ally.displayClientMessage(Component.literal("§a[圣辉镇魂] §f" + caster.getName().getString() + " 为你压制了 -" + suppressAmt + " 兽性负荷！"), true);
                calmedCount++;
            }
        }
        if (calmedCount > 0) {
            caster.sendSystemMessage(Component.literal("§6[光暗共鸣] §e你的圣辉净化脉冲稳住了 §b" + calmedCount + " §e名堕神队友的失控负荷！"));
        }

        // 灼烧周围敌怪
        List<Monster> mobs = sl.getEntitiesOfClass(Monster.class, caster.getBoundingBox().inflate(range));
        for (Monster m : mobs) {
            m.hurt(caster.damageSources().playerAttack(caster), upgraded ? 10.0F : 7.0F);
            Vec3 push = m.position().subtract(caster.position()).normalize();
            m.push(push.x * 0.7, 0.35, push.z * 0.7);
            m.hurtMarked = true;
        }
    }

    private static void castDevouredBossSkill(ServerPlayer caster, int bossBit, QuestSnapshot s) {
        ServerLevel sl = caster.serverLevel();
        Vec3 look = caster.getLookAngle().multiply(1, 0, 1).normalize();
        if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);

        switch (bossBit) {
            case 0 -> { // 灾厄之王：王者战吼斩
                sl.playSound(null, caster.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.1F, 1.1F);
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        caster.getX() + look.x * 2.2, caster.getY() + 1.2, caster.getZ() + look.z * 2.2,
                        4, 0.9, 0.2, 0.9, 0.0);
                ModNetwork.sendSpeechBubble(caster, "「王者战吼斩！」", 0xFF30D67A, 60);
                AABB box = caster.getBoundingBox().inflate(4.5, 1.5, 4.5).move(look.scale(1.8));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, en -> en != caster && en.isAlive())) {
                    if (e instanceof ServerPlayer sp && !shouldHitPlayer(caster, sp)) continue;
                    e.hurt(caster.damageSources().playerAttack(caster), 14.0F);
                    e.push(look.x * 1.1, 0.45, look.z * 1.1);
                    e.hurtMarked = true;
                }
            }
            case 1 -> { // 疯狂大鸟：大鸟转转转
                sl.playSound(null, caster.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1.3F, 1.5F);
                sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                        caster.getX(), caster.getY() + 1.1, caster.getZ(), 28, 1.8, 0.6, 1.8, 0.18);
                sl.sendParticles(ParticleTypes.CLOUD, caster.getX(), caster.getY() + 0.8, caster.getZ(), 18, 1.6, 0.3, 1.6, 0.08);
                ModNetwork.sendSpeechBubble(caster, "「大鸟转转转！！」", 0xFFE6BE5A, 60);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(4.5, 1.5, 4.5),
                        en -> en != caster && en.isAlive())) {
                    if (e instanceof ServerPlayer sp && !shouldHitPlayer(caster, sp)) continue;
                    Vec3 out = e.position().subtract(caster.position());
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() > 1e-4 ? h.normalize() : new Vec3(1, 0, 0);
                    e.hurt(caster.damageSources().playerAttack(caster), 11.0F);
                    e.push(h.x * 1.35, 0.62, h.z * 1.35);
                    e.hurtMarked = true;
                }
                caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            }
            case 2 -> { // 幽冥骨皇：冥焰骸骨冲击
                sl.playSound(null, caster.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.1F, 0.9F);
                ModNetwork.sendSpeechBubble(caster, "「冥焰骸骨冲击！」", 0xFF3AD4F2, 60);
                for (int step = 1; step <= 8; step++) {
                    Vec3 pt = caster.position().add(0, 1.2, 0).add(look.scale(step * 1.1));
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 5, 0.35, 0.3, 0.35, 0.03);
                    AABB hit = new AABB(pt.x - 1.1, pt.y - 1.2, pt.z - 1.1, pt.x + 1.1, pt.y + 1.2, pt.z + 1.1);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hit, en -> en != caster && en.isAlive())) {
                        if (e instanceof ServerPlayer sp && !shouldHitPlayer(caster, sp)) continue;
                        e.hurt(caster.damageSources().playerAttack(caster), 13.0F);
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
                    }
                }
            }
            case 3 -> { // 雷鳞守卫者：深海雷暴链
                sl.playSound(null, caster.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.0F, 1.2F);
                ModNetwork.sendSpeechBubble(caster, "「深海雷暴链！」", 0xFF6EEFFF, 60);
                List<LivingEntity> candidates = sl.getEntitiesOfClass(LivingEntity.class,
                        caster.getBoundingBox().inflate(12.0), en -> en != caster && en.isAlive()
                                && (en instanceof Monster || (en instanceof ServerPlayer sp && shouldHitPlayer(caster, sp))));
                candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(caster)));
                int maxHits = Math.min(3, candidates.size());
                Vec3 prev = caster.position().add(0, 1.2, 0);
                for (int i = 0; i < maxHits; i++) {
                    LivingEntity t = candidates.get(i);
                    t.hurt(caster.damageSources().playerAttack(caster), 12.0F);
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                    if (bolt != null) {
                        bolt.moveTo(t.getX(), t.getY(), t.getZ());
                        bolt.setVisualOnly(true);
                        sl.addFreshEntity(bolt);
                    }
                    spawnParticleBeam(sl, prev, t.position().add(0, 1.0, 0));
                    prev = t.position().add(0, 1.0, 0);
                }
            }
            case 4 -> { // 深渊监守者：深渊回声震爆（穿透魂青音波光束）
                Vec3 beamDir = caster.getLookAngle();
                beamDir = beamDir.lengthSqr() > 1e-4 ? beamDir.normalize() : look;
                sl.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.3F, 1.05F);
                ModNetwork.sendSpeechBubble(caster, "「深渊回声震爆！」", 0xFF38D4F0, 65);
                Vec3 origin = caster.getEyePosition().subtract(0.0, 0.25, 0.0);
                Set<UUID> hitIds = new HashSet<>();
                for (int step = 1; step <= 14; step++) {
                    Vec3 pt = origin.add(beamDir.scale(step * 1.1));
                    if (step % 2 == 0) {
                        sl.sendParticles(ParticleTypes.SONIC_BOOM, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                    sl.sendParticles(ParticleTypes.SCULK_SOUL, pt.x, pt.y, pt.z, 2, 0.18, 0.18, 0.18, 0.02);
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 3, 0.22, 0.22, 0.22, 0.02);
                    AABB hit = new AABB(pt.x - 1.15, pt.y - 1.15, pt.z - 1.15, pt.x + 1.15, pt.y + 1.15, pt.z + 1.15);
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hit, en -> en != caster && en.isAlive())) {
                        if (!hitIds.add(e.getUUID())) continue;
                        if (e instanceof ServerPlayer sp && !shouldHitPlayer(caster, sp)) continue;
                        e.hurt(caster.damageSources().playerAttack(caster), 15.0F);
                        e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
                        e.push(beamDir.x * 0.85, 0.28, beamDir.z * 0.85);
                        e.hurtMarked = true;
                    }
                }
            }
            case 5 -> { // 涅墨亚巨狮：金皮震天吼（护体减伤 + 震退狂狮咆哮）
                sl.playSound(null, caster.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.5F, 0.85F);
                sl.playSound(null, caster.blockPosition(), SoundEvents.ARMOR_EQUIP_GOLD, SoundSource.PLAYERS, 1.2F, 1.0F);
                ModNetwork.sendSpeechBubble(caster, "「金皮震天吼！」", 0xFFE6AE35, 65);
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 1));
                caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 1));
                sl.sendParticles(ParticleTypes.SONIC_BOOM, caster.getX(), caster.getY() + 1.2, caster.getZ(), 1, 0, 0, 0, 0);
                for (int i = 0; i < 20; i++) {
                    double a = (i / 20.0) * Math.PI * 2.0;
                    sl.sendParticles(ParticleTypes.FLAME,
                            caster.getX() + Math.cos(a) * 3.2, caster.getY() + 0.9, caster.getZ() + Math.sin(a) * 3.2,
                            1, 0, 0.15, 0, 0.04);
                }
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(5.5),
                        en -> en != caster && en.isAlive())) {
                    if (e instanceof ServerPlayer sp && !shouldHitPlayer(caster, sp)) continue;
                    Vec3 out = e.position().subtract(caster.position()).multiply(1, 0, 1);
                    Vec3 h = out.lengthSqr() > 1e-4 ? out.normalize() : new Vec3(1, 0, 0);
                    e.hurt(caster.damageSources().playerAttack(caster), 13.0F);
                    e.push(h.x * 1.25, 0.42, h.z * 1.25);
                    e.hurtMarked = true;
                }
            }
        }

        // 增加「兽性负荷」：若有新神队友在 10 格内共鸣，涨幅 -20%！
        int rawGain = 30 + s.corruptionCount() * 4;
        boolean hasNewGodAlly = !sl.getPlayers(p -> p != caster
                && p.distanceToSqr(caster) <= 100.0
                && CrazyBirdStoryEvents.buildSnapshot(p).divinityCount() > 0).isEmpty();
        int gain = hasNewGodAlly ? (int) (rawGain * 0.8) : rawGain;

        CompoundTag data = caster.getPersistentData();
        int load = Math.min(100, data.getInt(CrazyBirdStoryEvents.NBT_BEAST_LOAD) + gain);
        if (load >= 100) {
            // 触发「兽性过载反噬」
            data.putInt(CrazyBirdStoryEvents.NBT_BEAST_LOAD, 0);
            caster.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            caster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            float selfDmg = Math.max(0.0F, Math.min(caster.getHealth() - 1.0F, caster.getMaxHealth() * 0.1F));
            if (selfDmg > 0.5F) {
                caster.hurt(caster.damageSources().magic(), selfDmg);
            }
            sl.playSound(null, caster.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.3F, 0.65F);
            sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, caster.getX(), caster.getY() + 1.8, caster.getZ(), 14, 0.7, 0.5, 0.7, 0.04);
            ModNetwork.sendSpeechBubble(caster, "压不住旧神的躁动了……！！", 0xFFFF4455, 95);
            if (s.hasDevoured(BossFate.CRAZY_BIRD.bit)) {
                sl.playSound(null, caster.blockPosition(), SoundEvents.CHICKEN_HURT, SoundSource.PLAYERS, 1.6F, 1.4F);
                for (Animal a : sl.getEntitiesOfClass(Animal.class, caster.getBoundingBox().inflate(10.0))) {
                    Vec3 away = a.position().subtract(caster.position()).normalize();
                    a.push(away.x * 0.5, 0.25, away.z * 0.5);
                }
            }
            CrazyBirdStoryEvents.syncQuestToPlayer(caster, 2, "兽性负荷过载反噬！", "短暂失明与反胃（新神队友[R]可替你镇魂！）");
        } else {
            data.putInt(CrazyBirdStoryEvents.NBT_BEAST_LOAD, load);
            CrazyBirdStoryEvents.syncQuestToPlayer(caster);
            if (hasNewGodAlly) {
                caster.displayClientMessage(Component.literal("§e[光暗双生] 队友新神光环压制了负荷涨幅 (" + load + "/100)"), true);
            }
        }
    }

    private static boolean shouldHitPlayer(ServerPlayer caster, ServerPlayer target) {
        QuestSnapshot cs = CrazyBirdStoryEvents.buildSnapshot(caster);
        QuestSnapshot ts = CrazyBirdStoryEvents.buildSnapshot(target);
        return cs.fallenDuelMode() || ts.fallenDuelMode();
    }

    private static void cleanseNegative(ServerPlayer p) {
        p.removeEffect(MobEffects.CONFUSION);
        p.removeEffect(MobEffects.BLINDNESS);
        p.removeEffect(MobEffects.WEAKNESS);
        p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        p.removeEffect(MobEffects.WITHER);
    }

    private static void spawnParticleBeam(ServerLevel sl, Vec3 from, Vec3 to) {
        for (int i = 0; i <= 12; i++) {
            double t = i / 12.0;
            Vec3 p = from.lerp(to, t);
            sl.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.04, 0.04, 0.04, 0.0);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            ModNetwork.sendPlayerVisualsTo(viewer, target);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;

        ServerLevel sl = player.serverLevel();
        CompoundTag data = player.getPersistentData();
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        int corr = s.corruptionCount();
        int div = s.divinityCount();

        // 1. 兽性负荷自然衰减
        int load = s.beastLoad();
        if (load > 0) {
            int decay = corr >= 3 ? 2 : 3;
            int next = Math.max(0, load - decay);
            data.putInt(CrazyBirdStoryEvents.NBT_BEAST_LOAD, next);
            CrazyBirdStoryEvents.syncQuestToPlayer(player);
        }

        // 2. 常驻气场粒子
        if (corr >= 2) {
            sl.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.35, 0.5, 0.35, 0.01);
        }
        if (s.fallenDuelMode()) {
            sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 3, 0.45, 0.5, 0.45, 0.02);
        } else if (corr == 0 && div >= 1) {
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.8, player.getZ(), 1, 0.35, 0.25, 0.35, 0.01);
        }

        // 3. 新神「灵动」疾跑微加速
        if (s.hasDivinityNode(BossFate.DIV_SWIFT) && player.isSprinting()) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, false, false));
        }

        // 4. 联机混队被动「光暗双生」
        if (div > 0 && corr == 0) {
            boolean nearCorrupted = !sl.getPlayers(p -> p != player
                    && p.distanceToSqr(player) <= 100.0
                    && CrazyBirdStoryEvents.buildSnapshot(p).corruptionCount() > 0).isEmpty();
            if (nearCorrupted) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, false, false));
            }
        }

        // 5. 堕化 >= 3：「癫狂潮汐」（每 ~75 秒痛并强着！）
        if (corr >= 3) {
            int timer = MADNESS_TIMERS.getOrDefault(player.getUUID(), 0) + 1;
            if (timer >= 75) {
                MADNESS_TIMERS.put(player.getUUID(), 0);
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 65, 0));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 1));
                sl.playSound(null, player.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.9F, 0.7F);
                ModNetwork.sendSpeechBubble(player, "……脑海里的低语又来了，但力量好强！", 0xFFFF5566, 85);
                player.displayClientMessage(Component.literal("§c[癫狂潮汐] §e短暂失明/反胃，期间攻击力大幅提升！"), true);
            } else {
                MADNESS_TIMERS.put(player.getUUID(), timer);
            }
        }
    }

    @SubscribeEvent
    public static void onEatFood(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getItem().isEdible()) return;
        QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(player);
        FoodProperties fp = event.getItem().getFoodProperties(player);

        // §4.4 机制级叙事彩蛋：父母留下的「温热的干粮」
        if (Act2StoryManager.isParentsRation(event.getItem())) {
            ServerLevel sl = player.serverLevel();
            if (s.corruptionCount() == 0) {
                sl.playSound(null, player.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 0.7F, 1.1F);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.3, player.getZ(), 5, 0.3, 0.3, 0.3, 0.02);
                player.displayClientMessage(Component.literal("§6§o干粮早已冷硬，却依然带着麦香与家里的炉火味。"), true);
            } else {
                applyCookedFoodPenalty(player, fp);
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 55, 0));
                sl.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.8F, 0.75F);
                String bitter = "你咬下父母留给你的干粮，却只尝到一股令人作呕的铁锈与苦味。";
                player.displayClientMessage(Component.literal("§4§o" + bitter), true);
                player.sendSystemMessage(Component.literal("§4§o" + bitter));
                ModNetwork.sendSpeechBubble(player, "……怎么全是铁锈味……", 0xAA3344, 75);
            }
            return;
        }

        if (s.corruptionCount() <= 0) return;

        var item = event.getItem().getItem();
        if (item == Items.ROTTEN_FLESH || item == Items.BEEF || item == Items.PORKCHOP || item == Items.CHICKEN || item == Items.MUTTON) {
            player.removeEffect(MobEffects.HUNGER);
            player.getFoodData().eat(2, 0.4F);
            player.displayClientMessage(Component.literal("§6[异化味觉] 血肉的味道意外地甘甜……"), true);
        } else if (item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP || item == Items.COOKED_CHICKEN || item == Items.BREAD) {
            applyCookedFoodPenalty(player, fp);
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 45, 0));
            player.displayClientMessage(Component.literal("§7[异化味觉] 熟食效率 -40%，尝起来像灰烬一样令人反胃……"), true);
        }
    }

    private static void applyCookedFoodPenalty(ServerPlayer player, FoodProperties fp) {
        if (fp == null) return;
        int nutPenalty = Math.max(1, Math.round(fp.getNutrition() * 0.4F));
        float satPenalty = fp.getNutrition() * fp.getSaturationModifier() * 2.0F * 0.4F;
        player.getFoodData().setFoodLevel(Math.max(0, player.getFoodData().getFoodLevel() - nutPenalty));
        player.getFoodData().setSaturation(Math.max(0.0F, player.getFoodData().getSaturationLevel() - satPenalty));
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        // 新神灵动天赋：摔落伤害减半
        if (event.getEntity() instanceof ServerPlayer victim && event.getSource().is(DamageTypeTags.IS_FALL)) {
            if (CrazyBirdStoryEvents.buildSnapshot(victim).hasDivinityNode(BossFate.DIV_SWIFT)) {
                event.setAmount(event.getAmount() * 0.5F);
            }
        }
        // 新神对「堕落新王」队友造成 +25% 神圣破秽伤害（含英勇节点额外 +15%）
        if (event.getEntity() instanceof ServerPlayer victim && event.getSource().getEntity() instanceof ServerPlayer attacker) {
            QuestSnapshot vs = CrazyBirdStoryEvents.buildSnapshot(victim);
            QuestSnapshot as = CrazyBirdStoryEvents.buildSnapshot(attacker);
            if (vs.fallenDuelMode() && as.divinityCount() > 0) {
                float mult = as.hasDivinityNode(BossFate.DIV_VALOR) ? 1.40F : 1.25F;
                event.setAmount(event.getAmount() * mult);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof AbyssalWardenEntity warden && !warden.level().isClientSide()
                && warden.level() instanceof ServerLevel sl) {
            Set<ServerPlayer> recipients = new LinkedHashSet<>();
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                recipients.add(killer);
            }
            for (ServerPlayer nearby : sl.getPlayers(p -> p.distanceToSqr(warden) <= 56.0 * 56.0)) {
                recipients.add(nearby);
            }
            for (ServerPlayer p : recipients) {
                markPendingFate(p, BossFate.ABYSSAL_WARDEN.bit, true);
            }
        }
        if (event.getEntity() instanceof NemeanLionEntity lion && !lion.level().isClientSide()
                && lion.level() instanceof ServerLevel sl) {
            Set<ServerPlayer> recipients = new LinkedHashSet<>();
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                recipients.add(killer);
            }
            for (ServerPlayer nearby : sl.getPlayers(p -> p.distanceToSqr(lion) <= 56.0 * 56.0)) {
                recipients.add(nearby);
            }
            for (ServerPlayer p : recipients) {
                markPendingFate(p, BossFate.NEMEAN_LION.bit, true);
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            QuestSnapshot s = CrazyBirdStoryEvents.buildSnapshot(killer);
            if (s.hasDivinityNode(BossFate.DIV_VALOR)) {
                killer.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 0));
            }
        }
    }
}
