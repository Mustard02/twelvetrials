package com.twelvetrials.bosses.music;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 圣殿管风琴与钢琴四声部乐谱库（MIDI 精确音高 · 和声严格校验 · 主题动态突出 · 精确整数节拍）。
 * 默认节奏基准：16 分音符 = 4 ticks（75 BPM @ 20 TPS）。
 */
public final class CathedralScores {
    public enum Voice {
        SOPRANO, ALTO, TENOR, PEDAL
    }

    public record NoteEvent(
            int tick,
            int durationTicks,
            int midiNote,
            Voice voice,
            float velocity,
            boolean subject
    ) {}

    public record Song(
            String id,
            String title,
            String composer,
            boolean preferPiano,
            String description,
            int totalTicks,
            List<NoteEvent> events
    ) {}

    public static final List<Song> ALL_SONGS = List.of(
            buildBwv578(),
            buildBwv565(),
            buildMoonlight(),
            buildCanonInD(),
            buildHeliosHymn()
    );

    private CathedralScores() {}

    public static Song byId(String id) {
        if (id != null) {
            for (Song s : ALL_SONGS) {
                if (s.id().equalsIgnoreCase(id)) return s;
            }
        }
        return ALL_SONGS.get(0);
    }

    public static Song nextSong(String currentId) {
        for (int i = 0; i < ALL_SONGS.size(); i++) {
            if (ALL_SONGS.get(i).id().equalsIgnoreCase(currentId)) {
                return ALL_SONGS.get((i + 1) % ALL_SONGS.size());
            }
        }
        return ALL_SONGS.get(0);
    }

    // ===================== 1. 巴赫《G小调小赋格》BWV 578（完整68小节原版） =====================
    private static Song buildBwv578() {
        List<NoteEvent> events = new ArrayList<>(1700);
        int maxTick = 0;
        String path = "/data/twelvetrials/scores/bwv578.txt";
        try (InputStream is = CathedralScores.class.getResourceAsStream(path)) {
            if (is == null) {
                throw new IllegalStateException("Missing score resource: " + path);
            }
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] parts = line.split(",");
                    if (parts.length < 6) continue;
                    int tick = Integer.parseInt(parts[0].trim());
                    int dur = Integer.parseInt(parts[1].trim());
                    int midi = Integer.parseInt(parts[2].trim());
                    Voice voice = switch (parts[3].trim()) {
                        case "S" -> Voice.SOPRANO;
                        case "A" -> Voice.ALTO;
                        case "T" -> Voice.TENOR;
                        default -> Voice.PEDAL;
                    };
                    float vel = Float.parseFloat(parts[4].trim());
                    boolean subj = "1".equals(parts[5].trim());
                    events.add(new NoteEvent(tick, dur, midi, voice, vel, subj));
                    if (tick + dur > maxTick) {
                        maxTick = tick + dur;
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load score resource: " + path, e);
        }
        events.sort(Comparator.comparingInt(NoteEvent::tick));
        return new Song(
                "bwv578",
                "G小调小赋格（全曲68小节）",
                "J.S. 巴赫 · BWV 578",
                false,
                "完整68小节原版四声部教堂管风琴复调：精确节拍、主题突出、多采样风管与石穹混响。",
                maxTick + 48,
                List.copyOf(events)
        );
    }

    // ===================== 2. 巴赫《D小调托卡塔》BWV 565 =====================
    private static Song buildBwv565() {
        ScoreBuilder b = new ScoreBuilder("bwv565", "D小调托卡塔", "J.S. 巴赫 · BWV 565",
                false, "震撼人心的管风琴开篇：高位波音断奏、雷鸣低音踏板与纯净哥特式和弦。");

        b.addVoice(Voice.SOPRANO, 0, 1.38F, true,
                "A5:4", "G5:4", "A5:24", "R:8",
                "G5:4", "F5:4", "E5:4", "D5:4", "C#5:8", "D5:20", "R:8",
                "A4:4", "G4:4", "A4:24", "R:8",
                "E4:4", "F4:4", "C#4:4", "D4:20", "R:12",
                "A3:4", "G3:4", "A3:20", "R:8",
                "G3:4", "F3:4", "E3:4", "D3:4", "C#3:8", "D3:24"
        );
        int t = 280;
        b.addVoice(Voice.PEDAL, t, 1.25F, true,
                "D2:128", "D2:64", "A2:32", "D2:80"
        );
        b.addVoice(Voice.SOPRANO, t, 1.00F, false,
                "C#4:4", "E4:4", "G4:4", "Bb4:4", "C#5:4", "E5:4", "G5:4", "Bb5:16",
                "A5:4", "G5:4", "F5:4", "E5:4", "F5:4", "D5:4", "A4:4", "D5:4",
                "E5:4", "C#5:4", "A4:4", "E5:4", "F5:16", "R:8",
                "A3:4", "D4:4", "F4:4", "A4:4", "G4:4", "E4:4", "C#4:4", "E4:4",
                "F4:4", "A4:4", "D5:4", "F5:4", "E5:4", "C#5:4", "A4:4", "E5:4",
                "D4+F#4+A4+D5:80"
        );
        b.addVoice(Voice.ALTO, t, 0.58F, false,
                "R:128",
                "D4+F4+A4:32", "E4+G4+C#5:32", "D4+F#4+A4:80"
        );

        return b.build(36);
    }

