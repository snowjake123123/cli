package com.huake.erp.mail.ai;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.mail.ai.client.JhAiCaller;
import com.huake.erp.mail.ai.client.JhAiClient;
import com.huake.erp.mail.ai.client.JhAiException;
import com.huake.erp.mail.ai.client.JhAiProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequest;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用本地假 jh-ai 验证：场景 Key 与身份头、OpenAI 流解析、翻译成写信页旧事件格式、OpenAI 错误换算
 *
 * @author ai
 * @since 2026-11-15
 */
class JhAiClientStreamTest {

    private HttpServer server;
    private final Map<String, String> seen = new ConcurrentHashMap<>();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", ex -> {
            byte[] body = ex.getRequestBody().readAllBytes();
            seen.put("auth", ex.getRequestHeaders().getFirst("Authorization"));
            seen.put("request", ex.getRequestHeaders().getFirst("X-JH-Request-Id"));
            seen.put("body", new String(body, StandardCharsets.UTF_8));
            ex.getResponseHeaders().add("Content-Type", "text/event-stream");
            ex.sendResponseHeaders(200, 0);
            if (seen.get("body").contains("hang")) {
                // 发一行后不再有任何数据，也不关连接：模拟 jh-ai 实例网络中断
                ex.getResponseBody().write("data: {\"choices\":[{\"delta\":{\"content\":\"Hi\"}}]}\n\n".getBytes(StandardCharsets.UTF_8));
                ex.getResponseBody().flush();
                return;
            }
            try (OutputStream out = ex.getResponseBody()) {
                String sse = "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"a\"}}]}\n\n"
                        + "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"b\"}}]}\n\n"
                        + "data: {\"choices\":[{\"delta\":{\"content\":\"Hello\"}}]}\n\n"
                        + ": ping\n\n"
                        + "data: {\"choices\":[{\"delta\":{\"content\":\" world\"}}]}\n\n"
                        + "data: {\"choices\":[],\"usage\":{\"total_tokens\":9},\"jh\":{\"requestId\":\"r1\",\"points\":{\"cost\":3,\"balance\":97}}}\n\n"
                        + "data: [DONE]\n\n";
                out.write(sse.getBytes(StandardCharsets.UTF_8));
            }
        });
        server.createContext("/v1/estimate", ex -> {
            ex.getRequestBody().readAllBytes();
            byte[] resp = ("{\"error\":{\"message\":\"企业 AI 积分不足，请联系管理员\",\"type\":\"insufficient_points\","
                    + "\"code\":\"AI_POINTS_NOT_ENOUGH\"}}").getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(402, resp.length);
            ex.getResponseBody().write(resp);
            ex.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private JhAiClient client() {
        JhAiProperties p = new JhAiProperties();
        p.getKeys().put("mail-polish", "sk-jh-polish");
        URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        return new JhAiClient(p, new FixedLb(base));
    }

    private static JhAiCaller caller(String requestId) {
        return new JhAiCaller(10086L, 2001L, 30001L, "张三", requestId);
    }

    @Test
    void streamParsedAndTranslated() throws Exception {
        List<String> sent = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(1);
        SseEmitter emitter = new SseEmitter(10_000L) {
            @Override
            public void send(SseEventBuilder builder) {
                StringBuilder sb = new StringBuilder();
                builder.build().forEach(d -> sb.append(d.getData()));
                sent.add(sb.toString());
            }

            @Override
            public void complete() {
                done.countDown();
            }
        };
        MailAiSseRelay relay = new MailAiSseRelay(emitter, "r1", () -> { });
        client().stream("mail-polish", caller("r1"), JSONObject.of("variables", JSONObject.of("content", "hi")), relay);
        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertEquals("Bearer sk-jh-polish", seen.get("auth"));
        assertEquals("r1", seen.get("request"));
        assertTrue(JSON.parseObject(seen.get("body")).getBooleanValue("stream"));
        String all = String.join("|", sent);
        assertEquals(1, all.split("event:think", -1).length - 1, all);
        assertTrue(all.contains("{\"text\":\"Hello\"}"), all);
        assertTrue(all.contains(":ping"), all);
        assertTrue(all.contains("\"points\":3") && all.contains("\"balance\":97"), all);
    }

    @Test
    void idleStreamIsClosedAsUnavailable() throws Exception {
        JhAiProperties p = new JhAiProperties();
        p.getKeys().put("mail-polish", "sk-jh-polish");
        p.setStreamIdleSeconds(1);
        JhAiClient client = new JhAiClient(p, new FixedLb(URI.create("http://127.0.0.1:" + server.getAddress().getPort())));
        List<String> sent = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(1);
        SseEmitter emitter = new SseEmitter(10_000L) {
            @Override
            public void send(SseEventBuilder builder) {
                StringBuilder sb = new StringBuilder();
                builder.build().forEach(d -> sb.append(d.getData()));
                sent.add(sb.toString());
            }

            @Override
            public void complete() {
                done.countDown();
            }
        };
        try {
            client.stream("mail-polish", caller("r2"), JSONObject.of("variables", JSONObject.of("content", "hang")),
                    new MailAiSseRelay(emitter, "r2", () -> { }));
            assertTrue(done.await(8, TimeUnit.SECONDS), "空闲超时后应结束");
            String all = String.join("|", sent);
            assertTrue(all.contains("{\"text\":\"Hi\"}") && all.contains("event:error") && all.contains("UNAVAILABLE"), all);
        } finally {
            client.shutdown();
        }
    }

    @Test
    void openAiErrorCarriesCodeAndName() {
        JhAiException e = assertThrows(JhAiException.class,
                () -> client().estimate("mail-polish", caller(null), new JSONObject()));
        assertEquals(53003, e.getCode());
        assertEquals("AI_POINTS_NOT_ENOUGH", e.getErrorName());
        assertEquals("企业 AI 积分不足，请联系管理员", e.getMessage());
    }

    @Test
    void missingKeyIsSceneUnavailable() {
        JhAiClient c = new JhAiClient(new JhAiProperties(), new FixedLb(URI.create("http://127.0.0.1:1")));
        JhAiException e = assertThrows(JhAiException.class, () -> c.estimate("mail-polish", caller(null), new JSONObject()));
        assertEquals("AI_SCENE_UNAVAILABLE", e.getErrorName());
    }

    /**
     * 固定地址的负载均衡桩
     */
    static final class FixedLb implements LoadBalancerClient {
        private final URI base;

        FixedLb(URI base) {
            this.base = base;
        }

        @Override
        public ServiceInstance choose(String serviceId) {
            return new DefaultServiceInstance("1", serviceId, base.getHost(), base.getPort(), false);
        }

        @Override
        public <T> ServiceInstance choose(String serviceId, org.springframework.cloud.client.loadbalancer.Request<T> r) {
            return choose(serviceId);
        }

        @Override
        public <T> T execute(String serviceId, LoadBalancerRequest<T> request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public <T> T execute(String serviceId, ServiceInstance serviceInstance, LoadBalancerRequest<T> request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public URI reconstructURI(ServiceInstance instance, URI original) {
            return original;
        }
    }
}
