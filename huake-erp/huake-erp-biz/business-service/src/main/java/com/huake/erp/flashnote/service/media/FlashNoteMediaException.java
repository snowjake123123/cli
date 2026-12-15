package com.huake.erp.flashnote.service.media;

import java.io.IOException;

/**
 * 音视频处理失败，消息是归纳过的、可以直接给用户看的原因；ffmpeg 原始输出只写日志。
 *
 * @author kian
 * @since 2026-11-24
 */
public class FlashNoteMediaException extends IOException {
    private static final long serialVersionUID = 1L;

    /**
     * 构造。
     *
     * @param message 给用户看的原因
     * @param cause   底层异常，可为空
     */
    public FlashNoteMediaException(String message, Throwable cause) {
        super(message, cause);
    }
}
