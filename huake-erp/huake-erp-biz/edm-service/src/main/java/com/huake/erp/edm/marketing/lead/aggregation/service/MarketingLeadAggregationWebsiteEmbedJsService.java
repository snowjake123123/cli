package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationFieldConfigMapper;
import com.huake.erp.edm.marketing.lead.aggregation.dao.MarketingLeadAggregationSourceMapper;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationFieldConfig;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationSourcePlatformEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 线索聚合官网嵌入JS服务
 *
 * @author 杨海生
 * @since 2026-06-15
 */
@Slf4j
@Service
public class MarketingLeadAggregationWebsiteEmbedJsService {

    private static final int CACHE_SECONDS = 30 * 24 * 60 * 60;
    private static final String CACHE_KEY_PREFIX = "marketing:lead:aggregation:embed-js:";
    private static final String TEMPLATE_PATH = "js/widget.js";
    private static final String SUBMIT_API_PLACEHOLDER = "${SUBMIT_API}";
    private static final String WEBSITE_TOKEN_PLACEHOLDER = "${WEBSITE_TOKEN}";
    private static final String FIELDS_JSON_PLACEHOLDER = "${FIELDS_JSON}";

    private volatile String templateContent;
    private volatile String templateVersion;

    @Resource
    private MarketingLeadAggregationSourceMapper sourceMapper;

    @Resource
    private MarketingLeadAggregationFieldConfigMapper fieldConfigMapper;

    @PostConstruct
    public void initTemplateCache() {
        BaseResult<Void> templateResult = loadTemplateIfNecessary();
        if (!templateResult.isSuccess()) {
            log.error("初始化线索聚合官网JS模板失败");
        }
    }