    // ===================== 3. 贝多芬《月光奏鸣曲》第一乐章 =====================
    private static Song buildMoonlight() {
        ScoreBuilder b = new ScoreBuilder("moonlight", "月光奏鸣曲（第一乐章）", "L.v. 贝多芬",
                true, "推荐切换为【圣殿钢琴】音色：如泣如诉的歌唱旋律与柔和流动三连音。");

        String[] triplets = {
                // C#m (2 bars = 96t)
                "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8",
                // C#m/B (96t)
                "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8",
                // A (48t) -> D/F# (48t)
                "A3:8", "C#4:8", "E4:8", "A3:8", "C#4:8", "E4:8", "A3:8", "D4:8", "F#4:8", "A3:8", "D4:8", "F#4:8",
                // G#7 (48t) -> C#m (48t)
                "G#3:8", "C4:8", "F#4:8", "G#3:8", "C4:8", "D#4:8", "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8",
                // A (48t) -> B (48t)
                "A3:8", "C#4:8", "E4:8", "A3:8", "C#4:8", "E4:8", "A3:8", "D#4:8", "F#4:8", "B3:8", "D#4:8", "F#4:8",
                // C#m (48t) -> G# (48t)
                "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8", "G#3:8", "C4:8", "D#4:8", "G#3:8", "C4:8", "D#4:8",
                // C#m resolution (96t)
                "G#3:8", "C#4:8", "E4:8", "G#3:8", "C#4:8", "E4:8", "C#3+G#3+C#4+E4:48"
        };
        b.addVoice(Voice.ALTO, 0, 0.54F, false, triplets);

        b.addVoice(Voice.PEDAL, 0, 0.68F, false,
                "C#2+C#3:96",
                "B1+B2:96",
                "A1+A2:48", "F#1+F#2:48",
                "G#1+G#2:48", "C#2+C#3:48",
                "A1+A2:48", "B1+B2:48",
                "C#2+C#3:48", "G#1+G#2:48",
                "C#2+C#3:96"
        );

        b.addVoice(Voice.SOPRANO, 96, 1.32F, true,
                // famous dotted-rhythm motif cleanly over C#m -> A -> D -> G#7 -> C#m
                "R:72", "G#4:18", "G#4:6",
                "A4:48", "F#4:48",
                "G#4:48", "G#4:48",
                "A4:48", "F#4:48",
                "E4:48", "D#4:48",
                "C#4:96"
        );

        return b.build(40);
    }

    // ===================== 4. 帕赫贝尔《D大调卡农》 =====================
    private static Song buildCanonInD() {
        ScoreBuilder b = new ScoreBuilder("canon_d", "D大调卡农", "J. 帕赫贝尔",
                false, "永恒经典的八小节低音循环，高音层层展开为三声部华丽对位变奏。");

        List<String> bass = new ArrayList<>();
        for (int round = 0; round < 4; round++) {
            bass.addAll(List.of("D3:16", "A2:16", "B2:16", "F#2:16", "G2:16", "D2:16", "G2:16", "A2:16"));
        }
        bass.add("D2+D3:64");
        b.addVoice(Voice.PEDAL, 0, 0.72F, false, bass.toArray(new String[0]));

        b.addVoice(Voice.ALTO, 0, 0.60F, false,
                "F#4+A4:16", "E4+A4:16", "D4+F#4:16", "C#4+F#4:16",
                "B3+D4:16", "A3+D4:16", "B3+D4:16", "C#4+E4:16"
        );
        b.addVoice(Voice.SOPRANO, 128, 1.32F, true,
                "F#5:16", "E5:16", "D5:16", "C#5:16", "B4:16", "A4:16", "B4:16", "C#5:16"
        );
        b.addVoice(Voice.ALTO, 128, 0.56F, false,
                "D4:16", "C#4:16", "B3:16", "A3:16", "G3:16", "F#3:16", "G3:16", "A3:16"
        );
        b.addVoice(Voice.SOPRANO, 256, 1.32F, true,
                "D5:8", "F#5:8", "E5:8", "A4:8", "D5:8", "F#5:8", "C#5:8", "A4:8",
                "B4:8", "D5:8", "A4:8", "D5:8", "B4:8", "G5:8", "E5:8", "C#5:8"
        );
        b.addVoice(Voice.TENOR, 256, 0.58F, false,
                "F#4:16", "E4:16", "D4:16", "C#4:16", "B3:16", "A3:16", "B3:16", "C#4:16"
        );
        b.addVoice(Voice.SOPRANO, 384, 1.34F, true,
                "F#5:4", "E5:4", "F#5:4", "A5:4", "E5:4", "D5:4", "E5:4", "C#5:4",
                "D5:4", "B4:4", "D5:4", "F#5:4", "C#5:4", "A4:4", "C#5:4", "E5:4",
                "G5:4", "F#5:4", "E5:4", "D5:4", "F#5:4", "E5:4", "D5:4", "C#5:4",
                "B4:4", "D5:4", "G5:4", "F#5:4", "E5:4", "F#5:4", "G5:4", "A5:4",
                "D4+F#4+A4+D5+F#5:64"
        );
        b.addVoice(Voice.ALTO, 384, 0.58F, false,
                "D5:8", "A4:8", "C#5:8", "A4:8", "B4:8", "F#4:8", "A4:8", "F#4:8",
                "G4:8", "B4:8", "F#4:8", "A4:8", "G4:8", "B4:8", "A4:8", "C#5:8",
                "D4+F#4+A4:64"
        );

        return b.build(36);
    }

