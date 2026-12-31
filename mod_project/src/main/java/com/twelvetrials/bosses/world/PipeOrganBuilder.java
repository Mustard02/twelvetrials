package com.twelvetrials.bosses.world;

import com.twelvetrials.bosses.music.PipeOrganMusicManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * 单区块紧凑型「教堂巴洛克管风琴」建造器（宽 11 × 深 6 × 高 11，完全落在单个 16×16 区块内）
 * + 内嵌真实音符盒 + 双排黑白琴键台 + 谱架讲台 + 「圣殿风琴师 · 塞巴斯蒂安」NPC。
 */
public final class PipeOrganBuilder {
    private static final int FLAG = Block.UPDATE_CLIENTS;
    public static final String TAG_ORGANIST = "tt_organist_npc";

    // 赫拉圣城主圣殿北侧后殿（面向南方大厅，紧贴 Z=-112 圣殿北墙）
    public static final BlockPos SANCTUARY_ORGAN_POS = new BlockPos(0, 90, -109);

    private PipeOrganBuilder() {}

    public static BlockPos buildInHeliosSanctuary(ServerLevel sl) {
        BlockPos pos = buildOrganAt(sl, SANCTUARY_ORGAN_POS, Direction.SOUTH, false);
        enhanceSanctuaryCathedral(sl);
        return pos;
    }

