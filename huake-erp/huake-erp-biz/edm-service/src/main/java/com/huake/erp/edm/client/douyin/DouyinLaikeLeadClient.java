package com.huake.erp.edm.client.douyin;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 抖音来客线索客户端
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Slf4j
@Service
public class DouyinLaikeLeadClient {

    private static final String CLIENT_TOKEN_URL = "https://open.douyin.com/oauth/client_token/";
    private static final String CLUE_QUERY_URL = "https://open.douyin.com/goodlife/v1/open_api/crm/clue/query/";
    private static final String DECRYPT_BATCH_URL = "https://open.douyin.com/goodlife/v1/open/common_biz/crypto/decrypt/batch/";
    private static final String HEADER_ACCESS_TOKEN = "access-token";
    private static final String HEADER_CONTENT_TYPE = "content-type";
    private static final String CONTENT_TYPE_JSON = "application/json";
    private static final String GRANT_TYPE_CLIENT_CREDENTIAL = "client_credential";
    private static final long TOKEN_CACHE_SECONDS = 6600L;
    private static final int HTTP_TIMEOUT = 10000;

    public String getAccessToken(MarketingLeadAggregationSource source, String clientSecret) {
        String tokenCacheKey = buildTokenCacheKey(source);
        String cachedToken = RedisUtil.strGet(tokenCacheKey);
        if (StrUtil.isNotBlank(cachedToken)) {
            return cachedToken;
        }
        String accessToken = requestAccessToken(source, clientSecret);
        RedisUtil.strSet(tokenCacheKey, accessToken, TOKEN_CACHE_SECONDS);
        return accessToken;
    }

    public void evictAccessToken(MarketingLeadAggregationSource source) {
        RedisUtil.delete(buildTokenCacheKey(source));
    }

    public DouyinLaikeClueQueryResult queryClues(MarketingLeadAggregationSource source,
                                                 String accessToken,
                                                 Date startTime,
                                                 Date endTime,
                                                 int page,
                                                 int pageSize) {
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("account_id", source.getLaikeAccountId());
        params.put("start_time", DateUtil.format(startTime, DatePattern.NORM_DATETIME_PATTERN));
        params.put("end_time", DateUtil.format(endTime, DatePattern.NORM_DATETIME_PATTERN));
        params.put("page", page);
        params.put("page_size", pageSize);
        try (HttpResponse response = HttpRequest.get(CLUE_QUERY_URL)
                .header(HEADER_ACCESS_TOKEN, accessToken)
                .header(HEADER_CONTENT_TYPE, CONTENT_TYPE_JSON)
                .form(params)
                .timeout(HTTP_TIMEOUT)
                .execute()) {
            String body = response.body();
            if (response.getStatus() != 200) {
                return buildFailedResult(page, true, false, "抖音来客线索查询HTTP失败:" + response.getStatus(), null);
            }
            return parseClueQueryResult(body, page);
        } catch (Exception ex) {
            log.warn("抖音来客线索查询异常, sourceId={}, page={}", source.getSourceId(), page, ex);
            return buildFailedResult(page, true, false, "抖音来客线索查询异常", null);
        }
    }

