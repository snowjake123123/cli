package com.huake.erp.flashnote.service.media;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * AI 云记的 ffmpeg 处理：导入视频抽音轨、转写服务不收的音频转码、APP 分段录音合并、解码成声纹用的 PCM。
 *
 * <p>导入视频、webm / wma / flac / opus 音频：ffmpeg 直接读 OSS 上的文件（不先下载）只取音轨，转成 16k 单声道 mp3。
 * 抽出来的就是普通录音，后面走同一套「录音文件识别 + 纪要 + 声纹」流程。
 * 1 小时视频的音轨约 20MB，远小于录音文件识别的 2GB 上限。
 * 镜像里须是 musl 静态编译的 ffmpeg（见 Dockerfile）：静态链接 glibc 的版本在 K8s 容器里解析域名会段错误。</p>
 *
 * <p>导入的文件是用户上传的不可信内容，这里有两道防线：先看文件头，播放列表类的文本格式（HLS、concat、DASH）直接拒绝——
 * 它们会让 ffmpeg 去访问列表里写的任意地址；再给 ffmpeg 限定只能用 https 读输入、限定容器格式白名单。</p>
 *
 * @author kian
 * @since 2026-11-19
 */
@Slf4j
@Component
public class FlashNoteMediaService {
    /**
     * 看文件头用的字节数
     */
    public static final int HEAD_BYTES = 512;
    private static final List<String> PLAYLIST_MARKS = List.of("#EXTM3U", "ffconcat", "<?xml", "<MPD", "<smil");
    /**
     * 合并分段录音最多跑多久（1 小时录音合并只要几秒）
     */
    private static final long CONCAT_TIMEOUT_SECONDS = 10 * 60L;
    /**
     * 解码成 PCM 最多跑多久（2 小时录音解码约十几秒）
     */
    private static final long DECODE_TIMEOUT_SECONDS = 10 * 60L;
    /**
     * 单次 ffmpeg 拼接最多同时打开的分段数，避免长录音上百段导致文件描述符/命令行超限
     */
    private static final int CONCAT_BATCH_SIZE = 20;
    /**
     * 时长探测最多跑多久
     */
    private static final long PROBE_TIMEOUT_SECONDS = 60L;
    /**
     * ffmpeg 输出小于这个字节数视为没有产出有效内容
     */
    private static final int MIN_OUTPUT_BYTES = 1024;

    private final Semaphore processes;

    private static final Pattern SIGNED_QUERY = Pattern.compile("(https?://[^\\s?'\"]+)\\?[^\\s'\"]*");
    private static final String INPUT_FORMATS = "mov,mp4,m4a,3gp,3g2,mj2,matroska,webm,avi,flv,mpeg,mpegts,asf,ogg,mp3,wav,flac,aac,amr";

    /** 限制本实例同时运行的 ffmpeg 和 ffprobe 进程。 */
    public FlashNoteMediaService(@Value("${flash-note.ffmpeg-concurrency:2}") int concurrency) {
        if (concurrency < 1) {
            throw new IllegalArgumentException("ffmpeg-concurrency must be positive");
        }
        processes = new Semaphore(concurrency);
    }

    @Value("${flash-note.ffmpeg-path:ffmpeg}")
    private String ffmpegPath;

    @Value("${flash-note.ffmpeg-timeout-minutes:120}")
    private long timeoutMinutes;

    /**
     * 不知道文件多长时，抽音轨最多给多少秒。
     *
     * @return 秒
     */
    public long maxExtractSeconds() {
        return timeoutMinutes * 60;
    }

    /**
     * 文件头是不是播放列表类的文本格式。
     *
     * @param head 文件开头的字节
     * @return 是否
     */
    public static boolean looksLikePlaylist(byte[] head) {
        String text = new String(head, StandardCharsets.ISO_8859_1).stripLeading();
        return PLAYLIST_MARKS.stream().anyMatch(text::startsWith);
    }

    /**
     * 抽音轨（视频）或转码（音频），输出 mp3。
     *
     * @param sourceUrl      视频或音频地址（OSS 限时地址，ffmpeg 直接按 https 读）
     * @param timeoutSeconds 最多跑多少秒
     * @return 抽出的 mp3（调用方用完删除）与时长
     * @throws FlashNoteMediaException ffmpeg 不可用、超时或文件里没有声音（消息可直接给用户看）
     * @throws IOException             临时文件读写失败
     */
    public Extracted extractAudio(String sourceUrl, long timeoutSeconds) throws IOException {
        File out = Files.createTempFile("flash-note-", ".mp3").toFile();
        List<String> cmd = extractCommand(sourceUrl, out);
        run(cmd, out, Math.min(timeoutSeconds, maxExtractSeconds()), "音视频处理",
                output -> output.contains("does not contain any stream") || output.contains("matches no streams")
                        ? "文件里没有声音" : "音视频处理失败，请确认文件没有损坏");
        return new Extracted(out, probeSeconds(out.toPath()));
    }

