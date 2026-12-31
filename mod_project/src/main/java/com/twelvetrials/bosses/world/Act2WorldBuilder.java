package com.twelvetrials.bosses.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * 第二大幕《焦土与金鬃——血仇的试金石》程序化世界地标建造器（100% 原版 1.20.1 方块，幂等）：
 *  1. 灰烬驿道与焚毁前哨（翻倒盐车、熄灭篝火、马夫霍德、三岔路标）
 *  2. 涅墨亚圣阳裂谷（风化大理石环形斗兽场、试炼碑林、侵蚀紫晶裂痕、暗石祭坛、临时篝火营地）
 *  3. 断翼军营与旧圣殿前阶（外圈王旗巡逻营帐、东侧运粮小路缺口、半塌白曜石圣殿台阶、遗物石匣）
 */
public final class Act2WorldBuilder {
    private static final int FLAG = Block.UPDATE_CLIENTS;
    public static final String TAG_HODE = "tt_act2_hode";

    public static final BlockPos ASH_ROAD_START = new BlockPos(0, 65, 152);
    public static final BlockPos ASH_CART_POS = new BlockPos(0, 65, 182);
    public static final BlockPos HODE_POS = new BlockPos(-3, 65, 181);
    public static final BlockPos ASH_CAMPFIRE_POS = new BlockPos(7, 65, 186);
    public static final BlockPos ASH_SCOUT_POS = new BlockPos(6, 65, 194);
    public static final BlockPos CRAZY_BIRD_VILLAGE_CENTER = new BlockPos(92, 65, 192);

    public static final BlockPos CANYON_CAMP_POS = new BlockPos(-62, 65, 240);
    public static final BlockPos CANYON_ENTRANCE_POS = new BlockPos(-68, 65, 252);
    public static final BlockPos LION_ARENA_CENTER = new BlockPos(-92, 65, 276);
    public static final BlockPos CANYON_ALTAR_POS = new BlockPos(-114, 65, 294);

    public static final BlockPos CAMP_FRONT_GATE = new BlockPos(28, 65, 286);
    public static final BlockPos CAMP_OUTER_TENTS = new BlockPos(28, 65, 298);
    public static final BlockPos CAMP_FLANK_BREACH = new BlockPos(54, 65, 306);
    public static final BlockPos SANCTUM_STEPS_POS = new BlockPos(28, 66, 326);
    public static final BlockPos VALEN_THRONE_POS = new BlockPos(28, 68, 334);
    public static final BlockPos VALEN_COFFER_POS = new BlockPos(28, 68, 338);

    private Act2WorldBuilder() {}

    public static boolean isBuilt(ServerLevel sl) {
        return sl.getBlockState(VALEN_COFFER_POS).is(Blocks.LODESTONE)
                && sl.getBlockState(CANYON_ALTAR_POS.above()).is(Blocks.CHISELED_DEEPSLATE)
                && sl.getBlockState(ASH_CAMPFIRE_POS).getBlock() instanceof CampfireBlock;
    }

    public static boolean ensureBuilt(ServerLevel sl, boolean force) {
        if (!force && isBuilt(sl)) {
            return false;
        }
        RandomSource rng = RandomSource.create(20261230L ^ sl.getSeed());
        buildAshPostRoad(sl, rng);
        buildConnectingTrails(sl, rng);
        buildNemeanSunCanyon(sl, rng);
        buildBrokenWingCampAndSanctum(sl, rng);
        return true;
    }

    public static boolean ensureCrazyBirdVillage(ServerLevel sl) {
        // 检查翠羽村中心古石井或附近福伯是否已生成，避免重复覆盖玩家建筑
        BlockPos wellRim = CRAZY_BIRD_VILLAGE_CENTER.offset(1, 0, 0);
        boolean hasWell = sl.getBlockState(wellRim).is(Blocks.STONE_BRICKS)
                || sl.getBlockState(wellRim).is(Blocks.MOSSY_STONE_BRICKS)
                || sl.getBlockState(wellRim).is(Blocks.CRACKED_STONE_BRICKS);
        if (hasWell && sl.getBlockState(CRAZY_BIRD_VILLAGE_CENTER.offset(-8, 0, 4)).is(Blocks.CAULDRON)) {
            return false;
        }
        CrazyBirdVillageBuilder.buildStoryVillageAt(sl, CRAZY_BIRD_VILLAGE_CENTER, null);
        return true;
    }

