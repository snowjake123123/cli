package com.huake.erp.common.ai;

import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequest;
import org.springframework.cloud.client.loadbalancer.Request;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 主服务 jh-ai 客户端：场景 Key 与身份请求头、OpenAI 格式的成功与错误、没配 Key
 *
 * @author ai
 * @since 2026-11-15
 */
class JhAiClientTest {

    private HttpServer server;
    private final Map<String, String> seen = new ConcurrentHashMap<>();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", ex -> {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            seen.put("auth", ex.getRequestHeaders().getFirst("Authorization"));
            seen.put("tenant", ex.getRequestHeaders().getFirst("X-JH-Tenant-Id"));
            seen.put("user", URLDecoder.decode(ex.getRequestHeaders().getFirst("X-JH-User-Name"), StandardCharsets.UTF_8));
            seen.put("request", String.valueOf(ex.getRequestHeaders().getFirst("X-JH-Request-Id")));
            boolean noPoints = body.contains("no-points");
            String resp = noPoints
                    ? "{\"error\":{\"message\":\"企业 AI 积分不足，请联系管理员\",\"type\":\"insufficient_points\",\"code\":\"AI_POINTS_NOT_ENOUGH\"}}"
                    : "{\"id\":\"r1\",\"object\":\"chat.completion\",\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"ok\"}}],"
                    + "\"jh\":{\"points\":{\"cost\":1,\"balance\":9}}}";
            byte[] bytes = resp.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(noPoints ? 402 : 200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private JhAiClient client(String key) {
        JhAiProperties p = new JhAiProperties();
        if (key != null) {
            p.getKeys().put("demo", key);
        }
        int port = server.getAddress().getPort();
        return new JhAiClient(p, new LoadBalancerClient() {
            @Override
            public ServiceInstance choose(String s) {
                return new DefaultServiceInstance("1", s, "127.0.0.1", port, false);
            }

            @Override
            public <T> ServiceInstance choose(String s, Request<T> r) {
                return choose(s);
            }

            @Override
            public <T> T execute(String s, LoadBalancerRequest<T> r) {
                throw new UnsupportedOperationException();
            }

            @Override
            public <T> T execute(String s, ServiceInstance i, LoadBalancerRequest<T> r) {
                throw new UnsupportedOperationException();
            }

            @Override
            @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
            public URI reconstructURI(ServiceInstance i, URI o) {
                return o;
            }
        });
    }

    @Test
    void chatSendsSceneKeyAndIdentity() {
        JSONObject r = client("sk-jh-abc").chat("demo", JhAiCaller.of(10086L, 2001L, 30001L, "张三", "req-1"),
                JSONObject.of("variables", JSONObject.of("content", "hi")));
        assertEquals("ok", JhAiClient.content(r));
        assertEquals(1, r.getJSONObject("jh").getJSONObject("points").getIntValue("cost"));
        assertEquals("Bearer sk-jh-abc", seen.get("auth"));
        assertEquals("10086", seen.get("tenant"));
        assertEquals("张三", seen.get("user"));
        assertEquals("req-1", seen.get("request"));
    }

    @Test
    void openAiErrorBecomesException() {
        JhAiException e = assertThrows(JhAiException.class, () -> client("sk-jh-abc").chat("demo",
                JhAiCaller.of(10086L, null, 30001L, "张三", null), JSONObject.of("variables", JSONObject.of("content", "no-points"))));
        assertEquals("AI_POINTS_NOT_ENOUGH", e.getCode());
        assertEquals("企业 AI 积分不足，请联系管理员", e.getMessage());
        assertEquals("null", seen.get("request"));
    }

    @Test
    void missingKeyIsSceneUnavailable() {
        JhAiException e = assertThrows(JhAiException.class, () -> client(null).chat("demo",
                JhAiCaller.of(1L, null, 2L, "a", null), new JSONObject()));
        assertTrue(e.sceneUnavailable());
        assertNull(seen.get("auth"));
    }
}
