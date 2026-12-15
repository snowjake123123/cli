package com.huake.erp.mail.ai.client;

/**
 * jh-ai 流式回调（OpenAI 格式的 SSE；在 HttpClient 的线程上执行，不能阻塞）
 *
 * @author ai
 * @since 2026-11-15
 */
public interface SseLineListener {

    /**
     * 收到一条 data（chat.completion.chunk 或 error 的 JSON 文本，结束时为 [DONE]）
     *
     * @param data data 行拼接后的文本
     */
    void onData(String data);

    /**
     * 收到保活注释行
     */
    void onPing();

    /**
     * 上游流正常结束
     */
    void onComplete();

    /**
     * 上游连接失败、中断或返回错误
     *
     * @param error 原因（{@link JhAiException} 时带可展示的提示）
     */
    void onError(Throwable error);
}