    public static Villager spawnHorsemanHode(ServerLevel sl) {
        List<Entity> toDiscard = new ArrayList<>();
        for (Entity e : sl.getAllEntities()) {
            if (e.getTags().contains(TAG_HODE)) {
                toDiscard.add(e);
            }
        }
        for (Entity e : toDiscard) {
            e.discard();
        }
        Villager hode = EntityType.VILLAGER.create(sl);
        if (hode != null) {
            hode.setVillagerData(hode.getVillagerData().setProfession(VillagerProfession.LEATHERWORKER));
            hode.setVillagerXp(1);
            hode.setCustomName(Component.literal("§e§l驿站马夫 · 霍德"));
            hode.setCustomNameVisible(true);
            hode.addTag(TAG_HODE);
            hode.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BREAD));
            hode.setPersistenceRequired();
            hode.setInvulnerable(true);
            hode.setNoAi(true);
            hode.moveTo(HODE_POS.getX() + 0.5, HODE_POS.getY() + 0.05, HODE_POS.getZ() + 0.5, -60.0F, 0.0F);
            sl.addFreshEntity(hode);
        }
        return hode;
    }

    private static void set(ServerLevel sl, BlockPos pos, BlockState state) {
        sl.setBlock(pos, state, FLAG);
    }

    private static void clearColumn(ServerLevel sl, int x, int z, int groundY, int clearH, BlockState top, RandomSource rng) {
        set(sl, new BlockPos(x, groundY - 1, z), top);
        for (int y = groundY - 2; y >= groundY - 5; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!sl.getBlockState(p).isSolidRender(sl, p)) {
                set(sl, p, y >= groundY - 3 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
            }
        }
        for (int y = groundY; y <= groundY + clearH; y++) {
            BlockPos up = new BlockPos(x, y, z);
            if (!sl.getBlockState(up).isAir()) {
                set(sl, up, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static BlockState ashRoadBlock(RandomSource rng) {
        int r = rng.nextInt(10);
        if (r < 4) return Blocks.GRAVEL.defaultBlockState();
        if (r < 7) return Blocks.COARSE_DIRT.defaultBlockState();
        if (r < 9) return Blocks.COBBLESTONE.defaultBlockState();
        return Blocks.TUFF.defaultBlockState();
    }

    private static BlockState canyonFloorBlock(RandomSource rng) {
        int r = rng.nextInt(12);
        if (r < 5) return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        if (r < 8) return Blocks.CALCITE.defaultBlockState();
        if (r < 10) return Blocks.SANDSTONE.defaultBlockState();
        return Blocks.TERRACOTTA.defaultBlockState();
    }

    private static BlockState weatheredBrick(RandomSource rng) {
        int r = rng.nextInt(10);
        if (r < 5) return Blocks.STONE_BRICKS.defaultBlockState();
        if (r < 8) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    }

    private static void drawPath(ServerLevel sl, int x0, int z0, int x1, int z1, int y, int halfWidth,
                                 BlockState[] palette, RandomSource rng) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            int cx = (int) Math.round(x0 + (x1 - x0) * t);
            int cz = (int) Math.round(z0 + (z1 - z0) * t);
            for (int dx = -halfWidth; dx <= halfWidth; dx++) {
                for (int dz = -halfWidth; dz <= halfWidth; dz++) {
                    if (dx * dx + dz * dz > halfWidth * halfWidth + 1) continue;
                    BlockState top = palette[rng.nextInt(palette.length)];
                    clearColumn(sl, cx + dx, cz + dz, y, 6, top, rng);
                }
            }
        }
    }

    private static void buildAshPostRoad(ServerLevel sl, RandomSource rng) {
        int y = 65;
        // 清理并铺设灰烬驿道前哨 (X:-16..18, Z:148..204)
        for (int z = 148; z <= 204; z++) {
            for (int x = -16; x <= 18; x++) {
                boolean onRoad = Math.abs(x) <= 3;
                boolean inOutpost = z >= 174 && z <= 198 && x >= -12 && x <= 15;
                if (!onRoad && !inOutpost) continue;
                BlockState top;
                if (onRoad) {
                    top = ashRoadBlock(rng);
                } else {
                    int r = rng.nextInt(10);
                    top = r < 4 ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : (r < 7 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.BASALT.defaultBlockState());
                }
                clearColumn(sl, x, z, y, 10, top, rng);
            }
        }

        // 翻倒的盐车（位于 ASH_CART_POS 附近）
        set(sl, ASH_CART_POS.offset(-1, 0, 0), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
        set(sl, ASH_CART_POS.offset(0, 0, 0), Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(sl, ASH_CART_POS.offset(1, 0, 0), Blocks.SPRUCE_SLAB.defaultBlockState());
        set(sl, ASH_CART_POS.offset(0, 0, 1), Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(sl, ASH_CART_POS.offset(-1, 0, 1), Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(sl, ASH_CART_POS.offset(2, 0, 0), Blocks.SPRUCE_FENCE.defaultBlockState());
        set(sl, ASH_CART_POS.offset(2, 0, 1), Blocks.SPRUCE_FENCE.defaultBlockState());
        // 散落的盐袋（方解石与白羊毛）
        set(sl, ASH_CART_POS.offset(-2, 0, 1), Blocks.CALCITE.defaultBlockState());
        set(sl, ASH_CART_POS.offset(-1, 0, 2), Blocks.WHITE_WOOL.defaultBlockState());
        set(sl, ASH_CART_POS.offset(0, 0, 2), Blocks.WHITE_WOOL.defaultBlockState());
        set(sl, ASH_CART_POS.offset(-2, 0, 0), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        // 焦黑破盾与断箭残栅
        set(sl, ASH_CART_POS.offset(-5, 0, 4), Blocks.BASALT.defaultBlockState());
        set(sl, ASH_CART_POS.offset(-5, 1, 4), Blocks.OAK_FENCE.defaultBlockState());
        set(sl, ASH_CART_POS.offset(3, 0, -4), Blocks.BLACKSTONE.defaultBlockState());
        set(sl, ASH_CART_POS.offset(3, 1, -4), Blocks.IRON_BARS.defaultBlockState());
        set(sl, ASH_CART_POS.offset(-6, 0, -3), Blocks.SMOKER.defaultBlockState());

        // 熄灭篝火营地（Stage 21 对话点燃！）
        BlockPos cf = ASH_CAMPFIRE_POS;
        set(sl, cf.below(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        set(sl, cf, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        // 环绕原木坐墩
        set(sl, cf.offset(-2, 0, 0), Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(sl, cf.offset(2, 0, 0), Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        set(sl, cf.offset(0, 0, -2), Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        // 破损雨棚
        for (int dx = 2; dx <= 4; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(sl, cf.offset(dx, 3, dz), (dx + dz) % 2 == 0 ? Blocks.GRAY_WOOL.defaultBlockState() : Blocks.BROWN_WOOL.defaultBlockState());
            }
        }
        for (int ly = 0; ly < 3; ly++) {
            set(sl, cf.offset(4, ly, -2), Blocks.SPRUCE_FENCE.defaultBlockState());
            set(sl, cf.offset(4, ly, 2), Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        set(sl, cf.offset(3, 2, -2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 路边前哨石灯与断旗
        buildBrokenBanner(sl, new BlockPos(-6, y, 176), Blocks.GREEN_WOOL.defaultBlockState(), Blocks.BLACK_WOOL.defaultBlockState());
        buildBrokenBanner(sl, new BlockPos(11, y, 194), Blocks.RED_WOOL.defaultBlockState(), Blocks.BLACK_WOOL.defaultBlockState());
        placeStoneLamp(sl, new BlockPos(-4, y, 162));
        placeStoneLamp(sl, new BlockPos(4, y, 162));
        placeStoneLamp(sl, new BlockPos(-4, y, 174));
        placeStoneLamp(sl, new BlockPos(12, y, 186));
    }

    private static void buildConnectingTrails(ServerLevel sl, RandomSource rng) {
        int y = 65;
        BlockState[] eastPalette = {Blocks.DIRT_PATH.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState()};
        BlockState[] canyonPalette = {Blocks.SANDSTONE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.CALCITE.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState()};
        BlockState[] campPalette = {Blocks.BASALT.defaultBlockState(), Blocks.COARSE_DIRT.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(), Blocks.POLISHED_BLACKSTONE.defaultBlockState()};

        // 灰烬驿道 -> 翠羽村东岔路
        drawPath(sl, 14, 188, 72, 192, y, 2, eastPalette, rng);
        // 灰烬驿道 -> 圣阳裂谷营地 & 入口
        drawPath(sl, -8, 196, -62, 240, y, 2, canyonPalette, rng);
        drawPath(sl, -62, 240, -68, 252, y, 2, canyonPalette, rng);
        // 圣阳裂谷 -> 断翼军营主路
        drawPath(sl, -62, 240, 28, 286, y, 2, campPalette, rng);
        // 灰烬驿道 -> 断翼军营直路
        drawPath(sl, 0, 200, 28, 286, y, 2, campPalette, rng);
        // 霍德的秘密东侧运粮小路 -> 断翼军营侧翼缺口
        drawPath(sl, 16, 196, 62, 258, y, 1, eastPalette, rng);
        drawPath(sl, 62, 258, 56, 306, y, 1, eastPalette, rng);
    }

    private static void buildNemeanSunCanyon(ServerLevel sl, RandomSource rng) {
        int y = 65;
        // 1. 裂谷外临时营地 (Stage 29 摊牌地点)
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                if (dx * dx + dz * dz <= 36) {
                    clearColumn(sl, CANYON_CAMP_POS.getX() + dx, CANYON_CAMP_POS.getZ() + dz, y, 10,
                            rng.nextInt(4) == 0 ? Blocks.SANDSTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(), rng);
                }
            }
        }
        set(sl, CANYON_CAMP_POS.below(), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        set(sl, CANYON_CAMP_POS, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        set(sl, CANYON_CAMP_POS.offset(-2, 0, 1), Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        set(sl, CANYON_CAMP_POS.offset(2, 0, 1), Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        set(sl, CANYON_CAMP_POS.offset(-3, 0, -2), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        set(sl, CANYON_CAMP_POS.offset(-3, 1, -2), Blocks.LANTERN.defaultBlockState());

        // 2. 残破试炼碑林入口 (Stage 25)
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx * dx + dz * dz <= 72) {
                    clearColumn(sl, CANYON_ENTRANCE_POS.getX() + dx, CANYON_ENTRANCE_POS.getZ() + dz, y, 11,
                            canyonFloorBlock(rng), rng);
                }
            }
        }
        int[][] steles = {{-5, -3}, {5, -2}, {-6, 4}, {4, 5}};
        for (int[] s : steles) {
            BlockPos bp = CANYON_ENTRANCE_POS.offset(s[0], 0, s[1]);
            int h = 2 + rng.nextInt(3);
            for (int sy = 0; sy < h; sy++) {
                set(sl, bp.above(sy), sy == 0 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }
        // 被侵蚀晶石污染的枯草与紫晶簇
        set(sl, CANYON_ENTRANCE_POS.offset(-2, -1, 2), Blocks.CRYING_OBSIDIAN.defaultBlockState());
        set(sl, CANYON_ENTRANCE_POS.offset(-2, 0, 2), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        set(sl, CANYON_ENTRANCE_POS.offset(3, -1, -1), Blocks.BUDDING_AMETHYST.defaultBlockState());
        set(sl, CANYON_ENTRANCE_POS.offset(3, 0, -1), Blocks.MEDIUM_AMETHYST_BUD.defaultBlockState());
        set(sl, CANYON_ENTRANCE_POS.offset(1, 0, 3), Blocks.DEAD_BUSH.defaultBlockState());

        // 试炼碑林 -> 环形斗兽场东北入口的金色迎宾大道与灯柱
        BlockState[] gatewayPalette = {Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState(), Blocks.CALCITE.defaultBlockState()};
        drawPath(sl, CANYON_ENTRANCE_POS.getX(), CANYON_ENTRANCE_POS.getZ(), -80, 264, y, 3, gatewayPalette, rng);
        for (int[] gp : new int[][]{{-76, 256}, {-72, 260}}) {
            BlockPos base = new BlockPos(gp[0], y, gp[1]);
            set(sl, base, Blocks.GOLD_BLOCK.defaultBlockState());
            set(sl, base.above(), Blocks.QUARTZ_PILLAR.defaultBlockState());
            set(sl, base.above(2), Blocks.QUARTZ_PILLAR.defaultBlockState());
            set(sl, base.above(3), Blocks.LANTERN.defaultBlockState());
        }

        // 3. 环形风化大理石斗兽场（半径 18，中央开阔供狮王 3 根裂隙石柱生成）
        int cx = LION_ARENA_CENTER.getX();
        int cz = LION_ARENA_CENTER.getZ();
        for (int dx = -22; dx <= 22; dx++) {
            for (int dz = -22; dz <= 22; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 22.0) continue;
                BlockState floor;
                if (d <= 4.0) {
                    floor = Blocks.CHISELED_SANDSTONE.defaultBlockState();
                } else if (d <= 17.5) {
                    floor = canyonFloorBlock(rng);
                } else {
                    floor = Blocks.CUT_SANDSTONE.defaultBlockState();
                }
                clearColumn(sl, cx + dx, cz + dz, y, 14, floor, rng);

                // 环形低矮围墙（留出东北入口与西南暗石祭坛通道）
                double angle = Math.atan2(dz, dx);
                boolean northEastGap = angle > -1.05 && angle < -0.45;
                boolean southWestGap = angle > 2.05 && angle < 2.75;
                if (d >= 18.5 && d <= 20.5 && !northEastGap && !southWestGap) {
                    int wallH = (Math.abs((dx + dz) % 5) == 0) ? 3 : 2;
                    for (int wy = 0; wy < wallH; wy++) {
                        set(sl, new BlockPos(cx + dx, y + wy, cz + dz),
                                wy == wallH - 1 ? Blocks.SANDSTONE_WALL.defaultBlockState()
                                        : (rng.nextBoolean() ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.CUT_SANDSTONE.defaultBlockState()));
                    }
                }
            }
        }
        // 外圈 6 座圣阳金火盆断柱
        for (int i = 0; i < 6; i++) {
            double a = i * (Math.PI / 3.0) + 0.25;
            int px = cx + (int) Math.round(Math.cos(a) * 18.0);
            int pz = cz + (int) Math.round(Math.sin(a) * 18.0);
            for (int py = 0; py < 4; py++) {
                set(sl, new BlockPos(px, y + py, pz), py == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
            set(sl, new BlockPos(px, y + 4, pz), Blocks.NETHERRACK.defaultBlockState());
            set(sl, new BlockPos(px, y + 5, pz), Blocks.FIRE.defaultBlockState());
        }

        // 斗兽场 -> 暗石祭坛通道
        BlockState[] altarTrail = {Blocks.POLISHED_BLACKSTONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState()};
        drawPath(sl, cx - 12, cz + 12, CANYON_ALTAR_POS.getX(), CANYON_ALTAR_POS.getZ(), y, 2, altarTrail, rng);

        // 4. 暗石祭坛 (Stage 28：碎裂银龙旧徽记 & 瓦伦残页)
        int ax = CANYON_ALTAR_POS.getX();
        int az = CANYON_ALTAR_POS.getZ();
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 6.5) continue;
                clearColumn(sl, ax + dx, az + dz, y, 12,
                        d < 3.5 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState(), rng);
            }
        }
        // 阶梯台基
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(sl, new BlockPos(ax + dx, y, az + dz),
                        (Math.abs(dx) == 2 || Math.abs(dz) == 2) ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : Blocks.CRYING_OBSIDIAN.defaultBlockState());
            }
        }
        set(sl, CANYON_ALTAR_POS.above(), Blocks.CHISELED_DEEPSLATE.defaultBlockState());
        set(sl, CANYON_ALTAR_POS.offset(-2, 1, -2), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        set(sl, CANYON_ALTAR_POS.offset(2, 1, -2), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        set(sl, CANYON_ALTAR_POS.offset(-2, 1, 2), Blocks.SOUL_LANTERN.defaultBlockState());
        set(sl, CANYON_ALTAR_POS.offset(2, 1, 2), Blocks.SOUL_LANTERN.defaultBlockState());
    }

    private static void buildBrokenWingCampAndSanctum(ServerLevel sl, RandomSource rng) {
        int y = 65;
        // 1. 断翼军营外环平台 (X: 2..58, Z: 282..346)
        for (int z = 282; z <= 346; z++) {
            for (int x = 2; x <= 58; x++) {
                boolean isInner = z >= 318 && x >= 12 && x <= 44;
                BlockState floor;
                if (isInner) {
                    floor = rng.nextInt(5) == 0 ? Blocks.CALCITE.defaultBlockState() : Blocks.POLISHED_BLACKSTONE.defaultBlockState();
                } else {
                    int r = rng.nextInt(10);
                    floor = r < 4 ? Blocks.COARSE_DIRT.defaultBlockState()
                            : (r < 7 ? Blocks.BASALT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState());
                }
                clearColumn(sl, x, z, y, 16, floor, rng);
            }
        }

        // 外圈暗橡木木栅（正门 X:24..32；东侧霍德运粮缺口 Z:304..308）
        for (int x = 6; x <= 54; x++) {
            if (x >= 24 && x <= 32) continue;
            buildPalisadePost(sl, x, y, 286, rng);
        }
        for (int z = 286; z <= 320; z++) {
            buildPalisadePost(sl, 6, y, z, rng);
            if (z < 304 || z > 308) {
                buildPalisadePost(sl, 54, y, z, rng);
            }
        }
        // 正门王旗门柱
        buildBrokenBanner(sl, new BlockPos(23, y, 286), Blocks.RED_WOOL.defaultBlockState(), Blocks.BLACK_WOOL.defaultBlockState());
        buildBrokenBanner(sl, new BlockPos(33, y, 286), Blocks.RED_WOOL.defaultBlockState(), Blocks.BLACK_WOOL.defaultBlockState());
        placeSoulLamp(sl, new BlockPos(24, y, 285));
        placeSoulLamp(sl, new BlockPos(32, y, 285));

        // 霍德秘密运粮侧道补给堆
        set(sl, CAMP_FLANK_BREACH.offset(2, 0, -1), Blocks.HAY_BLOCK.defaultBlockState());
        set(sl, CAMP_FLANK_BREACH.offset(2, 0, 1), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.WEST));
        set(sl, CAMP_FLANK_BREACH.offset(2, 1, 1), Blocks.LANTERN.defaultBlockState());

        // 两侧绯红黑曜巡逻营帐
        buildWarTent(sl, new BlockPos(13, y, 296));
        buildWarTent(sl, new BlockPos(41, y, 296));
        set(sl, new BlockPos(20, y, 304), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        set(sl, new BlockPos(36, y, 304), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));

        // 2. 内圈半塌白曜石圣殿前阶 (Z=320..342, Y=65 -> Y=68)
        for (int z = 320; z <= 342; z++) {
            int elev = z < 324 ? 0 : (z < 328 ? 1 : (z < 332 ? 2 : 3));
            for (int x = 16; x <= 40; x++) {
                for (int dy = 0; dy < elev; dy++) {
                    BlockState stepMat = ((z == 324 || z == 328 || z == 332) && x >= 22 && x <= 34)
                            ? Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH)
                            : ((dxHash(x, z) % 4 == 0) ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.CALCITE.defaultBlockState());
                    set(sl, new BlockPos(x, y + dy, z), stepMat);
                }
                if (x >= 25 && x <= 31 && z >= 324 && z <= 337) {
                    set(sl, new BlockPos(x, y + Math.max(0, elev - 1), z),
                            (x == 25 || x == 31) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.RED_CARPET.defaultBlockState());
                }
            }
        }
        // 半塌圣殿廊柱
        int[][] cols = {{18, 322}, {38, 322}, {18, 330}, {38, 330}, {20, 338}, {36, 338}};
        for (int i = 0; i < cols.length; i++) {
            int baseElev = cols[i][1] < 324 ? 0 : (cols[i][1] < 332 ? 2 : 3);
            int h = 4 + (i % 3) * 2;
            for (int py = 0; py < h; py++) {
                set(sl, new BlockPos(cols[i][0], y + baseElev + py, cols[i][1]),
                        py == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : (py == h - 1 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState()));
            }
        }
        // 黑曜绯红王旗
        buildBrokenBanner(sl, new BlockPos(22, y + 3, 334), Blocks.BLACK_WOOL.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState());
        buildBrokenBanner(sl, new BlockPos(34, y + 3, 334), Blocks.BLACK_WOOL.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState());

        // 3. 遗物石匣 (Stage 34: 冥火裂隙魂灯 + 风暴海图残页)
        set(sl, VALEN_COFFER_POS.below(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        set(sl, VALEN_COFFER_POS, Blocks.LODESTONE.defaultBlockState());
        set(sl, VALEN_COFFER_POS.west(), Blocks.SOUL_LANTERN.defaultBlockState());
        set(sl, VALEN_COFFER_POS.east(), Blocks.SOUL_LANTERN.defaultBlockState());
        set(sl, VALEN_COFFER_POS.north(), Blocks.BLACKSTONE_SLAB.defaultBlockState());
    }

    private static int dxHash(int x, int z) {
        return Math.abs(x * 31 + z * 17);
    }

    private static void buildPalisadePost(ServerLevel sl, int x, int y, int z, RandomSource rng) {
        int h = 3 + rng.nextInt(2);
        for (int dy = 0; dy < h; dy++) {
            set(sl, new BlockPos(x, y + dy, z), Blocks.DARK_OAK_LOG.defaultBlockState());
        }
    }

    private static void buildWarTent(ServerLevel sl, BlockPos corner) {
        for (int dx = 0; dx <= 6; dx++) {
            for (int dz = 0; dz <= 6; dz++) {
                boolean post = (dx == 0 || dx == 6) && (dz == 0 || dz == 6);
                if (post) {
                    for (int dy = 0; dy < 3; dy++) {
                        set(sl, corner.offset(dx, dy, dz), Blocks.DARK_OAK_FENCE.defaultBlockState());
                    }
                }
                int roofY = 3 + (3 - Math.abs(dx - 3)) / 2;
                BlockState wool = (dx + dz) % 3 == 0 ? Blocks.BLACK_WOOL.defaultBlockState() : Blocks.RED_WOOL.defaultBlockState();
                set(sl, corner.offset(dx, roofY, dz), wool);
            }
        }
        set(sl, corner.offset(3, 0, 3), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        set(sl, corner.offset(3, 2, 3), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void buildBrokenBanner(ServerLevel sl, BlockPos base, BlockState clothA, BlockState clothB) {
        for (int dy = 0; dy < 5; dy++) {
            set(sl, base.above(dy), dy == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        set(sl, base.offset(1, 4, 0), clothA);
        set(sl, base.offset(1, 3, 0), clothB);
        set(sl, base.offset(1, 2, 0), clothA);
    }

    private static void placeStoneLamp(ServerLevel sl, BlockPos base) {
        set(sl, base, Blocks.COBBLESTONE_WALL.defaultBlockState());
        set(sl, base.above(), Blocks.OAK_FENCE.defaultBlockState());
        set(sl, base.above(2), Blocks.LANTERN.defaultBlockState());
    }

    private static void placeSoulLamp(ServerLevel sl, BlockPos base) {
        set(sl, base, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());
        set(sl, base.above(), Blocks.BLACKSTONE_WALL.defaultBlockState());
        set(sl, base.above(2), Blocks.SOUL_LANTERN.defaultBlockState());
    }
}
