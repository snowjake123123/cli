package com.huake.erp.common.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/**
 * 主服务调 jh-ai 的统一客户端。对主服务来说 jh-ai 就是一个 OpenAI 兼容的模型供应商：
 * 每个 AI 功能用自己场景的 API Key（Bearer）调 /v1/chat/completions 等接口，企业、用户、幂等键放 X-JH-* 请求头
 * （DES-0003 scene-api-key.md）。经 Nacos 发现 jh-ai-biz，只做同步调用。
 *
 * @author ai
 * @since 2026-11-15
 */
@Slf4j
@Component
public class JhAiClient {

    private final JhAiProperties properties;
    private final LoadBalancerClient loadBalancerClient;
    private final HttpClient httpClient;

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
    }

    /**
     * 同步对话 POST /v1/chat/completions（文字、图片、语音转写）
     *
     * @param scene  场景名称（jh.ai.keys 里的键）
     * @param caller 身份
     * @param body   OpenAI 请求体（messages 或模板场景的 variables，以及场景允许的参数）
     * @return chat.completion（扩展字段 jh：requestId、points、transcript）
     */
    public JSONObject chat(String scene, JhAiCaller caller, JSONObject body) {
        return send(post(scene, caller, "/v1/chat/completions", body, properties.getInvokeTimeoutMillis()));
    }

    /**
     * 提交异步任务 POST /v1/tasks
     *
     * @param scene  场景名称
     * @param caller 身份
     * @param body   请求体（同 chat/completions）
     * @return 任务 ID
     */
    public String submitTask(String scene, JhAiCaller caller, JSONObject body) {
        String id = send(post(scene, caller, "/v1/tasks", body, properties.getReadTimeoutMillis())).getString("id");
        if (StringUtils.isBlank(id)) {
            throw JhAiException.unavailable(new IllegalStateException("jh-ai 没有返回任务 ID"));
        }
        return id;
    }

    /**
     * 查异步任务 GET /v1/tasks/{id}
     *
     * @param scene  场景名称
     * @param caller 身份（只用企业 ID）
     * @param taskId 任务 ID
     * @return { id, status, result(chat.completion)?, error? }
     */
    public JSONObject getTask(String scene, JhAiCaller caller, String taskId) {
        return send(get(scene, caller, "/v1/tasks/" + taskId));
    }

    /**
     * 取消异步任务 POST /v1/tasks/{id}/cancel
     *
     * @param scene  场景名称
     * @param caller 身份（企业 ID、用户 ID）
     * @param taskId 任务 ID
     * @return 是否取消成功
     */
    public boolean cancelTask(String scene, JhAiCaller caller, String taskId) {
        return send(post(scene, caller, "/v1/tasks/" + taskId + "/cancel", new JSONObject(),
                properties.getReadTimeoutMillis())).getBooleanValue("cancelled");
    }

    /**
     * 企业剩余积分 GET /v1/points
     *
     * @param scene  场景名称（任一已配置的场景 Key 均可）
     * @param caller 身份（只用企业 ID）
     * @return 可用积分
     */
    public long balance(String scene, JhAiCaller caller) {
        return send(get(scene, caller, "/v1/points")).getLongValue("balance");
    }

    /**
     * 请求 ID 以 prefix 开头的调用一共扣了多少积分 GET /v1/points/charged（一件事的幂等键都以同一前缀开头时，即这件事的总消耗）
     *
     * @param scene  场景名称（同一接入方的任一场景 Key 均可）
     * @param caller 身份（只用企业 ID）
     * @param prefix 请求 ID 前缀（字母、数字、连字符）
     * @return 已扣积分
     */
    public long chargedPoints(String scene, JhAiCaller caller, String prefix) {
        return send(get(scene, caller, "/v1/points/charged?requestIdPrefix=" + URLEncoder.encode(prefix, StandardCharsets.UTF_8)))
                .getLongValue("points");
    }

    /**
     * 预估一次调用的积分 POST /v1/estimate（不扣积分，不需要幂等键）
     *
     * @param scene  场景名称
     * @param caller 身份
     * @param body   请求体（同 chat/completions）
     * @return 预估积分
     */
    public long estimate(String scene, JhAiCaller caller, JSONObject body) {
        return send(post(scene, caller, "/v1/estimate", body, properties.getReadTimeoutMillis())).getLongValue("estimatePoints");
    }

    /**
     * 开录音会话 POST /v1/sessions（AI 云记边录边转，按会话预冻结积分）
     *
     * @param scene           场景名称
     * @param caller          身份（sessionId 必填）
     * @param expectedMinutes 预估时长
     * @return { sessionId, frozenPoints, balance }
     */
    public JSONObject openSession(String scene, JhAiCaller caller, int expectedMinutes) {
        return send(post(scene, caller, "/v1/sessions", JSONObject.of("expectedMinutes", expectedMinutes),
                properties.getReadTimeoutMillis()));
    }

    /**
     * 结束录音会话并合并结算 POST /v1/sessions/{id}/close
     *
     * @param scene  场景名称
     * @param caller 身份（sessionId 必填）
     * @return { sessionId, audioSeconds, points }
     */
    public JSONObject closeSession(String scene, JhAiCaller caller) {
        return send(post(scene, caller, "/v1/sessions/" + caller.sessionId() + "/close", new JSONObject(),
                properties.getReadTimeoutMillis()));
    }

    /**
     * 声纹向量 POST /v1/audio/speaker-embeddings（jh-ai 自部署模型，不扣积分）
     *
     * @param scene  场景名称
     * @param caller 身份
     * @param wav    16 kHz、单声道、16 位 PCM 的 WAV（1.5–90 秒）
     * @return { model, embedding, seconds, thresholds: { accept, margin } }
     */
    public JSONObject speakerEmbedding(String scene, JhAiCaller caller, byte[] wav) {
        JSONObject body = JSONObject.of("input", "data:audio/wav;base64," + Base64.getEncoder().encodeToString(wav));
        return send(post(scene, caller, "/v1/audio/speaker-embeddings", body, properties.getInvokeTimeoutMillis()));
    }

    /**
     * 取 chat.completion 的回复正文
     *
     * @param completion chat.completion
     * @return 正文，没有时为空串
     */
    public static String content(JSONObject completion) {
        JSONArray choices = completion.getJSONArray("choices");
        JSONObject message = choices == null || choices.isEmpty() ? null : choices.getJSONObject(0).getJSONObject("message");
        return message == null ? "" : StringUtils.defaultString(message.getString("content"));
    }

    private HttpRequest post(String scene, JhAiCaller caller, String path, JSONObject body, long timeoutMillis) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(resolve(path))
                .timeout(Duration.ofMillis(timeoutMillis))
                .header("Content-Type", "application/json;charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofByteArray(JSON.toJSONBytes(body)));
        headers(builder, scene, caller);
        return builder.build();
    }

    private HttpRequest get(String scene, JhAiCaller caller, String pathAndQuery) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(resolve(pathAndQuery))
                .timeout(Duration.ofMillis(properties.getReadTimeoutMillis())).GET();
        headers(builder, scene, caller);
        return builder.build();
    }

    private void headers(HttpRequest.Builder builder, String scene, JhAiCaller caller) {
        String key = properties.getKeys().get(scene);
        if (StringUtils.isBlank(key)) {
            // 业务没配这个场景的 Key：按「暂未开通」处理
            throw new JhAiException(JhAiException.SCENE_UNAVAILABLE, "该 AI 功能暂未开通");
        }
        builder.header("Authorization", "Bearer " + key);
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
        if (StringUtils.isNotBlank(caller.sessionId())) {
            builder.header("X-JH-Session-Id", caller.sessionId());
        }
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
        if (isSuccess(resp.statusCode())) {
            return body;
        }
        JSONObject error = body.getJSONObject("error");
        if (error == null) {
            log.warn("jh-ai 返回 HTTP {} uri={}", resp.statusCode(), request.uri().getPath());
            throw JhAiException.unavailable(null);
        }
        log.info("jh-ai 调用失败 HTTP {} code={} uri={}", resp.statusCode(), error.getString("code"), request.uri().getPath());
        throw new JhAiException(StringUtils.defaultIfBlank(error.getString("code"), JhAiException.UNAVAILABLE),
                StringUtils.defaultIfBlank(error.getString("message"), "AI 服务暂不可用，请稍后再试"));
    }

    private static boolean isSuccess(int status) {
        return status >= HttpURLConnection.HTTP_OK && status < HttpURLConnection.HTTP_MULT_CHOICE;
    }

    private static JSONObject parse(String text) {
        try {
            JSONObject json = JSON.parseObject(text);
            return json == null ? new JSONObject() : json;
        } catch (RuntimeException e) {
            return new JSONObject();
        }
    }
}
