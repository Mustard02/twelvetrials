package com.twelvetrials.bosses.world;

import com.twelvetrials.bosses.entity.TrialSentinelEntity;
import com.twelvetrials.bosses.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

/**
 * 翠羽村（疯狂大鸟剧情村庄）程序化精细建造器（造境工艺思路 · 100% 原版 1.20.1 方块）：
 *  1. 村口木石牌坊 & 渐变青石主道
 *  2. 中心鹅卵石广场 + 古石井 + 案板营火台（伏笔：结局案板求救）
 *  3. 曜白银翼守望者圣龛凉亭 + 圣裔守望者（龙人）
 *  4. 老农福伯农舍（带内饰/悬挑坡屋顶/百叶窗花盆）+ 遭殃炼药锅现场 + 福伯 NPC + 散落线索
 *  5. 被疯鸟啄烂的麦田农庄（踩踏泥土/白渍/枯木）
 *  6. 被拆散的鸡圈（破损围栏/干草/4 只惊慌小鸡）
 *  7. 村后山林决战空地（环绕手造林木 + 染血石子标记）
 */
public class CrazyBirdVillageBuilder {
    private static final int FLAG = Block.UPDATE_CLIENTS;

    public static final String TAG_NPC_FU = "twelvetrials_npc_fu";
    public static final String TAG_NPC_LI = "twelvetrials_npc_li";
    public static final String TAG_NPC_ZHAO = "twelvetrials_npc_zhao";
    public static final String TAG_NPC_WANG = "twelvetrials_npc_wang";

    public static void buildStoryVillage(ServerLevel level, BlockPos origin, ServerPlayer builder) {
        // 以玩家前方 22 格为中心，保证站在原地就能看见村口牌坊
        Direction forward = builder.getDirection();
        BlockPos center = origin.relative(forward, 22);
        center = new BlockPos(center.getX(), origin.getY(), center.getZ());
        buildStoryVillageAt(level, center, builder);
    }