    /** 输入协议和容器限制必须位于 -i 之前，限制当前输入。 */
    List<String> extractCommand(String videoUrl, File out) {
        return List.of(ffmpegPath, "-nostdin", "-hide_banner", "-loglevel", "error", "-xerror", "-y",
                "-protocol_whitelist", "https,tls,tcp", "-format_whitelist", INPUT_FORMATS, "-i", videoUrl,
                "-vn", "-ac", "1", "-ar", "16000", "-b:a", "48k", "-f", "mp3", out.getAbsolutePath());
    }

    /**
     * 把 APP 分段录的 mp3 按顺序拼成一个 mp3。
     *
     * <p>APP 的录音接口不支持暂停：暂停 = 结束这一段，继续 = 新录一段，结束时几段一起上传。
     * 每段都按 mp3 解码（不让 ffmpeg 按内容猜格式），也只允许读本机文件，用户上传的内容没法让它去读别的地址或文件。</p>
     *
     * @param parts 按录制顺序排好的分段（本机临时文件，调用方负责删除）
     * @return 合并后的 mp3（调用方用完删除）与时长
     * @throws IOException ffmpeg 不可用、超时或某段不是有效的 mp3
     */
    public Extracted concatAudio(List<File> parts) throws IOException {
        if (parts.size() <= CONCAT_BATCH_SIZE) {
            File out = concatBatch(parts);
            return new Extracted(out, probeSeconds(out.toPath()));
        }
        List<File> intermediates = new ArrayList<>();
        try {
            for (int i = 0; i < parts.size(); i += CONCAT_BATCH_SIZE) {
                List<File> slice = parts.subList(i, Math.min(i + CONCAT_BATCH_SIZE, parts.size()));
                intermediates.add(slice.size() == 1 ? slice.get(0) : concatBatch(slice));
            }
            Extracted result = concatAudio(intermediates);
            return result;
        } finally {
            for (File temp : intermediates) {
                if (!parts.contains(temp)) {
                    deleteQuietly(temp);
                }
            }
        }
    }

    /**
     * 解码成 16 kHz、单声道、16 位小端的裸 PCM（声纹用：按时间偏移直接读片段，不把整段录音读进内存）。
     *
     * <p>输入是本机文件（已下载的录音或用户上传的朗读），只允许读本机文件、限定容器格式白名单。
     * 只用得到开头一段时传 maxSeconds，后面的不解码：低码率的压缩音频 20 MB 也能有几个小时，全解出来会占满临时目录。</p>
     *
     * @param input      音频文件
     * @param maxSeconds 最多解码开头多少秒，0 为整段
     * @return PCM 临时文件（调用方用完删除）
     * @throws IOException ffmpeg 不可用、超时或文件不是有效的音频
     */
    public File decodePcm16k(Path input, int maxSeconds) throws IOException {
        File out = Files.createTempFile("flash-note-", ".pcm").toFile();
        List<String> cmd = new ArrayList<>(List.of(ffmpegPath, "-nostdin", "-hide_banner", "-loglevel", "error", "-xerror", "-y",
                "-protocol_whitelist", "file", "-format_whitelist", INPUT_FORMATS, "-i", input.toAbsolutePath().toString(),
                "-vn", "-ac", "1", "-ar", "16000"));
        if (maxSeconds > 0) {
            cmd.addAll(List.of("-t", String.valueOf(maxSeconds)));
        }
        cmd.addAll(List.of("-f", "s16le", out.getAbsolutePath()));
        run(cmd, out, DECODE_TIMEOUT_SECONDS, "音频解码", output -> "录音文件损坏，无法读取");
        return out;
    }

    private File concatBatch(List<File> parts) throws IOException {
        File out = Files.createTempFile("flash-note-", ".mp3").toFile();
        try {
            List<String> cmd = new ArrayList<>(List.of(ffmpegPath, "-nostdin", "-hide_banner", "-loglevel", "error", "-xerror", "-y",
                    "-protocol_whitelist", "file"));
            for (File part : parts) {
                cmd.addAll(List.of("-f", "mp3", "-i", part.getAbsolutePath()));
            }
            cmd.addAll(List.of("-filter_complex", "concat=n=" + parts.size() + ":v=0:a=1",
                    "-ac", "1", "-ar", "16000", "-b:a", "96k", "-f", "mp3", out.getAbsolutePath()));
            run(cmd, out, CONCAT_TIMEOUT_SECONDS, "录音合并", output -> "录音文件损坏，无法合并");
            return out;
        } catch (IOException | RuntimeException e) {
            deleteQuietly(out);
            throw e;
        }
    }

