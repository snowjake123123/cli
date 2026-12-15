package com.huake.erp.qlprint;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 调久火云印的服务间接口（/internal/v1，集群内访问，每个请求带接入方签名）。线程安全，一个接入方建一个实例复用。
 * 失败统一抛 {@link QlPrintException}，由调用方转成自己的业务异常。
 *
 * @author kian
 * @since 2026-11-06
 */
public class QlPrintClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private final String baseUrl;
    private final QlPrintSigner signer;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @param baseUrl 久火云印集群内地址，例如 http://server-print:4310
     * @param signer  接入方签名
     */
    public QlPrintClient(String baseUrl, QlPrintSigner signer) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("久火云印地址不能为空");
        }
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.signer = signer;
    }

    /**
     * 注册单据目录、字段字典（内容没变的久火云印会跳过）
     *
     * @param catalog { catalogVersion, modules: [...] }
     * @return { docs, schemasChanged }
     */
    public JsonNode putCatalog(Object catalog) {
        return call("PUT", QlPrintProtocol.CATALOG, catalog);
    }

    /**
     * 签发进入久火云印页面的一次性票据（业务系统用户）
     *
     * @param body { snapshot, userToken, next }
     * @return { ticket, url }
     */
    public JsonNode ticket(Object body) {
        return call("POST", QlPrintProtocol.TICKETS, body);
    }

    /**
     * 签发平台票据（管理后台维护预置模板）
     *
     * @param body { user, identity, docCode? }
     * @return { ticket, url }
     */
    public JsonNode platformTicket(Object body) {
        return call("POST", QlPrintProtocol.PLATFORM_TICKETS, body);
    }

    /**
     * 建打印会话
     *
     * @param body { snapshot, userToken, docCode, orgId, ids, title?, params? }
     * @return { id, url }
     */
    public JsonNode printSession(Object body) {
        return call("POST", QlPrintProtocol.PRINT_SESSIONS, body);
    }

    /**
     * 调任意服务间接口
     *
     * @param method 方法
     * @param path   完整路径（/internal/v1/…，含查询串）
     * @param body   请求体，没有时为 null
     * @return 响应 JSON
     */
    public JsonNode call(String method, String path, Object body) {
        byte[] bytes;
        try {
            bytes = body == null ? new byte[0] : mapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("请求体不能转成 JSON", e);
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(TIMEOUT).header("accept", "application/json");
        signer.sign(method, path, bytes).forEach(b::header);
        if (body == null) {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            b.header("content-type", "application/json").method(method, HttpRequest.BodyPublishers.ofByteArray(bytes));
        }
        HttpResponse<byte[]> res;
        try {
            res = http.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new QlPrintException(0, null, null, e);
        } catch (IOException e) {
            throw new QlPrintException(0, null, null, e);
        }
        String text = new String(res.body(), StandardCharsets.UTF_8);
        JsonNode json = parse(text);
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            JsonNode err = json == null ? null : json.path("error");
            throw new QlPrintException(res.statusCode(), err == null ? null : err.path("code").asText(null), err == null ? null : err.path("message").asText(null), null);
        }
        if (json == null) {
            throw new QlPrintException(res.statusCode(), "BAD_RESPONSE", null, null);
        }
        return json;
    }

    private JsonNode parse(String text) {
        try {
            return text.isEmpty() ? null : mapper.readTree(text);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
