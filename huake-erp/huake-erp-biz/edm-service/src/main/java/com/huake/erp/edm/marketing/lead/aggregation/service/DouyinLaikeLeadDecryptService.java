package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.edm.client.douyin.DouyinLaikeClueQueryResult;
import com.huake.erp.edm.client.douyin.DouyinLaikeLeadClient;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationReceiveFailReasonEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 抖音来客线索解密服务
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Slf4j
@Service
public class DouyinLaikeLeadDecryptService {

    public static final String TOKEN_INVALID_PREFIX = "TOKEN_INVALID:";
    public static final String RETRYABLE_PREFIX = "RETRYABLE:";
    public static final String DECRYPT_FAILED_PREFIX = "DECRYPT_FAILED:";

    private static final String ENCRYPT_PREFIX = "Enc.";
    private static final String AES_ALGORITHM = "AES";
    private static final String AES_TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int SECRET_LENGTH = 32;
    private static final int IV_OFFSET = 16;
    private static final int DECRYPT_BATCH_LIMIT = 50;
    private static final char SECRET_PADDING_CHAR = '#';

    @Resource
    private DouyinLaikeLeadClient douyinLaikeLeadClient;

    public Map<String, JSONObject> decryptLeads(MarketingLeadAggregationSource source,
                                                List<JSONObject> originalPayloads,
                                                String clientSecret,
                                                String accessToken) {
        Map<String, JSONObject> decryptedPayloadMap = new HashMap<>();
        if (originalPayloads == null || originalPayloads.isEmpty()) {
            return decryptedPayloadMap;
        }
        List<String> onlineCipherTexts = new ArrayList<>();
        Map<String, String> localPlainTextMap = new HashMap<>();
        for (JSONObject originalPayload : originalPayloads) {
            JSONObject decryptedPayload = new JSONObject();
            decryptedPayloadMap.put(buildPayloadKey(originalPayload), decryptedPayload);
            collectTelephoneField(originalPayload, decryptedPayload, clientSecret, localPlainTextMap, onlineCipherTexts);
            collectDecryptField(decryptedPayload, "weixin",
                    originalPayload.getStr("weixin"), clientSecret, localPlainTextMap, onlineCipherTexts);
        }
        if (onlineCipherTexts.isEmpty()) {
            return decryptedPayloadMap;
        }
        Map<String, String> onlinePlainTextMap = decryptOnline(source, accessToken, onlineCipherTexts);
        for (JSONObject originalPayload : originalPayloads) {
            JSONObject decryptedPayload = decryptedPayloadMap.get(buildPayloadKey(originalPayload));
            fillOnlineDecryptField(decryptedPayload, "telephone",
                    resolveTelephoneOnlineCipherText(originalPayload), onlinePlainTextMap);
            fillOnlineDecryptField(decryptedPayload, "weixin", originalPayload.getStr("weixin"), onlinePlainTextMap);
        }
        return decryptedPayloadMap;
    }

    private void collectTelephoneField(JSONObject originalPayload,
                                       JSONObject decryptedPayload,
                                       String clientSecret,
                                       Map<String, String> localPlainTextMap,
                                       List<String> onlineCipherTexts) {
        // 手机号优先使用 telephone 走本地解密，失败后再回退到在线解密字段。
        if (tryFillLocalDecryptField(decryptedPayload, "telephone", resolveTelephoneLocalCipherText(originalPayload),
                clientSecret, localPlainTextMap)) {
            return;
        }
        collectOnlineDecryptField(decryptedPayload, "telephone",
                resolveTelephoneOnlineCipherText(originalPayload), localPlainTextMap, onlineCipherTexts);
    }

    private String resolveTelephoneLocalCipherText(JSONObject originalPayload) {
        if (originalPayload == null) {
            return null;
        }
        return originalPayload.getStr("telephone");
    }

    private String resolveTelephoneOnlineCipherText(JSONObject originalPayload) {
        if (originalPayload == null) {
            return null;
        }
        return firstNonBlank(originalPayload.getStr("enc_telephone"), originalPayload.getStr("telephone"));
    }

    private void collectDecryptField(JSONObject decryptedPayload,
                                     String fieldCode,
                                     String encryptedValue,
                                     String clientSecret,
                                     Map<String, String> localPlainTextMap,
                                     List<String> onlineCipherTexts) {
        if (tryFillLocalDecryptField(decryptedPayload, fieldCode, encryptedValue, clientSecret, localPlainTextMap)) {
            return;
        }
        collectOnlineDecryptField(decryptedPayload, fieldCode, encryptedValue, localPlainTextMap, onlineCipherTexts);
    }

    private boolean tryFillLocalDecryptField(JSONObject decryptedPayload,
                                             String fieldCode,
                                             String encryptedValue,
                                             String clientSecret,
                                             Map<String, String> localPlainTextMap) {
        if (StrUtil.isBlank(encryptedValue)) {
            return false;
        }
        String trimValue = StrUtil.trim(encryptedValue);
        String localPlainText = localPlainTextMap.get(trimValue);
        if (StrUtil.isNotBlank(localPlainText)) {
            decryptedPayload.set(fieldCode, localPlainText);
            return true;
        }
        // 抖音官方口径：Enc. 前缀走在线解密，无前缀才尝试旧版本地解密。
        if (StrUtil.startWith(trimValue, ENCRYPT_PREFIX)) {
            return false;
        }
        localPlainText = decryptLocal(trimValue, clientSecret);
        if (StrUtil.isBlank(localPlainText)) {
            return false;
        }
        localPlainTextMap.put(trimValue, localPlainText);
        decryptedPayload.set(fieldCode, localPlainText);
        return true;
    }