    private void deleteQuietly(File file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file.toPath());
        } catch (IOException e) {
            log.warn("清理 AI 云记临时文件失败 path={}：{}", file.getAbsolutePath(), e.getMessage());
        }
    }

    /**
     * 跑 ffmpeg 生成 out；失败时删掉 out，按 ffmpeg 的输出给出原因。
     *
     * @param cmd            ffmpeg 命令
     * @param out            输出文件
     * @param timeoutSeconds 最多跑多少秒
     * @param what           做的事（拼进超时、中断的提示）
     * @param explain        ffmpeg 输出 → 给用户看的失败原因
     * @throws FlashNoteMediaException ffmpeg 不可用、超时或处理失败（消息可直接给用户看）
     * @throws IOException             临时文件读写失败
     */
    private void run(List<String> cmd, File out, long timeoutSeconds, String what, UnaryOperator<String> explain)
            throws IOException {
        File log4ffmpeg = Files.createTempFile("flash-note-ffmpeg-", ".log").toFile();
        try {
            acquire();
            try {
                execute(cmd, out, timeoutSeconds, what, explain, log4ffmpeg);
            } finally {
                processes.release();
            }
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(out.toPath());
            throw e;
        } finally {
            Files.deleteIfExists(log4ffmpeg.toPath());
        }
    }

    private void execute(List<String> cmd, File out, long timeoutSeconds, String what, UnaryOperator<String> explain, File log4ffmpeg) throws IOException {
        Process process;
        try {
            // 输出写到文件：不读管道的话，ffmpeg 输出一多就会卡在写管道上直到超时
            process = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(log4ffmpeg).start();
        } catch (IOException e) {
            throw new FlashNoteMediaException("服务器缺少音视频处理组件（ffmpeg），请联系管理员", e);
        }
        if (!waitFor(process, timeoutSeconds, what)) {
            throw new FlashNoteMediaException(what + "超时", null);
        }
        if (process.exitValue() != 0 || out.length() < MIN_OUTPUT_BYTES) {
            String output;
            try (var errors = Files.newInputStream(log4ffmpeg.toPath())) {
                output = new String(errors.readNBytes(4096), StandardCharsets.ISO_8859_1);
            }
            // 记下 ffmpeg 的输出（去掉地址里的签名，拿到它就能读私有录音），给用户的只是归纳后的原因
            log.warn("ffmpeg {} failed, exit={}, output={}", what, process.exitValue(), withoutSignatures(output.strip()));
            throw new FlashNoteMediaException(explain.apply(output), null);
        }
    }

    /**
     * 去掉输出里 URL 的查询串（OSS 签名）。
     *
     * @param output ffmpeg 输出
     * @return 去掉签名后的输出
     */
    static String withoutSignatures(String output) {
        return SIGNED_QUERY.matcher(output).replaceAll("$1?…");
    }

    private void acquire() throws IOException {
        try {
            processes.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FlashNoteMediaException("音视频处理被中断", e);
        }
    }

    private static boolean waitFor(Process process, long seconds, String what) throws IOException {
        try {
            if (process.waitFor(seconds, TimeUnit.SECONDS)) {
                return true;
            }
            process.destroyForcibly();
            return false;
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new FlashNoteMediaException(what + "被中断", e);
        }
    }

    /**
     * 读音频时长（秒）：ffprobe 不可用时返回 0，由转写结果补。
     *
     * @param file 音频
     * @return 秒
     */
    public int probeSeconds(Path file) {
        String ffprobe = ffmpegPath.endsWith("ffmpeg") ? ffmpegPath.substring(0, ffmpegPath.length() - 6) + "ffprobe" : "ffprobe";
        try {
            acquire();
            try {
                Process p = new ProcessBuilder(ffprobe, "-v", "error", "-protocol_whitelist", "file",
                        "-format_whitelist", INPUT_FORMATS,
                        "-show_entries", "format=duration", "-of", "csv=p=0", "-i", file.toAbsolutePath().toString())
                        .redirectError(ProcessBuilder.Redirect.DISCARD).start();
                boolean probed = waitFor(p, PROBE_TIMEOUT_SECONDS, "时长探测") && p.exitValue() == 0;
                if (!probed) {
                    return 0;
                }
                try (var output = p.getInputStream()) {
                    return (int) Math.round(Double.parseDouble(new String(output.readNBytes(128), StandardCharsets.UTF_8).trim()));
                }
            } finally {
                processes.release();
            }
        } catch (IOException | NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 抽音轨结果。
     *
     * @param file    mp3 临时文件
     * @param seconds 时长（秒，读不到为 0）
     */
    @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
    public record Extracted(File file, int seconds) {
    }
}
