package com.huake.erp.flashnote.service.voice;

import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.media.FlashNoteMediaService;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 从录音里取声纹：ffmpeg 解码成 16 kHz 单声道 PCM 临时文件，按时间偏移读出要用的片段，拼成 WAV 交给 jh-ai 提取。
 *
 * <p>朗读登记：整段录音就是样本，限 {@link #SAMPLE_MIN_MS}–{@link #READING_MAX_MS}，朗读文字校验和声纹用的是同一段声音。
 * 云记发言人：每人挑自己说的分句，从长到短，每句最多截 {@link #CLIP_MAX_MS}，短于 {@link #CLIP_MIN_MS} 的不要，
 * 累计到 {@link #SAMPLE_MAX_MS} 为止；一条云记最多处理说话最多的 {@link #MAX_SPEAKERS} 个人。
 * 只解码到用得到的最晚位置，录音不整段读进内存。</p>
 *
 * @author kian
 * @since 2026-11-26
 */
@Slf4j
@Component
public class VoiceprintExtractor {

    /** 短于 1.5 秒的片段提不出可靠的声纹 */
    static final int CLIP_MIN_MS = 1500;
    /** 单个片段最多 10 秒，与 jh-ai 的计算窗口一致，也让样本来自更多不同的句子 */
    static final int CLIP_MAX_MS = 10_000;
    /** 朗读登记至少 5 秒，声纹才稳定 */
    static final int SAMPLE_MIN_MS = 5_000;
    /** 一次提取最多 60 秒语音（jh-ai 上限 90 秒）：够稳定，也控制传输量（约 2 MB） */
    static final int SAMPLE_MAX_MS = 60_000;
    /**
     * 朗读录音的上限：60 秒再放 1 秒。PC、APP 录满 60 秒自动停，但录音按帧停、MP3 有编码延迟，实际会多出几十到几百毫秒
     */
    static final int READING_MAX_MS = SAMPLE_MAX_MS + 1000;
    static final int MAX_SPEAKERS = 10;
    /** 同时取声纹的云记数 */
    static final int MAX_JOBS = 2;
    /** jh-ai 判定音频不合格（太短、提不出声纹）的错误码 */
    static final String JH_AI_BAD_AUDIO = "AI_REQUEST_PARAM_INVALID";
    private static final int JOB_WAIT_SECONDS = 60;
    private static final int BYTES_PER_MS = 32;

    private final Semaphore jobs = new Semaphore(MAX_JOBS);

    @Resource
    private FlashNoteStorage storage;
    @Resource
    private FlashNoteMediaService media;
    @Resource
    private JhAiFlashNoteEngine engine;

    /**
     * 一次朗读取样。
     *
     * @param voiceprint 声纹
     * @param seconds    录音时长（秒，四舍五入）
     */
    @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
    public record Sample(Voiceprint voiceprint, int seconds) {
    }

    /**
     * 朗读录音的声纹（整段都用）。
     *
     * @param audio 录音字节
     * @param ext   扩展名
     * @return 声纹与录音时长
     * @throws ServiceException 录音短于 5 秒（96071）或长于 60 秒（96075）
     * @throws IOException      写临时文件或解码失败
     */
    public Sample ofSample(byte[] audio, String ext) throws IOException {
        Path file = Files.createTempFile("flash-note-vp-", "." + ext);
        try {
            Files.write(file, audio);
            // 多解 1 秒，才分得清「没超」和「超了」
            return withPcm(file, READING_MAX_MS / 1000 + 1, pcm -> {
                int durationMs = durationMs(pcm);
                if (durationMs < SAMPLE_MIN_MS) {
                    throw new ServiceException(FlashNoteErrorCode.SAMPLE_TOO_SHORT);
                }
                if (durationMs > READING_MAX_MS) {
                    throw new ServiceException(FlashNoteErrorCode.SAMPLE_TOO_LONG);
                }
                return new Sample(engine.sampleVoiceprint(wav(pcm, List.of(new int[]{0, durationMs}))), Math.round(durationMs / 1000F));
            });
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 一条云记里各发言人的声纹。
     *
     * <p>同一时间最多 {@link #MAX_JOBS} 条云记在取声纹，名额从下载录音占到临时文件删掉（录音和 PCM 都在磁盘上，
     * 两小时录音的 PCM 约 230 MB）；排不上队时报繁忙。某个人的音频 jh-ai 判为不合格时跳过他；
     * jh-ai 不可用时停下，已经算出来的人照样返回，一个都没算出来才报错。</p>
     *
     * @param note   云记
     * @param ranges 发言人编号 → 他说的各句的起止时间（毫秒；没有时间信息的整段为 [0, Integer.MAX_VALUE]）
     * @return 发言人编号 → 声纹；有效语音太少的发言人不在里面；录音已清理时为空
     * @throws IOException      下载或解码录音失败
     * @throws ServiceException 正在取声纹的云记太多（96065）
     * @throws JhAiException    jh-ai 不可用且一个人都没算出来
     */
    public Map<String, Voiceprint> ofSpeakers(FlashNote note, Map<String, List<int[]>> ranges) throws IOException {
        Map<String, List<int[]>> plan = new LinkedHashMap<>();
        for (Map.Entry<String, List<int[]>> speaker : busiest(ranges)) {
            List<int[]> clips = pick(speaker.getValue(), Integer.MAX_VALUE);
            if (!clips.isEmpty()) {
                plan.put(speaker.getKey(), clips);
            }
        }
        FlashNoteStorage.Audio audio = plan.isEmpty() ? null : storage.audio(note);
        if (audio == null) {
            return Map.of();
        }
        long lastMs = plan.values().stream().flatMap(List::stream).mapToLong(c -> c[1]).max().orElse(0L);
        int decodeSeconds = lastMs >= Integer.MAX_VALUE ? 0 : (int) (lastMs / 1000 + 1);
        acquireJob();
        try {
            Path file = storage.download(audio.key());
            try {
                return withPcm(file, decodeSeconds, pcm -> embed(note, ranges, plan, lastMs, durationMs(pcm), pcm));
            } finally {
                Files.deleteIfExists(file);
            }
        } finally {
            jobs.release();
        }
    }

    private Map<String, Voiceprint> embed(FlashNote note, Map<String, List<int[]>> ranges, Map<String, List<int[]>> plan,
                                          long lastMs, int durationMs, RandomAccessFile pcm) throws IOException {
        Map<String, Voiceprint> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<int[]>> speaker : plan.entrySet()) {
            // 录音和转写时间对得上就用第一次挑好的；录音比转写说的短，才按实际长度重新挑
            List<int[]> clips = lastMs <= durationMs ? speaker.getValue() : pick(ranges.get(speaker.getKey()), durationMs);
            if (clips.isEmpty()) {
                continue;
            }
            try {
                result.put(speaker.getKey(), engine.speakerVoiceprint(note, wav(pcm, clips)));
            } catch (JhAiException e) {
                if (!JH_AI_BAD_AUDIO.equals(e.getCode())) {
                    if (result.isEmpty()) {
                        throw e;
                    }
                    log.warn("jh-ai 声纹不可用，只用已算出的 {} 人 noteId={}：{}", result.size(), note.getNoteId(), e.getMessage());
                    break;
                }
                log.info("发言人的音频提不出声纹，跳过 noteId={} speaker={}", note.getNoteId(), speaker.getKey());
            }
        }
        return result;
    }

    private void acquireJob() {
        try {
            if (!jobs.tryAcquire(JOB_WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_FAILED, "声纹处理繁忙，请稍后重试");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_FAILED, "声纹处理被中断，请稍后重试");
        }
    }

    /**
     * 说话总时长最多的前几个发言人。
     */
    static List<Map.Entry<String, List<int[]>>> busiest(Map<String, List<int[]>> ranges) {
        return ranges.entrySet().stream()
                .sorted(Comparator.comparingLong((Map.Entry<String, List<int[]>> e) -> total(e.getValue())).reversed())
                .limit(MAX_SPEAKERS).toList();
    }

    /**
     * 挑片段：先截到录音实际长度内，再从长到短，每句最多 10 秒，短于 1.5 秒的不要，累计到 60 秒；返回按时间先后排好。
     *
     * @param ranges     起止时间（毫秒）
     * @param durationMs 录音实际长度（毫秒）
     * @return 片段
     */
    static List<int[]> pick(List<int[]> ranges, int durationMs) {
        List<int[]> clips = new ArrayList<>();
        int total = 0;
        List<int[]> longestFirst = ranges.stream()
                .map(r -> new int[]{Math.max(0, r[0]), Math.min(r[1], durationMs)})
                .filter(r -> r[1] - r[0] >= CLIP_MIN_MS)
                .sorted(Comparator.comparingInt((int[] r) -> r[1] - r[0]).reversed()).toList();
        for (int[] range : longestFirst) {
            int length = Math.min(Math.min(range[1] - range[0], CLIP_MAX_MS), SAMPLE_MAX_MS - total);
            if (length < CLIP_MIN_MS) {
                break;
            }
            clips.add(new int[]{range[0], range[0] + length});
            total += length;
        }
        clips.sort(Comparator.comparingInt(r -> r[0]));
        return clips;
    }

    private static long total(List<int[]> ranges) {
        return ranges.stream().mapToLong(r -> Math.max(0L, (long) r[1] - r[0])).sum();
    }

    private static int durationMs(RandomAccessFile pcm) throws IOException {
        return (int) Math.min(Integer.MAX_VALUE, pcm.length() / BYTES_PER_MS);
    }

    /**
     * 把 PCM 里的几段拼成一个 WAV（16 kHz、单声道、16 位）；片段须已在录音范围内（见 {@link #pick}）。
     */
    static byte[] wav(RandomAccessFile pcm, List<int[]> clips) throws IOException {
        List<byte[]> parts = new ArrayList<>();
        int dataBytes = 0;
        for (int[] clip : clips) {
            byte[] part = new byte[(clip[1] - clip[0]) * BYTES_PER_MS];
            pcm.seek((long) clip[0] * BYTES_PER_MS);
            pcm.readFully(part);
            parts.add(part);
            dataBytes += part.length;
        }
        ByteBuffer wav = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + dataBytes).put("WAVE".getBytes(StandardCharsets.US_ASCII))
                .put("fmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(16_000).putInt(BYTES_PER_MS * 1000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(dataBytes);
        parts.forEach(wav::put);
        return wav.array();
    }

    private <T> T withPcm(Path audio, int maxSeconds, PcmReader<T> reader) throws IOException {
        File pcm = media.decodePcm16k(audio, maxSeconds);
        try (RandomAccessFile file = new RandomAccessFile(pcm, "r")) {
            return reader.read(file);
        } finally {
            Files.deleteIfExists(pcm.toPath());
        }
    }

    @FunctionalInterface
    private interface PcmReader<T> {
        /**
         * 读取解码后的 PCM。
         *
         * @param pcm 16k 单声道 PCM 文件
         * @return 读取结果
         * @throws IOException 读取失败
         */
        T read(RandomAccessFile pcm) throws IOException;
    }
}
