package com.huake.erp.qlprint;

/**
 * 调久火云印失败。status 为 0 表示没连上（网络、超时）；message 是久火云印给用户看的提示（4xx 时有），可以直接展示。
 *
 * @author kian
 * @since 2026-11-06
 */
public class QlPrintException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;
    private final String userMessage;

    /**
     * @param status      HTTP 状态，没连上时为 0
     * @param code        久火云印的错误码，没有时为 null
     * @param userMessage 给用户看的提示，没有时为 null
     * @param cause       原因
     */
    public QlPrintException(int status, String code, String userMessage, Throwable cause) {
        super("久火云印调用失败（" + status + (code == null ? "" : " " + code) + "）" + (userMessage == null ? "" : "：" + userMessage), cause);
        this.status = status;
        this.code = code;
        this.userMessage = userMessage;
    }

    /**
     * HTTP 状态
     *
     * @return 状态，没连上时为 0
     */
    public int status() {
        return status;
    }

    /**
     * 久火云印的错误码
     *
     * @return 错误码，没有时为 null
     */
    public String code() {
        return code;
    }

    /**
     * 给用户看的提示：只有 4xx 且久火云印给了说明时才有；5xx、没连上时为 null（调用方给「打印服务暂时不可用」）
     *
     * @return 提示
     */
    public String userMessage() {
        return status >= 400 && status < 500 ? userMessage : null;
    }
}