    public BaseResult<String> renderBySourceId(Long sourceId, Long orgId) {
        MarketingLeadAggregationSource source = sourceMapper.selectOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getSourceId, sourceId)
                .eq(MarketingLeadAggregationSource::getOrgId, orgId));
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        if (!isWebsiteSource(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_EMBED_JS_ONLY_SUPPORT_WEBSITE);
        }
        return renderAndCache(source);
    }

    public BaseResult<String> renderByRuleCode(String ruleCode) {
        if (StrUtil.isBlank(ruleCode)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        MarketingLeadAggregationSource source = sourceMapper.selectOne(new LambdaQueryWrapper<MarketingLeadAggregationSource>()
                .eq(MarketingLeadAggregationSource::getRuleCode, ruleCode)
                .eq(MarketingLeadAggregationSource::getSourcePlatform, MarketingLeadAggregationSourcePlatformEnum.WEBSITE.getCode())
                .eq(MarketingLeadAggregationSource::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey()));
        if (Objects.isNull(source)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_SOURCE_NOT_EXIST);
        }
        return renderAndCache(source);
    }

    public void invalidCache(String ruleCode) {
        // 缓存key已携带来源和字段版本，配置变更后自然不会命中旧缓存。
    }

    private BaseResult<String> renderAndCache(MarketingLeadAggregationSource source) {
        BaseResult<Void> templateResult = loadTemplateIfNecessary();
        if (!templateResult.isSuccess()) {
            return BaseResult.ofFail(templateResult.errorCode());
        }
        List<MarketingLeadAggregationFieldConfig> fieldConfigs = listVisibleFieldConfigs(source);
        if (CollUtil.isEmpty(fieldConfigs)) {
            return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
        }
        String cacheKey = buildVersionedCacheKey(source, fieldConfigs);
        String cacheJs = getCache(cacheKey);
        if (StrUtil.isNotBlank(cacheJs)) {
            return BaseResult.ofSuccess(cacheJs);
        }

        BaseResult<String> renderResult = render(source, fieldConfigs, templateContent);
        if (!renderResult.isSuccess()) {
            return renderResult;
        }
        setCache(cacheKey, renderResult.getData());
        return renderResult;
    }

    private BaseResult<String> render(MarketingLeadAggregationSource source,
                                      List<MarketingLeadAggregationFieldConfig> fieldConfigs,
                                      String template) {
        String fieldsJson = JSONUtil.toJsonStr(buildFieldConfigJson(fieldConfigs));
        String jsContent = template
                .replace(SUBMIT_API_PLACEHOLDER, escapeJsSingleQuotedString(source.getWebhookUrl()))
                .replace(WEBSITE_TOKEN_PLACEHOLDER, escapeJsSingleQuotedString(source.getWebsiteToken()))
                .replace(FIELDS_JSON_PLACEHOLDER, escapeJsSingleQuotedString(fieldsJson));
        return BaseResult.ofSuccess(jsContent);
    }

    /**
     * 转义单引号 JS 字符串，避免模板替换后破坏脚本语法。
     */
    private String escapeJsSingleQuotedString(String value) {
        if (Objects.isNull(value)) {
            return "";
        }
        StringBuilder builder = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char currentChar = value.charAt(i);
            switch (currentChar) {
                case '\\':
                    builder.append("\\\\");
                    break;
                case '\'':
                    builder.append("\\'");
                    break;
                case '\r':
                    builder.append("\\r");
                    break;
                case '\n':
                    builder.append("\\n");
                    break;
                case '\t':
                    builder.append("\\t");
                    break;
                case '\u2028':
                    builder.append("\\u2028");
                    break;
                case '\u2029':
                    builder.append("\\u2029");
                    break;
                default:
                    builder.append(currentChar);
                    break;
            }
        }
        return builder.toString();
    }

    private String readTemplate() {
        ClassPathResource resource = new ClassPathResource(TEMPLATE_PATH);
        try (InputStream inputStream = resource.getInputStream()) {
            return StreamUtils.copyToString(inputStream, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            log.error("读取线索聚合官网JS模板失败", ex);
            return null;
        }
    }

    private BaseResult<Void> loadTemplateIfNecessary() {
        if (isTemplateLoaded()) {
            return BaseResult.ofSuccess();
        }
        synchronized (this) {
            if (isTemplateLoaded()) {
                return BaseResult.ofSuccess();
            }
            String template = readTemplate();
            if (StrUtil.isBlank(template)) {
                return BaseResult.ofFail(EdmErrorCode.LEAD_AGGREGATION_WEBSITE_FIELD_CONFIG_INVALID);
            }
            templateContent = template;
            templateVersion = SecureUtil.md5(template);
        }
        return BaseResult.ofSuccess();
    }

    private boolean isTemplateLoaded() {
        return StrUtil.isNotBlank(templateContent) && StrUtil.isNotBlank(templateVersion);
    }

    private List<Map<String, Object>> buildFieldConfigJson(List<MarketingLeadAggregationFieldConfig> fieldConfigs) {
        return fieldConfigs.stream()
                .map(this::buildFieldConfigItem)
                .toList();
    }

    private Map<String, Object> buildFieldConfigItem(MarketingLeadAggregationFieldConfig fieldConfig) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("fieldCode", fieldConfig.getFieldCode());
        item.put("fieldName", fieldConfig.getFieldName());
        item.put("type", fieldConfig.getFieldType());
        item.put("length", fieldConfig.getLength());
        item.put("required", Boolean.TRUE.equals(fieldConfig.getRequiredFlag()));
        return item;
    }

    private boolean isWebsiteSource(MarketingLeadAggregationSource source) {
        return Objects.equals(source.getSourcePlatform(), MarketingLeadAggregationSourcePlatformEnum.WEBSITE.getCode());
    }

    private List<MarketingLeadAggregationFieldConfig> listVisibleFieldConfigs(MarketingLeadAggregationSource source) {
        return fieldConfigMapper.selectList(new LambdaQueryWrapper<MarketingLeadAggregationFieldConfig>()
                .eq(MarketingLeadAggregationFieldConfig::getSourceId, source.getSourceId())
                .eq(MarketingLeadAggregationFieldConfig::getTenantId, source.getTenantId())
                .eq(MarketingLeadAggregationFieldConfig::getShowFlag, Boolean.TRUE)
                .orderByAsc(MarketingLeadAggregationFieldConfig::getFieldId));
    }

    private String buildVersionedCacheKey(MarketingLeadAggregationSource source,
                                          List<MarketingLeadAggregationFieldConfig> fieldConfigs) {
        return CACHE_KEY_PREFIX + source.getRuleCode()
                + ":" + templateVersion
                + ":" + SecureUtil.md5(buildSourceVersion(source))
                + ":" + SecureUtil.md5(buildFieldConfigVersion(fieldConfigs));
    }

    private String buildSourceVersion(MarketingLeadAggregationSource source) {
        return source.getSourceId()
                + "|" + source.getRuleCode()
                + "|" + source.getWebsiteToken()
                + "|" + source.getWebhookUrl()
                + "|" + source.getUpdateTime();
    }

    private String buildFieldConfigVersion(List<MarketingLeadAggregationFieldConfig> fieldConfigs) {
        return fieldConfigs.stream()
                .map(fieldConfig -> fieldConfig.getFieldId()
                        + "|" + fieldConfig.getFieldCode()
                        + "|" + fieldConfig.getFieldName()
                        + "|" + fieldConfig.getFieldType()
                        + "|" + fieldConfig.getLength()
                        + "|" + fieldConfig.getRequiredFlag()
                        + "|" + fieldConfig.getShowFlag())
                .reduce("", (left, right) -> left + ";" + right);
    }

    private String getCache(String cacheKey) {
        try {
            return RedisUtil.strGet(cacheKey);
        } catch (Exception ex) {
            log.warn("读取线索聚合官网JS缓存失败, cacheKey={}", cacheKey, ex);
            return null;
        }
    }

    private void setCache(String cacheKey, String jsContent) {
        try {
            RedisUtil.strSet(cacheKey, jsContent, CACHE_SECONDS);
        } catch (Exception ex) {
            log.warn("写入线索聚合官网JS缓存失败, cacheKey={}", cacheKey, ex);
        }
    }

    private void deleteCache(String cacheKey) {
        try {
            RedisUtil.delete(cacheKey);
        } catch (Exception ex) {
            log.warn("删除线索聚合官网JS缓存失败, cacheKey={}", cacheKey, ex);
        }
    }

}
