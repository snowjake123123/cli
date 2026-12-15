package com.huake.erp.flashnote.service;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;

import java.util.Set;

/**
 * AI 云记接受的音视频格式和大小上限（上传、导入、分段转写、声纹登记共用这一份）。
 *
 * @author kian
 * @since 2026-11-20
 */
public final class FlashNoteAudioFormat {
    /**
     * 支持的音频格式（webm 按浏览器录音处理，归音频）
     */
    public static final Set<String> AUDIO_EXTS = Set.of("webm", "wav", "mp3", "m4a", "ogg", "aac", "amr", "wma", "flac", "opus");
    /**
     * 转写服务直接能识别的音频格式（百炼 Paraformer 和豆包录音文件识别都收的）。其余音频和视频一样，入库后先用 ffmpeg
     * 转成 mp3 再转写；边录边转的分段、声纹朗读直接送转写，只收这几种。
     */
    public static final Set<String> ASR_EXTS = Set.of("wav", "mp3", "m4a", "aac", "ogg", "amr");
    /**
     * 直接送转写的单个文件上限：豆包录音文件识别标准版 512MB，留些余量。更大的（如一小时的 44.1k 立体声 WAV 约 600MB）
     * 先转成 16k 单声道 mp3，一小时约 20MB。
     */
    public static final long MAX_ASR_DIRECT = 500L * 1024 * 1024;
    /**
     * 支持导入的视频格式
     */
    public static final Set<String> VIDEO_EXTS = Set.of("mp4", "mov", "mkv", "avi", "wmv", "flv", "m4v", "mpeg", "mpg", "3gp", "ts");
    /**
     * 经主服务转发上传的录音（APP）上限
     */
    public static final long MAX_UPLOAD = 200L * 1024 * 1024;
    /**
     * 直传 OSS 的音频上限（录音文件识别的上限）
     */
    public static final long MAX_IMPORT_AUDIO = 2L * 1024 * 1024 * 1024;
    /**
     * 直传 OSS 的视频上限（只抽音轨）
     */
    public static final long MAX_IMPORT_VIDEO = 10L * 1024 * 1024 * 1024;
    /**
     * 边录边转的一段
     */
    public static final long MAX_CHUNK = 10L * 1024 * 1024;
    /**
     * 声纹登记的朗读录音
     */
    public static final long MAX_VOICEPRINT = 20L * 1024 * 1024;

    private FlashNoteAudioFormat() {
    }

    /**
     * 取扩展名（小写，没有时为空串）。
     *
     * @param name 文件名或对象 key
     * @return 扩展名
     */
    public static String extOf(String name) {
        return StrUtil.blankToDefault(StrUtil.subAfter(StrUtil.blankToDefault(name, ""), ".", true), "").toLowerCase();
    }

    /**
     * 是否视频。
     *
     * @param ext 扩展名（小写）
     * @return 是否
     */
    public static boolean isVideo(String ext) {
        return VIDEO_EXTS.contains(ext);
    }

    /**
     * 入库后要不要先用 ffmpeg 转成 mp3：视频抽音轨，转写服务不收的音频（webm、wma、flac、opus）或超过直送上限的转码。
     *
     * @param ext  扩展名（小写）
     * @param size 字节数
     * @return 是否
     */
    public static boolean needsExtract(String ext, long size) {
        return isVideo(ext) || !ASR_EXTS.contains(ext) || size > MAX_ASR_DIRECT;
    }

    /**
     * 存成正式录音前要不要先转成 mp3：必须转的（{@link #needsExtract}）之外，wav 也转（体积约为 mp3 的 5 倍，
     * 录音计入租户存储空间）；wav 转换失败时保留原文件，它可以直接送转写。
     *
     * @param ext  扩展名（小写）
     * @param size 字节数
     * @return 是否
     */
    public static boolean needsConvert(String ext, long size) {
        return needsExtract(ext, size) || "wav".equals(ext);
    }

    /**
     * 读不到时长时按字节数和典型码率向上估算。
     *
     * @param size           字节数
     * @param bytesPerSecond 每秒字节数
     * @return 秒（至少 1）
     */
    public static int estimatedSeconds(long size, int bytesPerSecond) {
        return (int) Math.max(1L, (size + bytesPerSecond - 1) / bytesPerSecond);
    }

    /**
     * 要求是允许的音频格式且不超过上限。
     *
     * @param name    文件名
     * @param size    字节数
     * @param max     上限
     * @param allowed 允许的格式：入库的录音用 {@link #AUDIO_EXTS}，直接送转写的用 {@link #ASR_EXTS}
     * @return 扩展名
     */
    public static String requireAudio(String name, long size, long max, Set<String> allowed) {
        String ext = extOf(name);
        if (!allowed.contains(ext)) {
            throw new ServiceException(FlashNoteErrorCode.FILE_FORMAT_UNSUPPORTED, StrUtil.blankToDefault(ext, "-"));
        }
        if (size <= 0) {
            throw new ServiceException(FlashNoteErrorCode.RECORDING_EMPTY);
        }
        if (size > max) {
            throw new ServiceException(FlashNoteErrorCode.RECORDING_TOO_LARGE, max / 1024 / 1024);
        }
        return ext;
    }
}