    public static void buildStoryVillageAt(ServerLevel level, BlockPos center, @Nullable ServerPlayer builder) {
        RandomSource rng = RandomSource.create(center.asLong() ^ 20261222L);

        // 0. 平整地基与清空上方空间（含村后空地 z = -40..+22, x = -22..+22）
        prepareTerrain(level, center, rng);

        // 1. 渐变青石主道 & 村口木石牌坊
        buildMainRoadAndGate(level, center, rng);

        // 2. 中心广场 + 古石井 + 案板营火台
        buildPlazaWellAndChoppingBlock(level, center, rng);

        // 3. 曜白银翼守望者圣龛凉亭 & 生成圣裔守望者 NPC
        buildDragonShrine(level, center, rng);

        // 4. 老农福伯农舍 + 遭殃炼药锅现场 + 福伯 NPC
        buildFarmerHouseAndPotScene(level, center, rng);

        // 5. 被疯鸟啄烂的麦田农庄
        buildRuinedWheatField(level, center, rng);

        // 6. 被拆散的鸡圈 + 惊慌小鸡
        buildBrokenChickenCoop(level, center, rng);

        // 7. 村后山林林间空地（疯狂大鸟决战平地）
        buildForestClearing(level, center, rng);

        // 8. 补充 3 名有鲜明锚点与立场的常驻村民（无敌驻守各自点位，对话拼凑真相线索）
        spawnVillageResident(level, center.offset(2, 0, 2), VillagerProfession.NITWIT, "翠羽村村民 · 老王", 180.0F, TAG_NPC_WANG, new ItemStack(Items.COOKED_CHICKEN));
        spawnVillageResident(level, center.offset(6, 0, 6), VillagerProfession.FARMER, "翠羽村农妇 · 李婶", 90.0F, TAG_NPC_LI, new ItemStack(Items.WHEAT));
        spawnVillageResident(level, center.offset(2, 0, 14), VillagerProfession.TOOLSMITH, "翠羽村木匠 · 赵叔", 180.0F, TAG_NPC_ZHAO, new ItemStack(Items.IRON_AXE));

        level.playSound(null, center, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.2F, 1.0F);

        if (builder != null) {
            builder.sendSystemMessage(Component.literal("[造境 · 翠羽村] ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("剧情村庄已落成！中心坐标 (" + center.getX() + ", " + center.getY() + ", " + center.getZ() + ")")
                            .withStyle(ChatFormatting.GREEN)));
            builder.sendSystemMessage(Component.literal("  · 村口牌坊: (" + center.getX() + ", " + center.getY() + ", " + (center.getZ() + 18) + ")").withStyle(ChatFormatting.GRAY));
            builder.sendSystemMessage(Component.literal("  · 案板广场 & 古石井: (" + center.getX() + ", " + center.getY() + ", " + center.getZ() + ")").withStyle(ChatFormatting.GRAY));
            builder.sendSystemMessage(Component.literal("  · 守望者圣龛凉亭: (" + center.getX() + ", " + center.getY() + ", " + (center.getZ() - 12) + ")").withStyle(ChatFormatting.GRAY));
            builder.sendSystemMessage(Component.literal("  · 老农福伯 & 炼药锅: (" + (center.getX() - 9) + ", " + center.getY() + ", " + (center.getZ() + 4) + ")").withStyle(ChatFormatting.GRAY));
            builder.sendSystemMessage(Component.literal("  · 遭殃麦田: (" + (center.getX() + 11) + ", " + center.getY() + ", " + (center.getZ() + 6) + ")  |  破鸡圈: (" + (center.getX() + 11) + ", " + center.getY() + ", " + (center.getZ() - 6) + ")").withStyle(ChatFormatting.GRAY));
            builder.sendSystemMessage(Component.literal("  · 村后山林决战空地: (" + center.getX() + ", " + center.getY() + ", " + (center.getZ() - 28) + ")（染血石子处右键飞羽开战！）").withStyle(ChatFormatting.GRAY));
            builder.sendSystemMessage(Component.literal("  ▶ 右键老农福伯即可开启剧情，随时按 [J] 键打开冒险日志！也可用 CustomNPCs 魔杖绑定对话 101 / 201。").withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, FLAG);
    }

    private static BlockState weatheredStone(RandomSource rng) {
        int r = rng.nextInt(10);
        if (r < 4) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 7) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        if (r < 9) return Blocks.STONE_BRICKS.defaultBlockState();
        return Blocks.GRAVEL.defaultBlockState();
    }

    private static BlockState weatheredWallBrick(RandomSource rng) {
        int r = rng.nextInt(10);
        if (r < 5) return Blocks.STONE_BRICKS.defaultBlockState();
        if (r < 8) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    }

