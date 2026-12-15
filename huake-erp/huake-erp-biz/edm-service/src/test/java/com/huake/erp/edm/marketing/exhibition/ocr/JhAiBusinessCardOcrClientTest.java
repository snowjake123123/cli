package com.huake.erp.edm.marketing.exhibition.ocr;

import com.huake.erp.common.ai.JhAiClient;
import com.huake.erp.common.ai.JhAiProperties;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRawResult;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRequest;
import com.huake.erp.security.model.SecurityUserInfo;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequest;
import org.springframework.cloud.client.loadbalancer.Request;

import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 名片识别经 jh-ai：请求为完整对话（识别要求 + 图片），返回 JSON 解析成统一结果
 *
 * @author ai
 * @since 2026-11-16
 */
class JhAiBusinessCardOcrClientTest {

    private HttpServer server;
    private final AtomicReference<String> reply = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/", ex -> {
            lastBody.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = reply.get().getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
        SecurityUtil.clearUser();
    }

    private JhAiBusinessCardOcrClient ocr() throws Exception {
        JhAiProperties p = new JhAiProperties();
        p.getKeys().put("marketing-card-ocr", "sk-jh-test");
        int port = server.getAddress().getPort();
        JhAiClient client = new JhAiClient(p, new LoadBalancerClient() {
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
        JhAiBusinessCardOcrClient engine = new JhAiBusinessCardOcrClient();
        Field f = JhAiBusinessCardOcrClient.class.getDeclaredField("jhAiClient");
        f.setAccessible(true);
        f.set(engine, client);
        return engine;
    }

    @Test
    void malformedModelJsonReturnsServiceError() throws Exception {
        reply.set("{\"choices\":[{\"message\":{\"content\":\"{broken}\"}}]}");
        SecurityUserInfo user = SecurityUserInfo.build(1L, 2L, 3L);
        SecurityUtil.setUser(user);
        JhAiBusinessCardOcrClient client = ocr();
        assertThrows(ServiceException.class, () -> client.recognize(new BusinessCardOcrRequest(), user));
    }

    @Test
    void recognizeViaJhAi() throws Exception {
        reply.set("{\"object\":\"chat.completion\",\"model\":\"qwen3.5-ocr\",\"choices\":[{\"message\":{\"role\":\"assistant\","
                + "\"content\":\"```json\\n{\\\"companyName\\\":\\\"ACME Ltd\\\",\\\"contacts\\\":[{\\\"name\\\":\\\"Tom\\\","
                + "\\\"email\\\":\\\"tom@acme.com\\\"}]}\\n```\"}}]}");
        BusinessCardOcrRequest request = new BusinessCardOcrRequest();
        request.setCardFileId(7L);
        request.setImageUrl("https://oss/card.jpg");
        SecurityUserInfo user = SecurityUserInfo.build(10086L, 2001L, 30001L);
        user.setRealName("张三");
        SecurityUtil.setUser(user);
        BusinessCardOcrRawResult r = ocr().recognize(request, user);
        assertEquals("ACME Ltd", r.getCompanyName());
        assertEquals("tom@acme.com", r.getContacts().get(0).getEmail());
        assertEquals("JH_AI", r.getProvider());
        String body = lastBody.get();
        assertTrue(body.contains("\"response_format\":{\"type\":\"json_object\"}"));
        assertTrue(body.contains("\"image_url\":{\"url\":\"https://oss/card.jpg\"}"));
        
    }
}
