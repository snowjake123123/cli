package com.huake.erp.common.config.agent.risk;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * jh-risk CLI 计量接口的轻量服务端客户端（GGXM-7458）。
 *
 * <p>供 Agent/CLI 渠道在业务服务端内网调用 {@code POST /risk/cli/meter}，覆盖频率（FREQUENCY）、
 * 详情档案（DETAIL）、列表返回量（LIST）三类计量。CLI 经 API 令牌换用户、没有用户 JWT，
 * 因此在共享密钥校验通过后通过 {@code X-Risk-User-*} 头透传已认证身份，不在请求体接受租户自报。</p>
 *
 * <p>传输异常、非 200、不可解析响应统一抛 {@link RiskCallException}，由调用方按 fail-closed 处理。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Slf4j
public class AgentRiskMeterClient {

    /** CLI 计量接口路径（jh-risk 无 context-path、无 /system 前缀） */
    private static final String METER_PATH = "/risk/cli/meter";

    private static final String HEADER_INNER_SECRET = "X-Risk-Inner-Secret";
    private static final String HEADER_USER_ID = "X-Risk-User-Id";
    private static final String HEADER_TENANT_ID = "X-Risk-Tenant-Id";
    private static final String HEADER_ORG_ID = "X-Risk-Org-Id";
    private static final String HEADER_REAL_NAME = "X-Risk-User-Name";
    private static final String HEADER_USER_NO = "X-Risk-User-No";

    /** jh-risk 基地址；为空时兜底 k8s 内网服务名直连 */
    private final String baseUrl;

    /** 调用超时（毫秒，连接与读取分别计时） */
    private final int timeoutMs;

    /** 服务间共享密钥；为空时不透传可信身份 */
    private final String innerSecret;

    public AgentRiskMeterClient(String baseUrl, int timeoutMs, String innerSecret) {
        this.baseUrl = baseUrl;
        this.timeoutMs = timeoutMs;
        this.innerSecret = innerSecret;
    }

    /**
     * 统一计量调用。
     *
     * @param user       已认证归属用户
     * @param metric     FREQUENCY/DETAIL/LIST
     * @param requestUri 逻辑资源路径（模块匹配/排查用）
     * @param archiveKey DETAIL 归一键（如 customer:123），其余类型为空
     * @param archiveIds LIST 实际返回的去重档案 ID 集合，其余类型为空
     * @param weight     FREQUENCY 权重，其余可空
     * @return 风控判定
     */
    public Decision meter(SimpleUserInfo user, String metric, String requestUri,
                          String archiveKey, List<String> archiveIds, Integer weight) {
        JSONObject body = new JSONObject();
        body.put("metricType", metric);
        if (StrUtil.isNotBlank(requestUri)) {
            body.put("requestUri", requestUri);
        }
        if (StrUtil.isNotBlank(archiveKey)) {
            body.put("archiveKey", archiveKey);
        }
        if (archiveIds != null && !archiveIds.isEmpty()) {
            body.put("archiveIds", archiveIds);
        }
        if (weight != null) {
            body.put("weight", weight);
        }

        String text = post(resolveBaseUrl() + METER_PATH, body.toJSONString(), user);
        JSONObject json;
        try {
            json = JSON.parseObject(text);
        } catch (Exception e) {
            throw new RiskCallException("风控响应不是合法 JSON", e);
        }
        if (json == null || StrUtil.isBlank(json.getString("reason"))) {
            throw new RiskCallException("风控响应缺少 reason 字段");
        }
        return Decision.from(json);
    }

    private String resolveBaseUrl() {
        String base = StrUtil.trim(baseUrl);
        if (StrUtil.isBlank(base)) {
            base = "http://jh-risk-biz:8077";
        }
        return StrUtil.removeSuffix(base, "/");
    }

    private String post(String urlStr, String payload, SimpleUserInfo user) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");

            if (StrUtil.isNotBlank(innerSecret) && user != null && user.getUserId() != null) {
                conn.setRequestProperty(HEADER_INNER_SECRET, innerSecret.trim());
                conn.setRequestProperty(HEADER_USER_ID, String.valueOf(user.getUserId()));
                conn.setRequestProperty(HEADER_TENANT_ID, String.valueOf(user.getTenantId()));
                conn.setRequestProperty(HEADER_ORG_ID, String.valueOf(user.getOrgId()));
                if (StrUtil.isNotBlank(user.getRealName())) {
                    conn.setRequestProperty(HEADER_REAL_NAME,
                            URLEncoder.encode(user.getRealName(), StandardCharsets.UTF_8.name()));
                }
                if (StrUtil.isNotBlank(user.getUserNo())) {
                    conn.setRequestProperty(HEADER_USER_NO, user.getUserNo());
                }
            }

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.getBytes(StandardCharsets.UTF_8));
            }

            int status = conn.getResponseCode();
            InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String responseText = readAll(is);
            if (status != HttpURLConnection.HTTP_OK) {
                throw new RiskCallException("风控接口 HTTP 状态异常: " + status);
            }
            return responseText;
        } catch (RiskCallException e) {
            throw e;
        } catch (Exception e) {
            throw new RiskCallException("风控接口调用失败: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private String readAll(InputStream is) throws java.io.IOException {
        if (is == null) {
            return "";
        }
        try (InputStream input = is; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int n;
            while ((n = input.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }

    /**
     * jh-risk CLI 计量判定（保留拦截/切面需要的字段）。
     */
    @Getter
    public static class Decision {
        private boolean allowed;
        private String reason;
        private String message;
        private Long retryAfterSeconds;

        static Decision from(JSONObject json) {
            Decision d = new Decision();
            d.allowed = json.getBooleanValue("allowed");
            d.reason = json.getString("reason");
            d.message = json.getString("message");
            d.retryAfterSeconds = json.getLong("retryAfterSeconds");
            return d;
        }
    }

    /**
     * 风控调用传输/解析异常；由调用方捕获并执行故障策略。
     */
    public static class RiskCallException extends RuntimeException {
        public RiskCallException(String message) {
            super(message);
        }

        public RiskCallException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
