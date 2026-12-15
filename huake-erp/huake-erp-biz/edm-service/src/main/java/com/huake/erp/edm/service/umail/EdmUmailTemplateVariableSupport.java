package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import com.huake.erp.model.edm.entity.umail.EdmUmailTemplateVariableConfig;
import com.huake.erp.model.edm.enums.umail.EdmUmailTemplateVariableEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignVariableReq;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * UMail模板变量支撑工具
 *
 * @author 杨海生
 * @since 2026-04-13
 */
public final class EdmUmailTemplateVariableSupport {

    private static final int SUBJECT_TYPE = 0;
    private static final int CONTENT_TYPE = 1;

    private EdmUmailTemplateVariableSupport() {
    }

    /**
     * 统一规范化模板变量名称，兼容前端提交时自带#的场景
     */
    public static String normalizeVariableName(String variableName) {
        String normalizedName = StrUtil.trim(variableName);
        if (StrUtil.isBlank(normalizedName)) {
            return StrUtil.EMPTY;
        }
        while (normalizedName.startsWith("#")) {
            normalizedName = StrUtil.removePrefix(normalizedName, "#");
        }
        while (normalizedName.endsWith("#")) {
            normalizedName = StrUtil.removeSuffix(normalizedName, "#");
        }
        return StrUtil.trim(normalizedName);
    }

    /**
     * 合并普通模板变量配置，并自动补齐正文/主题中识别出的英文变量
     */
    public static List<EdmUmailTemplateVariableConfig> buildTemplateVariableConfigs(String subject,
                                                                                    String content,
                                                                                    List<EdmUmailTemplateVariableConfig> variables,
                                                                                    Long templateId,
                                                                                    Long tenantId) {
        LinkedHashMap<String, EdmUmailTemplateVariableConfig> variableMap = new LinkedHashMap<>();
        appendTemplateVariables(variableMap, variables, templateId, tenantId);
        appendDetectedTemplateVariables(variableMap, subject, SUBJECT_TYPE, templateId, tenantId);
        appendDetectedTemplateVariables(variableMap, content, CONTENT_TYPE, templateId, tenantId);
        return new ArrayList<>(variableMap.values());
    }

    /**
     * 发送前补齐活动模板变量配置，兼容历史数据未回填变量的场景
     */
    public static List<EdmUmailCampaignVariableConfig> supplementCampaignVariableConfigs(String subject,
                                                                                         String content,
                                                                                         List<EdmUmailCampaignVariableConfig> variables) {
        return buildCampaignVariableConfigs(subject, content, convertCampaignVariables(variables), null, null);
    }

    /**
     * 发送前补齐普通模板变量配置，兼容历史数据未回填变量的场景
     */
    public static List<EdmUmailTemplateVariableConfig> supplementTemplateVariableConfigs(String subject,
                                                                                         String content,
                                                                                         List<EdmUmailTemplateVariableConfig> variables) {
        return buildTemplateVariableConfigs(subject, content, variables, null, null);
    }

    /**
     * 合并活动模板变量配置，并自动补齐正文/主题中识别出的英文变量
     */
    public static List<EdmUmailCampaignVariableConfig> buildCampaignVariableConfigs(String subject,
                                                                                    String content,
                                                                                    List<EdmUmailCampaignVariableReq> variables,
                                                                                    Long templateId,
                                                                                    Long tenantId) {
        LinkedHashMap<String, EdmUmailCampaignVariableConfig> variableMap = new LinkedHashMap<>();
        appendCampaignVariables(variableMap, variables, templateId, tenantId);
        appendDetectedCampaignVariables(variableMap, subject, SUBJECT_TYPE, templateId, tenantId);
        appendDetectedCampaignVariables(variableMap, content, CONTENT_TYPE, templateId, tenantId);
        return new ArrayList<>(variableMap.values());
    }

    private static void appendTemplateVariables(LinkedHashMap<String, EdmUmailTemplateVariableConfig> variableMap,
                                                List<EdmUmailTemplateVariableConfig> variables,
                                                Long templateId,
                                                Long tenantId) {
        if (CollUtil.isEmpty(variables)) {
            return;
        }
        for (EdmUmailTemplateVariableConfig variable : variables) {
            if (variable == null || !isValidType(variable.getType())) {
                continue;
            }
            String code = StrUtil.trim(variable.getCode());
            if (StrUtil.isBlank(code)) {
                continue;
            }
            EdmUmailTemplateVariableConfig config = new EdmUmailTemplateVariableConfig();
            config.setId(variable.getId());
            config.setTemplateId(resolveLong(templateId, variable.getTemplateId()));
            config.setTenantId(resolveLong(tenantId, variable.getTenantId()));
            config.setCode(code);
            config.setType(variable.getType());
            config.setName(resolveVariableName(variable.getName(), code));
            variableMap.putIfAbsent(buildVariableKey(code, variable.getType()), config);
        }
    }