    public DouyinLaikeClueQueryResult decryptCipherTexts(MarketingLeadAggregationSource source,
                                                         String accessToken,
                                                         List<String> cipherTexts) {
        DouyinLaikeClueQueryResult result = new DouyinLaikeClueQueryResult();
        result.setDecryptResultMap(new HashMap<>());
        if (CollUtil.isEmpty(cipherTexts)) {
            result.setSuccess(true);
            return result;
        }
        List<String> normalizedCipherTexts = cipherTexts.stream()
                .filter(StrUtil::isNotBlank)
                .map(StrUtil::trim)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(normalizedCipherTexts)) {
            result.setSuccess(true);
            return result;
        }
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("account_id", source.getLaikeAccountId());
        requestBody.put("cipher_texts", normalizedCipherTexts);
        try (HttpResponse response = HttpRequest.post(DECRYPT_BATCH_URL)
                .header(HEADER_ACCESS_TOKEN, accessToken)
                .header(HEADER_CONTENT_TYPE, CONTENT_TYPE_JSON)
                .body(JSONUtil.toJsonStr(requestBody))
                .timeout(HTTP_TIMEOUT)
                .execute()) {
            if (response.getStatus() != 200) {
                return buildFailedResult(1, true, false,
                        "抖音来客批量解密HTTP失败:" + response.getStatus(), null);
            }
            return parseDecryptResult(response.body());
        } catch (Exception ex) {
            log.warn("抖音来客批量解密异常, sourceId={}", source.getSourceId(), ex);
            return buildFailedResult(1, true, false, "抖音来客批量解密异常", null);
        }
    }

    private DouyinLaikeClueQueryResult parseDecryptResult(String body) {
        JSONObject root = parseObject(body);
        JSONObject data = root.getJSONObject("data");
        JSONObject extra = root.getJSONObject("extra");
        long dataErrorCode = resolveErrorCode(data);
        long extraErrorCode = resolveErrorCode(extra);
        String logId = Objects.isNull(extra) ? null : extra.getStr("logid");
        if (dataErrorCode != 0 || extraErrorCode != 0) {
            long errorCode = dataErrorCode != 0 ? dataErrorCode : extraErrorCode;
            String errorMessage = firstNonBlank(resolveDescription(data), resolveDescription(extra), "抖音来客批量解密失败");
            return buildFailedResult(1, isRetryableCode(errorCode), isTokenInvalidCode(errorCode), errorMessage, logId);
        }
        DouyinLaikeClueQueryResult result = new DouyinLaikeClueQueryResult();
        result.setSuccess(true);
        result.setLogId(logId);
        result.setDecryptResultMap(resolveDecryptResultMap(data));
        return result;
    }

    private Map<String, String> resolveDecryptResultMap(JSONObject data) {
        if (Objects.isNull(data)) {
            return new HashMap<>();
        }
        Map<String, String> result = new HashMap<>();
        JSONArray decryptResults = data.getJSONArray("results");
        if (CollUtil.isEmpty(decryptResults)) {
            return result;
        }
        for (Object item : decryptResults) {
            if (!(item instanceof JSONObject jsonObject)) {
                continue;
            }
            if (!Boolean.TRUE.equals(jsonObject.getBool("is_success"))) {
                continue;
            }
            String cipherText = jsonObject.getStr("cipher_text");
            String plainText = jsonObject.getStr("plain_text");
            if (StrUtil.isNotBlank(cipherText) && StrUtil.isNotBlank(plainText)) {
                result.put(StrUtil.trim(cipherText), StrUtil.trim(plainText));
            }
        }
        return result;
    }

    private String requestAccessToken(MarketingLeadAggregationSource source, String clientSecret) {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("client_key", source.getClientKey());
        requestBody.put("client_secret", clientSecret);
        requestBody.put("grant_type", GRANT_TYPE_CLIENT_CREDENTIAL);
        try (HttpResponse response = HttpRequest.post(CLIENT_TOKEN_URL)
                .header(HEADER_CONTENT_TYPE, CONTENT_TYPE_JSON)
                .body(JSONUtil.toJsonStr(requestBody))
                .timeout(HTTP_TIMEOUT)
                .execute()) {
            if (response.getStatus() != 200) {
                throw new IllegalStateException("抖音来客Token获取HTTP失败:" + response.getStatus());
            }
            JSONObject root = parseObject(response.body());
            JSONObject data = root.getJSONObject("data");
            long errorCode = resolveErrorCode(data);
            String accessToken = Objects.isNull(data) ? null : data.getStr("access_token");
            if (errorCode != 0 || StrUtil.isBlank(accessToken)) {
                String errorMessage = firstNonBlank(resolveDescription(data), resolveDescription(root), "抖音来客Token获取失败");
                throw new IllegalStateException(errorMessage);
            }
            return accessToken;
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("抖音来客Token获取异常", ex);
        }
    }

    private DouyinLaikeClueQueryResult parseClueQueryResult(String body, int page) {
        JSONObject root = parseObject(body);
        JSONObject data = root.getJSONObject("data");
        JSONObject extra = root.getJSONObject("extra");
        long dataErrorCode = resolveErrorCode(data);
        long extraErrorCode = resolveErrorCode(extra);
        String logId = Objects.isNull(extra) ? null : extra.getStr("logid");
        if (dataErrorCode != 0 || extraErrorCode != 0) {
            long errorCode = dataErrorCode != 0 ? dataErrorCode : extraErrorCode;
            String errorMessage = firstNonBlank(resolveDescription(data), resolveDescription(extra), "抖音来客线索查询失败");
            return buildFailedResult(page, isRetryableCode(errorCode), isTokenInvalidCode(errorCode), errorMessage, logId);
        }

        DouyinLaikeClueQueryResult result = new DouyinLaikeClueQueryResult();
        result.setSuccess(true);
        result.setLogId(logId);
        result.setPageNumber(page);
        JSONObject pageObject = Objects.isNull(data) ? null : data.getJSONObject("page");
        result.setPageTotal(Math.max(Convert.toInt(getValue(pageObject, "page_total"), 0), 0));
        result.setTotal(Math.max(Convert.toInt(getValue(pageObject, "total"), 0), 0));
        result.setClueData(resolveClueData(data));
        return result;
    }

    private List<JSONObject> resolveClueData(JSONObject data) {
        if (Objects.isNull(data)) {
            return new ArrayList<>();
        }
        JSONArray clueArray = data.getJSONArray("clue_data");
        if (CollUtil.isEmpty(clueArray)) {
            return new ArrayList<>();
        }
        List<JSONObject> result = new ArrayList<>();
        for (Object item : clueArray) {
            if (item instanceof JSONObject jsonObject) {
                result.add(jsonObject);
            } else if (Objects.nonNull(item)) {
                result.add(JSONUtil.parseObj(item));
            }
        }
        return result;
    }

    private DouyinLaikeClueQueryResult buildFailedResult(int page,
                                                         boolean retryable,
                                                         boolean tokenInvalid,
                                                         String errorMessage,
                                                         String logId) {
        DouyinLaikeClueQueryResult result = new DouyinLaikeClueQueryResult();
        result.setSuccess(false);
        result.setPageNumber(page);
        result.setRetryable(retryable);
        result.setTokenInvalid(tokenInvalid);
        result.setErrorMessage(errorMessage);
        result.setLogId(logId);
        return result;
    }

    private JSONObject parseObject(String body) {
        if (StrUtil.isBlank(body) || !JSONUtil.isTypeJSON(body)) {
            return new JSONObject();
        }
        return JSONUtil.parseObj(body);
    }

    private long resolveErrorCode(JSONObject object) {
        Object errorCode = getValue(object, "error_code");
        return Convert.toLong(errorCode, 0L);
    }

    private Object getValue(JSONObject object, String key) {
        return Objects.isNull(object) ? null : object.get(key);
    }

    private String resolveDescription(JSONObject object) {
        if (Objects.isNull(object)) {
            return null;
        }
        return firstNonBlank(object.getStr("sub_description"), object.getStr("description"), object.getStr("message"));
    }

    private boolean isTokenInvalidCode(long errorCode) {
        return errorCode == 2190002L || errorCode == 2190008L || errorCode == 28001003L;
    }

    private boolean isRetryableCode(long errorCode) {
        return errorCode == 2119002L || errorCode == 2119003L || errorCode == 45002002L
                || errorCode == 2100001L || errorCode == 2100004L || errorCode == 5000001L;
    }

    private String buildTokenCacheKey(MarketingLeadAggregationSource source) {
        return "marketing:lead:aggregation:douyin:token:" + source.getSourceId() + ":" + source.getClientKey();
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return StrUtil.trim(value);
            }
        }
        return null;
    }
}
