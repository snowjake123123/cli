package com.huake.erp.flashnote.service.voice;

import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.media.FlashNoteMediaService;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;

/**
 * 取声纹的流程：朗读录音时长限制、发言人逐个隔离失败、临时文件清理。
 *
 * @since 2026-11-26
 */
class VoiceprintExtractorFlowTest {

    private static final Voiceprint HEARD = new Voiceprint(new float[]{1F, 0F}, "m1", 10, 0.5, 0.05);

    @TempDir
    Path dir;
    private final FlashNoteStorage storage = Mockito.mock(FlashNoteStorage.class);
    private final FlashNoteMediaService media = Mockito.mock(FlashNoteMediaService.class);
    private final JhAiFlashNoteEngine engine = Mockito.mock(JhAiFlashNoteEngine.class);
    private final VoiceprintExtractor extractor = new VoiceprintExtractor();
    private final FlashNote note = new FlashNote();

    @BeforeEach
    void wire() throws Exception {
        ReflectionTestUtils.setField(extractor, "storage", storage);
        ReflectionTestUtils.setField(extractor, "media", media);
        ReflectionTestUtils.setField(extractor, "engine", engine);
        Mockito.when(storage.audio(note)).thenReturn(new FlashNoteStorage.Audio("k", "mp3", 1));
        Mockito.when(storage.download("k")).thenAnswer(call -> Files.write(dir.resolve("a.mp3"), new byte[16]));
    }

    private void decodesTo(int seconds) throws Exception {
        Mockito.when(media.decodePcm16k(any(), anyInt())).thenAnswer(call ->
                Files.write(Files.createTempFile(dir, "pcm", ".pcm"), new byte[seconds * 32000]).toFile());
    }

    @Test
    void readingMustBeFiveToSixtySeconds() throws Exception {
        decodesTo(61);
        Mockito.when(engine.sampleVoiceprint(any())).thenReturn(HEARD);
        VoiceprintExtractor.Sample sample = extractor.ofSample(new byte[8], "mp3");
        assertEquals(61, sample.seconds(), "录满 60 秒自动停会多出一点，放 1 秒容差");
        Mockito.reset(media, engine);
        decodesTo(4);
        assertEquals(FlashNoteErrorCode.SAMPLE_TOO_SHORT,
                assertThrows(ServiceException.class, () -> extractor.ofSample(new byte[8], "mp3")).getResultCode());
        Mockito.reset(media);
        decodesTo(62);
        assertEquals(FlashNoteErrorCode.SAMPLE_TOO_LONG,
                assertThrows(ServiceException.class, () -> extractor.ofSample(new byte[8], "mp3")).getResultCode());
        Mockito.verify(media).decodePcm16k(any(), eq(62));
        Mockito.verifyNoInteractions(engine);
    }

    @Test
    void badAudioOfOneSpeakerSkipsOnlyHim() throws Exception {
        decodesTo(30);
        Mockito.when(engine.speakerVoiceprint(eq(note), any()))
                .thenThrow(new JhAiException(VoiceprintExtractor.JH_AI_BAD_AUDIO, "bad"))
                .thenReturn(HEARD);
        Map<String, Voiceprint> result = extractor.ofSpeakers(note, ranges());
        assertEquals(List.of("发言人2"), List.copyOf(result.keySet()));
        assertTempFilesCleaned();
    }

    @Test
    void serviceOutageKeepsWhatWasAlreadyComputed() throws Exception {
        decodesTo(30);
        Mockito.when(engine.speakerVoiceprint(eq(note), any()))
                .thenReturn(HEARD)
                .thenThrow(new JhAiException(JhAiException.UNAVAILABLE, "busy"));
        assertEquals(1, extractor.ofSpeakers(note, ranges()).size());

        Mockito.reset(engine);
        Mockito.when(engine.speakerVoiceprint(eq(note), any())).thenThrow(new JhAiException(JhAiException.UNAVAILABLE, "busy"));
        assertThrows(JhAiException.class, () -> extractor.ofSpeakers(note, ranges()), "一个都没算出来就报错");
        assertTempFilesCleaned();
    }

    @Test
    void decodesOnlyUpToTheLastClipAndSendsThePlannedClips() throws Exception {
        decodesTo(30);
        org.mockito.ArgumentCaptor<byte[]> wavs = org.mockito.ArgumentCaptor.forClass(byte[].class);
        Mockito.when(engine.speakerVoiceprint(eq(note), wavs.capture())).thenReturn(HEARD);
        extractor.ofSpeakers(note, ranges());
        // 发言人1 先挑好 0–5 秒和 20–28 秒共 13 秒，发言人2 是 10–20 秒；WAV 头 44 字节，每毫秒 32 字节
        assertEquals(List.of(44 + 13_000 * 32, 44 + 10_000 * 32), wavs.getAllValues().stream().map(w -> w.length).toList());
        // 最晚的片段到 28 秒（发言人1 的 20–28 秒），多解 1 秒
        Mockito.verify(media).decodePcm16k(any(), eq(29));
    }

    /** 发言人1 一共说了 13 秒（排前面），发言人2 在 10–20 秒 */
    private static Map<String, List<int[]>> ranges() {
        Map<String, List<int[]>> ranges = new LinkedHashMap<>();
        ranges.put("发言人2", List.of(new int[]{10_000, 20_000}));
        ranges.put("发言人1", List.of(new int[]{0, 5000}, new int[]{20_000, 28_000}));
        return ranges;
    }

    private void assertTempFilesCleaned() throws Exception {
        try (var files = Files.list(dir)) {
            assertFalse(files.findAny().isPresent(), "下载的录音和 PCM 都删掉了");
        }
    }
}