    private static void appendCampaignVariables(LinkedHashMap<String, EdmUmailCampaignVariableConfig> variableMap,
                                                List<EdmUmailCampaignVariableReq> variables,
                                                Long templateId,
                                                Long tenantId) {
        if (CollUtil.isEmpty(variables)) {
            return;
        }
        for (EdmUmailCampaignVariableReq variable : variables) {
            if (variable == null || !isValidType(variable.getType())) {
                continue;
            }
            String code = StrUtil.trim(variable.getCode());
            if (StrUtil.isBlank(code)) {
                continue;
            }
            EdmUmailCampaignVariableConfig config = new EdmUmailCampaignVariableConfig();
            config.setTemplateId(templateId);
            config.setTenantId(tenantId);
            config.setCode(code);
            config.setType(variable.getType());
            config.setName(resolveVariableName(variable.getName(), code));
            variableMap.putIfAbsent(buildVariableKey(code, variable.getType()), config);
        }
    }

    private static void appendDetectedTemplateVariables(LinkedHashMap<String, EdmUmailTemplateVariableConfig> variableMap,
                                                        String text,
                                                        Integer type,
                                                        Long templateId,
                                                        Long tenantId) {
        if (!isValidType(type)) {
            return;
        }
        for (EdmUmailTemplateVariableEnum templateVariableEnum : EdmUmailTemplateVariableEnum.collectMatchedVariables(text)) {
            String variableKey = buildVariableKey(templateVariableEnum.getCode(), type);
            if (variableMap.containsKey(variableKey)) {
                continue;
            }
            EdmUmailTemplateVariableConfig config = new EdmUmailTemplateVariableConfig();
            config.setTemplateId(templateId);
            config.setTenantId(tenantId);
            config.setName(templateVariableEnum.getName());
            config.setCode(templateVariableEnum.getCode());
            config.setType(type);
            variableMap.put(variableKey, config);
        }
    }

    private static void appendDetectedCampaignVariables(LinkedHashMap<String, EdmUmailCampaignVariableConfig> variableMap,
                                                        String text,
                                                        Integer type,
                                                        Long templateId,
                                                        Long tenantId) {
        if (!isValidType(type)) {
            return;
        }
        for (EdmUmailTemplateVariableEnum templateVariableEnum : EdmUmailTemplateVariableEnum.collectMatchedVariables(text)) {
            String variableKey = buildVariableKey(templateVariableEnum.getCode(), type);
            if (variableMap.containsKey(variableKey)) {
                continue;
            }
            EdmUmailCampaignVariableConfig config = new EdmUmailCampaignVariableConfig();
            config.setTemplateId(templateId);
            config.setTenantId(tenantId);
            config.setName(templateVariableEnum.getName());
            config.setCode(templateVariableEnum.getCode());
            config.setType(type);
            variableMap.put(variableKey, config);
        }
    }

    private static List<EdmUmailCampaignVariableReq> convertCampaignVariables(List<EdmUmailCampaignVariableConfig> variables) {
        if (CollUtil.isEmpty(variables)) {
            return new ArrayList<>();
        }
        List<EdmUmailCampaignVariableReq> reqList = new ArrayList<>(variables.size());
        for (EdmUmailCampaignVariableConfig variable : variables) {
            if (variable == null) {
                continue;
            }
            EdmUmailCampaignVariableReq req = new EdmUmailCampaignVariableReq();
            req.setName(variable.getName());
            req.setCode(variable.getCode());
            req.setType(variable.getType());
            reqList.add(req);
        }
        return reqList;
    }

    private static String resolveVariableName(String variableName, String code) {
        String normalizedName = normalizeVariableName(variableName);
        if (StrUtil.isNotBlank(normalizedName)) {
            return normalizedName;
        }
        EdmUmailTemplateVariableEnum templateVariableEnum = EdmUmailTemplateVariableEnum.getByCode(code);
        return templateVariableEnum == null ? normalizedName : templateVariableEnum.getName();
    }

    private static String buildVariableKey(String code, Integer type) {
        return StrUtil.trim(code).toLowerCase(Locale.ROOT) + "_" + type;
    }

    private static boolean isValidType(Integer type) {
        return Objects.equals(SUBJECT_TYPE, type) || Objects.equals(CONTENT_TYPE, type);
    }

    private static Long resolveLong(Long preferredValue, Long fallbackValue) {
        return preferredValue != null ? preferredValue : fallbackValue;
    }
}
