package com.huake.erp.edm.marketing.exhibition.ocr;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.ai.JhAiCaller;
import com.huake.erp.common.ai.JhAiClient;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRawResult;
import com.huake.erp.edm.marketing.exhibition.ocr.model.BusinessCardOcrRequest;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 名片识别经 jh-ai（场景 marketing.card.ocr，用该场景的 API Key 按 OpenAI 格式调用：识别要求 + 名片图片）。
 *
 * <p>模型、密钥、计费都在 AI 平台；不再有直连通义、豆包的客户端和平台模型配置表。</p>
 *
 * @author ai
 * @since 2026-11-16
 */
@Component
public class JhAiBusinessCardOcrClient {

    /**
     * 写进识别结果的来源标识
     */
    public static final String PROVIDER = "JH_AI";

    /**
     * 场景名称（jh.ai.keys 里的键）
     */
    private static final String SCENE = "marketing-card-ocr";

    @Resource
    private JhAiClient jhAiClient;

    /**
     * 识别一张名片
     *
     * @param request 名片图片（公网可访问地址）
     * @param callerUser 当前用户
     * @return 统一识别结果
     * @throws com.huake.erp.common.ai.JhAiException jh-ai 失败（积分不足、场景未开通等）
     */
    public BusinessCardOcrRawResult recognize(BusinessCardOcrRequest request, SecurityUserInfo callerUser) {
        SecurityUserInfo user = SecurityUtil.authenticatedOrgUser();
        if (user == null || callerUser == null || !Boolean.FALSE.equals(callerUser.getIsTenantAdmin())
                || !user.getUserId().equals(callerUser.getUserId()) || !user.getOrgId().equals(callerUser.getOrgId())
                || !user.getTenantId().equals(callerUser.getTenantId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_NOT_EXIST_OR_NO_PERMISSION);
        }
        JSONArray content = JSONArray.of(
                JSONObject.of("type", "text", "text", BusinessCardOcrJsonUtils.buildPrompt()),
                JSONObject.of("type", "image_url", "image_url", JSONObject.of("url", request.getImageUrl())));
        JSONObject body = new JSONObject();
        body.put("model", SCENE);
        body.put("messages", JSONArray.of(JSONObject.of("role", "user", "content", content)));
        body.put("response_format", JSONObject.of("type", "json_object"));
        JhAiCaller caller = JhAiCaller.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName(),
                request.getRequestId());
        JSONObject completion = jhAiClient.chat(SCENE, caller, body);
        String json;
        try {
            json = BusinessCardOcrJsonUtils.toStructuredJson(JhAiClient.content(completion), PROVIDER,
                    completion.getString("model"));
        } catch (RuntimeException e) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_CARD_OCR_SERVICE_ERROR);
        }
        return AiBusinessCardOcrResultConverter.convert(json, PROVIDER);
    }
}