    /**
     * 为赫拉圣城主圣殿补全南侧正门墙（双开暗橡木大门 + 金黄彩绘窗）、
     * 6 盏金色枝形吊灯与地埋海晶灯，并清理殿内游荡的普通敌怪。
     */
    public static void enhanceSanctuaryCathedral(ServerLevel sl) {
        // 1. 南侧正门墙 (Z = -80, X = -13..+13, Y = 90..102)
        for (int x = -13; x <= 13; x++) {
            boolean isDoorCol = (x == -1 || x == 0);
            boolean isPilaster = (Math.abs(x) == 2 || Math.abs(x) == 7 || Math.abs(x) == 12);
            boolean isWindow = (x >= -11 && x <= -8) || (x >= -6 && x <= -3)
                    || (x >= 3 && x <= 6) || (x >= 8 && x <= 11);

            for (int y = 90; y <= 102; y++) {
                BlockPos p = new BlockPos(x, y, -80);
                if (isDoorCol && y <= 91) {
                    continue; // 下面单独放置双开门
                }
                if (x == 1 && y <= 92) {
                    set(sl, p, y == 92 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
                } else if (x >= -1 && x <= 1 && y == 92) {
                    set(sl, p, Blocks.GOLD_BLOCK.defaultBlockState());
                } else if (x >= -1 && x <= 1 && y == 93) {
                    set(sl, p, Blocks.GOLD_BLOCK.defaultBlockState());
                } else if (x >= -1 && x <= 1 && y >= 95 && y <= 99) {
                    set(sl, p, Blocks.YELLOW_STAINED_GLASS_PANE.defaultBlockState());
                } else if (isPilaster) {
                    set(sl, p, (y == 90 || y == 102) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
                } else if (isWindow && y >= 93 && y <= 98) {
                    set(sl, p, Blocks.YELLOW_STAINED_GLASS_PANE.defaultBlockState());
                } else {
                    set(sl, p, Blocks.CALCITE.defaultBlockState());
                }
            }
        }

        // 双开暗橡木大门（居中 X=-1 / X=0, Z=-80, Y=90..91）
        BlockState doorLeftLower = Blocks.DARK_OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.SOUTH)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
        BlockState doorRightLower = Blocks.DARK_OAK_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.SOUTH)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER)
                .setValue(DoorBlock.HINGE, DoorHingeSide.RIGHT);
        set(sl, new BlockPos(-1, 90, -80), doorLeftLower);
        set(sl, new BlockPos(-1, 91, -80), doorLeftLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        set(sl, new BlockPos(0, 90, -80), doorRightLower);
        set(sl, new BlockPos(0, 91, -80), doorRightLower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        // 门廊内外暖色挂灯
        int[][] doorLamps = {{-2, 92, -79}, {1, 92, -79}, {-2, 92, -81}, {1, 92, -81}};
        for (int[] lp : doorLamps) {
            set(sl, new BlockPos(lp[0], lp[1], lp[2]),
                    Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }

        // 2. 6 盏金色枝形吊灯（照亮高耸穹顶，消除昏暗感）
        int[] czList = {-86, -96, -106};
        for (int cx : new int[]{-9, 9}) {
            for (int cz : czList) {
                for (int cy = 103; cy >= 100; cy--) {
                    set(sl, new BlockPos(cx, cy, cz), Blocks.CHAIN.defaultBlockState());
                }
                set(sl, new BlockPos(cx, 99, cz), Blocks.GOLD_BLOCK.defaultBlockState());
                set(sl, new BlockPos(cx, 98, cz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                set(sl, new BlockPos(cx - 1, 99, cz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                set(sl, new BlockPos(cx + 1, 99, cz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                set(sl, new BlockPos(cx, 99, cz - 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                set(sl, new BlockPos(cx, 99, cz + 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }

        // 两侧过道地埋海晶灯 + 白毯柔和散光
        for (int x : new int[]{-12, 12}) {
            for (int z : new int[]{-84, -92, -100, -108}) {
                set(sl, new BlockPos(x, 89, z), Blocks.SEA_LANTERN.defaultBlockState());
                if (sl.getBlockState(new BlockPos(x, 90, z)).isAir()) {
                    set(sl, new BlockPos(x, 90, z), Blocks.WHITE_CARPET.defaultBlockState());
                }
            }
            set(sl, new BlockPos(x, 90, -110), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        }

        // 3. 清理圣殿内部游荡的普通敌对怪物（不触碰 Boss 或剧情实体）
        AABB cathedralBox = new AABB(-16, 88, -114, 16, 106, -78);
        List<Monster> toClear = new ArrayList<>();
        for (Monster m : sl.getEntitiesOfClass(Monster.class, cathedralBox)) {
            boolean isStoryOrBoss = false;
            for (String tag : m.getTags()) {
                if (tag.startsWith("tt_")) {
                    isStoryOrBoss = true;
                    break;
                }
            }
            var typeKey = EntityType.getKey(m.getType());
            boolean isVanilla = typeKey != null && "minecraft".equals(typeKey.getNamespace());
            if (isVanilla && !isStoryOrBoss) {
                toClear.add(m);
            }
        }
        for (Monster m : toClear) {
            m.discard();
        }

        // 4. 修复大圣殿入口与前庭大阶梯（补全中庭缝隙、消除 2 格断层、填充悬空台阶底座）
        repairSanctuaryStaircases(sl);
    }

    /**
     * 幂等修复赫拉圣城主圣殿前庭与大阶梯三处几何缺陷：
     *  1) 圣殿台基宽阶梯 (Z=-69..-71) 下方悬空，补齐实心底座；
     *  2) 中央大阶梯上段 (Z=-48..-53) 整体偏高 1 格形成 2 格死墙，下移对齐至 Y=81..86；
     *  3) 大阶梯顶端与北广场之间 Z=-54 存在 1 格缝隙，补齐至 Y=86 与广场无缝衔接。
     */
    public static void repairSanctuaryStaircases(ServerLevel sl) {
        BlockState stairNorth = Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.NORTH)
                .setValue(StairBlock.HALF, Half.BOTTOM);

        // 1. 圣殿台基宽阶梯 (Z=-69..-71, X=-12..+12)
        for (int step = 0; step < 3; step++) {
            int z = -69 - step;
            int y = 87 + step;
            for (int x = -12; x <= 12; x++) {
                BlockPos target = new BlockPos(x, y, z);
                if (!sl.isLoaded(target)) continue;
                boolean edge = Math.abs(x) == 12;
                BlockState support = edge ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState();
                for (int by = 86; by < y; by++) {
                    set(sl, new BlockPos(x, by, z), support);
                }
                set(sl, target, edge ? Blocks.GOLD_BLOCK.defaultBlockState() : stairNorth);
                for (int ay = y + 1; ay <= 93; ay++) {
                    BlockPos up = new BlockPos(x, ay, z);
                    if (!sl.getBlockState(up).isAir()) {
                        set(sl, up, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 2. 中央大阶梯上段 (Z=-48..-53, X=-6..+6, 台阶 Y=81..86 紧接 Z=-47 平台 Y=80)
        for (int s = 0; s < 6; s++) {
            int z = -48 - s;
            int stairY = 81 + s;
            int baseY = stairY - 1;
            for (int x = -6; x <= 6; x++) {
                BlockPos stairPos = new BlockPos(x, stairY, z);
                if (!sl.isLoaded(stairPos)) continue;
                for (int by = 72; by <= baseY; by++) {
                    set(sl, new BlockPos(x, by, z), Blocks.CALCITE.defaultBlockState());
                }
                if (Math.abs(x) == 6) {
                    set(sl, stairPos, (s == 0 || s == 4)
                            ? Blocks.GOLD_BLOCK.defaultBlockState()
                            : Blocks.QUARTZ_PILLAR.defaultBlockState());
                    BlockPos topPost = new BlockPos(x, stairY + 1, z);
                    if (s == 2 || s == 5) {
                        set(sl, topPost, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
                    } else if (!sl.getBlockState(topPost).isAir()) {
                        set(sl, topPost, Blocks.AIR.defaultBlockState());
                    }
                    for (int ay = stairY + 2; ay <= stairY + 8; ay++) {
                        BlockPos up = new BlockPos(x, ay, z);
                        if (!sl.getBlockState(up).isAir()) {
                            set(sl, up, Blocks.AIR.defaultBlockState());
                        }
                    }
                } else {
                    set(sl, stairPos, stairNorth);
                    for (int ay = stairY + 1; ay <= stairY + 8; ay++) {
                        BlockPos up = new BlockPos(x, ay, z);
                        if (!sl.getBlockState(up).isAir()) {
                            set(sl, up, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        // 3. 大阶梯顶端与北广场衔接行 (Z=-54, X=-32..+32, Y=86；保留 ±20 处广场灯柱)
        for (int x = -32; x <= 32; x++) {
            BlockPos top = new BlockPos(x, 86, -54);
            if (!sl.isLoaded(top)) continue;
            for (int by = 76; by <= 85; by++) {
                set(sl, new BlockPos(x, by, -54), Blocks.CALCITE.defaultBlockState());
            }
            BlockState surface;
            if (x == 0) {
                surface = Blocks.GOLD_BLOCK.defaultBlockState();
            } else if (Math.abs(x) == 1) {
                surface = Blocks.RED_WOOL.defaultBlockState();
            } else {
                surface = (((x + (-54)) & 1) == 0)
                        ? Blocks.CALCITE.defaultBlockState()
                        : Blocks.SMOOTH_QUARTZ.defaultBlockState();
            }
            set(sl, top, surface);
            if (Math.abs(x) <= 18) {
                for (int ay = 87; ay <= 95; ay++) {
                    BlockPos up = new BlockPos(x, ay, -54);
                    if (!sl.getBlockState(up).isAir()) {
                        set(sl, up, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
    }

    public static BlockPos buildOrganAt(ServerLevel sl, BlockPos consolePos, Direction facing, boolean includeAlcoveFloor) {
        Direction back = facing.getOpposite();
        Direction right = facing.getClockWise();

        // 可选：独立建造时铺设典雅的圣殿小台座并清空上方空间
        if (includeAlcoveFloor) {
            for (int lx = -6; lx <= 6; lx++) {
                for (int lz = -3; lz <= 4; lz++) {
                    BlockPos floor = rel(consolePos, right, back, lx, -1, lz);
                    boolean border = Math.abs(lx) == 6 || lz == -3 || lz == 4;
                    BlockState mat = border
                            ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                            : (Math.abs(lx) <= 1 && lz >= -2 ? Blocks.RED_CARPET.defaultBlockState()
                            : (((lx + lz) & 1) == 0 ? Blocks.CALCITE.defaultBlockState() : Blocks.SMOOTH_QUARTZ.defaultBlockState()));
                    if (mat.is(Blocks.RED_CARPET)) {
                        set(sl, floor, Blocks.GOLD_BLOCK.defaultBlockState());
                        set(sl, floor.above(), mat);
                    } else {
                        set(sl, floor, mat);
                    }
                    for (int dy = -2; dy >= -4; dy--) {
                        BlockPos below = rel(consolePos, right, back, lx, dy, lz);
                        if (!sl.getBlockState(below).isSolidRender(sl, below)) {
                            set(sl, below, Blocks.STONE_BRICKS.defaultBlockState());
                        }
                    }
                    for (int dy = 0; dy <= 11; dy++) {
                        BlockPos up = rel(consolePos, right, back, lx, dy, lz);
                        if (!mat.is(Blocks.RED_CARPET) || dy > 0) {
                            if (!sl.getBlockState(up).isAir()) {
                                set(sl, up, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }

        // 1. 风箱底座 (z = +1..+2, x = -5..+5, y = 0..2) —— 内嵌 5 枚真实音符盒！
        for (int lx = -5; lx <= 5; lx++) {
            for (int lz = 1; lz <= 2; lz++) {
                set(sl, rel(consolePos, right, back, lx, 0, lz),
                        (Math.abs(lx) == 5 || lz == 2)
                                ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                                : Blocks.DARK_OAK_PLANKS.defaultBlockState());
                set(sl, rel(consolePos, right, back, lx, 1, lz),
                        (lz == 2) ? Blocks.DARK_OAK_PLANKS.defaultBlockState()
                                : (Math.abs(lx) == 5 ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                                : Blocks.IRON_BARS.defaultBlockState()));
                set(sl, rel(consolePos, right, back, lx, 2, lz),
                        (Math.abs(lx) % 2 == 0) ? Blocks.GILDED_BLACKSTONE.defaultBlockState()
                                : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
            }
        }
        // 风箱背后嵌入 5 枚真实音符盒（视觉+共振）
        for (int lx : new int[]{-4, -2, 0, 2, 4}) {
            set(sl, rel(consolePos, right, back, lx, 1, 2), Blocks.NOTE_BLOCK.defaultBlockState());
        }

        // 2. 巴洛克对称金属管风琴排管（宽 11 × 高 11，中间最高塔尖 + 两侧双塔 + V 型韵律排管）
        int[] heights = {10, 8, 6, 7, 9, 11, 9, 7, 6, 8, 10}; // index 0..10 => lx = -5..+5
        for (int i = 0; i < heights.length; i++) {
            int lx = i - 5;
            int topY = heights[i];
            boolean tower = (Math.abs(lx) == 5 || Math.abs(lx) == 4 || lx == 0);
            BlockState pipeMat = (lx == 0 || Math.abs(lx) == 5)
                    ? Blocks.GOLD_BLOCK.defaultBlockState()
                    : ((Math.abs(lx) == 2 || Math.abs(lx) == 4)
                    ? Blocks.WAXED_COPPER_BLOCK.defaultBlockState()
                    : Blocks.IRON_BLOCK.defaultBlockState());
            for (int y = 3; y <= topY; y++) {
                set(sl, rel(consolePos, right, back, lx, y, 2), pipeMat);
                if (tower && y <= topY - 1) {
                    // 凸起立体前排排管
                    set(sl, rel(consolePos, right, back, lx, y, 1),
                            (y % 3 == 0) ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.WAXED_EXPOSED_COPPER.defaultBlockState());
                }
            }
            // 排管顶端冠饰
            BlockPos tip = rel(consolePos, right, back, lx, topY + 1, 2);
            if (lx == 0) {
                set(sl, tip, Blocks.SEA_LANTERN.defaultBlockState());
                set(sl, tip.above(), Blocks.LIGHTNING_ROD.defaultBlockState());
            } else if (Math.abs(lx) == 5) {
                set(sl, tip, Blocks.END_ROD.defaultBlockState());
            } else {
                set(sl, tip, Blocks.IRON_BARS.defaultBlockState());
            }
        }
        // 中央光晕与两侧暖色吊灯
        set(sl, rel(consolePos, right, back, -3, 3, 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        set(sl, rel(consolePos, right, back, 3, 3, 1), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));

        // 3. 双排黑白琴键控制台 + 乐谱架（Lectern） + 风琴师长凳
        set(sl, rel(consolePos, right, back, -2, 0, 0), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing));
        set(sl, rel(consolePos, right, back, -1, 0, 0), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        set(sl, rel(consolePos, right, back, 1, 0, 0), Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
        set(sl, rel(consolePos, right, back, 2, 0, 0), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing));
        // 谱架讲台位于 consolePos（右键同样可点歌！）
        set(sl, consolePos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, facing));
        // 长凳
        set(sl, rel(consolePos, right, back, 0, 0, -1), Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing.getOpposite()));

        // 4. 召唤「圣殿管风琴师 · 塞巴斯蒂安」（清理附近旧实例防重）
        List<Entity> old = new ArrayList<>();
        for (Entity e : sl.getAllEntities()) {
            if (e.getTags().contains(TAG_ORGANIST) && e.distanceToSqr(consolePos.getX() + 0.5, consolePos.getY(), consolePos.getZ() + 0.5) <= 14.0 * 14.0) {
                old.add(e);
            }
        }
        for (Entity e : old) e.discard();

        Villager organist = EntityType.VILLAGER.create(sl);
        if (organist != null) {
            BlockPos npcPos = rel(consolePos, right, back, 2, 0, -1);
            organist.setVillagerData(organist.getVillagerData().setProfession(VillagerProfession.LIBRARIAN));
            organist.setVillagerXp(1);
            organist.setCustomName(Component.literal("§6§l圣殿风琴师 · 塞巴斯蒂安"));
            organist.setCustomNameVisible(true);
            organist.addTag(TAG_ORGANIST);
            organist.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WRITABLE_BOOK));
            organist.setPersistenceRequired();
            organist.setInvulnerable(true);
            organist.setNoAi(true);
            organist.moveTo(npcPos.getX() + 0.5, npcPos.getY() + 0.05, npcPos.getZ() + 0.5, facing.toYRot(), 0.0F);
            sl.addFreshEntity(organist);
        }

        // 5. 注册到 3D 立体声管风琴调度器并默认循环播放巴赫 BWV 578！
        PipeOrganMusicManager.registerOrgan(sl, consolePos, facing);
        return consolePos;
    }

    private static BlockPos rel(BlockPos origin, Direction right, Direction back, int lx, int ly, int lz) {
        return origin.relative(right, lx).relative(back, lz).above(ly);
    }

    private static void set(ServerLevel sl, BlockPos pos, BlockState state) {
        sl.setBlock(pos, state, FLAG);
    }
}