    private static void prepareTerrain(ServerLevel level, BlockPos c, RandomSource rng) {
        int minX = -22, maxX = 22;
        int minZ = -42, maxZ = 22;
        for (int dx = minX; dx <= maxX; dx++) {
            for (int dz = minZ; dz <= maxZ; dz++) {
                boolean isClearing = dz < -18;
                double distClearing = Math.hypot(dx, dz + 28);
                if (isClearing && distClearing > 15.5) continue;

                // 铺设平整草地与深层支撑，杜绝悬空
                BlockPos top = c.offset(dx, -1, dz);
                set(level, top, (rng.nextInt(12) == 0 && !isClearing)
                        ? Blocks.COARSE_DIRT.defaultBlockState()
                        : Blocks.GRASS_BLOCK.defaultBlockState());
                for (int y = -2; y >= -5; y--) {
                    BlockPos below = c.offset(dx, y, dz);
                    if (level.getBlockState(below).isAir() || !level.getBlockState(below).isSolidRender(level, below)) {
                        set(level, below, y == -2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState());
                    }
                }
                // 清空上方障碍
                for (int y = 0; y <= 14; y++) {
                    BlockPos up = c.offset(dx, y, dz);
                    if (!level.getBlockState(up).isAir()) {
                        set(level, up, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    private static void buildMainRoadAndGate(ServerLevel level, BlockPos c, RandomSource rng) {
        // 渐变青石主道 z = -22..+21, x = -1..+1
        for (int dz = -22; dz <= 21; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                BlockState road = (Math.abs(dx) == 1 && rng.nextInt(4) == 0)
                        ? Blocks.DIRT_PATH.defaultBlockState()
                        : weatheredStone(rng);
                set(level, c.offset(dx, -1, dz), road);
            }
            // 路侧小碎石缘与偶发野花
            if (Math.abs(dz) > 6 && dz != 18) {
                if (rng.nextInt(5) == 0) {
                    set(level, c.offset(-2, 0, dz), rng.nextBoolean() ? Blocks.POPPY.defaultBlockState() : Blocks.DANDELION.defaultBlockState());
                }
                if (rng.nextInt(5) == 0) {
                    set(level, c.offset(2, 0, dz), rng.nextBoolean() ? Blocks.CORNFLOWER.defaultBlockState() : Blocks.OXEYE_DAISY.defaultBlockState());
                }
            }
        }
        // 横向岔路通往福伯农舍(-X)与麦田/鸡圈(+X)
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = 2; dz <= 4; dz++) {
                set(level, c.offset(dx, -1, dz), weatheredStone(rng));
            }
            if (dx >= 4 && dx <= 9) {
                set(level, c.offset(dx, -1, -5), weatheredStone(rng));
                set(level, c.offset(dx, -1, -6), weatheredStone(rng));
            }
        }

        // 路灯（每 8 格一对，带灯笼）
        int[] lampZ = {12, -6};
        for (int lz : lampZ) {
            for (int sx : new int[]{-3, 3}) {
                set(level, c.offset(sx, 0, lz), weatheredWallBrick(rng));
                set(level, c.offset(sx, 1, lz), Blocks.SPRUCE_FENCE.defaultBlockState());
                set(level, c.offset(sx, 2, lz), Blocks.SPRUCE_FENCE.defaultBlockState());
                set(level, c.offset(sx, 3, lz), Blocks.SPRUCE_SLAB.defaultBlockState());
                int inward = sx < 0 ? sx + 1 : sx - 1;
                set(level, c.offset(inward, 3, lz), Blocks.SPRUCE_FENCE.defaultBlockState());
                set(level, c.offset(inward, 2, lz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }

        // 村口木石牌坊 (z = +18)
        int gz = 18;
        for (int sx : new int[]{-3, 3}) {
            set(level, c.offset(sx, 0, gz), weatheredWallBrick(rng));
            set(level, c.offset(sx, 1, gz), weatheredWallBrick(rng));
            for (int y = 2; y <= 5; y++) {
                set(level, c.offset(sx, y, gz), Blocks.DARK_OAK_LOG.defaultBlockState());
            }
            set(level, c.offset(sx, 0, gz + 1), Blocks.STONE_BRICK_WALL.defaultBlockState());
            set(level, c.offset(sx, 0, gz - 1), Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        // 横梁与双层悬挑檐
        for (int dx = -4; dx <= 4; dx++) {
            set(level, c.offset(dx, 5, gz), Blocks.DARK_OAK_PLANKS.defaultBlockState());
            set(level, c.offset(dx, 6, gz - 1), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            set(level, c.offset(dx, 6, gz + 1), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            set(level, c.offset(dx, 6, gz), Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(level, c.offset(dx, 7, gz), Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        // 悬挂灯笼
        set(level, c.offset(-2, 4, gz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(level, c.offset(2, 4, gz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        // 牌坊正中金块点缀
        set(level, c.offset(0, 6, gz), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, c.offset(0, 5, gz + 1), Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.SOUTH).setValue(TrapDoorBlock.OPEN, true));
    }

    private static void buildPlazaWellAndChoppingBlock(ServerLevel level, BlockPos c, RandomSource rng) {
        // 圆形中心广场（半径 5.5）
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= 5.8) {
                    set(level, c.offset(dx, -1, dz), d >= 4.9 ? weatheredWallBrick(rng) : weatheredStone(rng));
                }
            }
        }

        // 古石井 (x = 0, z = 0)
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    set(level, c.offset(dx, -2, dz), Blocks.COBBLESTONE.defaultBlockState());
                    set(level, c.offset(dx, -1, dz), Blocks.WATER.defaultBlockState());
                    set(level, c.offset(dx, 0, dz), Blocks.WATER.defaultBlockState());
                } else {
                    set(level, c.offset(dx, 0, dz), weatheredWallBrick(rng));
                }
            }
        }
        // 井棚立柱与尖顶
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                set(level, c.offset(sx, 1, sz), Blocks.OAK_FENCE.defaultBlockState());
                set(level, c.offset(sx, 2, sz), Blocks.OAK_FENCE.defaultBlockState());
                set(level, c.offset(sx, 3, sz), Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        set(level, c.offset(0, 3, 0), Blocks.SPRUCE_PLANKS.defaultBlockState());
        set(level, c.offset(0, 4, 0), Blocks.SPRUCE_SLAB.defaultBlockState());
        set(level, c.offset(0, 2, 0), Blocks.CHAIN.defaultBlockState());

        // 案板营火台 (x = -3, z = -3) — 呼应「第 5 步案板求救」伏笔
        BlockPos blockBase = c.offset(-3, 0, -3);
        set(level, blockBase, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        set(level, blockBase.east(), Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        set(level, blockBase.above(), Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
        set(level, blockBase.south(2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        set(level, blockBase.west(), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        set(level, blockBase.west().above(), Blocks.LANTERN.defaultBlockState());
    }

    private static void buildDragonShrine(ServerLevel level, BlockPos c, RandomSource rng) {
        BlockPos s = c.offset(0, 0, -12);
        // 高台基座 7x7
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                set(level, s.offset(dx, 0, dz), weatheredWallBrick(rng));
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                    set(level, s.offset(dx, 1, dz), Blocks.POLISHED_ANDESITE.defaultBlockState());
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                        set(level, s.offset(dx, 1, dz), Blocks.RED_WOOL.defaultBlockState());
                    }
                }
            }
        }
        // 正面台阶
        for (int dx = -1; dx <= 1; dx++) {
            set(level, s.offset(dx, 0, 3), Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        }
        // 四根暗橡木+金纹圣柱
        for (int sx : new int[]{-2, 2}) {
            for (int sz : new int[]{-2, 2}) {
                set(level, s.offset(sx, 2, sz), Blocks.GOLD_BLOCK.defaultBlockState());
                set(level, s.offset(sx, 3, sz), Blocks.DARK_OAK_LOG.defaultBlockState());
                set(level, s.offset(sx, 4, sz), Blocks.DARK_OAK_LOG.defaultBlockState());
                set(level, s.offset(sx, 5, sz), Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
        // 檐口围栏装饰
        for (int i = -1; i <= 1; i++) {
            set(level, s.offset(i, 5, -2), Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(level, s.offset(i, 5, 2), Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(level, s.offset(-2, 5, i), Blocks.DARK_OAK_FENCE.defaultBlockState());
            set(level, s.offset(2, 5, i), Blocks.DARK_OAK_FENCE.defaultBlockState());
        }
        // 曜白双层翘角亭顶
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                if (edge) {
                    set(level, s.offset(dx, 6, dz), Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState());
                } else {
                    set(level, s.offset(dx, 6, dz), Blocks.DARK_OAK_PLANKS.defaultBlockState());
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, s.offset(dx, 7, dz), Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState());
            }
        }
        set(level, s.offset(0, 8, 0), Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, s.offset(0, 9, 0), Blocks.LANTERN.defaultBlockState());
        // 内垂灯笼
        set(level, s.offset(0, 5, 0), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 生成圣裔守望者（龙人）（TrialSentinelEntity）
        TrialSentinelEntity dragonGirl = ModEntities.TRIAL_SENTINEL.get().create(level);
        if (dragonGirl != null) {
            dragonGirl.moveTo(s.getX() + 0.5, s.getY() + 2.0, s.getZ() + 0.5, 0.0F, 0.0F);
            dragonGirl.setCustomName(Component.literal("圣裔守望者 · 龙人").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            dragonGirl.setCustomNameVisible(true);
            dragonGirl.setPersistenceRequired();
            level.addFreshEntity(dragonGirl);
        }
    }

    private static void buildFarmerHouseAndPotScene(ServerLevel level, BlockPos c, RandomSource rng) {
        // 农舍主体中心 x=-14, z=4, 宽 9 (dx: -18..-10), 深 7 (dz: 1..7)
        int x0 = -18, x1 = -10, z0 = 1, z1 = 7;

        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                boolean borderX = dx == x0 || dx == x1;
                boolean borderZ = dz == z0 || dz == z1;
                boolean corner = borderX && borderZ;
                boolean wall = borderX || borderZ;

                // 地板
                set(level, c.offset(dx, -1, dz), Blocks.SPRUCE_PLANKS.defaultBlockState());

                if (corner) {
                    for (int y = 0; y <= 3; y++) {
                        set(level, c.offset(dx, y, dz), y == 0 ? weatheredWallBrick(rng) : Blocks.OAK_LOG.defaultBlockState());
                    }
                } else if (wall) {
                    set(level, c.offset(dx, 0, dz), weatheredWallBrick(rng));
                    set(level, c.offset(dx, 1, dz), Blocks.BIRCH_PLANKS.defaultBlockState());
                    set(level, c.offset(dx, 2, dz), Blocks.WHITE_WOOL.defaultBlockState());
                    set(level, c.offset(dx, 3, dz), Blocks.OAK_LOG.defaultBlockState());
                } else {
                    for (int y = 0; y <= 3; y++) {
                        set(level, c.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 朝东（面对主广场）的木门与门廊
        BlockPos doorLower = c.offset(x1, 0, 4);
        set(level, doorLower, Blocks.OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.EAST)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(level, doorLower.above(), Blocks.OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.EAST)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(level, c.offset(x1 + 1, 2, 4), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        set(level, c.offset(x1 + 1, 3, 4), Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));

        // 凹入式玻璃窗 + 百叶窗 + 花槽
        for (int wx : new int[]{-15, -13}) {
            set(level, c.offset(wx, 1, z1), Blocks.GLASS_PANE.defaultBlockState());
            set(level, c.offset(wx, 1, z0), Blocks.GLASS_PANE.defaultBlockState());
            set(level, c.offset(wx, 1, z1 + 1), Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.SOUTH).setValue(TrapDoorBlock.OPEN, true));
            set(level, c.offset(wx, 0, z1 + 1), Blocks.GRASS_BLOCK.defaultBlockState());
            set(level, c.offset(wx, 1, z1 + 1), Blocks.POTTED_POPPY.defaultBlockState());
        }

        // 云杉悬挑双坡屋顶（沿 X 方向延伸，南北双坡）
        for (int dx = x0 - 1; dx <= x1 + 1; dx++) {
            for (int step = 0; step <= 4; step++) {
                int y = 4 + step;
                int northZ = z0 - 1 + step;
                int southZ = z1 + 1 - step;
                if (northZ < southZ) {
                    set(level, c.offset(dx, y, northZ), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
                    set(level, c.offset(dx, y, southZ), Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
                    // 填满山墙
                    if (dx == x0 || dx == x1) {
                        for (int fz = northZ + 1; fz < southZ; fz++) {
                            set(level, c.offset(dx, y, fz), Blocks.BIRCH_PLANKS.defaultBlockState());
                        }
                    }
                } else if (northZ == southZ) {
                    set(level, c.offset(dx, y, northZ), Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        // 烟囱
        for (int y = 5; y <= 9; y++) {
            set(level, c.offset(-16, y, 2), weatheredWallBrick(rng));
        }
        set(level, c.offset(-16, 10, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));

        // 农舍内饰
        set(level, c.offset(-17, 0, 2), Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, c.offset(-17, 0, 3), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.EAST));
        set(level, c.offset(-17, 0, 5), Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.EAST));
        set(level, c.offset(-17, 0, 6), Blocks.BOOKSHELF.defaultBlockState());
        set(level, c.offset(-14, 0, 6), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST).setValue(BedBlock.PART, BedPart.FOOT));
        set(level, c.offset(-15, 0, 6), Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.WEST).setValue(BedBlock.PART, BedPart.HEAD));
        set(level, c.offset(-14, 3, 4), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        // 农舍门口：遭殃的农人炼药锅现场 + 白色排泄物污渍（线索改为通过与众村民对话获取，不再直接掉地上）
        BlockPos potPos = c.offset(-8, 0, 4);
        set(level, potPos, Blocks.CAULDRON.defaultBlockState());
        set(level, potPos.south(), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        set(level, potPos.east(), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        // 门口改用干草块而非木桶，避免吸引原版村民作为职业工作站点扎堆堵门
        set(level, potPos.west().north(), Blocks.HAY_BLOCK.defaultBlockState());

        // 生成「焦急的老农 · 福伯」（站于炼药锅北侧，不堵农舍木门）
        spawnQuestFarmer(level, potPos.getX() + 0.5, potPos.getY() + 0.1, potPos.getZ() - 1.1, 0.0F);
    }

    public static Villager spawnQuestFarmer(ServerLevel level, double x, double y, double z, float yaw) {
        Villager farmer = EntityType.VILLAGER.create(level);
        if (farmer != null) {
            farmer.setVillagerData(farmer.getVillagerData().setProfession(VillagerProfession.FARMER));
            farmer.setVillagerXp(1);
            farmer.setCustomName(Component.literal("焦急的老农 · 福伯").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            farmer.setCustomNameVisible(true);
            farmer.addTag(TAG_NPC_FU);
            farmer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOWL));
            farmer.setPersistenceRequired();
            farmer.setInvulnerable(true);
            farmer.setNoAi(true);
            farmer.moveTo(x, y, z, yaw, 0.0F);
            level.addFreshEntity(farmer);
        }
        return farmer;
    }

    private static void spawnVillageResident(ServerLevel level, BlockPos pos, VillagerProfession profession,
                                             String name, float yaw, String roleTag, ItemStack heldProp) {
        Villager resident = EntityType.VILLAGER.create(level);
        if (resident != null) {
            resident.setVillagerData(resident.getVillagerData().setProfession(profession));
            resident.setVillagerXp(1);
            resident.setCustomName(Component.literal(name).withStyle(ChatFormatting.AQUA));
            resident.setCustomNameVisible(true);
            resident.addTag(roleTag);
            if (!heldProp.isEmpty()) {
                resident.setItemSlot(EquipmentSlot.MAINHAND, heldProp);
            }
            resident.setPersistenceRequired();
            resident.setInvulnerable(true);
            // 锁定各自岗位驻守，避免全村村民被农舍门前的床/炼药锅/木桶 POI 吸引去堵门
            resident.setNoAi(true);
            resident.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, yaw, 0.0F);
            level.addFreshEntity(resident);
        }
    }

    private static void buildRuinedWheatField(ServerLevel level, BlockPos c, RandomSource rng) {
        // 麦田中心 x = +12, z = +6 (dx: 7..16, dz: 2..10)
        int x0 = 7, x1 = 16, z0 = 2, z1 = 10;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                boolean border = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                if (border) {
                    set(level, c.offset(dx, -1, dz), weatheredWallBrick(rng));
                    if (!(dx == x0 && dz == 6)) {
                        set(level, c.offset(dx, 0, dz), Blocks.OAK_FENCE.defaultBlockState());
                    }
                    continue;
                }
                if (dx == 11 || dx == 12) {
                    if (dz == 6) {
                        set(level, c.offset(dx, -1, dz), Blocks.WATER.defaultBlockState());
                        continue;
                    }
                }
                // 刻意保留被疯鸟踩烂与啄毁的斑驳地块 + 白色鸟排泄物污渍
                int r = rng.nextInt(10);
                if (r < 3) {
                    set(level, c.offset(dx, -1, dz), Blocks.COARSE_DIRT.defaultBlockState());
                    if (r == 0) set(level, c.offset(dx, 0, dz), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
                    else if (r == 1) set(level, c.offset(dx, 0, dz), Blocks.DEAD_BUSH.defaultBlockState());
                } else {
                    set(level, c.offset(dx, -1, dz), Blocks.FARMLAND.defaultBlockState());
                    int age = rng.nextInt(3) == 0 ? 3 : 7;
                    set(level, c.offset(dx, 0, dz), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age));
                }
            }
        }
        // 稻草人装饰
        set(level, c.offset(14, 0, 8), Blocks.OAK_FENCE.defaultBlockState());
        set(level, c.offset(14, 1, 8), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, c.offset(14, 2, 8), Blocks.CARVED_PUMPKIN.defaultBlockState());
    }

    private static void buildBrokenChickenCoop(ServerLevel level, BlockPos c, RandomSource rng) {
        // 破鸡圈 dx: 8..15, dz: -10..-3
        int x0 = 8, x1 = 15, z0 = -10, z1 = -3;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) {
                boolean border = dx == x0 || dx == x1 || dz == z0 || dz == z1;
                set(level, c.offset(dx, -1, dz), rng.nextBoolean() ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.PODZOL.defaultBlockState());
                if (border) {
                    // 刻意敲出几处破损缺口表现“被拆散的鸡圈”
                    boolean gap = (dx == x0 && dz == -6) || (dx == x0 && dz == -5) || (dz == z1 && dx == 12) || (dx == x1 && dz == -8);
                    if (!gap) {
                        set(level, c.offset(dx, 0, dz), Blocks.OAK_FENCE.defaultBlockState());
                    }
                }
            }
        }
        set(level, c.offset(13, 0, -9), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, c.offset(14, 0, -9), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, c.offset(14, 1, -9), Blocks.HAY_BLOCK.defaultBlockState());
        set(level, c.offset(11, 0, -7), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        set(level, c.offset(12, 0, -4), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));

        // 4 只吓得乱跑的小鸡
        for (int i = 0; i < 4; i++) {
            Chicken ch = EntityType.CHICKEN.create(level);
            if (ch != null) {
                ch.moveTo(c.getX() + 9.5 + rng.nextInt(5), c.getY() + 0.1, c.getZ() - 8.5 + rng.nextInt(5), rng.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(ch);
            }
        }
    }

    private static void buildForestClearing(ServerLevel level, BlockPos c, RandomSource rng) {
        BlockPos clear = c.offset(0, 0, -28);
        // 中心“染血的石子”召唤标记
        set(level, clear.offset(0, 0, 0), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        set(level, clear.offset(1, 0, 0), Blocks.MOSSY_COBBLESTONE_SLAB.defaultBlockState());
        set(level, clear.offset(-1, 0, 1), Blocks.REDSTONE_WIRE.defaultBlockState());
        set(level, clear.offset(0, 0, 1), Blocks.REDSTONE_WIRE.defaultBlockState());
        set(level, clear.offset(1, 0, 1), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        set(level, clear.offset(0, 1, 0), Blocks.LANTERN.defaultBlockState());

        // 环绕空地的手造大树（留出南侧入口连接主道）
        int treeCount = 12;
        for (int i = 0; i < treeCount; i++) {
            double angle = (i / (double) treeCount) * Math.PI * 2.0;
            // 南侧 (sin > 0.7) 留出入口
            if (Math.sin(angle) > 0.75) continue;
            int tx = (int) Math.round(Math.cos(angle) * 12.0);
            int tz = (int) Math.round(Math.sin(angle) * 12.0);
            placeHandcraftedTree(level, clear.offset(tx, 0, tz), i % 2 == 0, rng);
        }
    }

    private static void placeHandcraftedTree(ServerLevel level, BlockPos base, boolean spruce, RandomSource rng) {
        int h = spruce ? 6 + rng.nextInt(2) : 5 + rng.nextInt(2);
        BlockState log = (spruce ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState leaf = (spruce ? Blocks.SPRUCE_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 0; y < h; y++) {
            set(level, base.above(y), log);
        }
        if (spruce) {
            for (int y = 2; y <= h + 1; y++) {
                int r = (y == h + 1) ? 0 : (y >= h - 1 ? 1 : (y % 2 == 0 ? 2 : 1));
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) + Math.abs(dz) > r + 1) continue;
                        BlockPos lp = base.offset(dx, y, dz);
                        if (level.getBlockState(lp).isAir()) set(level, lp, leaf);
                    }
                }
            }
        } else {
            for (int y = h - 2; y <= h + 1; y++) {
                int r = (y == h + 1) ? 1 : 2;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) == r && Math.abs(dz) == r && rng.nextBoolean()) continue;
                        BlockPos lp = base.offset(dx, y, dz);
                        if (level.getBlockState(lp).isAir()) set(level, lp, leaf);
                    }
                }
            }
        }
    }
}
