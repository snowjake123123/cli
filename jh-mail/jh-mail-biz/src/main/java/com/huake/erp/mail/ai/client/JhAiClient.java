package com.huake.erp.mail.ai.client;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.Flow;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 邮件 AI 调 jh-ai 的客户端。对 jh-mail 来说 jh-ai 就是一个 OpenAI 兼容的模型供应商：每个能力用自己场景的
 * API Key（Bearer）调 /v1/chat/completions，企业、用户、幂等键放 X-JH-* 请求头（DES-0003 scene-api-key.md）。
 * 经 Nacos 发现 jh-ai-biz；流式接口异步读取，不占用 Tomcat 线程。
 *
 * @author ai
 * @since 2026-11-15
 */
@Slf4j
@Component
public class JhAiClient {

    /**
     * jh-ai 错误码 → 本服务沿用的数字码（前端按去掉 AI_ 前缀的错误名处理，数字码只用于 BaseResult）
     */
    private static final Map<String, Integer> CODES = Map.of(
            "AI_REQUEST_PARAM_INVALID", 53001, "AI_POINTS_NOT_ENOUGH", 53003, "AI_RATE_LIMITED", 53004,
            "AI_CONTENT_TOO_LONG", 53005, "AI_SCENE_UNAVAILABLE", 53007, "AI_DUPLICATE_REQUEST", 53009);

    private static final long MAX_IDLE_SCAN_SECONDS = 15;