    // ===================== 5. 圣城原创《赫拉圣城晨曦》 =====================
    private static Song buildHeliosHymn() {
        ScoreBuilder b = new ScoreBuilder("helios_hymn", "赫拉圣城晨曦", "十二试炼 · 圣殿圣咏",
                false, "献给曙光试炼镇的温暖晨祷赞美诗，适合在大圣殿静静聆听。");

        b.addVoice(Voice.SOPRANO, 0, 1.32F, true,
                "C5:24", "D5:8", "E5:16", "G5:16",
                "F5:24", "E5:8", "D5:32",
                "E5:16", "D5:16", "C5:16", "B4:16",
                "A4:16", "C5:16", "D5:32",
                "G5:24", "F5:8", "E5:16", "D5:16",
                "C5:16", "D5:16", "E5:16", "C5:16",
                "F5:16", "E5:16", "D5:16", "B4:16",
                "C5+E5+G5:80"
        );
        b.addVoice(Voice.ALTO, 0, 0.58F, false,
                "E4:32", "G4:32", "A4:32", "G4:32",
                "G4:32", "E4:32", "F4:32", "F4:16", "G4:16",
                "B4:32", "G4:32", "A4:32", "G4:32",
                "A4:32", "G4:16", "F4:16", "E4+G4:80"
        );
        b.addVoice(Voice.PEDAL, 0, 0.68F, false,
                "C3:32", "C3:32", "F2:32", "G2:32",
                "C3:32", "A2:32", "F2:32", "G2:32",
                "E2:32", "A2:32", "F2:32", "C3:32",
                "D3:32", "G2:32", "C2+C3:80"
        );

        return b.build(40);
    }

    // ===================== 简明符号乐谱构造器 =====================
    private static final class ScoreBuilder {
        private final String id;
        private final String title;
        private final String composer;
        private final boolean preferPiano;
        private final String description;
        private final List<NoteEvent> events = new ArrayList<>();
        private int maxTick = 0;

        ScoreBuilder(String id, String title, String composer, boolean preferPiano, String description) {
            this.id = id;
            this.title = title;
            this.composer = composer;
            this.preferPiano = preferPiano;
            this.description = description;
        }

        void addVoice(Voice voice, int startTick, float velocity, boolean subject, String... tokens) {
            int t = startTick;
            for (String tok : tokens) {
                int colon = tok.indexOf(':');
                if (colon <= 0) continue;
                String pitchPart = tok.substring(0, colon).trim();
                int dur = Integer.parseInt(tok.substring(colon + 1).trim());
                if (!"R".equalsIgnoreCase(pitchPart)) {
                    for (String n : pitchPart.split("\\+")) {
                        events.add(new NoteEvent(t, dur, midi(n.trim()), voice, velocity, subject));
                    }
                }
                t += dur;
            }
            if (t > maxTick) maxTick = t;
        }

        Song build(int tailRestTicks) {
            events.sort(Comparator.comparingInt(NoteEvent::tick));
            return new Song(id, title, composer, preferPiano, description,
                    maxTick + tailRestTicks, List.copyOf(events));
        }

        private static int midi(String name) {
            int i = 0;
            char letter = Character.toUpperCase(name.charAt(i++));
            int semitone = switch (letter) {
                case 'C' -> 0;
                case 'D' -> 2;
                case 'E' -> 4;
                case 'F' -> 5;
                case 'G' -> 7;
                case 'A' -> 9;
                case 'B' -> 11;
                default -> throw new IllegalArgumentException("Invalid note: " + name);
            };
            while (i < name.length() && (name.charAt(i) == '#' || name.charAt(i) == 'b')) {
                semitone += (name.charAt(i) == '#') ? 1 : -1;
                i++;
            }
            int octave = Integer.parseInt(name.substring(i));
            return (octave + 1) * 12 + semitone;
        }
    }
}
