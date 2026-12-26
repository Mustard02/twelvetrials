package com.twelvetrials.bosses.event;

import com.twelvetrials.bosses.entity.IllagerKingEntity;
import com.twelvetrials.bosses.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 起始城镇主线过场导演：负责第三幕广场袭村排布、空气墙封锁、全镇村民集结排队、
 * 父母真实倒地、灾厄之王静默撤离（discard 而非 kill，绝不误触发死亡/掉装/Boss 击杀判定）及黎明归位。
 */
public final class StorySceneDirector {
    private StorySceneDirector() {}

    public record HomePos(double x, double y, double z, float yaw) {}
    public record CaptiveSlot(String npcName, double x, double y, double z, float yaw) {}

    // 全部 19 位 CustomNPCs 常驻坐标（与 build_npcs_and_dialogs.py 严格一致）
    public static final Map<String, HomePos> HOME_POSITIONS = Map.ofEntries(
            Map.entry("艾琳", new HomePos(-4.5, 90.0, -72.5, -20.0F)),
            Map.entry("铁锤 · 巴洛", new HomePos(-61.5, 75.0, 20.5, -90.0F)),
            Map.entry("老林 · 托姆", new HomePos(-69.5, 75.0, -17.5, -90.0F)),
            Map.entry("老麦穗 · 格雷", new HomePos(-59.5, 69.0, 78.5, -90.0F)),
            Map.entry("玛莎婶", new HomePos(-83.5, 69.0, 84.5, 0.0F)),
            Map.entry("塞勒涅", new HomePos(-27.5, 75.0, -24.5, 0.0F)),
            Map.entry("酒桶 · 汉克", new HomePos(58.5, 75.0, 19.5, 180.0F)),
            Map.entry("菲奥娜", new HomePos(53.5, 75.0, 14.5, -90.0F)),
            Map.entry("奥古斯都", new HomePos(64.5, 75.0, -18.5, 180.0F)),
            Map.entry("雷昂", new HomePos(68.5, 85.0, -68.5, 0.0F)),
            Map.entry("加雷斯", new HomePos(-3.5, 65.0, 120.5, 0.0F)),
            Map.entry("老磨坊主 · 科林", new HomePos(56.5, 65.0, 77.5, 180.0F)),
            Map.entry("独眼 · 哈维", new HomePos(82.5, 65.0, 90.5, 0.0F)),
            Map.entry("薇薇安", new HomePos(8.5, 75.0, 24.5, 135.0F)),
            Map.entry("剑客 · 艾瑞克", new HomePos(-55.5, 75.0, 22.5, 90.0F)),
            Map.entry("父亲 · 亚瑟", new HomePos(-29.5, 75.0, 20.5, 90.0F)),
            Map.entry("母亲 · 克拉拉", new HomePos(-31.5, 75.0, 22.5, 90.0F)),
            Map.entry("养猪的 · 老周", new HomePos(-33.5, 69.0, 80.5, 180.0F)),
            Map.entry("村医 · 梅琳达", new HomePos(31.5, 75.0, 20.5, -90.0F))
    );

    // 喷泉南侧干燥开阔石板广场 (喷泉中心 (0, 75, 26)，水池半径 ~6.8，南缘 Z=33)
    private static final double BOSS_X = 0.5, BOSS_Y = 75.0, BOSS_Z = 35.0;
    private static final double FATHER_X = -1.5, FATHER_Y = 75.0, FATHER_Z = 38.5;
    private static final double MOTHER_X = 2.5, MOTHER_Y = 75.0, MOTHER_Z = 38.5;