    private void collectOnlineDecryptField(JSONObject decryptedPayload,
                                           String fieldCode,
                                           String encryptedValue,
                                           Map<String, String> localPlainTextMap,
                                           List<String> onlineCipherTexts) {
        if (StrUtil.isBlank(encryptedValue)) {
            return;
        }
        if (StrUtil.isNotBlank(decryptedPayload.getStr(fieldCode))) {
            return;
        }
        String trimValue = StrUtil.trim(encryptedValue);
        String localPlainText = localPlainTextMap.get(trimValue);
        if (StrUtil.isNotBlank(localPlainText)) {
            decryptedPayload.set(fieldCode, localPlainText);
            return;
        }
        onlineCipherTexts.add(trimValue);
    }

    private Map<String, String> decryptOnline(MarketingLeadAggregationSource source,
                                              String accessToken,
                                              List<String> onlineCipherTexts) {
        Map<String, String> decryptResultMap = new HashMap<>();
        List<String> normalizedCipherTexts = onlineCipherTexts.stream()
                .filter(StrUtil::isNotBlank)
                .map(StrUtil::trim)
                .distinct()
                .toList();
        for (int fromIndex = 0; fromIndex < normalizedCipherTexts.size(); fromIndex += DECRYPT_BATCH_LIMIT) {
            int toIndex = Math.min(fromIndex + DECRYPT_BATCH_LIMIT, normalizedCipherTexts.size());
            List<String> batchCipherTexts = normalizedCipherTexts.subList(fromIndex, toIndex);
            DouyinLaikeClueQueryResult result = douyinLaikeLeadClient.decryptCipherTexts(source, accessToken, batchCipherTexts);
            if (!Boolean.TRUE.equals(result.getSuccess())) {
                String errorMessage = firstNonBlank(result.getErrorMessage(),
                        MarketingLeadAggregationReceiveFailReasonEnum.DECRYPT_ERROR.getDesc());
                if (Boolean.TRUE.equals(result.getTokenInvalid())) {
                    throw new IllegalStateException(TOKEN_INVALID_PREFIX + errorMessage);
                }
                if (Boolean.TRUE.equals(result.getRetryable())) {
                    throw new IllegalStateException(RETRYABLE_PREFIX + errorMessage);
                }
                throw new IllegalStateException(DECRYPT_FAILED_PREFIX + errorMessage);
            }
            decryptResultMap.putAll(result.getDecryptResultMap());
        }
        return decryptResultMap;
    }

    private void fillOnlineDecryptField(JSONObject decryptedPayload,
                                        String fieldCode,
                                        String encryptedValue,
                                        Map<String, String> onlinePlainTextMap) {
        if (decryptedPayload == null || StrUtil.isBlank(encryptedValue)) {
            return;
        }
        if (StrUtil.isNotBlank(decryptedPayload.getStr(fieldCode))) {
            return;
        }
        String plainText = onlinePlainTextMap.get(StrUtil.trim(encryptedValue));
        if (StrUtil.isNotBlank(plainText)) {
            decryptedPayload.set(fieldCode, plainText);
        }
    }

    private String decryptLocal(String encryptedValue, String clientSecret) {
        if (StrUtil.isBlank(clientSecret)) {
            return null;
        }
        try {
            String secretKey = parseSecret(clientSecret);
            byte[] secretBytes = secretKey.getBytes(StandardCharsets.UTF_8);
            byte[] ivBytes = secretKey.substring(IV_OFFSET).getBytes(StandardCharsets.UTF_8);
            SecretKeySpec keySpec = new SecretKeySpec(secretBytes, AES_ALGORITHM);
            IvParameterSpec ivSpec = new IvParameterSpec(ivBytes);
            Cipher cipher = Cipher.getInstance(AES_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);
            byte[] encryptedBytes = Base64.getDecoder().decode(encryptedValue);
            return new String(cipher.doFinal(encryptedBytes), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return null;
        }
    }

    private String parseSecret(String clientSecret) {
        String trimSecret = StrUtil.trim(clientSecret);
        trimSecret = cutSecret(trimSecret);
        return fillSecret(trimSecret);
    }

    private String cutSecret(String secret) {
        if (secret.length() <= SECRET_LENGTH) {
            return secret;
        }
        int rightCount = (secret.length() - SECRET_LENGTH) / 2;
        int leftCount = secret.length() - SECRET_LENGTH - rightCount;
        return secret.substring(leftCount, SECRET_LENGTH + leftCount);
    }

    private String fillSecret(String secret) {
        if (secret.length() >= SECRET_LENGTH) {
            return secret;
        }
        int rightCount = (SECRET_LENGTH - secret.length()) / 2;
        int leftCount = SECRET_LENGTH - secret.length() - rightCount;
        return String.valueOf(SECRET_PADDING_CHAR).repeat(leftCount)
                + secret
                + String.valueOf(SECRET_PADDING_CHAR).repeat(rightCount);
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

    private String buildPayloadKey(JSONObject originalPayload) {
        if (originalPayload == null) {
            return JSONUtil.toJsonStr(new JSONObject());
        }
        String clueId = StrUtil.trim(originalPayload.getStr("clue_id"));
        if (StrUtil.isNotBlank(clueId)) {
            return clueId;
        }
        return JSONUtil.toJsonStr(originalPayload);
    }
}
