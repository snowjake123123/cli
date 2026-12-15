package com.huake.erp.file.util;

/**
 * 按链接下载图片失败；调用方按 {@link Reason} 给用户提示。
 *
 * @author kian
 * @since 2026-11-30
 */
public final class ImageDownloadException extends Exception {

    private static final long serialVersionUID = 1L;

    private final Reason reason;

    ImageDownloadException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    ImageDownloadException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    /**
     * 失败原因。
     *
     * @return 失败原因
     */
    public Reason getReason() {
        return reason;
    }

    /**
     * 失败原因分类。
     */
    public enum Reason {
        /** 链接格式不对，或协议不是 http / https */
        INVALID_URL,
        /** 链接指向内网、本机、云元数据等禁止访问的地址 */
        BLOCKED_ADDRESS,
        /** 超过整体时限仍未下载完 */
        TIMEOUT,
        /** 文件超过大小上限 */
        TOO_LARGE,
        /** 对方返回非 2xx，或重定向次数超限 */
        HTTP_ERROR,
        /** 下载到的内容不是支持的图片格式 */
        NOT_IMAGE,
        /** 域名解析失败、连接中断、TLS 失败、本地写文件失败等 */
        IO_ERROR
    }
}