    private static final List<CaptiveSlot> CAPTIVE_LINEUP = List.of(
            // 前排中央：主角父母
            new CaptiveSlot("父亲 · 亚瑟", FATHER_X, FATHER_Y, FATHER_Z, 180.0F),
            new CaptiveSlot("母亲 · 克拉拉", MOTHER_X, MOTHER_Y, MOTHER_Z, 180.0F),
            // 中排：两侧工匠与城镇熟面孔
            new CaptiveSlot("铁锤 · 巴洛", -8.5, 75.0, 39.5, 180.0F),
            new CaptiveSlot("剑客 · 艾瑞克", -6.0, 75.0, 39.5, 180.0F),
            new CaptiveSlot("老林 · 托姆", -3.5, 75.0, 39.5, 180.0F),
            new CaptiveSlot("村医 · 梅琳达", 4.5, 75.0, 39.5, 180.0F),
            new CaptiveSlot("酒桶 · 汉克", 7.0, 75.0, 39.5, 180.0F),
            new CaptiveSlot("菲奥娜", 9.5, 75.0, 39.5, 180.0F),
            // 后排：商人与乡邻
            new CaptiveSlot("薇薇安", -8.5, 75.0, 41.5, 180.0F),
            new CaptiveSlot("老麦穗 · 格雷", -6.0, 75.0, 41.5, 180.0F),
            new CaptiveSlot("玛莎婶", -3.5, 75.0, 41.5, 180.0F),
            new CaptiveSlot("养猪的 · 老周", 4.5, 75.0, 41.5, 180.0F),
            new CaptiveSlot("奥古斯都", 7.0, 75.0, 41.5, 180.0F),
            new CaptiveSlot("老磨坊主 · 科林", 9.5, 75.0, 41.5, 180.0F)
    );

    public static final Set<String> PARENTS_NAMES = Set.of("父亲 · 亚瑟", "母亲 · 克拉拉");

    public static boolean executeAction(ServerLevel sl, String action) {
        return switch (action) {
            case "setup_plaza_raid" -> {
                setupPlazaRaid(sl);
                yield true;
            }
            case "parents_fall" -> {
                parentsFall(sl);
                yield true;
            }
            case "boss_retreat" -> {
                bossRetreat(sl);
                yield true;
            }
            case "restore_villagers_dawn" -> {
                restoreVillagers(sl, false);
                yield true;
            }
            case "reset_all_npcs" -> {
                resetAllNpcs(sl);
                yield true;
            }
            default -> false;
        };
    }

    public static String getCustomNpcName(Entity entity) {
        if (entity == null || !isCustomNpc(entity)) return "";
        try {
            CompoundTag tag = new CompoundTag();
            entity.saveWithoutId(tag);
            if (tag.contains("Name")) {
                return tag.getString("Name");
            }
        } catch (Exception ignored) {
        }
        return entity.getName().getString();
    }

    public static boolean isCustomNpc(Entity entity) {
        if (entity == null) return false;
        var key = EntityType.getKey(entity.getType());
        return key != null && "customnpcs".equals(key.getNamespace()) && "customnpc".equals(key.getPath());
    }

