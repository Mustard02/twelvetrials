package com.twelvetrials.bosses.music;

import com.twelvetrials.bosses.TwelveTrialsMod;
import com.twelvetrials.bosses.event.TownDialogueManager;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.registry.ModSounds;
import com.twelvetrials.bosses.world.PipeOrganBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 零区块损坏的 3D 立体声「教堂管风琴 & 圣殿钢琴」播放引擎：
 *  - SavedData 持久化全部管风琴坐标、曲目、音色与循环模式
 *  - 区块未加载或 48 格内无玩家时自动静默暂停，靠近无缝恢复
 *  - 多采样巴洛克教堂管风琴 & 音乐会三角钢琴自定义 OGG（柔和起音、真实连续风箱延音、内嵌 Schroeder 石穹混响）
 *  - 多发声点 3D 音栓分散（主风管 + 对侧镜面 16'/8'/4' 八度耦合，零延迟同步发声，无弹球回声）
 *  - 零音头 180ms 缓入石穹光晕（organ_halo）用于自然铺展教堂余韵与长音延续
 *  - 精确整数 tick 乐谱时钟（无浮点漂移）
 */
@Mod.EventBusSubscriber(modid = TwelveTrialsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PipeOrganMusicManager {
    private static final String DATA_NAME = "twelvetrials_organs";
    private static final int MAX_ACTIVE_SUSTAINS = 6;
    private static final int SUSTAIN_PULSE_INTERVAL = 18;
    private static final int[] ZONE_ROOT_MIDI = {36, 48, 60, 72};

    public enum InstrumentMode {
        ORGAN("教堂管风琴"),
        PIANO("圣殿钢琴");

        public final String label;

        InstrumentMode(String label) {
            this.label = label;
        }

        public InstrumentMode next() {
            return this == ORGAN ? PIANO : ORGAN;
        }
    }

    public enum LoopMode {
        SINGLE("单曲循环"),
        PLAYLIST("顺序轮播");

        public final String label;

        LoopMode(String label) {
            this.label = label;
        }

        public LoopMode next() {
            return this == SINGLE ? PLAYLIST : SINGLE;
        }
    }

    public static final class ActiveSustain {
        final int midiNote;
        final CathedralScores.Voice voice;
        final float baseVolume;
        final boolean subject;
        final int endTick;
        int ageTicks = 0;

        ActiveSustain(int midiNote, CathedralScores.Voice voice, float baseVolume, boolean subject, int endTick) {
            this.midiNote = midiNote;
            this.voice = voice;
            this.baseVolume = baseVolume;
            this.subject = subject;
            this.endTick = endTick;
        }
    }

    public static final class OrganInstance {
        public final BlockPos pos;
        public Direction facing;
        public String songId;
        public InstrumentMode mode;
        public LoopMode loopMode;
        public boolean playing;
        public transient int songPosTicks = 0;
        public transient int nextEventIdx = 0;
        public transient int realTicks = 0;
        public transient List<ActiveSustain> activeSustains = new ArrayList<>();

        public OrganInstance(BlockPos pos, Direction facing, String songId,
                             InstrumentMode mode, LoopMode loopMode, boolean playing) {
            this.pos = pos.immutable();
            this.facing = facing != null && facing.getAxis().isHorizontal() ? facing : Direction.SOUTH;
            this.songId = songId == null || songId.isEmpty() ? "bwv578" : songId;
            this.mode = mode == null ? InstrumentMode.ORGAN : mode;
            this.loopMode = loopMode == null ? LoopMode.SINGLE : loopMode;
            this.playing = playing;
        }

        public void resetCursor() {
            this.songPosTicks = 0;
            this.nextEventIdx = 0;
            this.activeSustains.clear();
        }

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putInt("X", pos.getX());
            t.putInt("Y", pos.getY());
            t.putInt("Z", pos.getZ());
            t.putString("Facing", facing.getName());
            t.putString("SongId", songId);
            t.putString("Mode", mode.name());
            t.putString("Loop", loopMode.name());
            t.putBoolean("Playing", playing);
            return t;
        }

        public static OrganInstance load(CompoundTag t) {
            BlockPos pos = new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z"));
            Direction dir = Direction.byName(t.getString("Facing"));
            String songId = t.getString("SongId");
            InstrumentMode mode = "PIANO".equalsIgnoreCase(t.getString("Mode"))
                    ? InstrumentMode.PIANO : InstrumentMode.ORGAN;
            LoopMode loop = "PLAYLIST".equalsIgnoreCase(t.getString("Loop"))
                    ? LoopMode.PLAYLIST : LoopMode.SINGLE;
            boolean playing = !t.contains("Playing") || t.getBoolean("Playing");
            return new OrganInstance(pos, dir, songId, mode, loop, playing);
        }
    }

    public static final class OrganSavedData extends SavedData {
        private final Map<BlockPos, OrganInstance> organs = new ConcurrentHashMap<>();

        public OrganSavedData() {}

        public static OrganSavedData load(CompoundTag tag) {
            OrganSavedData data = new OrganSavedData();
            ListTag list = tag.getList("Organs", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                OrganInstance inst = OrganInstance.load(list.getCompound(i));
                data.organs.put(inst.pos, inst);
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (OrganInstance inst : organs.values()) {
                list.add(inst.save());
            }
            tag.put("Organs", list);
            return tag;
        }

        public Map<BlockPos, OrganInstance> map() {
            return organs;
        }
    }

    private PipeOrganMusicManager() {}

    public static OrganSavedData data(ServerLevel sl) {
        return sl.getDataStorage().computeIfAbsent(OrganSavedData::load, OrganSavedData::new, DATA_NAME);
    }

    public static OrganInstance registerOrgan(ServerLevel sl, BlockPos pos, Direction facing) {
        OrganSavedData sd = data(sl);
        OrganInstance inst = new OrganInstance(pos, facing, "bwv578", InstrumentMode.ORGAN, LoopMode.SINGLE, true);
        sd.map().put(pos.immutable(), inst);
        sd.setDirty();
        return inst;
    }

    public static OrganInstance findNearestOrgan(ServerLevel sl, BlockPos refPos, double maxDist) {
        OrganSavedData sd = data(sl);
        OrganInstance best = null;
        double bestSq = maxDist * maxDist;
        for (OrganInstance inst : sd.map().values()) {
            double dSq = inst.pos.distSqr(refPos);
            if (dSq <= bestSq) {
                bestSq = dSq;
                best = inst;
            }
        }
        return best;
    }

    public static void playSong(ServerLevel sl, OrganInstance inst, String songId) {
        CathedralScores.Song song = CathedralScores.byId(songId);
        inst.songId = song.id();
        inst.playing = true;
        inst.resetCursor();
        data(sl).setDirty();
        notifyNearbyBgmSuppress(sl, inst.pos, 48.0, 45);
    }

    public static void setMode(ServerLevel sl, OrganInstance inst, InstrumentMode mode) {
        inst.mode = mode;
        if (mode == InstrumentMode.PIANO) {
            inst.activeSustains.clear();
        }
        data(sl).setDirty();
    }

    public static void setLoopMode(ServerLevel sl, OrganInstance inst, LoopMode loop) {
        inst.loopMode = loop;
        data(sl).setDirty();
    }

    public static void setPlaying(ServerLevel sl, OrganInstance inst, boolean playing) {
        inst.playing = playing;
        if (!playing) {
            inst.activeSustains.clear();
        }
        data(sl).setDirty();
        if (playing) {
            notifyNearbyBgmSuppress(sl, inst.pos, 48.0, 45);
        } else {
            notifyNearbyBgmSuppress(sl, inst.pos, 56.0, 0);
        }
    }

    private static void notifyNearbyBgmSuppress(ServerLevel sl, BlockPos pos, double radius, int suppressTicks) {
        double rSq = radius * radius;
        for (ServerPlayer p : sl.getPlayers(pl -> !pl.isSpectator()
                && pl.distanceToSqr(pos.getX() + 0.5, pos.getY() + 2.0, pos.getZ() + 0.5) <= rSq)) {
            ModNetwork.sendOrganBgmSuppress(p, suppressTicks);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel sl)) return;
        OrganSavedData sd = data(sl);
        if (sd.map().isEmpty()) return;

        List<OrganInstance> snapshot = new ArrayList<>(sd.map().values());
        for (OrganInstance inst : snapshot) {
            if (!inst.playing || !sl.isLoaded(inst.pos)) continue;

            // 48 格内无玩家时自动静默休眠，靠近即恢复
            List<ServerPlayer> listeners = sl.getPlayers(p -> !p.isSpectator()
                    && p.distanceToSqr(inst.pos.getX() + 0.5, inst.pos.getY() + 2.0, inst.pos.getZ() + 0.5) <= 48.0 * 48.0);
            if (listeners.isEmpty()) continue;

            // 每 20 真实 tick (1s) 续约一次原版 BGM 压制租约 (~2.25s)
            if (inst.realTicks % 20 == 0) {
                for (ServerPlayer p : listeners) {
                    ModNetwork.sendOrganBgmSuppress(p, 45);
                }
            }
            inst.realTicks++;

            CathedralScores.Song song = CathedralScores.byId(inst.songId);
            List<CathedralScores.NoteEvent> events = song.events();
            while (inst.nextEventIdx < events.size() && events.get(inst.nextEventIdx).tick() <= inst.songPosTicks) {
                CathedralScores.NoteEvent ne = events.get(inst.nextEventIdx++);
                playSpatialAttack(sl, inst, ne);
                if (inst.mode == InstrumentMode.ORGAN && ne.durationTicks() >= 32) {
                    if (inst.activeSustains.size() >= MAX_ACTIVE_SUSTAINS) {
                        inst.activeSustains.remove(0);
                    }
                    inst.activeSustains.add(new ActiveSustain(
                            ne.midiNote(), ne.voice(), ne.velocity(), ne.subject(),
                            ne.tick() + ne.durationTicks()
                    ));
                }
            }

            // 超长持续音（>=32 tick）：每 18 tick 仅以零音头 180ms 缓入石穹光晕自然无缝接续
            if (inst.mode == InstrumentMode.ORGAN && !inst.activeSustains.isEmpty()) {
                Iterator<ActiveSustain> it = inst.activeSustains.iterator();
                while (it.hasNext()) {
                    ActiveSustain as = it.next();
                    as.ageTicks++;
                    int remaining = as.endTick - inst.songPosTicks;
                    if (remaining <= 14) {
                        it.remove();
                        continue;
                    }
                    if (as.ageTicks % SUSTAIN_PULSE_INTERVAL == 0) {
                        float fade = (remaining < 24) ? Math.max(0.25F, remaining / 24.0F) : 1.0F;
                        playOrganSustainHalo(sl, inst, as, fade);
                    }
                }
            }

            inst.songPosTicks++;

            if (inst.songPosTicks >= song.totalTicks()) {
                if (inst.loopMode == LoopMode.PLAYLIST) {
                    inst.songId = CathedralScores.nextSong(inst.songId).id();
                    sd.setDirty();
                }
                inst.resetCursor();
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        if (sp.tickCount % 40 != 0) return;
        ServerLevel sl = sp.serverLevel();
        if (!sl.dimension().equals(Level.OVERWORLD)) return;

        // 初次靠近赫拉圣城主圣殿时自动建起教堂管风琴、正门与吊灯（幂等）
        BlockPos sanctPos = PipeOrganBuilder.SANCTUARY_ORGAN_POS;
        boolean cathedralPresent = sl.isLoaded(sanctPos)
                && sl.getBlockState(new BlockPos(0, 92, -112)).is(Blocks.CALCITE);
        if (sp.distanceToSqr(sanctPos.getX() + 0.5, sanctPos.getY(), sanctPos.getZ() + 0.5) <= 44.0 * 44.0) {
            if (cathedralPresent && findNearestOrgan(sl, sanctPos, 8.0) == null
                    && sl.getBlockState(new BlockPos(0, 90, -108)).is(Blocks.RED_CARPET)) {
                PipeOrganBuilder.buildInHeliosSanctuary(sl);
            } else if (cathedralPresent && sl.isLoaded(new BlockPos(0, 90, -80))
                    && sl.getBlockState(new BlockPos(0, 90, -80)).isAir()) {
                PipeOrganBuilder.enhanceSanctuaryCathedral(sl);
            }
        }

        // 自动检测并修复圣殿前庭与大阶梯的缝隙/悬空/2格断层（兼容旧存档）
        if (sp.distanceToSqr(0.5, 86.0, -75.0) <= 76.0 * 76.0
                && cathedralPresent
                && sl.isLoaded(new BlockPos(0, 81, -48))
                && sl.isLoaded(new BlockPos(0, 86, -54))
                && sl.isLoaded(new BlockPos(0, 87, -70))) {
            boolean hollowPodium = sl.getBlockState(new BlockPos(0, 87, -70)).isAir();
            boolean bridgeGap = !sl.getBlockState(new BlockPos(0, 86, -54)).isSolidRender(sl, new BlockPos(0, 86, -54));
            boolean highStepWall = sl.getBlockState(new BlockPos(0, 82, -48)).is(Blocks.SMOOTH_QUARTZ_STAIRS);
            if (hollowPodium || bridgeGap || highStepWall) {
                PipeOrganBuilder.repairSanctuaryStaircases(sl);
            }
        }
    }

    @SubscribeEvent
    public static void onNaturalMonsterSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        if (!(event.getEntity() instanceof Monster)) return;
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        BlockPos pos = new BlockPos((int) Math.floor(event.getX()), (int) Math.floor(event.getY()), (int) Math.floor(event.getZ()));
        if (findNearestOrgan(sl, pos, 32.0) != null) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickLectern(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!event.getLevel().getBlockState(event.getPos()).is(Blocks.LECTERN)) return;

        OrganInstance inst = findNearestOrgan(sp.serverLevel(), event.getPos(), 3.0);
        if (inst == null) return;

        int speakerId = -1;
        for (Entity e : sp.serverLevel().getAllEntities()) {
            if (e.getTags().contains(PipeOrganBuilder.TAG_ORGANIST)
                    && e.distanceToSqr(inst.pos.getX() + 0.5, inst.pos.getY(), inst.pos.getZ() + 0.5) <= 12.0 * 12.0) {
                speakerId = e.getId();
                break;
            }
        }
        TownDialogueManager.openOrganistDialogue(sp, speakerId, inst.pos);
        event.setCanceled(true);
    }

    // ===================== 3D 立体声坐标与纯净音色注册 =====================
    private static double[] emitterCoords(OrganInstance inst, CathedralScores.Voice voice) {
        Direction back = inst.facing.getOpposite();
        Direction right = inst.facing.getClockWise();
        double lateral;
        double height;
        switch (voice) {
            case SOPRANO -> {
                lateral = -2.8;
                height = 5.2;
            }
            case ALTO -> {
                lateral = 0.0;
                height = 4.6;
            }
            case TENOR -> {
                lateral = 2.8;
                height = 4.0;
            }
            default -> {
                lateral = 0.0;
                height = 1.6;
            }
        }
        double x = inst.pos.getX() + 0.5 + right.getStepX() * lateral + back.getStepX() * 1.3;
        double y = inst.pos.getY() + height;
        double z = inst.pos.getZ() + 0.5 + right.getStepZ() * lateral + back.getStepZ() * 1.3;
        return new double[]{x, y, z};
    }

    private static double[] mirrorCoords(OrganInstance inst, CathedralScores.Voice voice) {
        Direction front = inst.facing;
        Direction right = inst.facing.getClockWise();
        double lateral = switch (voice) {
            case SOPRANO -> 3.2;
            case TENOR -> -3.2;
            default -> 0.0;
        };
        double x = inst.pos.getX() + 0.5 + right.getStepX() * lateral + front.getStepX() * 1.5;
        double y = inst.pos.getY() + 5.8;
        double z = inst.pos.getZ() + 0.5 + right.getStepZ() * lateral + front.getStepZ() * 1.5;
        return new double[]{x, y, z};
    }

    private static double[] ceilingHaloCoords(OrganInstance inst) {
        Direction front = inst.facing;
        double x = inst.pos.getX() + 0.5 + front.getStepX() * 5.5;
        double y = inst.pos.getY() + 8.8;
        double z = inst.pos.getZ() + 0.5 + front.getStepZ() * 5.5;
        return new double[]{x, y, z};
    }

    private static int zoneIndex(int midiNote) {
        if (midiNote <= 42) return 0;
        if (midiNote <= 54) return 1;
        if (midiNote <= 66) return 2;
        return 3;
    }

    private static float pitchFor(int midiNote, int zone) {
        int semis = Math.max(-12, Math.min(12, midiNote - ZONE_ROOT_MIDI[zone]));
        return (float) Math.pow(2.0, semis / 12.0);
    }

    private static void playSpatialAttack(ServerLevel sl, OrganInstance inst, CathedralScores.NoteEvent ne) {
        double[] p = emitterCoords(inst, ne.voice());
        double[] mp = mirrorCoords(inst, ne.voice());
        int m = ne.midiNote();
        int z = zoneIndex(m);
        float gain = ne.subject() ? (ne.velocity() * 0.92F) : (ne.velocity() * 0.68F);

        if (inst.mode == InstrumentMode.ORGAN) {
            boolean longNote = ne.durationTicks() >= 11;
            SoundEvent mainSound = longNote ? ModSounds.organLong(z) : ModSounds.organShort(z);

            // 主风管立面（内嵌真实风箱起音与 Schroeder 石穹混响，无离散弹球回声）
            emit(sl, p[0], p[1], p[2], mainSound, 0.90F * gain, pitchFor(m, z));

            // 对侧风管箱（同 tick 零延迟 3D 宽度 + 16'/4' 八度耦合）
            if (ne.voice() == CathedralScores.Voice.PEDAL && m >= 48) {
                int subM = m - 12;
                int subZ = zoneIndex(subM);
                SoundEvent subSound = longNote ? ModSounds.organLong(subZ) : ModSounds.organShort(subZ);
                emit(sl, mp[0], mp[1], mp[2], subSound, 0.32F * gain, pitchFor(subM, subZ));
            } else if (m >= 55) {
                int subM = m - 12;
                int subZ = zoneIndex(subM);
                SoundEvent subSound = longNote ? ModSounds.organLong(subZ) : ModSounds.organShort(subZ);
                emit(sl, mp[0], mp[1], mp[2], subSound, 0.26F * gain, pitchFor(subM, subZ));
            }
            if (ne.subject() && m <= 71) {
                int octM = m + 12;
                int octZ = zoneIndex(octM);
                SoundEvent octSound = longNote ? ModSounds.organLong(octZ) : ModSounds.organShort(octZ);
                emit(sl, mp[0], mp[1], mp[2], octSound, 0.20F * gain, pitchFor(octM, octZ));
            }

            // 高石穹光晕（仅用于踏板与长音，避免 16 分音符快速经过句发糊）
            if (ne.voice() == CathedralScores.Voice.PEDAL || ne.durationTicks() >= 8) {
                double[] hp = ceilingHaloCoords(inst);
                float haloVol = (ne.subject() ? 0.38F : 0.28F) * gain;
                emit(sl, hp[0], hp[1], hp[2], ModSounds.organHalo(z), haloVol, pitchFor(m, z));
            }
        } else {
            // 音乐会三角钢琴模式（多采样自然衰减 + 厅堂混响 + 同 tick 音板立体声展宽）
            SoundEvent pianoSound = ModSounds.piano(z);
            float pv = pitchFor(m, z);
            emit(sl, p[0], p[1], p[2], pianoSound, 0.92F * gain, pv);
            emit(sl, mp[0], mp[1], mp[2], pianoSound, 0.24F * gain, pv);
        }

        // 同步彩色音符粒子（count=0 时 xDist 作为音高色相 0..1）
        double colorVal = (Math.floorMod(m, 24)) / 24.0;
        sl.sendParticles(ParticleTypes.NOTE, p[0], p[1] + 0.35, p[2], 0, colorVal, 0.0, 0.0, 1.0);
    }

    private static void playOrganSustainHalo(ServerLevel sl, OrganInstance inst, ActiveSustain as, float tailFade) {
        double[] hp = ceilingHaloCoords(inst);
        int m = as.midiNote;
        int z = zoneIndex(m);
        float gain = (as.subject ? as.baseVolume * 0.92F : as.baseVolume * 0.68F);
        emit(sl, hp[0], hp[1], hp[2], ModSounds.organHalo(z), tailFade * 0.42F * gain, pitchFor(m, z));
    }

    private static void emit(ServerLevel sl, double x, double y, double z,
                             SoundEvent sound, float volume, float pitchVal) {
        sl.playSound(null, x, y, z, sound, SoundSource.RECORDS, Math.min(1.5F, volume), pitchVal);
    }
}
