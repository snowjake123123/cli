package com.huake.erp.mail.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.mail.ai.client.JhAiClient;
import com.huake.erp.mail.ai.client.JhAiException;
import com.huake.erp.mail.ai.client.SseLineListener;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 把 jh-ai 的 OpenAI 格式流（chat.completion.chunk）转成写信页前端现有的事件格式（前端不用改）：
 * <ul>
 *   <li>delta.reasoning_content（多次）→ think {}（只发一次，前端显示「AI 正在分析…」）</li>
 *   <li>delta.content → delta {text}</li>
 *   <li>最后一个 chunk 的 jh.points → done { points, balance, requestId }</li>
 *   <li>error { code, message } → error { code: 去掉 AI_ 前缀的错误码, message }</li>
 *   <li>保活注释行 → SSE 注释行，防中间代理断开</li>
 * </ul>
 *
 * @author ai
 * @since 2026-11-15
 */
@Slf4j
public class MailAiSseRelay implements SseLineListener {

    private static final String AI_PREFIX = "AI_";
    private static final String DONE = "[DONE]";

    private final SseEmitter emitter;
    private final String requestId;
    private final Runnable onClientGone;
    private final AtomicBoolean thinkSent = new AtomicBoolean();
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile JSONObject doneExtra;

    /**
     * 构造
     *
     * @param emitter      给前端的 SSE
     * @param requestId    请求 ID
     * @param onClientGone 前端断开（发送失败）时调用：停止 jh-ai 生成
     */
    public MailAiSseRelay(SseEmitter emitter, String requestId, Runnable onClientGone) {
        this.emitter = emitter;
        this.requestId = requestId;
        this.onClientGone = onClientGone;
    }

    @Override
    public void onData(String data) {
        if (DONE.equals(data)) {
            complete();
            return;
        }
        JSONObject chunk = JSON.parseObject(data);
        if (chunk == null) {
            return;
        }
        if (chunk.containsKey("error")) {
            JhAiException e = JhAiClient.toException(0, chunk);
            sendError(e.getErrorName(), e.getMessage());
            return;
        }
        JSONArray choices = chunk.getJSONArray("choices");
        JSONObject delta = choices == null || choices.isEmpty() ? null : choices.getJSONObject(0).getJSONObject("delta");
        if (delta != null) {
            if (StringUtils.isNotEmpty(delta.getString("reasoning_content")) && thinkSent.compareAndSet(false, true)) {
                send("think", new JSONObject());
            }
            if (StringUtils.isNotEmpty(delta.getString("content"))) {
                send("delta", JSONObject.of("text", delta.getString("content")));
            }
        }
        JSONObject jh = chunk.getJSONObject("jh");
        if (jh != null) {
            // 最后一个 chunk 带 usage 和 jh（积分）
            JSONObject points = jh.getJSONObject("points");
            JSONObject done = JSONObject.of("requestId", requestId);
            done.put("points", points == null ? 0 : points.getLongValue("cost"));
            // 输出到了模型的最大输出被截断（finish_reason=length），前端提示结果不完整
            String finish = choices == null || choices.isEmpty() ? null : choices.getJSONObject(0).getString("finish_reason");
            done.put("truncated", "length".equals(finish));
            done.put("balance", points == null ? null : points.getLong("balance"));
            if (doneExtra != null) {
                done.putAll(doneExtra);
            }
            send("done", done);
        }
    }

    @Override
    public void onPing() {
        ping();
    }

    /**
     * done 事件附带的信息（智能建议的参考封数与时间范围）
     *
     * @param extra 附加字段
     */
    public void setDoneExtra(JSONObject extra) {
        this.doneExtra = extra;
    }

    @Override
    public void onComplete() {
        complete();
    }

    @Override
    public void onError(Throwable error) {
        JhAiException e;
        if (error instanceof JhAiException) {
            e = (JhAiException) error;
        } else {
            log.warn("jh-ai 流式连接失败 requestId={}", requestId, error);
            e = JhAiException.unavailable(error);
        }
        sendError(e.getErrorName(), e.getMessage());
    }

    /**
     * 发送错误事件并结束
     *
     * @param errorName jh-ai 错误名（如 AI_POINTS_NOT_ENOUGH）
     * @param message   提示
     */
    public void sendError(String errorName, String message) {
        String code = StringUtils.removeStart(StringUtils.defaultIfBlank(errorName, "AI_UNAVAILABLE"), AI_PREFIX);
        send("error", JSONObject.of("code", code, "message",
                StringUtils.defaultIfBlank(message, "AI 服务暂不可用，请稍后再试")));
        complete();
    }

    private synchronized void send(String name, JSONObject data) {
        if (closed.get()) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().name(name).data(data.toJSONString()));
        } catch (IOException | IllegalStateException e) {
            clientGone();
        }
    }

    private synchronized void ping() {
        if (closed.get()) {
            return;
        }
        try {
            emitter.send(SseEmitter.event().comment("ping"));
        } catch (IOException | IllegalStateException e) {
            clientGone();
        }
    }

    /**
     * 前端已断开：停止上游
     */
    public void clientGone() {
        if (closed.compareAndSet(false, true)) {
            onClientGone.run();
        }
    }

    private void complete() {
        if (closed.compareAndSet(false, true)) {
            emitter.complete();
        }
    }
}