    private static List<Entity> findAllTownNpcs(ServerLevel sl) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : sl.getAllEntities()) {
            if (isCustomNpc(e)) {
                out.add(e);
            }
        }
        return out;
    }

    private static void setupPlazaRaid(ServerLevel sl) {
        // 1. 广场四周铺设透明空气墙（仅替换空气方块，不破坏建筑/摊位/西侧潜行小巷 X=-45）
        setPlazaBarriers(sl, true);

        // 2. 静默清理旧过场 Boss 与卫兵（绝不使用 /kill）
        discardTagged(sl, Set.of("tt_raid_boss", "tt_raid_guard"), false);

        // 3. 在喷泉正南方干燥石板上召唤灾厄之王与两名卫兵（面向南，压制排队村民）
        IllagerKingEntity king = ModEntities.ILLAGER_KING.get().create(sl);
        if (king != null) {
            king.moveTo(BOSS_X, BOSS_Y, BOSS_Z, 0.0F, 0.0F);
            king.setYHeadRot(0.0F);
            king.setYBodyRot(0.0F);
            king.setNoAi(true);
            king.setInvulnerable(true);
            king.setPersistenceRequired();
            king.setCustomName(Component.literal("§4§l灾厄之王"));
            king.setCustomNameVisible(true);
            king.addTag("tt_raid_boss");
            sl.addFreshEntity(king);
        }

        spawnRaidGuard(sl, -4.5, BOSS_Y, BOSS_Z);
        spawnRaidGuard(sl, 5.5, BOSS_Y, BOSS_Z);

        // 4. 全镇村民集结跪伏在广场排队（animState=1: SIT / 跪伏，returnToStart=false）
        List<Entity> npcs = findAllTownNpcs(sl);
        for (CaptiveSlot slot : CAPTIVE_LINEUP) {
            for (Entity npc : npcs) {
                if (slot.npcName().equals(getCustomNpcName(npc))) {
                    stageCustomNpc(npc, slot.x(), slot.y(), slot.z(), slot.yaw(), 1, false, false);
                    break;
                }
            }
        }
    }

    private static void spawnRaidGuard(ServerLevel sl, double x, double y, double z) {
        Vindicator g = EntityType.VINDICATOR.create(sl);
        if (g == null) return;
        g.moveTo(x, y, z, 0.0F, 0.0F);
        g.setYHeadRot(0.0F);
        g.setYBodyRot(0.0F);
        g.setNoAi(true);
        g.setInvulnerable(true);
        g.setPersistenceRequired();
        g.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        g.setCustomName(Component.literal("§c搜查卫兵"));
        g.addTag("tt_raid_guard");
        sl.addFreshEntity(g);
    }

    private static void parentsFall(ServerLevel sl) {
        List<Entity> npcs = findAllTownNpcs(sl);
        for (Entity npc : npcs) {
            String name = getCustomNpcName(npc);
            if ("父亲 · 亚瑟".equals(name)) {
                stageCustomNpc(npc, FATHER_X, FATHER_Y, FATHER_Z, 180.0F, 2, false, true);
                spawnFallParticles(sl, FATHER_X, FATHER_Y, FATHER_Z);
            } else if ("母亲 · 克拉拉".equals(name)) {
                stageCustomNpc(npc, MOTHER_X, MOTHER_Y, MOTHER_Z, 180.0F, 2, false, true);
                spawnFallParticles(sl, MOTHER_X, MOTHER_Y, MOTHER_Z);
            }
        }
        // 在父母身旁滚落一块沾尘的温热干粮
        ItemStack bread = new ItemStack(Items.BREAD, 1);
        bread.setHoverName(Component.literal("§6沾尘的温热干粮"));
        ItemEntity drop = new ItemEntity(sl, 0.5, 75.3, 38.5, bread);
        drop.addTag("tt_story_drop");
        drop.setDefaultPickUpDelay();
        sl.addFreshEntity(drop);
    }

    private static void spawnFallParticles(ServerLevel sl, double x, double y, double z) {
        sl.sendParticles(ParticleTypes.SMOKE, x, y + 0.5, z, 18, 0.4, 0.3, 0.4, 0.03);
        sl.sendParticles(ParticleTypes.ASH, x, y + 0.6, z, 16, 0.5, 0.3, 0.5, 0.02);
    }

    private static void bossRetreat(ServerLevel sl) {
        // 静默移除灾厄之王与卫兵，绝不触发死亡事件或 Boss 击杀判定
        discardTagged(sl, Set.of("tt_raid_boss", "tt_raid_guard"), true);
        setPlazaBarriers(sl, false);
    }

    private static void restoreVillagers(ServerLevel sl, boolean includeParents) {
        setPlazaBarriers(sl, false);
        List<Entity> npcs = findAllTownNpcs(sl);
        for (Entity npc : npcs) {
            String name = getCustomNpcName(npc);
            if (!includeParents && PARENTS_NAMES.contains(name)) {
                // 父母在广场保持倒地状态
                continue;
            }
            HomePos home = HOME_POSITIONS.get(name);
            if (home != null) {
                stageCustomNpc(npc, home.x(), home.y(), home.z(), home.yaw(), 0, true, false);
            }
        }
    }

    private static void resetAllNpcs(ServerLevel sl) {
        setPlazaBarriers(sl, false);
        discardTagged(sl, Set.of(
                "tt_raid_boss", "tt_raid_guard", "tt_enforcer",
                "tt_wounded_dragon", "tt_story_dragon",
                "tt_lake_mob", "tt_cave_mob", "tt_story_drop"
        ), false);
        restoreVillagers(sl, true);
    }

    public static void setPlazaBarriers(ServerLevel sl, boolean place) {
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        if (place) {
            for (int y = 75; y <= 78; y++) {
                for (int x = -23; x <= 23; x++) {
                    placeBarrierIfAir(sl, pos.set(x, y, 44), barrier);
                    placeBarrierIfAir(sl, pos.set(x, y, 8), barrier);
                }
                for (int z = 8; z <= 44; z++) {
                    placeBarrierIfAir(sl, pos.set(-23, y, z), barrier);
                    placeBarrierIfAir(sl, pos.set(23, y, z), barrier);
                }
            }
        } else {
            for (int y = 75; y <= 79; y++) {
                for (int x = -24; x <= 24; x++) {
                    for (int z = 7; z <= 45; z++) {
                        pos.set(x, y, z);
                        if (sl.getBlockState(pos).is(Blocks.BARRIER)) {
                            sl.setBlock(pos, air, 3);
                        }
                    }
                }
            }
        }
    }

    private static void placeBarrierIfAir(ServerLevel sl, BlockPos pos, BlockState barrier) {
        if (sl.getBlockState(pos).isAir()) {
            sl.setBlock(pos, barrier, 3);
        }
    }

    public static void discardTagged(ServerLevel sl, Set<String> tags, boolean smokeBurst) {
        List<Entity> snapshot = new ArrayList<>();
        for (Entity e : sl.getAllEntities()) {
            snapshot.add(e);
        }
        for (Entity e : snapshot) {
            boolean match = false;
            for (String t : tags) {
                if (e.getTags().contains(t)) {
                    match = true;
                    break;
                }
            }
            if (match) {
                if (smokeBurst) {
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1.2, e.getZ(), 28, 0.5, 0.9, 0.5, 0.05);
                    sl.sendParticles(ParticleTypes.PORTAL, e.getX(), e.getY() + 1.2, e.getZ(), 20, 0.5, 0.8, 0.5, 0.15);
                }
                e.discard();
            }
        }
    }

    private static void stageCustomNpc(Entity npc, double x, double y, double z, float yaw,
                                       int animState, boolean returnToStart, boolean frozenBody) {
        try {
            CompoundTag tag = new CompoundTag();
            npc.saveWithoutId(tag);
            tag.putInt("MoveState", animState);
            tag.putBoolean("ReturnToStart", returnToStart);
            tag.putInt("StandingState", returnToStart ? 0 : 1);
            tag.putInt("Orientation", (int) yaw);
            tag.putByte("NoLivingAnimation", (byte) (frozenBody ? 1 : 0));
            tag.put("StartPosNew", new IntArrayTag(new int[]{
                    (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)
            }));
            npc.load(tag);
        } catch (Exception ignored) {
        }

        npc.teleportTo(x, y, z);
        npc.setYRot(yaw);
        npc.setYHeadRot(yaw);
        npc.setYBodyRot(yaw);
        if (npc instanceof Mob mob) {
            mob.getNavigation().stop();
        }

        // 同步 CustomNPCs 客户端姿态动画（SIT=1 / SLEEP=2 / NONE=0）
        try {
            Method setAnim = npc.getClass().getMethod("setCurrentAnimation", int.class);
            setAnim.invoke(npc, animState);
        } catch (Exception ignored) {
        }
        try {
            Method updateClient = npc.getClass().getMethod("updateClient");
            updateClient.invoke(npc);
        } catch (Exception ignored) {
        }
    }
}
