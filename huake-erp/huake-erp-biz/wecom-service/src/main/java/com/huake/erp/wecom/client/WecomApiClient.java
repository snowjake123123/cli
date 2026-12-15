package com.huake.erp.wecom.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.constant.WecomApiConstants;
import com.huake.erp.wecom.dto.PrecheckCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 企业微信服务端API客户端。调用方负责处理同步持久化和业务规则。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Component
public class WecomApiClient {

    /**
     * 企微错误码：指定成员当前不存在可查询的外部联系人好友关系。
     *
     * <p>该错误是{@code /externalcontact/list}的正常业务场景，例如客户删除了员工、
     * 员工删除了客户，或免验证会话尚未形成好友关系。同步时应按该成员客户列表为空处理。</p>
     */
    private static final String EXTERNAL_CONTACT_NOT_FRIEND_ERROR_CODE = "84061";

    /**
     * 仅用于调用企业微信服务端接口的HTTP客户端。
     */
    private final RestTemplate restTemplate = new RestTemplate();
    /**
     * 企微非固定结构响应的JSON序列化与反序列化工具。
     */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 校验自建应用凭证，并读取应用基础信息。
     * 对应企微 {@code /gettoken} 和 {@code /agent/get} 接口。
     */
    public PrecheckCache precheck(String corpId, Long agentId, String secret) {
        log.info("开始企微应用预检，corpId={}, agentId={}", corpId, agentId);
        String accessToken = getAccessToken(corpId, secret);
        Map<String, Object> agent = getMap("获取自建应用基础信息", WecomApiConstants.AGENT_GET,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken)
                        .queryParam("agentid", agentId));
        PrecheckCache result = new PrecheckCache();
        result.setCorpId(corpId);
        result.setAgentId(agentId);
        result.setAgentName(asString(agent.get("name")));
        result.setCapabilityJson(toJson(Map.of(
                "accessTokenVerified", true,
                "agentReadable", true,
                "agentId", agentId
        )));
        log.info("企微应用预检完成，corpId={}, agentId={}, agentNamePresent={}", corpId, agentId, result.getAgentName() != null && !result.getAgentName().isBlank());
        return result;
    }

    /**
     * 调用企微 {@code /gettoken} 获取应用级access_token。
     */
    public String getAccessToken(String corpId, String secret) {
        Map<String, Object> token = getMap("获取应用访问凭证", WecomApiConstants.GET_TOKEN,
                UriComponentsBuilder.newInstance().queryParam("corpid", corpId)
                        .queryParam("corpsecret", secret));
        String accessToken = asString(token.get("access_token"));
        if (accessToken == null || accessToken.isBlank()) {
            log.error("企业微信API响应缺少access_token, apiName={}, apiPath={}, corpId={}", "获取应用访问凭证", WecomApiConstants.GET_TOKEN, corpId);
            throw new ServiceException(WecomErrorCode.API_RESPONSE_INVALID);
        }
        return accessToken;
    }

    /**
     * 调用企微 {@code /department/list} 获取可见部门列表。
     */
    public Map<String, Object> getDepartmentList(String accessToken) {
        return getMap("获取可见部门列表", WecomApiConstants.DEPARTMENT_LIST,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken));
    }

    /**
     * 调用企微 {@code /user/simplelist} 获取部门及下级部门的成员摘要。
     */
    public Map<String, Object> getSimpleUserList(String accessToken, Long departmentId) {
        return getMap("获取部门成员摘要", WecomApiConstants.USER_SIMPLE_LIST,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken)
                        .queryParam("department_id", departmentId).queryParam("fetch_child", 1));
    }

    /**
     * 调用企微 {@code /user/get} 获取成员详情及已授权的敏感字段。
     */
    public Map<String, Object> getUser(String accessToken, String userId) {
        return getMap("获取成员详情", WecomApiConstants.USER_GET,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken)
                        .queryParam("userid", userId));
    }

    /**
     * 调用企微 {@code /externalcontact/get_follow_user_list} 获取可管理客户的跟进人。
     */
    public Map<String, Object> getFollowUserList(String accessToken) {
        return getMap("获取客户跟进人列表", WecomApiConstants.EXTERNAL_CONTACT_FOLLOW_USER_LIST,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken));
    }

    /**
     * 调用企微 {@code /externalcontact/list} 获取指定跟进人的外部联系人ID列表。
     */
    public Map<String, Object> getExternalUserList(String accessToken, String userId) {
        Map<String, Object> response = getMap("获取跟进人外部联系人列表", WecomApiConstants.EXTERNAL_CONTACT_LIST,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken)
                        .queryParam("userid", userId), EXTERNAL_CONTACT_NOT_FRIEND_ERROR_CODE);
        if (EXTERNAL_CONTACT_NOT_FRIEND_ERROR_CODE.equals(asString(response.get("errcode")))) {
            log.warn("企微成员当前不存在可同步的外部联系人好友关系，按空客户列表继续同步。apiPath={}, userId={}, errcode={}, errmsg={}",
                    WecomApiConstants.EXTERNAL_CONTACT_LIST, maskIdentifier(userId),
                    EXTERNAL_CONTACT_NOT_FRIEND_ERROR_CODE, asString(response.get("errmsg")));
            return Map.of("errcode", 0, "errmsg", "ok", "external_userid", Collections.emptyList());
        }
        return response;
    }

    /**
     * 调用企微 {@code /externalcontact/get} 分页读取外部联系人详情与跟进信息。
     */
    public Map<String, Object> getExternalContact(String accessToken, String externalUserId, String cursor) {
        UriComponentsBuilder builder = UriComponentsBuilder.newInstance().queryParam("access_token", accessToken)
                .queryParam("external_userid", externalUserId).queryParam("limit", 100);
        if (cursor != null && !cursor.isBlank()) {
            builder.queryParam("cursor", cursor);
        }
        return getMap("获取外部联系人详情", WecomApiConstants.EXTERNAL_CONTACT_GET, builder);
    }

    /**
     * 分页获取待分配的离职成员客户。
     *
     * @param accessToken 自建应用访问凭证
     * @param cursor      上一页返回的游标，首页为空
     * @return 包含info、is_last和next_cursor的企微响应
     */
    public Map<String, Object> getUnassignedExternalContacts(String accessToken, String cursor) {
        Map<String, Object> request = new java.util.LinkedHashMap<>();
        request.put("cursor", cursor == null ? "" : cursor);
        request.put("page_size", 1000);
        return postMap("获取待分配的离职成员客户",
                WecomApiConstants.EXTERNAL_CONTACT_GET_UNASSIGNED_LIST,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken), request);
    }

    /**
     * 将一批离职成员客户提交给指定企微接替成员。
     *
     * <p>企微单次最多接收100个客户。响应中每个客户的errcode为0只表示接替流程已开始，
     * 调用方仍需轮询接替结果接口。</p>
     */
    public Map<String, Object> transferResignedCustomers(String accessToken,
                                                         String handoverUserId,
                                                         String takeoverUserId,
                                                         List<String> externalUserIds) {
        if (externalUserIds == null || externalUserIds.isEmpty() || externalUserIds.size() > 100) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_CUSTOMER_EMPTY);
        }
        Map<String, Object> request = new java.util.LinkedHashMap<>();
        request.put("handover_userid", handoverUserId);
        request.put("takeover_userid", takeoverUserId);
        request.put("external_userid", externalUserIds);
        return postMap("分配离职成员客户",
                WecomApiConstants.EXTERNAL_CONTACT_RESIGNED_TRANSFER_CUSTOMER,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken), request);
    }

    /**
     * 分页查询某个离职成员与接替成员组合下的客户接替状态。
     */
    public Map<String, Object> getResignedTransferResult(String accessToken,
                                                         String handoverUserId,
                                                         String takeoverUserId,
                                                         String cursor) {
        Map<String, Object> request = new java.util.LinkedHashMap<>();
        request.put("handover_userid", handoverUserId);
        request.put("takeover_userid", takeoverUserId);
        request.put("cursor", cursor == null ? "" : cursor);
        return postMap("查询离职成员客户接替状态",
                WecomApiConstants.EXTERNAL_CONTACT_RESIGNED_TRANSFER_RESULT,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken), request);
    }

    /**
     * 使用企微客户端内网页OAuth2回调code获取成员身份及敏感信息授权票据。
     *
     * <p>调用方仅可在已使用{@code snsapi_privateinfo}完成授权时读取{@code user_ticket}，
     * 并应立即调用{@link #getUserDetailByTicket(String, String)}。code和user_ticket均为一次性敏感凭证，
     * 本方法不输出其明文。</p>
     */
    public Map<String, Object> getAuthUserInfoByCode(String accessToken, String code) {
        return getMap("OAuth2授权Code换取敏感信息授权票据", WecomApiConstants.AUTH_GET_USER_INFO,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken).queryParam("code", code));
    }

    /**
     * 使用成员OAuth2敏感信息授权票据获取成员详情。
     *
     * <p>对应企微{@code /auth/getuserdetail}。返回的手机号、邮箱等字段由调用方按业务要求持久化，
     * 禁止写入日志、异常消息或原始响应快照。</p>
     */
    public Map<String, Object> getUserDetailByTicket(String accessToken, String userTicket) {
        return postMap("使用敏感信息授权票据获取成员详情", WecomApiConstants.AUTH_GET_USER_DETAIL,
                UriComponentsBuilder.newInstance().queryParam("access_token", accessToken),
                Map.of("user_ticket", userTicket));
    }

    /**
     * 构建企微客户端内敏感信息网页授权地址。
     *
     * <p>该地址需要在企微客户端网页容器中打开。二维码不直接编码该地址，
     * 而是编码久火自己的公开入口，由公开入口在企微客户端内完成302跳转。
     * 回调地址域名必须已在自建应用“网页授权及JS-SDK”的可信域名中配置。</p>
     */
    public String buildPrivateInfoAuthorizeUrl(String corpId, Long agentId, String redirectUri, String state) {
        return UriComponentsBuilder.fromHttpUrl(WecomApiConstants.IN_APP_OAUTH_AUTHORIZE_BASE_URL)
                .queryParam("appid", corpId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", "snsapi_privateinfo")
                .queryParam("agentid", agentId)
                .queryParam("state", state)
                .fragment("wechat_redirect")
                .build(true)
                .toUriString();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> list(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof List<?>)) {
            return Collections.emptyList();
        }
        return ((List<?>) value).stream()
                .filter(Map.class::isInstance)
                .map(item -> (Map<String, Object>) item)
                .toList();
    }

    /**
     * 读取企微响应中的字符串数组，例如客户联系接口返回的follow_user、external_userid。
     *
     * <p>企微的部分列表字段不是对象数组，不能复用{@link #list(Map, String)}进行解析。</p>
     */
    public List<String> stringList(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof List<?>)) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            String stringValue = asString(item);
            if (stringValue != null && !stringValue.isBlank()) {
                result.add(stringValue);
            }
        }
        return result;
    }

    /**
     * 校验企微在HTTP 200中返回的业务错误码。
     * 企微多数业务失败不通过HTTP状态码表示，必须检查响应中的errcode。
     */
    private void ensureSuccess(String apiName, String apiPath, String safeUrl, Map<String, Object> response) {
        Object code = response.get("errcode");
        if (code != null && !"0".equals(String.valueOf(code))) {
            String errorCode = String.valueOf(code);
            String errorMessage = asString(response.get("errmsg"));
            throw new WecomApiBusinessException(apiName, apiPath, safeUrl, errorCode, errorMessage);
        }
    }

    public String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new ServiceException(WecomErrorCode.DATA_SERIALIZATION_FAILED, e);
        }
    }

    public String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    public Long asLong(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new ServiceException(WecomErrorCode.API_RESPONSE_INVALID, e);
        }
    }

    /**
     * 发起GET请求、解析JSON响应并统一校验企微业务错误码。
     * 发生网络、HTTP、JSON或业务异常时输出脱敏后的请求定位信息，便于排查但不泄露Token、Secret或OAuth Code。
     */
    private Map<String, Object> getMap(String apiName, String path, UriComponentsBuilder query,
                                       String... ignoredBusinessErrorCodes) {
        String url = UriComponentsBuilder.fromHttpUrl(WecomApiConstants.API_BASE_URL + path)
                .queryParams(query.build().getQueryParams()).build(true).toUriString();
        String safeUrl = redactUrl(url);
        long startTime = System.currentTimeMillis();
        log.info("企业微信API请求，apiName={}, apiPath={}, request={}", apiName, path, safeUrl);
        try {
            ResponseEntity<String> response = restTemplate.getForEntity(URI.create(url), String.class);
            String body = response.getBody();
            if (body == null || body.isBlank()) {
                log.error("企业微信API响应为空，apiName={}, apiPath={}, request={}, httpStatus={}",
                        apiName, path, safeUrl, response.getStatusCodeValue());
                throw new ServiceException(WecomErrorCode.API_RESPONSE_INVALID);
            }
            Map<String, Object> result = objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {
            });
            String errorCode = asString(result.get("errcode"));
            if (isIgnoredBusinessError(errorCode, ignoredBusinessErrorCodes)) {
                log.info("企业微信API返回已忽略的业务错误，按调用方规则继续处理，apiName={}, apiPath={}, request={}, errcode={}, errmsg={}, elapsedMs={}",
                        apiName, path, safeUrl, errorCode, asString(result.get("errmsg")),
                        System.currentTimeMillis() - startTime);
                return result;
            }
            ensureSuccess(apiName, path, safeUrl, result);
            log.info("企业微信API响应成功，apiName={}, apiPath={}, request={}, httpStatus={}, elapsedMs={}, responseKeys={}",
                    apiName, path, safeUrl, response.getStatusCodeValue(),
                    System.currentTimeMillis() - startTime, result.keySet());
            return result;
        } catch (WecomApiBusinessException e) {
            log.error("企业微信API调用失败，apiName={}, apiPath={}, request={}, errcode={}, errmsg={}, elapsedMs={}",
                    e.getApiName(), e.getApiPath(), e.getSafeUrl(), e.getErrorCode(), e.getErrorMessage(),
                    System.currentTimeMillis() - startTime, e);
            throw e;
        } catch (ServiceException e) {
            log.error("企业微信API响应处理失败，apiName={}, apiPath={}, request={}, resultCode={}, message={}, elapsedMs={}",
                    apiName, path, safeUrl, e.getResultCode().getCode(), e.getResultCode().getMessage(),
                    System.currentTimeMillis() - startTime, e);
            throw e;
        } catch (RestClientResponseException e) {
            log.error("企业微信API HTTP异常，apiName={}, apiPath={}, request={}, httpStatus={}, elapsedMs={}",
                    apiName, path, safeUrl, e.getRawStatusCode(),
                    System.currentTimeMillis() - startTime, e);
            throw new ServiceException(WecomErrorCode.API_CALL_FAILED, e);
        } catch (Exception e) {
            log.error("企业微信API调用或解析异常，apiName={}, apiPath={}, request={}, exceptionType={}, message={}, elapsedMs={}",
                    apiName, path, safeUrl, e.getClass().getSimpleName(), e.getMessage(),
                    System.currentTimeMillis() - startTime, e);
            throw new ServiceException(WecomErrorCode.API_CALL_FAILED, e);
        }
    }

    /**
     * 发起POST请求并统一处理企微业务错误码。请求体仅记录字段名，避免授权票据泄露。
     */
    private Map<String, Object> postMap(String apiName, String path, UriComponentsBuilder query,
                                        Map<String, Object> requestBody) {
        String url = UriComponentsBuilder.fromHttpUrl(WecomApiConstants.API_BASE_URL + path)
                .queryParams(query.build().getQueryParams()).build(true).toUriString();
        String safeUrl = redactUrl(url);
        long startTime = System.currentTimeMillis();
        log.info("企业微信API请求，apiName={}, apiPath={}, request={}, requestBodyKeys={}",
                apiName, path, safeUrl, requestBody.keySet());
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(URI.create(url), requestBody, String.class);
            String body = response.getBody();
            if (body == null || body.isBlank()) {
                log.error("企业微信API响应为空，apiName={}, apiPath={}, request={}, httpStatus={}", apiName, path, safeUrl, response.getStatusCodeValue());
                throw new ServiceException(WecomErrorCode.API_RESPONSE_INVALID);
            }
            Map<String, Object> result = objectMapper.readValue(body, new TypeReference<Map<String, Object>>() {
            });
            ensureSuccess(apiName, path, safeUrl, result);
            log.info("企业微信API响应成功，apiName={}, apiPath={}, request={}, httpStatus={}, elapsedMs={}, responseKeys={}",
                    apiName, path, safeUrl, response.getStatusCodeValue(),
                    System.currentTimeMillis() - startTime, result.keySet());
            return result;
        } catch (WecomApiBusinessException e) {
            log.error("企业微信API调用失败，apiName={}, apiPath={}, request={}, errcode={}, errmsg={}, elapsedMs={}",
                    e.getApiName(), e.getApiPath(), e.getSafeUrl(), e.getErrorCode(), e.getErrorMessage(),
                    System.currentTimeMillis() - startTime, e);
            throw e;
        } catch (ServiceException e) {
            log.error("企业微信API响应处理失败，apiName={}, apiPath={}, request={}, resultCode={}, message={}, elapsedMs={}",
                    apiName, path, safeUrl, e.getResultCode().getCode(), e.getResultCode().getMessage(),
                    System.currentTimeMillis() - startTime, e);
            throw e;
        } catch (RestClientResponseException e) {
            log.error("企业微信API HTTP异常，apiName={}, apiPath={}, request={}, httpStatus={}, elapsedMs={}",
                    apiName, path, safeUrl, e.getRawStatusCode(),
                    System.currentTimeMillis() - startTime, e);
            throw new ServiceException(WecomErrorCode.API_CALL_FAILED, e);
        } catch (Exception e) {
            log.error("企业微信API调用或解析异常，apiName={}, apiPath={}, request={}, exceptionType={}, message={}, elapsedMs={}",
                    apiName, path, safeUrl, e.getClass().getSimpleName(), e.getMessage(),
                    System.currentTimeMillis() - startTime, e);
            throw new ServiceException(WecomErrorCode.API_CALL_FAILED, e);
        }
    }

    /**
     * 将查询参数中的敏感认证信息替换后再输出日志。
     */
    private String redactUrl(String url) {
        return url.replaceAll("(?i)(access_token|corpsecret|code)=([^&]*)", "$1=***");
//                .replaceAll("(?i)(corpid|userid|external_userid)=([^&]*)", "$1=***")
    }

    /**
     * 判断企微业务错误码是否由当前调用方声明为可忽略的正常业务结果。
     */
    private boolean isIgnoredBusinessError(String errorCode, String... ignoredBusinessErrorCodes) {
        if (errorCode == null || ignoredBusinessErrorCodes == null) {
            return false;
        }
        for (String ignoredErrorCode : ignoredBusinessErrorCodes) {
            if (errorCode.equals(ignoredErrorCode)) {
                return true;
            }
        }
        return false;
    }

    /**
     * HTTP错误响应只记录企微标准错误码和错误信息。
     * 企微异常响应若包含非标准字段，不输出原文，以免意外写入客户或成员个人信息。
     */
    private String redactResponse(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }
        try {
            Map<String, Object> body = objectMapper.readValue(responseBody, new TypeReference<Map<String, Object>>() {
            });
            return "errcode=" + asString(body.get("errcode")) + ", errmsg=" + asString(body.get("errmsg"));
        } catch (Exception ignored) {
            return "non-json response, length=" + responseBody.length();
        }
    }

    /**
     * 脱敏企业、成员、客户等业务标识后再输出日志，保留首尾字符用于关联排查。
     */
    private String maskIdentifier(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (value.length() <= 4) {
            return "***";
        }
        return value.substring(0, 2) + "***" + value.substring(value.length() - 2);
    }

}