    private final JhAiProperties properties;
    private final LoadBalancerClient loadBalancerClient;
    private final HttpClient httpClient;
    /**
     * 进行中的流。java.net.http 的请求超时只管到响应头，之后连接失效（实例网络中断）不会自己结束，
     * 所以定时扫一遍：超过空闲时长没收到任何一行（含保活行）的断开并按不可用回调
     */
    private final Set<SseSubscriber> streaming = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService idleScanner = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "mail-ai-stream-idle");
        t.setDaemon(true);
        return t;
    });

    /**
     * 构造
     *
     * @param properties         配置
     * @param loadBalancerClient Nacos 负载均衡
     */
    public JhAiClient(JhAiProperties properties, LoadBalancerClient loadBalancerClient) {
        this.properties = properties;
        this.loadBalancerClient = loadBalancerClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.getConnectTimeoutMillis()))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        long scan = Math.max(1, Math.min(MAX_IDLE_SCAN_SECONDS, properties.getStreamIdleSeconds() / 3));
        idleScanner.scheduleWithFixedDelay(this::closeIdleStreams, scan, scan, TimeUnit.SECONDS);
    }

    /**
     * 停机：不再扫描
     */
    @PreDestroy
    public void shutdown() {
        idleScanner.shutdownNow();
    }

    private void closeIdleStreams() {
        long deadline = System.nanoTime() - TimeUnit.SECONDS.toNanos(properties.getStreamIdleSeconds());
        for (SseSubscriber s : streaming) {
            if (s.lastActivityNanos() - deadline < 0) {
                log.warn("jh-ai 流式连接空闲超过 {} 秒，断开", properties.getStreamIdleSeconds());
                streaming.remove(s);
                s.timeout();
            }
        }
    }

    /**
     * 是否配置了该场景的 Key
     *
     * @param scene 场景名称
     * @return 是否配置
     */
    public boolean configured(String scene) {
        return StringUtils.isNotBlank(properties.getKeys().get(scene));
    }

    /**
     * 场景状态 GET /v1/scene
     *
     * @param scene 场景名称
     * @return { sceneCode, name, enabled, modes, maxInputChars, params }
     */
    public JSONObject scene(String scene) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(resolve("/v1/scene")).GET()
                .timeout(Duration.ofMillis(properties.getReadTimeoutMillis()));
        builder.header("Authorization", "Bearer " + key(scene));
        return send(builder.build());
    }

    /**
     * 预估积分 POST /v1/estimate
     *
     * @param scene  场景名称
     * @param caller 身份
     * @param body   请求体（同 chat/completions）
     * @return { estimatePoints, balance, enough }
     */
    public JSONObject estimate(String scene, JhAiCaller caller, JSONObject body) {
        return send(post(scene, caller, "/v1/estimate", body).build());
    }

    /**
     * 停止生成 POST /v1/requests/{requestId}/cancel（同一接入方的任一场景 Key 都可以停）
     *
     * @param scene     场景名称
     * @param caller    身份（只用企业）
     * @param requestId 请求 ID
     * @return 是否停止了进行中的生成
     */
    public boolean cancel(String scene, JhAiCaller caller, String requestId) {
        return send(post(scene, caller, "/v1/requests/" + requestId + "/cancel", new JSONObject()).build())
                .getBooleanValue("cancelled");
    }

    /**
     * 流式对话 POST /v1/chat/completions（stream=true）。连接失败、HTTP 错误都通过 listener.onError 回调，不抛异常。
     *
     * @param scene    场景名称
     * @param caller   身份
     * @param body     OpenAI 请求体
     * @param listener 回调
     * @return 停止句柄：关闭到 jh-ai 的连接
     */
    public Runnable stream(String scene, JhAiCaller caller, JSONObject body, SseLineListener listener) {
        body.put("stream", true);
        HttpRequest request = post(scene, caller, "/v1/chat/completions", body)
                .timeout(Duration.ofSeconds(properties.getStreamTimeoutSeconds()))
                .header("Accept", "text/event-stream")
                .build();
        SseSubscriber subscriber = new SseSubscriber(listener);
        streaming.add(subscriber);
        CompletableFuture<HttpResponse<String>> future = httpClient.sendAsync(request,
                HttpResponse.BodyHandlers.fromLineSubscriber(subscriber, SseSubscriber::raw, "\n"));
        future.whenComplete((resp, error) -> {
            streaming.remove(subscriber);
            if (error != null) {
                subscriber.fail(error);
            } else if (resp.statusCode() / 100 != 2) {
                subscriber.fail(toException(resp.statusCode(), parse(resp.body())));
            } else {
                subscriber.finish();
            }
        });
        return () -> {
            streaming.remove(subscriber);
            subscriber.cancel();
            future.cancel(true);
        };
    }

    private HttpRequest.Builder post(String scene, JhAiCaller caller, String path, JSONObject body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(resolve(path))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMillis()))
                .header("Content-Type", "application/json;charset=UTF-8")
                .header("Authorization", "Bearer " + key(scene))
                .POST(HttpRequest.BodyPublishers.ofByteArray(JSON.toJSONBytes(body)));
        builder.header("X-JH-Tenant-Id", String.valueOf(caller.tenantId()));
        builder.header("X-JH-User-Id", String.valueOf(caller.userId()));
        builder.header("X-JH-User-Name", URLEncoder.encode(
                StringUtils.defaultIfBlank(caller.userName(), String.valueOf(caller.userId())), StandardCharsets.UTF_8));
        if (caller.orgId() != null) {
            builder.header("X-JH-Org-Id", String.valueOf(caller.orgId()));
        }
        if (StringUtils.isNotBlank(caller.requestId())) {
            builder.header("X-JH-Request-Id", caller.requestId());
        }
        return builder;
    }

    private String key(String scene) {
        String key = properties.getKeys().get(scene);
        if (StringUtils.isBlank(key)) {
            throw new JhAiException(CODES.get("AI_SCENE_UNAVAILABLE"), "AI_SCENE_UNAVAILABLE", "该 AI 功能暂未开通");
        }
        return key;
    }

    private URI resolve(String path) {
        ServiceInstance instance = loadBalancerClient.choose(properties.getServiceName());
        if (instance == null) {
            throw JhAiException.unavailable(new IllegalStateException("Nacos 中没有 " + properties.getServiceName()));
        }
        return URI.create(StringUtils.removeEnd(instance.getUri().toString(), "/") + path);
    }

    private JSONObject send(HttpRequest request) {
        HttpResponse<String> resp;
        try {
            resp = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw JhAiException.unavailable(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw JhAiException.unavailable(e);
        }
        JSONObject body = parse(resp.body());
        if (resp.statusCode() / 100 == 2) {
            return body;
        }
        log.info("jh-ai 调用失败 HTTP {} uri={}", resp.statusCode(), request.uri().getPath());
        throw toException(resp.statusCode(), body);
    }

    /**
     * OpenAI 格式的错误体换成异常
     *
     * @param status HTTP 状态码
     * @param body   响应体或流里的 error 对象外壳
     * @return 异常
     */
    public static JhAiException toException(int status, JSONObject body) {
        JSONObject error = body == null ? null : body.getJSONObject("error");
        if (error == null) {
            return JhAiException.unavailable(new IOException("jh-ai HTTP " + status));
        }
        String name = StringUtils.defaultIfBlank(error.getString("code"), "AI_UNAVAILABLE");
        return new JhAiException(CODES.getOrDefault(name, JhAiException.UNAVAILABLE), name,
                StringUtils.defaultIfBlank(error.getString("message"), "AI 服务暂不可用，请稍后再试"));
    }

    private static JSONObject parse(String text) {
        try {
            JSONObject json = JSON.parseObject(text);
            return json == null ? new JSONObject() : json;
        } catch (RuntimeException e) {
            return new JSONObject();
        }
    }

    /**
     * 把 SSE 文本行组装成 data（OpenAI 流只有 data 行和注释行）
     */
    static final class SseSubscriber implements Flow.Subscriber<String> {

        private final SseLineListener listener;
        private final AtomicReference<Flow.Subscription> subscription = new AtomicReference<>();
        private final AtomicBoolean finished = new AtomicBoolean();
        private final AtomicBoolean cancelled = new AtomicBoolean();
        private final StringBuilder data = new StringBuilder();
        private final StringBuilder raw = new StringBuilder();
        private volatile long lastActivityNanos = System.nanoTime();

        SseSubscriber(SseLineListener listener) {
            this.listener = listener;
        }

        @Override
        public void onSubscribe(Flow.Subscription s) {
            subscription.set(s);
            if (cancelled.get()) {
                s.cancel();
            } else {
                s.request(Long.MAX_VALUE);
            }
        }

        @Override
        public void onNext(String line) {
            lastActivityNanos = System.nanoTime();
            if (line.isEmpty()) {
                dispatch();
            } else if (line.startsWith(":")) {
                if (!cancelled.get()) {
                    listener.onPing();
                }
            } else if (line.startsWith("data:")) {
                data.append(line.substring(5).trim());
            } else {
                // 非 SSE 行：HTTP 出错时的 JSON 错误体
                raw.append(line);
            }
        }

        @Override
        public void onError(Throwable throwable) {
            fail(throwable);
        }

        @Override
        public void onComplete() {
            // 只把最后一条 data 交出去；正常结束还是出错，等拿到 HTTP 状态码后由 finish / fail 决定
            dispatch();
        }

        void finish() {
            if (finished.compareAndSet(false, true) && !cancelled.get()) {
                listener.onComplete();
            }
        }

        String raw() {
            return raw.toString();
        }

        void fail(Throwable error) {
            if (finished.compareAndSet(false, true) && !cancelled.get()) {
                listener.onError(error);
            }
        }

        long lastActivityNanos() {
            return lastActivityNanos;
        }

        /**
         * 空闲超时：先按不可用回调，再断开连接（断开后的回调都会被忽略）
         */
        void timeout() {
            fail(JhAiException.unavailable(new IOException("jh-ai stream idle timeout")));
            cancel();
        }

        void cancel() {
            cancelled.set(true);
            Flow.Subscription s = subscription.get();
            if (s != null) {
                s.cancel();
            }
        }

        private void dispatch() {
            if (data.length() == 0) {
                return;
            }
            String text = data.toString();
            data.setLength(0);
            if (!cancelled.get()) {
                listener.onData(text);
            }
        }
    }
}
