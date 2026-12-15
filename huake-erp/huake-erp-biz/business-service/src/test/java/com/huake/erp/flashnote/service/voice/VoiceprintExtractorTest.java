package com.huake.erp.flashnote.service.voice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 挑片段、选发言人、拼 WAV。
 *
 * @since 2026-11-26
 */
class VoiceprintExtractorTest {
    /** 8 秒片段的个数 */
    private static final int EIGHT_SECOND_CLIPS = 8;
    /** 发言人数，多于保留上限 */
    private static final int SPEAKER_COUNT = 12;
    /** PCM 采样率 */
    private static final int SAMPLE_RATE = 16000;
    /** 测试 PCM 的秒数 */
    private static final int PCM_SECONDS = 3;

    @Test
    void picksLongestClipsUpToSixtySecondsInTimeOrder() {
        List<int[]> ranges = new ArrayList<>();
        // 太短，不要
        ranges.add(new int[]{0, 1000});
        // 30 秒，截成 10 秒
        ranges.add(new int[]{2000, 32000});
        for (int i = 0; i < EIGHT_SECOND_CLIPS; i++) {
            int start = 40_000 + i * 10_000;
            // 8 秒
            ranges.add(new int[]{start, start + 8000});
        }
        List<int[]> clips = VoiceprintExtractor.pick(ranges, Integer.MAX_VALUE);
        assertEquals(60_000, clips.stream().mapToInt(c -> c[1] - c[0]).sum());
        assertArrayEquals(new int[]{2000, 12000}, clips.get(0));
        for (int i = 1; i < clips.size(); i++) {
            assertEquals(true, clips.get(i)[0] > clips.get(i - 1)[0], "按时间先后");
        }
    }

    @Test
    void tooLittleSpeechGivesNoClips() {
        assertEquals(0, VoiceprintExtractor.pick(List.of(new int[]{0, 1400}, new int[]{3000, 4000}), Integer.MAX_VALUE).size());
    }

    @Test
    void clipsAreCutToTheRealRecordingLength() {
        // 转写说到 31 秒，录音只有 30.8 秒：截掉超出的部分；截完不足 1.5 秒的不要
        assertArrayEquals(new int[]{25_000, 30_800}, VoiceprintExtractor.pick(List.of(new int[]{25_000, 31_000}), 30_800).get(0));
        assertEquals(0, VoiceprintExtractor.pick(List.of(new int[]{29_500, 31_000}), 30_800).size());
        assertArrayEquals(new int[]{0, 10_000}, VoiceprintExtractor.pick(List.of(new int[]{0, Integer.MAX_VALUE}), 30_800).get(0),
                "没有时间信息的整段");
    }

    @Test
    void nothingWorthSamplingSkipsDownload() throws Exception {
        VoiceprintExtractor extractor = new VoiceprintExtractor();
        var storage = org.mockito.Mockito.mock(com.huake.erp.flashnote.service.FlashNoteStorage.class);
        org.springframework.test.util.ReflectionTestUtils.setField(extractor, "storage", storage);
        assertEquals(Map.of(), extractor.ofSpeakers(new com.huake.erp.flashnote.entity.FlashNote(),
                Map.of("发言人1", List.of(new int[]{0, 1000}))));
        org.mockito.Mockito.verifyNoInteractions(storage);
    }

    @Test
    void keepsTheTenBusiestSpeakers() {
        Map<String, List<int[]>> ranges = new LinkedHashMap<>();
        for (int i = 1; i <= SPEAKER_COUNT; i++) {
            ranges.put("发言人" + i, List.of(new int[]{0, i * 1000}));
        }
        List<String> kept = VoiceprintExtractor.busiest(ranges).stream().map(Map.Entry::getKey).toList();
        assertEquals(10, kept.size());
        assertEquals("发言人12", kept.get(0));
        assertEquals(false, kept.contains("发言人1"));
    }

    @Test
    void cutsClipsOutOfPcmAsWav(@TempDir Path dir) throws Exception {
        // 3 秒 PCM，每个采样的值等于它所在的毫秒数（取低 15 位），方便核对截的位置
        Path pcm = dir.resolve("a.pcm");
        ByteBuffer data = ByteBuffer.allocate(PCM_SECONDS * 32000).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = 0; i < PCM_SECONDS * SAMPLE_RATE; i++) {
            data.putShort((short) (i / 16));
        }
        Files.write(pcm, data.array());
        byte[] wav;
        try (RandomAccessFile file = new RandomAccessFile(pcm.toFile(), "r")) {
            wav = VoiceprintExtractor.wav(file, List.of(new int[]{100, 200}, new int[]{2900, 3000}));
        }
        ByteBuffer b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals("RIFF", new String(wav, 0, 4));
        assertEquals(16000, b.getInt(24));
        int dataBytes = b.getInt(40);
        assertEquals((100 + 100) * 32, dataBytes);
        assertEquals(100, b.getShort(44));
        assertEquals(2900, b.getShort(44 + 100 * 32));
    }
}
