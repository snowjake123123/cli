package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileDownloadUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.edm.dao.umail.EdmUmailAccountMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignAccountMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignDomainMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignStatMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTaskMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignTemplateMapper;
import com.huake.erp.edm.dao.umail.EdmUmailCampaignVariableConfigMapper;
import com.huake.erp.edm.dao.umail.EdmUmailDomainMapper;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailAccount;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignAccount;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignDomain;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignGroupMember;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTask;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignTemplate;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaignVariableConfig;
import com.huake.erp.model.edm.entity.umail.EdmUmailDomain;
import com.huake.erp.model.edm.enums.umail.EdmUmailAccountScopeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskBillingStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailCampaignTaskLocalStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainScopeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendStatusEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendTimeTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailYesNoEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignSendSettingReq;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignTemplateReq;
import com.huake.erp.model.system.entity.TenantEmailMarketingQuotaLog;
import com.huake.erp.model.system.vo.TenantEmailMarketingQuotaOperateContext;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.TenantEmailMarketingQuotaLogService;
import com.huake.erp.system.service.TenantEmailMarketingQuotaService;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UMail营销活动发送支撑服务
 *
 * @author 杨海生
 * @since 2026-03-27
 */
@Slf4j
@Service
public class EdmUmailCampaignDispatchSupportService {

    private static final int TEMPLATE_OPTIMIZE_ACTIVE = 0;
    private static final int UMAIL_VARIABLE_BATCH_THRESHOLD = 500;

    @Resource
    private EdmUmailApiClientService edmUmailApiClientService;

    @Resource
    private EdmUmailCampaignTaskMapper campaignTaskMapper;

    @Resource
    private EdmUmailCampaignTemplateMapper campaignTemplateMapper;

    @Resource
    private EdmUmailCampaignVariableConfigMapper variableConfigMapper;

    @Resource
    private EdmUmailCampaignStatMapper campaignStatMapper;

    @Resource
    private EdmUmailCampaignAccountMapper campaignAccountMapper;

    @Resource
    private EdmUmailCampaignDomainMapper campaignDomainMapper;

    @Resource
    private EdmUmailDomainMapper edmUmailDomainMapper;

    @Resource
    private EdmUmailDomainService edmUmailDomainService;

    @Resource
    private EdmUmailAccountMapper edmUmailAccountMapper;

    @Resource
    private TenantEmailMarketingQuotaService tenantEmailMarketingQuotaService;

    @Resource
    private TenantEmailMarketingQuotaLogService tenantEmailMarketingQuotaLogService;

    @Resource
    private EdmUmailCampaignMapper campaignMapper;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private EdmUmailCampaignRecipientSupportService recipientSupportService;

    @Resource
    private EdmUmailCampaignTimeZoneService timeZoneService;

    /**
     * 校验并获取活动关联模板
     */
    public BaseResult<List<EdmUmailCampaignTemplate>> validateAndGetTemplates(EdmUmailCampaign campaign) {
        List<EdmUmailCampaignTemplate> templates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaign.getId())
                        .orderByAsc(EdmUmailCampaignTemplate::getId));
        if (CollUtil.isEmpty(templates)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_EMPTY);
        }

        boolean abEnabled = EdmUmailYesNoEnum.isYes(campaign.getAbEnabled());
        if (!abEnabled && templates.size() != 1) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_COUNT_INVALID);
        }
        if (abEnabled) {
            if (templates.size() < 2 || templates.size() > 3) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_COUNT_INVALID);
            }
            int ratioTotal = 0;
            for (EdmUmailCampaignTemplate template : templates) {
                Integer abSendRatio = template.getAbSendRatio();
                if (abSendRatio == null || abSendRatio <= 0) {
                    return BaseResult.ofFail(EdmUmailErrorCode.AB_TEST_RATIO_INVALID);
                }
                ratioTotal += abSendRatio;
            }
            if (ratioTotal != 100) {
                return BaseResult.ofFail(EdmUmailErrorCode.AB_TEST_RATIO_INVALID);
            }
        }
        return BaseResult.ofSuccess(templates);
    }

    /**
     * 基于活动配置构建 UMail 发件参数
     */
    public BaseResult<EdmUmailSendTaskParam> buildSendTaskParam(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        return buildSendTaskParam(
                campaign.getDomainType(),
                campaign.getDomainScope(),
                campaign.getAccountScope(),
                resolveSpecifiedDomainIds(campaign),
                resolveSpecifiedAccountIds(campaign)
        );
    }

    /**
     * 基于发送设置请求构建 UMail 发件参数
     */
    public BaseResult<EdmUmailSendTaskParam> buildSendTaskParam(EdmUmailCampaignSendSettingReq req) {
        if (req == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        return buildSendTaskParam(
                req.getDomainType(),
                req.getDomainScope(),
                req.getAccountScope(),
                req.getDomainIds(),
                req.getAccountIds()
        );
    }

    /**
     * 本地分发阶段仅依赖本地域名状态构建发件参数，避免每轮都远程校验域名
     */
    public BaseResult<EdmUmailSendTaskParam> buildSendTaskParamForDispatch(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
        }
        return buildSendTaskParamForDispatch(
                campaign.getDomainType(),
                campaign.getDomainScope(),
                campaign.getAccountScope(),
                resolveSpecifiedDomainIds(campaign),
                resolveSpecifiedAccountIds(campaign)
        );
    }

    /**
     * 余额校验：收件人数 × 1点 > 剩余点数 → 拒绝发送
     */
    public BaseResult<Void> checkBalance(long totalRecipients) {
        Long qtyAvailable = tenantEmailMarketingQuotaService.getCurrentQuota(SecurityUtil.getUser());
        if (qtyAvailable == null || totalRecipients > qtyAvailable) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_BALANCE_INSUFFICIENT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验发送配置，定时发送校验发送时间与收件时区，延迟发送校验延迟分钟
     */
    public BaseResult<Void> validateSendConfig(EdmUmailCampaign campaign) {
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())) {
            // 定时发送时，发送时间和收件时区都必须配置完整
            if (campaign.getSendTime() == null || StrUtil.isBlank(campaign.getRecipientTimeZone())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SCHEDULED_CONFIG_INCOMPLETE);
            }
            if (!timeZoneService.isValidZoneId(campaign.getRecipientTimeZone())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_RECIPIENT_TIME_ZONE_INVALID);
            }
            Date actualSendTime = resolveTaskSendTime(campaign);
            if (actualSendTime == null || actualSendTime.before(new Date())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SEND_TIME_ERROR);
            }
        }
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            if (campaign.getDelayPeriod() == null || campaign.getDelayPeriod() <= 0) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DELAY_PERIOD_ERROR);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 将活动发送类型转换为 UMail 任务发送状态
     */
    public Integer resolveUmailTaskStatus(EdmUmailCampaign campaign) {
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())
                || Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            return 1;
        }
        return 2;
    }

    /**
     * 计算任务实际发送时间，延迟发送统一转换为定时发送时间
     */
    public Date resolveTaskSendTime(EdmUmailCampaign campaign) {
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.IMMEDIATE.getKey())) {
            // UMail 创建等待启动任务时必须带发送时间，立即发送场景兜底使用当前时间
            return new Date();
        }
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())) {
            return timeZoneService.convertRecipientZoneSendTime(campaign.getSendTime(), campaign.getRecipientTimeZone());
        }
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            if (campaign.getSendTime() != null
                    && !Objects.equals(campaign.getStatus(), EdmUmailCampaignStatusEnum.DRAFT.getKey())) {
                return campaign.getSendTime();
            }
            long delayMillis = campaign.getDelayPeriod().longValue() * 60 * 1000;
            return new Date(System.currentTimeMillis() + delayMillis);
        }
        return null;
    }

    /**
     * 统一校验域名并组装 send_domain/send_account 参数
     */
    private BaseResult<EdmUmailSendTaskParam> buildSendTaskParam(Integer domainType,
                                                                 Integer domainScope,
                                                                 Integer accountScope,
                                                                 List<Long> specifiedDomainIds,
                                                                 List<Long> specifiedAccountIds) {
        BaseResult<EdmUmailValidatedDomainResult> domainResult =
                resolveValidatedDomains(domainType, domainScope, specifiedDomainIds);
        if (!domainResult.isSuccess()) {
            return BaseResult.ofFail(domainResult.errorCode());
        }
        return buildSendTaskParam(domainType, accountScope, specifiedAccountIds, domainResult.getData());
    }

    /**
     * 本地分发阶段仅使用本地已验证状态，必要时再回退严格校验
     */
    private BaseResult<EdmUmailSendTaskParam> buildSendTaskParamForDispatch(Integer domainType,
                                                                            Integer domainScope,
                                                                            Integer accountScope,
                                                                            List<Long> specifiedDomainIds,
                                                                            List<Long> specifiedAccountIds) {
        BaseResult<List<EdmUmailDomain>> localDomainResult =
                resolveLocalDomains(domainType, domainScope, specifiedDomainIds);
        if (!localDomainResult.isSuccess()) {
            return BaseResult.ofFail(localDomainResult.errorCode());
        }
        EdmUmailDomainTypeEnum domainTypeEnum = EdmUmailDomainTypeEnum.getByKey(domainType);
        if (domainTypeEnum == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        List<EdmUmailDomain> localDomains = CollUtil.emptyIfNull(localDomainResult.getData());
        List<EdmUmailDomain> validDomains = filterAvailableLocalDomains(localDomains);
        if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
            if (CollUtil.isEmpty(validDomains)) {
                log.warn("系统域名本地无可用已验证记录，分发阶段使用UMail默认域名发送: domainIds={}", collectDomainIds(localDomains));
                return buildSendTaskParam(
                        domainType,
                        accountScope,
                        specifiedAccountIds,
                        EdmUmailValidatedDomainResult.useUmailDefaultDomain()
                );
            }
            return buildSendTaskParam(
                    domainType,
                    accountScope,
                    specifiedAccountIds,
                    EdmUmailValidatedDomainResult.validDomains(validDomains)
            );
        }
        if (CollUtil.isEmpty(validDomains)) {
            log.warn("自定义域名本地无已验证记录，分发阶段回退严格校验: domainIds={}", collectDomainIds(localDomains));
            return buildSendTaskParam(domainType, domainScope, accountScope, specifiedDomainIds, specifiedAccountIds);
        }
        return buildSendTaskParam(
                domainType,
                accountScope,
                specifiedAccountIds,
                EdmUmailValidatedDomainResult.validDomains(validDomains)
        );
    }

    /**
     * 基于已确认可用的域名结果组装 send_domain/send_account 参数
     */
    private BaseResult<EdmUmailSendTaskParam> buildSendTaskParam(Integer domainType,
                                                                 Integer accountScope,
                                                                 List<Long> specifiedAccountIds,
                                                                 EdmUmailValidatedDomainResult validatedDomainResult) {
        EdmUmailSendTaskParam sendTaskParam = new EdmUmailSendTaskParam();
        if (validatedDomainResult != null && Boolean.TRUE.equals(validatedDomainResult.getUseUmailDefaultDomain())) {
            sendTaskParam.setSendDomain("0");
            sendTaskParam.setSendAccount("all");
            return BaseResult.ofSuccess(sendTaskParam);
        }

        List<EdmUmailDomain> validDomains = validatedDomainResult == null
                ? Collections.emptyList()
                : CollUtil.emptyIfNull(validatedDomainResult.getValidDomains());
        String sendDomain = validDomains.stream()
                .map(EdmUmailDomain::getDomain)
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(","));
        if (StrUtil.isBlank(sendDomain)) {
            if (Objects.equals(domainType, EdmUmailDomainTypeEnum.SYSTEM.getKey())) {
                return BaseResult.ofFail(EdmUmailErrorCode.SYSTEM_DOMAIN_VERIFY_FAILED);
            }
            return BaseResult.ofFail(EdmUmailErrorCode.CUSTOM_DOMAIN_VERIFY_FAILED);
        }

        BaseResult<String> sendAccountResult = buildSendAccount(accountScope, specifiedAccountIds, validDomains);
        if (!sendAccountResult.isSuccess()) {
            return BaseResult.ofFail(sendAccountResult.errorCode());
        }

        sendTaskParam.setSendDomain(sendDomain);
        sendTaskParam.setSendAccount(sendAccountResult.getData());
        return BaseResult.ofSuccess(sendTaskParam);
    }

    /**
     * 解析并校验本地域名，再调用 UMail 执行最终校验
     */
    private BaseResult<EdmUmailValidatedDomainResult> resolveValidatedDomains(Integer domainType,
                                                                              Integer domainScope,
                                                                              List<Long> specifiedDomainIds) {
        BaseResult<List<EdmUmailDomain>> localDomainResult =
                resolveLocalDomains(domainType, domainScope, specifiedDomainIds);
        if (!localDomainResult.isSuccess()) {
            return BaseResult.ofFail(localDomainResult.errorCode());
        }
        EdmUmailDomainTypeEnum domainTypeEnum = EdmUmailDomainTypeEnum.getByKey(domainType);
        if (domainTypeEnum == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        List<EdmUmailDomain> localDomains = localDomainResult.getData();
        if (CollUtil.isEmpty(localDomains)) {
            if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
                return BaseResult.ofFail(EdmUmailErrorCode.SYSTEM_DOMAIN_NOT_CONFIGURED);
            }
            return BaseResult.ofFail(EdmUmailErrorCode.CUSTOM_DOMAIN_VERIFY_FAILED);
        }
        if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
            List<EdmUmailDomain> systemDomains = filterAvailableLocalDomains(localDomains);
            if (CollUtil.isEmpty(systemDomains)) {
                log.warn("系统域名本地状态不可用，使用UMail默认域名发送: domainIds={}", collectDomainIds(localDomains));
                return BaseResult.ofSuccess(EdmUmailValidatedDomainResult.useUmailDefaultDomain());
            }
            return validateDomains(domainTypeEnum, systemDomains);
        }
        return validateDomains(domainTypeEnum, localDomains);
    }

    /**
     * 调用UMail校验域名，并同步本地状态
     */
    private BaseResult<EdmUmailValidatedDomainResult> validateDomains(EdmUmailDomainTypeEnum domainTypeEnum,
                                                                      List<EdmUmailDomain> localDomains) {
        List<String> domainNames = localDomains.stream()
                .map(EdmUmailDomain::getDomain)
                .map(StrUtil::trim)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());
        if (domainNames.size() != localDomains.size()) {
            if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
                log.warn("系统域名存在空白域名，使用UMail默认域名发送: domainIds={}", collectDomainIds(localDomains));
                return BaseResult.ofSuccess(EdmUmailValidatedDomainResult.useUmailDefaultDomain());
            }
            log.warn("自定义域名存在空白域名，已拦截: domainIds={}", collectDomainIds(localDomains));
            return BaseResult.ofFail(EdmUmailErrorCode.CUSTOM_DOMAIN_VERIFY_FAILED);
        }
        if (CollUtil.isEmpty(domainNames)) {
            if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
                return BaseResult.ofSuccess(EdmUmailValidatedDomainResult.useUmailDefaultDomain());
            }
            return BaseResult.ofFail(EdmUmailErrorCode.CUSTOM_DOMAIN_VERIFY_FAILED);
        }

        List<JSONObject> checkResults = edmUmailApiClientService.checkDomains(domainNames);
        Map<String, JSONObject> resultMap = new LinkedHashMap<>();
        for (JSONObject checkResult : checkResults) {
            if (checkResult == null) {
                continue;
            }
            String domainKey = normalizeDomainKey(checkResult.getString("val"));
            if (StrUtil.isNotBlank(domainKey)) {
                resultMap.put(domainKey, checkResult);
            }
        }
        syncDomainStatus(localDomains, resultMap);

        List<EdmUmailDomain> validDomains = new ArrayList<>();
        for (EdmUmailDomain localDomain : localDomains) {
            String domain = localDomain == null ? null : StrUtil.trim(localDomain.getDomain());
            JSONObject checkResult = resultMap.get(normalizeDomainKey(domain));
            if (isDomainCheckPassed(checkResult)) {
                validDomains.add(localDomain);
                continue;
            }
            if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
                log.warn("系统域名校验未通过，已过滤: domain={}, status={}, info={}",
                        domain, getDomainCheckStatus(checkResult), getDomainCheckInfo(checkResult));
                continue;
            }
            log.warn("自定义域名校验未通过，已拦截: domain={}, status={}, info={}",
                    domain, getDomainCheckStatus(checkResult), getDomainCheckInfo(checkResult));
            return BaseResult.ofFail(EdmUmailErrorCode.CUSTOM_DOMAIN_VERIFY_FAILED);
        }

        if (CollUtil.isEmpty(validDomains)) {
            if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
                return BaseResult.ofSuccess(EdmUmailValidatedDomainResult.useUmailDefaultDomain());
            }
            return BaseResult.ofFail(EdmUmailErrorCode.CUSTOM_DOMAIN_VERIFY_FAILED);
        }
        return BaseResult.ofSuccess(EdmUmailValidatedDomainResult.validDomains(validDomains));
    }

    /**
     * 解析本地域名列表
     */
    private BaseResult<List<EdmUmailDomain>> resolveLocalDomains(Integer domainType,
                                                                 Integer domainScope,
                                                                 List<Long> specifiedDomainIds) {
        EdmUmailDomainTypeEnum domainTypeEnum = EdmUmailDomainTypeEnum.getByKey(domainType);
        EdmUmailDomainScopeEnum domainScopeEnum = EdmUmailDomainScopeEnum.getByKey(domainScope);
        if (domainTypeEnum == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
            List<EdmUmailDomain> systemDomains = edmUmailDomainMapper.selectSysDomains();
            return BaseResult.ofSuccess(systemDomains);
        }
        if (EdmUmailDomainScopeEnum.ALL.equals(domainScopeEnum)) {
            List<EdmUmailDomain> customDomains = edmUmailDomainMapper.selectList(
                    new LambdaQueryWrapper<EdmUmailDomain>()
                            .eq(EdmUmailDomain::getDomainType, EdmUmailDomainTypeEnum.CUSTOM.getKey())
                            .orderByAsc(EdmUmailDomain::getId));
            return BaseResult.ofSuccess(customDomains);
        }
        if (!EdmUmailDomainScopeEnum.SPECIFIED.equals(domainScopeEnum) || CollUtil.isEmpty(specifiedDomainIds)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }

        List<EdmUmailDomain> selectedDomains = edmUmailDomainMapper.selectByIds(specifiedDomainIds);
        if (selectedDomains.size() != specifiedDomainIds.size()) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_INVALID);
        }
        Map<Long, EdmUmailDomain> domainMap = selectedDomains.stream()
                .collect(Collectors.toMap(EdmUmailDomain::getId, domain -> domain));
        List<EdmUmailDomain> orderedDomains = new ArrayList<>();
        for (Long domainId : specifiedDomainIds) {
            EdmUmailDomain domain = domainMap.get(domainId);
            if (domain == null || !Objects.equals(domain.getDomainType(), EdmUmailDomainTypeEnum.CUSTOM.getKey())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_INVALID);
            }
            orderedDomains.add(domain);
        }
        return BaseResult.ofSuccess(orderedDomains);
    }

    /**
     * 构建 send_account 参数
     */
    private BaseResult<String> buildSendAccount(Integer accountScope,
                                                List<Long> specifiedAccountIds,
                                                List<EdmUmailDomain> validDomains) {
        EdmUmailAccountScopeEnum accountScopeEnum = EdmUmailAccountScopeEnum.getByKey(accountScope);
        if (EdmUmailAccountScopeEnum.ALL.equals(accountScopeEnum)) {
            return BaseResult.ofSuccess("all");
        }
        if (!EdmUmailAccountScopeEnum.SPECIFIED.equals(accountScopeEnum) || CollUtil.isEmpty(specifiedAccountIds)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCOUNT_CONFIG_INVALID);
        }

        List<EdmUmailAccount> selectedAccounts = edmUmailAccountMapper.selectByIds(specifiedAccountIds);
        if (selectedAccounts.size() != specifiedAccountIds.size()) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCOUNT_INVALID);
        }

        Set<Long> validDomainIds = validDomains.stream()
                .map(EdmUmailDomain::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, EdmUmailAccount> accountMap = selectedAccounts.stream()
                .collect(Collectors.toMap(EdmUmailAccount::getId, account -> account));
        List<String> sendAccounts = new ArrayList<>();
        for (Long accountId : specifiedAccountIds) {
            EdmUmailAccount account = accountMap.get(accountId);
            if (account == null) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCOUNT_INVALID);
            }
            if (!validDomainIds.contains(account.getDomainId())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SEND_ACCOUNT_ERROR);
            }
            String fullAccount = StrUtil.trim(account.getFullAccount());
            if (StrUtil.isBlank(fullAccount)) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SEND_ACCOUNT_ERROR);
            }
            sendAccounts.add(fullAccount);
        }
        return BaseResult.ofSuccess(String.join(",", sendAccounts));
    }

    /**
     * 仅允许使用本地已验证通过且域名非空的数据继续发送
     */
    private boolean isAvailableLocalDomain(EdmUmailDomain domain) {
        return domain != null
                && Objects.equals(domain.getStatus(), EdmUmailDomainStatusEnum.VERIFIED.getKey())
                && StrUtil.isNotBlank(StrUtil.trim(domain.getDomain()));
    }

    private List<EdmUmailDomain> filterAvailableLocalDomains(List<EdmUmailDomain> localDomains) {
        if (CollUtil.isEmpty(localDomains)) {
            return Collections.emptyList();
        }
        return localDomains.stream()
                .filter(this::isAvailableLocalDomain)
                .collect(Collectors.toList());
    }

    /**
     * 同步本次参与校验的域名状态
     */
    private void syncDomainStatus(List<EdmUmailDomain> localDomains, Map<String, JSONObject> resultMap) {
        if (CollUtil.isEmpty(localDomains)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long updateBy = simpleUser == null ? null : simpleUser.getUserId();
        Date updateTime = new Date();
        List<EdmUmailDomain> updateDomains = new ArrayList<>();
        for (EdmUmailDomain localDomain : localDomains) {
            if (localDomain == null || localDomain.getId() == null) {
                continue;
            }
            String domainKey = normalizeDomainKey(localDomain.getDomain());
            Integer status = convertDomainStatus(resultMap.get(domainKey));
            if (Objects.equals(localDomain.getStatus(), status)) {
                continue;
            }
            EdmUmailDomain updateDomain = new EdmUmailDomain();
            updateDomain.setId(localDomain.getId());
            updateDomain.setStatus(status);
            updateDomain.setUpdateBy(updateBy);
            updateDomain.setUpdateTime(updateTime);
            updateDomains.add(updateDomain);
        }
        if (CollUtil.isEmpty(updateDomains)) {
            return;
        }
        if (!edmUmailDomainService.updateBatchById(updateDomains)) {
            log.warn("批量回写域名状态失败: domainIds={}", collectDomainIds(updateDomains));
        }
    }

    /**
     * UMail校验状态映射为本地状态
     */
    private Integer convertDomainStatus(JSONObject checkResult) {
        if (Objects.equals(getDomainCheckStatus(checkResult), 3)) {
            return EdmUmailDomainStatusEnum.VERIFIED.getKey();
        }
        return EdmUmailDomainStatusEnum.FAILED.getKey();
    }

    private boolean isDomainCheckPassed(JSONObject checkResult) {
        return Objects.equals(getDomainCheckStatus(checkResult), 3);
    }

    private Integer getDomainCheckStatus(JSONObject checkResult) {
        if (checkResult == null) {
            return null;
        }
        Integer status = checkResult.getInteger("status");
        if (status != null) {
            return status;
        }
        String text = StrUtil.trim(checkResult.getString("status"));
        if (StrUtil.isNumeric(text)) {
            return Integer.valueOf(text);
        }
        return null;
    }

    private String getDomainCheckInfo(JSONObject checkResult) {
        if (checkResult == null) {
            return null;
        }
        return StrUtil.trim(checkResult.getString("info"));
    }

    private String normalizeDomainKey(String domain) {
        String normalizedDomain = StrUtil.trim(domain);
        if (StrUtil.isBlank(normalizedDomain)) {
            return normalizedDomain;
        }
        return normalizedDomain.toLowerCase(Locale.ROOT);
    }

    private List<Long> collectDomainIds(List<EdmUmailDomain> domains) {
        if (CollUtil.isEmpty(domains)) {
            return Collections.emptyList();
        }
        return domains.stream()
                .map(EdmUmailDomain::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<Long> resolveSpecifiedDomainIds(EdmUmailCampaign campaign) {
        if (campaign == null
                || !Objects.equals(campaign.getDomainScope(), EdmUmailDomainScopeEnum.SPECIFIED.getKey())) {
            return Collections.emptyList();
        }
        return campaignDomainMapper.selectList(
                        new LambdaQueryWrapper<EdmUmailCampaignDomain>()
                                .eq(EdmUmailCampaignDomain::getCampaignId, campaign.getId())
                                .orderByAsc(EdmUmailCampaignDomain::getId))
                .stream()
                .map(EdmUmailCampaignDomain::getDomainId)
                .collect(Collectors.toList());
    }

    private List<Long> resolveSpecifiedAccountIds(EdmUmailCampaign campaign) {
        if (campaign == null
                || !Objects.equals(campaign.getAccountScope(), EdmUmailAccountScopeEnum.SPECIFIED.getKey())) {
            return Collections.emptyList();
        }
        return campaignAccountMapper.selectList(
                        new LambdaQueryWrapper<EdmUmailCampaignAccount>()
                                .eq(EdmUmailCampaignAccount::getCampaignId, campaign.getId())
                                .orderByAsc(EdmUmailCampaignAccount::getId))
                .stream()
                .map(EdmUmailCampaignAccount::getAccountId)
                .collect(Collectors.toList());
    }

    /**
     * 收件人模式：先预构建联系人分类和模板，拿到真实待发人数与模板大小
     */
    public List<EdmUmailPreparedTask> prepareTasksForRecipientMode(Long campaignId, EdmUmailCampaign campaign,
                                                                   List<EdmUmailCampaignTemplate> templates,
                                                                   List<EdmUmailCampaignGroupMember> recipientMembers,
                                                                   boolean abEnabled, Integer batchNo) {
        List<EdmUmailPreparedTask> preparedTasks = new ArrayList<>();
        try {
            Map<Long, List<EdmUmailCampaignGroupMember>> templateMemberMap =
                    splitMembersByTemplate(recipientMembers, templates, abEnabled);
            for (EdmUmailCampaignTemplate template : templates) {
                List<EdmUmailCampaignGroupMember> members = templateMemberMap.get(template.getId());
                if (CollUtil.isEmpty(members)) {
                    continue;
                }
                EdmUmailPreparedTask preparedTask = prepareUmailTaskForGroup(
                        campaignId, campaign, template, members, null, batchNo);
                if (preparedTask != null) {
                    preparedTasks.add(preparedTask);
                }
            }
            return preparedTasks;
        } catch (Exception e) {
            cleanupPreparedResources(preparedTasks);
            throw e;
        }
    }

    /**
     * 客群模式：先按本地计划人数拆分，再以 UMail 真实人数计算冻结额度
     */
    public List<EdmUmailPreparedTask> prepareTasksForGroupMode(Long campaignId, EdmUmailCampaign campaign,
                                                               List<EdmUmailCampaignTemplate> templates,
                                                               LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap,
                                                               boolean abEnabled, Integer batchNo) {
        List<EdmUmailPreparedTask> preparedTasks = new ArrayList<>();
        try {
            long totalRecipients = orderedGroupMemberMap.values().stream().mapToLong(List::size).sum();
            Map<Long, Integer> templateQuotaMap = buildTemplateQuotaMap(templates, totalRecipients, abEnabled);
            for (Map.Entry<Long, List<EdmUmailCampaignGroupMember>> entry : orderedGroupMemberMap.entrySet()) {
                Long groupId = entry.getKey();
                List<EdmUmailCampaignGroupMember> groupMembers = entry.getValue();
                int groupStartIndex = 0;
                for (EdmUmailCampaignTemplate template : templates) {
                    Integer remainCount = templateQuotaMap.getOrDefault(template.getId(), 0);
                    if (remainCount <= 0 || groupStartIndex >= groupMembers.size()) {
                        continue;
                    }
                    int groupEndIndex = Math.min(groupMembers.size(), groupStartIndex + remainCount);
                    List<EdmUmailCampaignGroupMember> taskMembers =
                            new ArrayList<>(groupMembers.subList(groupStartIndex, groupEndIndex));
                    EdmUmailPreparedTask preparedTask = prepareUmailTaskForGroup(
                            campaignId, campaign, template, taskMembers, groupId, batchNo);
                    if (preparedTask != null) {
                        preparedTasks.add(preparedTask);
                    }
                    templateQuotaMap.put(template.getId(), remainCount - taskMembers.size());
                    groupStartIndex = groupEndIndex;
                }
            }
            return preparedTasks;
        } catch (Exception e) {
            cleanupPreparedResources(preparedTasks);
            throw e;
        }
    }

    /**
     * 按自定义收件人模式生成本地任务计划
     */
    public List<EdmUmailCampaignTask> buildLocalTaskPlansForRecipientMode(EdmUmailCampaign campaign,
                                                                          List<EdmUmailCampaignTemplate> templates,
                                                                          List<EdmUmailCampaignGroupMember> recipientMembers,
                                                                          boolean abEnabled, Integer batchNo,
                                                                          int startOffset) {
        List<EdmUmailCampaignTask> localTasks = new ArrayList<>();
        if (campaign == null || CollUtil.isEmpty(templates) || CollUtil.isEmpty(recipientMembers)) {
            return localTasks;
        }
        List<EdmUmailCampaignGroupMember> distinctMembers = recipientSupportService.distinctMembersByMail(recipientMembers);
        if (CollUtil.isEmpty(distinctMembers)) {
            return localTasks;
        }
        int total = distinctMembers.size();
        if (!abEnabled) {
            localTasks.add(buildLocalTaskPlanEntity(campaign, templates.get(0), null, batchNo, total,
                    startOffset, startOffset + total));
            return localTasks;
        }
        int currentStart = 0;
        for (int i = 0; i < templates.size(); i++) {
            EdmUmailCampaignTemplate template = templates.get(i);
            int currentEnd;
            if (i == templates.size() - 1) {
                currentEnd = total;
            } else {
                currentEnd = Math.min(total, currentStart + total * template.getAbSendRatio() / 100);
            }
            if (currentEnd > currentStart) {
                localTasks.add(buildLocalTaskPlanEntity(campaign, template, null, batchNo, currentEnd - currentStart,
                        startOffset + currentStart, startOffset + currentEnd));
            }
            currentStart = currentEnd;
        }
        return localTasks;
    }

    /**
     * 按客群模式生成本地任务计划，记录成员切片范围供后续暂停恢复复用
     */
    public List<EdmUmailCampaignTask> buildLocalTaskPlansForGroupMode(EdmUmailCampaign campaign,
                                                                      List<EdmUmailCampaignTemplate> templates,
                                                                      LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap,
                                                                      Map<Long, Integer> groupStartOffsetMap,
                                                                      boolean abEnabled, Integer batchNo) {
        List<EdmUmailCampaignTask> localTasks = new ArrayList<>();
        if (campaign == null || CollUtil.isEmpty(templates) || orderedGroupMemberMap == null || orderedGroupMemberMap.isEmpty()) {
            return localTasks;
        }
        long totalRecipients = orderedGroupMemberMap.values().stream().mapToLong(List::size).sum();
        Map<Long, Integer> templateQuotaMap = buildTemplateQuotaMap(templates, totalRecipients, abEnabled);
        for (Map.Entry<Long, List<EdmUmailCampaignGroupMember>> entry : orderedGroupMemberMap.entrySet()) {
            Long groupId = entry.getKey();
            List<EdmUmailCampaignGroupMember> groupMembers = entry.getValue();
            if (CollUtil.isEmpty(groupMembers)) {
                continue;
            }
            int groupBaseOffset = groupStartOffsetMap == null ? 0 : groupStartOffsetMap.getOrDefault(groupId, 0);
            int groupStartIndex = 0;
            for (EdmUmailCampaignTemplate template : templates) {
                Integer remainCount = templateQuotaMap.getOrDefault(template.getId(), 0);
                if (remainCount <= 0 || groupStartIndex >= groupMembers.size()) {
                    continue;
                }
                int groupEndIndex = Math.min(groupMembers.size(), groupStartIndex + remainCount);
                int planCount = groupEndIndex - groupStartIndex;
                if (planCount > 0) {
                    localTasks.add(buildLocalTaskPlanEntity(campaign, template, groupId, batchNo, planCount,
                            groupBaseOffset + groupStartIndex, groupBaseOffset + groupEndIndex));
                }
                templateQuotaMap.put(template.getId(), remainCount - planCount);
                groupStartIndex = groupEndIndex;
            }
        }
        return localTasks;
    }

    /**
     * 批量保存本地任务计划
     */
    public void saveLocalTasks(List<EdmUmailCampaignTask> localTasks) {
        if (CollUtil.isEmpty(localTasks)) {
            return;
        }
        campaignTaskMapper.insertBatch(localTasks);
    }

    /**
     * 按当前模板内容回填本地任务预估扣点与冻结额度
     */
    public void fillLocalTaskEstimatedQuota(List<EdmUmailCampaignTask> localTasks,
                                            List<EdmUmailCampaignTemplate> templates) {
        if (CollUtil.isEmpty(localTasks) || CollUtil.isEmpty(templates)) {
            return;
        }
        Map<Long, Integer> templatePointMap = templates.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(
                        EdmUmailCampaignTemplate::getId,
                        this::estimateTemplatePointsPerEmail,
                        (left, right) -> right,
                        LinkedHashMap::new));
        for (EdmUmailCampaignTask task : localTasks) {
            if (task == null) {
                continue;
            }
            int pointsPerMail = templatePointMap.getOrDefault(task.getTemplateId(), 1);
            int planCount = task.getPlanCount() == null ? 0 : Math.max(task.getPlanCount(), 0);
            task.setPointsPerMail(pointsPerMail);
            task.setReservedCost(planCount <= 0 ? 0L : planCount * (long) pointsPerMail);
            task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.PENDING.getKey());
        }
    }

    /**
     * 批量冻结本地任务预估额度，任一任务失败则整体回滚
     */
    public boolean freezeLocalTaskQuota(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> localTasks) {
        if (campaign == null || CollUtil.isEmpty(localTasks)) {
            return true;
        }
        List<EdmUmailCampaignTask> frozenTasks = new ArrayList<>();
        for (EdmUmailCampaignTask task : localTasks) {
            if (task == null || isTaskQuotaFrozen(task)) {
                continue;
            }
            Long reservedCost = task.getReservedCost();
            if (reservedCost == null || reservedCost <= 0L) {
                continue;
            }
            Long currentQuota = tenantEmailMarketingQuotaService.getCurrentQuota(campaign.getTenantId());
            if (currentQuota == null || reservedCost > currentQuota) {
                releaseFrozenLocalTaskQuota(campaign, frozenTasks);
                resetFrozenTaskBillingStatus(frozenTasks);
                return false;
            }
            boolean frozen = tenantEmailMarketingQuotaService.freezeCount(
                    buildQuotaOperateContext(campaign), reservedCost, buildTaskQuotaRemark(campaign, task.getId()));
            if (!frozen) {
                releaseFrozenLocalTaskQuota(campaign, frozenTasks);
                resetFrozenTaskBillingStatus(frozenTasks);
                return false;
            }
            task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.FROZEN.getKey());
            frozenTasks.add(task);
        }
        return true;
    }

    /**
     * 释放本地任务已冻结额度
     */
    public void releaseFrozenLocalTaskQuota(EdmUmailCampaign campaign, List<EdmUmailCampaignTask> localTasks) {
        if (campaign == null || CollUtil.isEmpty(localTasks)) {
            return;
        }
        for (EdmUmailCampaignTask task : localTasks) {
            if (!isTaskQuotaFrozen(task)) {
                continue;
            }
            Long reservedCost = task.getReservedCost();
            if (reservedCost == null || reservedCost <= 0L) {
                continue;
            }
            tenantEmailMarketingQuotaService.releaseFrozenCount(
                    buildQuotaOperateContext(campaign), reservedCost, buildTaskQuotaRemark(campaign, task.getId()));
        }
    }

    /**
     * 判断任务额度是否已被冻结
     */
    public boolean isTaskQuotaFrozen(EdmUmailCampaignTask task) {
        return task != null
                && Objects.equals(task.getBillingStatus(), EdmUmailCampaignTaskBillingStatusEnum.FROZEN.getKey())
                && task.getReservedCost() != null
                && task.getReservedCost() > 0L;
    }

    /**
     * 汇总本地任务预估冻结总额
     */
    public long calculateTotalReservedCostForLocalTasks(List<EdmUmailCampaignTask> localTasks) {
        if (CollUtil.isEmpty(localTasks)) {
            return 0L;
        }
        return localTasks.stream()
                .filter(Objects::nonNull)
                .map(EdmUmailCampaignTask::getReservedCost)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
    }

    /**
     * 预构建单个任务所需的联系人分类和模板，并读取 UMail 真实统计值
     */
    public EdmUmailPreparedTask prepareUmailTaskForGroup(Long campaignId, EdmUmailCampaign campaign,
                                                         EdmUmailCampaignTemplate template,
                                                         List<EdmUmailCampaignGroupMember> members,
                                                         Long groupId, Integer batchNo) {
        List<EdmUmailCampaignGroupMember> distinctMembers = recipientSupportService.distinctMembersByMail(members);
        if (CollUtil.isEmpty(distinctMembers)) {
            return null;
        }

        String taskName = buildTaskName(campaign, template, groupId);
        List<EdmUmailCampaignVariableConfig> variableConfigs = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .eq(EdmUmailCampaignVariableConfig::getTemplateId, template.getId()));
        variableConfigs = EdmUmailTemplateVariableSupport.supplementCampaignVariableConfigs(
                template.getSubject(), template.getContent(), variableConfigs);

        Long umailListId = null;
        Long umailTplId = null;
        try {
            umailListId = edmUmailApiClientService.mailListAdd(taskName);
            if (CollUtil.isNotEmpty(variableConfigs)) {
                importRecipientsWithVariables(umailListId, distinctMembers, variableConfigs, template.getSenderName());
            } else {
                List<String> emails = distinctMembers.stream()
                        .map(m -> StrUtil.trim(m.getMail()))
                        .collect(Collectors.toList());
                int batchSize = 1000;
                for (int i = 0; i < emails.size(); i += batchSize) {
                    List<String> batch = emails.subList(i, Math.min(i + batchSize, emails.size()));
                    edmUmailApiClientService.mailListAddAddress(umailListId, batch);
                }
            }

            JSONObject mailListDetail = edmUmailApiClientService.waitMailListReady(umailListId);
            long realRecipientCount = resolveLongValue(mailListDetail, "count_real");

            String subject = StrUtil.isNotBlank(template.getSubject()) ? template.getSubject() : campaign.getName();
            String content = template.getContent();
            if (CollUtil.isNotEmpty(variableConfigs)) {
                subject = recipientSupportService.replaceVariablePlaceholders(subject, variableConfigs);
                content = recipientSupportService.replaceVariablePlaceholders(content, variableConfigs);
            }
            content = normalizeTemplateHtmlForUmail(content);
            umailTplId = edmUmailApiClientService.templateAdd(template.getName(), subject, content);
            List<BizFileResp> attachmentFiles = resolveTemplateAttachmentFiles(template.getId(), template.getTemplateId());
//            uploadTemplateAttachments(umailTplId, attachmentFiles);
            JSONObject templateStatus = edmUmailApiClientService.waitTemplateStatusReady(umailTplId);
            long templateSizeKb = Math.max(resolveLongValue(templateStatus, "size"), 0L);
            int pointsPerMail = calculatePointsPerMail(templateSizeKb);

            EdmUmailPreparedTask preparedTask = new EdmUmailPreparedTask();
            preparedTask.setCampaignId(campaignId);
            preparedTask.setTemplateId(template.getId());
            preparedTask.setGroupId(groupId);
            preparedTask.setTaskName(taskName);
            preparedTask.setUmailListId(umailListId);
            preparedTask.setUmailTplId(umailTplId);
            preparedTask.setBatchNo(batchNo != null ? batchNo : 1);
            preparedTask.setPlanCount(distinctMembers.size());
            preparedTask.setRealRecipientCount(realRecipientCount);
            preparedTask.setTemplateSizeKb(templateSizeKb);
            preparedTask.setPointsPerMail(pointsPerMail);
            preparedTask.setReservedCost(realRecipientCount * pointsPerMail);
            preparedTask.setSenderName(template.getSenderName());
            preparedTask.setReplyAddress(template.getReplyAddress());
            return preparedTask;
        } catch (Exception e) {
            cleanupRemoteResources(umailListId, umailTplId);
            throw e;
        }
    }

    /**
     * 汇总任务冻结总额
     */
    public long calculateTotalReservedCost(List<EdmUmailPreparedTask> preparedTasks) {
        if (CollUtil.isEmpty(preparedTasks)) {
            return 0L;
        }
        return preparedTasks.stream()
                .filter(Objects::nonNull)
                .map(EdmUmailPreparedTask::getReservedCost)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .sum();
    }

    /**
     * 启动已预构建任务：先冻结，再创建任务，立即发送场景最后统一启动
     */
    public BaseResult<List<EdmUmailCampaignTask>> launchPreparedTasks(EdmUmailCampaign campaign,
                                                                      List<EdmUmailPreparedTask> preparedTasks,
                                                                      EdmUmailSendTaskParam sendTaskParam,
                                                                      Date sendTime,
                                                                      boolean activateImmediately) {
        if (CollUtil.isEmpty(preparedTasks)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<EdmUmailPreparedTask> frozenTasks = new ArrayList<>();
        List<EdmUmailCampaignTask> createdTasks = new ArrayList<>();
        boolean activationAttempted = false;
        try {
            if (!freezePreparedTasks(campaign, preparedTasks, frozenTasks)) {
                cleanupPreparedResources(preparedTasks);
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_BALANCE_INSUFFICIENT);
            }
            createdTasks = createCampaignTasksFromPrepared(campaign, preparedTasks, sendTaskParam, sendTime);
            if (activateImmediately) {
                activationAttempted = true;
                activateImmediateTasks(createdTasks);
            }
            bindPreparedQuotaLogsToCreatedTasks(campaign, preparedTasks, createdTasks);
            return BaseResult.ofSuccess(createdTasks);
        } catch (Exception e) {
            rollbackPreparedTasks(campaign, preparedTasks, frozenTasks, createdTasks, activationAttempted);
            throw e;
        }
    }

    /**
     * 释放预构建任务冻结额度
     */
    public void releasePreparedTasks(EdmUmailCampaign campaign, List<EdmUmailPreparedTask> preparedTasks) {
        if (campaign == null || CollUtil.isEmpty(preparedTasks)) {
            return;
        }
        for (EdmUmailPreparedTask preparedTask : preparedTasks) {
            if (preparedTask == null || preparedTask.getReservedCost() == null || preparedTask.getReservedCost() <= 0) {
                continue;
            }
            tenantEmailMarketingQuotaService.releaseFrozenCount(
                    buildQuotaOperateContext(campaign), preparedTask.getReservedCost(),
                    buildPreparedQuotaRemark(campaign, preparedTask));
        }
    }

    /**
     * 清理预构建的 UMail 模板和联系人分类
     */
    public void cleanupPreparedResources(List<EdmUmailPreparedTask> preparedTasks) {
        if (CollUtil.isEmpty(preparedTasks)) {
            return;
        }
        for (EdmUmailPreparedTask preparedTask : preparedTasks) {
            if (preparedTask == null) {
                continue;
            }
            cleanupRemoteResources(preparedTask.getUmailListId(), preparedTask.getUmailTplId());
        }
    }

    /**
     * 取消已创建的 UMail 任务
     */
    public void cancelCreatedTasks(List<EdmUmailCampaignTask> createdTasks) {
        if (CollUtil.isEmpty(createdTasks)) {
            return;
        }
        Map<Long, EdmUmailCampaign> campaignCache = new HashMap<>();
        Map<Long, EdmUmailCampaignTemplate> templateCache = new HashMap<>();
        Map<Long, EdmUmailSendTaskParam> sendTaskParamCache = new HashMap<>();
        for (EdmUmailCampaignTask task : createdTasks) {
            if (task == null) {
                continue;
            }
            if (task.getUmailTaskId() != null) {
                try {
                    editUmailTask(task, -3, null, campaignCache, templateCache, sendTaskParamCache);
                } catch (Exception e) {
                    log.warn("取消UMail任务失败: umailTaskId={}", task.getUmailTaskId(), e);
                }
            }
            if (task.getId() != null) {
                task.setSendStatus(-3);
                task.setUpdateTime(new Date());
                campaignTaskMapper.updateById(task);
            }
        }
    }

    /**
     * 删除已落库但启动失败的本地任务记录
     */
    public void deleteCreatedTaskRecords(List<EdmUmailCampaignTask> createdTasks) {
        if (CollUtil.isEmpty(createdTasks)) {
            return;
        }
        List<Long> taskIds = createdTasks.stream()
                .map(EdmUmailCampaignTask::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(taskIds)) {
            campaignTaskMapper.deleteBatchIds(taskIds);
        }
    }

    /**
     * 立即发送场景：冻结与建任务完成后，统一启动发送
     */
    public void activateImmediateTasks(List<EdmUmailCampaignTask> createdTasks) {
        if (CollUtil.isEmpty(createdTasks)) {
            return;
        }
        Map<Long, EdmUmailCampaign> campaignCache = new HashMap<>();
        Map<Long, EdmUmailCampaignTemplate> templateCache = new HashMap<>();
        Map<Long, EdmUmailSendTaskParam> sendTaskParamCache = new HashMap<>();
        for (EdmUmailCampaignTask task : createdTasks) {
            if (task == null || task.getUmailTaskId() == null) {
                continue;
            }
            editUmailTask(task, 2, null, campaignCache, templateCache, sendTaskParamCache);
            task.setSendStatus(2);
            task.setUpdateTime(new Date());
            campaignTaskMapper.updateById(task);
        }
    }

    /**
     * 按活动/模板当前配置补齐 UMail 编辑任务所需参数
     */
    private void editUmailTask(EdmUmailCampaignTask task, Integer sendStatus, Date sendTime,
                               Map<Long, EdmUmailCampaign> campaignCache,
                               Map<Long, EdmUmailCampaignTemplate> templateCache,
                               Map<Long, EdmUmailSendTaskParam> sendTaskParamCache) {
        EdmUmailCampaign campaign = getTaskCampaign(task, campaignCache);
        EdmUmailCampaignTemplate template = getTaskTemplate(task, templateCache);
        EdmUmailSendTaskParam sendTaskParam = getTaskSendTaskParam(campaign, sendTaskParamCache);
        edmUmailApiClientService.taskEdit(task.getUmailTaskId(), task.getUmailTplId(), task.getUmailListId(),
                campaign, sendTaskParam, template.getSenderName(), template.getReplyAddress(), sendStatus, sendTime);
    }

    private EdmUmailCampaign getTaskCampaign(EdmUmailCampaignTask task, Map<Long, EdmUmailCampaign> campaignCache) {
        Long campaignId = task.getCampaignId();
        EdmUmailCampaign campaign = campaignCache.get(campaignId);
        if (campaign == null) {
            campaign = campaignMapper.selectById(campaignId);
            if (campaign == null) {
                throw new ServiceException(EdmUmailErrorCode.CAMPAIGN_NOT_EXIST);
            }
            campaignCache.put(campaignId, campaign);
        }
        return campaign;
    }

    private EdmUmailCampaignTemplate getTaskTemplate(EdmUmailCampaignTask task,
                                                     Map<Long, EdmUmailCampaignTemplate> templateCache) {
        Long templateId = task.getTemplateId();
        EdmUmailCampaignTemplate template = templateCache.get(templateId);
        if (template == null) {
            template = campaignTemplateMapper.selectById(templateId);
            if (template == null) {
                throw new ServiceException(EdmUmailErrorCode.TEMPLATE_NOT_EXIST);
            }
            templateCache.put(templateId, template);
        }
        return template;
    }

    private EdmUmailSendTaskParam getTaskSendTaskParam(EdmUmailCampaign campaign,
                                                       Map<Long, EdmUmailSendTaskParam> sendTaskParamCache) {
        Long campaignId = campaign.getId();
        EdmUmailSendTaskParam sendTaskParam = sendTaskParamCache.get(campaignId);
        if (sendTaskParam == null) {
            BaseResult<EdmUmailSendTaskParam> sendTaskParamResult = buildSendTaskParam(campaign);
            if (!sendTaskParamResult.isSuccess()) {
                throw new ServiceException(sendTaskParamResult.errorCode());
            }
            sendTaskParam = sendTaskParamResult.getData();
            sendTaskParamCache.put(campaignId, sendTaskParam);
        }
        return sendTaskParam;
    }

    /**
     * 为单个模板 × 客群组合创建 UMail 发送任务
     */
    public void createUmailTaskForGroup(Long campaignId, EdmUmailCampaign campaign,
                                        EdmUmailCampaignTemplate template,
                                        List<EdmUmailCampaignGroupMember> members,
                                        Long groupId, EdmUmailSendTaskParam sendTaskParam, Integer sendStatus, Date sendTime,
                                        Integer batchNo) {
        List<EdmUmailCampaignGroupMember> distinctMembers = recipientSupportService.distinctMembersByMail(members);
        if (CollUtil.isEmpty(distinctMembers)) {
            return;
        }

        String taskName = campaign.getName() + "_" + template.getName() + "_" + (groupId != null ? groupId : "自定义");

        List<EdmUmailCampaignVariableConfig> variableConfigs = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .eq(EdmUmailCampaignVariableConfig::getTemplateId, template.getId()));
        variableConfigs = EdmUmailTemplateVariableSupport.supplementCampaignVariableConfigs(
                template.getSubject(), template.getContent(), variableConfigs);

        Long umailListId = edmUmailApiClientService.mailListAdd(taskName);
        if (CollUtil.isNotEmpty(variableConfigs)) {
            importRecipientsWithVariables(umailListId, distinctMembers, variableConfigs, template.getSenderName());
        } else {
            List<String> emails = distinctMembers.stream()
                    .map(m -> StrUtil.trim(m.getMail())).collect(Collectors.toList());
            int batchSize = 1000;
            for (int i = 0; i < emails.size(); i += batchSize) {
                List<String> batch = emails.subList(i, Math.min(i + batchSize, emails.size()));
                edmUmailApiClientService.mailListAddAddress(umailListId, batch);
            }
        }

        String subject = StrUtil.isNotBlank(template.getSubject()) ? template.getSubject() : campaign.getName();
        String content = template.getContent();
        if (CollUtil.isNotEmpty(variableConfigs)) {
            subject = recipientSupportService.replaceVariablePlaceholders(subject, variableConfigs);
            content = recipientSupportService.replaceVariablePlaceholders(content, variableConfigs);
        }
        content = normalizeTemplateHtmlForUmail(content);
        Long umailTplId = edmUmailApiClientService.templateAdd(template.getName(), subject, content);
        List<BizFileResp> attachmentFiles = resolveTemplateAttachmentFiles(template.getId(), template.getTemplateId());
//        uploadTemplateAttachments(umailTplId, attachmentFiles);
        // 等待模板检测和大小统计完成（无论是否有附件，UMail 都需要异步审核模板）
        edmUmailApiClientService.waitTemplateStatusReady(umailTplId);
        Long umailTaskId = edmUmailApiClientService.taskAdd(
                taskName, umailTplId, umailListId, campaign, sendTaskParam,
                template.getSenderName(), template.getReplyAddress(), sendStatus, sendTime);

        String taskIdent = null;
        try {
            JSONObject taskInfo = edmUmailApiClientService.taskDetail(umailTaskId);
            if (taskInfo != null) {
                taskIdent = taskInfo.getString("sn");
                if (taskIdent == null) {
                    taskIdent = taskInfo.getString("ident");
                }
            }
        } catch (Exception e) {
            log.warn("获取任务批次号失败: umailTaskId={}", umailTaskId, e);
        }

        EdmUmailCampaignTask task = new EdmUmailCampaignTask();
        task.setCampaignId(campaignId);
        task.setTemplateId(template.getId());
        task.setGroupId(groupId);
        task.setUmailListId(umailListId);
        task.setUmailTplId(umailTplId);
        task.setUmailTaskId(umailTaskId);
        task.setTaskIdent(taskIdent);
        task.setSendStatus(sendStatus);
        task.setBatchNo(batchNo != null ? batchNo : 1);
        task.setPlanCount(distinctMembers.size());
        task.setSendCount(0);
        task.setTenantId(campaign.getTenantId());
        Date now = new Date();
        task.setCreateTime(now);
        task.setUpdateTime(now);
        campaignTaskMapper.insert(task);

        log.info("活动启动-任务创建成功: campaignId={}, template={}, groupId={}, umailTaskId={}, ident={}, 收件人数={}, 变量数={}",
                campaignId, template.getName(), groupId, umailTaskId, taskIdent, distinctMembers.size(),
                CollUtil.isNotEmpty(variableConfigs) ? variableConfigs.size() : 0);
    }

    /**
     * 带变量的收件人优先按文档建议选择导入方式：
     * 500条以内走字符串批量导入，超过500条切换为文件导入
     */
    public void importRecipientsWithVariables(Long umailListId,
                                              List<EdmUmailCampaignGroupMember> distinctMembers,
                                              List<EdmUmailCampaignVariableConfig> variableConfigs,
                                              String senderName) {
        if (CollUtil.isEmpty(distinctMembers)) {
            return;
        }
        if (distinctMembers.size() <= UMAIL_VARIABLE_BATCH_THRESHOLD) {
            String mlAddr = recipientSupportService.buildRecipientLines(distinctMembers, variableConfigs, senderName);
            edmUmailApiClientService.mailListBatchAddAddress(umailListId, mlAddr);
            return;
        }

        File tempFile = recipientSupportService.buildRecipientTempFile(distinctMembers, variableConfigs, senderName);
        try {
            edmUmailApiClientService.mailListBatchAddAddressByFile(umailListId, tempFile);
        } finally {
            deleteTempFile(tempFile);
        }
    }

    /**
     * 上传UMail前统一规范img宽高写法，避免平台对width/height属性兼容异常
     */
    public String normalizeTemplateHtmlForUmail(String html) {
        if (StrUtil.isBlank(html)) {
            return html;
        }
        try {
            Document document = Jsoup.parse(html);
            document.outputSettings().prettyPrint(false);
            Elements imgElements = document.select("img");
            if (CollUtil.isEmpty(imgElements)) {
                return html;
            }
            boolean modified = false;
            for (Element imgElement : imgElements) {
                modified = normalizeImgDimensionStyle(imgElement) || modified;
            }
            if (!modified) {
                return html;
            }
            if (containsHtmlWrapper(html)) {
                return document.outerHtml();
            }
            return document.body().html();
        } catch (Exception e) {
            log.warn("规范UMail模板HTML失败，回退原始内容", e);
            return html;
        }
    }

    /**
     * 将img标签上的宽高属性转换为style写法
     */
    private boolean normalizeImgDimensionStyle(Element imgElement) {
        if (imgElement == null) {
            return false;
        }
        String width = StrUtil.trim(imgElement.attr("width"));
        String height = StrUtil.trim(imgElement.attr("height"));
        if (StrUtil.isBlank(width) && StrUtil.isBlank(height)) {
            return false;
        }
        Map<String, String> styleMap = parseStyleMap(imgElement.attr("style"));
        if (StrUtil.isNotBlank(width)) {
            styleMap.put("width", normalizeImgDimension(width));
        }
        if (StrUtil.isNotBlank(height)) {
            styleMap.put("height", normalizeImgDimension(height));
        }
        imgElement.attr("style", buildStyleText(styleMap));
        imgElement.removeAttr("width");
        imgElement.removeAttr("height");
        return true;
    }

    /**
     * 解析style为有序Map，便于覆盖宽高属性
     */
    private Map<String, String> parseStyleMap(String styleText) {
        Map<String, String> styleMap = new LinkedHashMap<>();
        if (StrUtil.isBlank(styleText)) {
            return styleMap;
        }
        List<String> styleItems = StrUtil.splitTrim(styleText, ';');
        if (CollUtil.isEmpty(styleItems)) {
            return styleMap;
        }
        for (String styleItem : styleItems) {
            int separatorIndex = styleItem.indexOf(':');
            if (separatorIndex < 0) {
                continue;
            }
            String styleName = StrUtil.trim(styleItem.substring(0, separatorIndex)).toLowerCase(Locale.ROOT);
            String styleValue = StrUtil.trim(styleItem.substring(separatorIndex + 1));
            if (StrUtil.isBlank(styleName) || StrUtil.isBlank(styleValue)) {
                continue;
            }
            styleMap.put(styleName, styleValue);
        }
        return styleMap;
    }

    /**
     * 重新组装style文本，保留原有样式并追加统一的宽高格式
     */
    private String buildStyleText(Map<String, String> styleMap) {
        if (styleMap.isEmpty()) {
            return StrUtil.EMPTY;
        }
        return styleMap.entrySet().stream()
                .filter(entry -> StrUtil.isNotBlank(entry.getKey()) && StrUtil.isNotBlank(entry.getValue()))
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining("; ", "", ";"));
    }

    /**
     * 将宽高属性统一转换为px写法
     */
    private String normalizeImgDimension(String dimensionValue) {
        String value = StrUtil.trim(dimensionValue);
        if (StrUtil.endWithIgnoreCase(value, "px")) {
            value = value.substring(0, value.length() - 2);
        }
        return StrUtil.trim(value) + "px";
    }

    /**
     * 原始内容若包含完整HTML结构，序列化时保留外层标签
     */
    private boolean containsHtmlWrapper(String html) {
        String lowerHtml = html.toLowerCase(Locale.ROOT);
        return lowerHtml.contains("<html") || lowerHtml.contains("<body") || lowerHtml.contains("<!doctype");
    }

    /**
     * 同步本地模板附件到 UMail，将已解析的附件文件上传为 UMail 模板内嵌资源
     */
    public int uploadTemplateAttachments(Long umailTplId, List<BizFileResp> attachmentFiles) {
        if (umailTplId == null || CollUtil.isEmpty(attachmentFiles)) {
            return 0;
        }

        for (BizFileResp attachmentFile : attachmentFiles) {
            File tempFile = null;
            try {
                tempFile = buildTemplateAttachmentTempFile(attachmentFile);
                edmUmailApiClientService.templateAttachmentAdd(umailTplId, tempFile);
            } finally {
                deleteTempFile(tempFile);
            }
        }
        log.info("UMail模板附件同步完成: umailTplId={}, attachmentCount={}", umailTplId, attachmentFiles.size());
        return attachmentFiles.size();
    }

    /**
     * 解析本地模板附件来源：
     * 1. 合并活动模板自身正文图片（UMAIL_CAMPAIGN_TPL_CONTENT）与源模板库正文文件（UMAIL_TEMPLATE_CONTENT）
     * 2. 若两者都为空，兜底取源模板库全部附件（排除封面图）
     */
    public List<BizFileResp> resolveTemplateAttachmentFiles(Long campaignTemplateId, Long sourceTemplateId) {
        List<BizFileResp> mergedFiles = new ArrayList<>();

        // 查活动模板自身绑定的正文图片（188）
        if (campaignTemplateId != null) {
            List<BizFileResp> campaignTplFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(
                    campaignTemplateId, FileObjTypeEnum.UMAIL_CAMPAIGN_TPL_CONTENT.getObjType());
            if (CollUtil.isNotEmpty(campaignTplFiles)) {
                mergedFiles.addAll(campaignTplFiles);
            }
        }

        // 查源模板库的正文文件（187）
        List<BizFileResp> templateContentFiles = fileRelatedSearchService.getFullFileByObjIdAndObjType(
                sourceTemplateId, FileObjTypeEnum.UMAIL_TEMPLATE_CONTENT.getObjType());
        if (CollUtil.isNotEmpty(templateContentFiles)) {
            mergedFiles.addAll(templateContentFiles);
        }

        // 两者任一有值则返回合并结果
        if (CollUtil.isNotEmpty(mergedFiles)) {
            return deduplicateAttachmentFiles(mergedFiles);
        }

        // 兜底：取源模板库全部附件（排除封面图）
        List<BizFileResp> allFiles = fileRelatedSearchService.getFullFileByObjId(sourceTemplateId);
        if (CollUtil.isEmpty(allFiles)) {
            return Collections.emptyList();
        }
        List<BizFileResp> fallbackFiles = allFiles.stream()
                .filter(Objects::nonNull)
                .filter(file -> !Objects.equals(resolveAttachmentObjType(file), FileObjTypeEnum.UMAIL_TEMPLATE_COVER.getObjType()))
                .collect(Collectors.toList());
        return deduplicateAttachmentFiles(fallbackFiles);
    }

    /**
     * 生成临时附件文件，供 UMail multipart 上传使用
     */
    private File buildTemplateAttachmentTempFile(BizFileResp attachmentFile) {
        Path tempFilePath = null;
        String attachmentName = resolveAttachmentFileName(attachmentFile);
        try (InputStream inputStream = openAttachmentInputStream(attachmentFile)) {
            tempFilePath = Files.createTempFile("umail-template-", resolveAttachmentSuffix(attachmentName, attachmentFile));
            Files.copy(inputStream, tempFilePath, StandardCopyOption.REPLACE_EXISTING);
            return tempFilePath.toFile();
        } catch (Exception e) {
            if (tempFilePath != null) {
                try {
                    Files.deleteIfExists(tempFilePath);
                } catch (IOException deleteException) {
                    log.warn("删除UMail模板附件临时文件失败: path={}", tempFilePath, deleteException);
                }
            }
            log.error("构建UMail模板附件临时文件失败: name={}, sourceTemplateFileId={}",
                    attachmentName, attachmentFile != null ? attachmentFile.getFileId() : null, e);
            throw new ServiceException(EdmUmailErrorCode.TEMPLATE_OPERATE_ERROR);
        }
    }

    /**
     * 打开模板附件输入流，优先走统一文件下载工具，兼容本地路径回退
     */
    private InputStream openAttachmentInputStream(BizFileResp attachmentFile) throws IOException {
        InputStream inputStream = FileDownloadUtils.downloadFile(attachmentFile);
        if (inputStream != null) {
            return inputStream;
        }
        String localPath = firstNonBlankValue(attachmentFile.getFilePath(), attachmentFile.getFileStoragePath());
        if (StrUtil.isBlank(localPath)) {
            throw new IOException("模板附件路径为空");
        }
        return Files.newInputStream(Path.of(localPath));
    }

    /**
     * 附件去重并过滤无效路径，避免同一个文件重复上传到 UMail
     */
    private List<BizFileResp> deduplicateAttachmentFiles(List<BizFileResp> attachmentFiles) {
        if (CollUtil.isEmpty(attachmentFiles)) {
            return Collections.emptyList();
        }
        Map<String, BizFileResp> distinctFileMap = new LinkedHashMap<>();
        for (BizFileResp attachmentFile : attachmentFiles) {
            if (attachmentFile == null || areAllBlank(attachmentFile.getFilePath(), attachmentFile.getFileStoragePath())) {
                continue;
            }
            distinctFileMap.putIfAbsent(resolveAttachmentUniqueKey(attachmentFile), attachmentFile);
        }
        return new ArrayList<>(distinctFileMap.values());
    }

    /**
     * 解析附件唯一键，优先使用关联ID与文件ID
     */
    private String resolveAttachmentUniqueKey(BizFileResp attachmentFile) {
        if (attachmentFile.getRelatedId() != null) {
            return "related:" + attachmentFile.getRelatedId();
        }
        if (attachmentFile.getFileId() != null) {
            return "file:" + attachmentFile.getFileId();
        }
        if (StrUtil.isNotBlank(attachmentFile.getFileStoragePath())) {
            return "storage:" + attachmentFile.getFileStoragePath();
        }
        return "path:" + attachmentFile.getFilePath();
    }

    /**
     * 提取附件业务类型，兼容 Long/Integer 混用
     */
    private Integer resolveAttachmentObjType(BizFileResp attachmentFile) {
        if (attachmentFile == null || attachmentFile.getObjType() == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(attachmentFile.getObjType()));
        } catch (NumberFormatException e) {
            log.warn("UMail模板附件业务类型解析失败: objType={}", attachmentFile.getObjType(), e);
            return null;
        }
    }

    /**
     * 生成临时附件文件后缀，尽量保留原始扩展名
     */
    private String resolveAttachmentSuffix(String attachmentName, BizFileResp attachmentFile) {
        String extension = firstNonBlankValue(attachmentFile.getFileExt(), StrUtil.subAfter(attachmentName, ".", true));
        extension = StrUtil.blankToDefault(extension, "");
        if (extension.startsWith(".")) {
            extension = extension.substring(1);
        }
        extension = extension.replaceAll("[^0-9A-Za-z]", "");
        if (StrUtil.isBlank(extension)) {
            return ".tmp";
        }
        return "." + extension;
    }

    /**
     * 解析附件名称，便于日志定位问题文件
     */
    private String resolveAttachmentFileName(BizFileResp attachmentFile) {
        String fileName = attachmentFile != null ? firstNonBlankValue(
                attachmentFile.getFileRealName(), attachmentFile.getObjFileName(), attachmentFile.getFileStoragePath()) : null;
        if (StrUtil.isNotBlank(fileName)) {
            return fileName;
        }
        return "umail-template-attachment";
    }

    /**
     * 获取第一个非空白字符串
     */
    private String firstNonBlankValue(String... values) {
        if (values == null || values.length == 0) {
            return null;
        }
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 判断多个字符串是否全部为空白
     */
    private boolean areAllBlank(String... values) {
        return firstNonBlankValue(values) == null;
    }

    /**
     * 临时导入文件仅用于当前请求，发送完成后及时删除
     */
    private void deleteTempFile(File tempFile) {
        if (tempFile == null) {
            return;
        }
        try {
            Files.deleteIfExists(tempFile.toPath());
        } catch (IOException e) {
            log.warn("删除UMail临时导入文件失败: path={}", tempFile.getAbsolutePath(), e);
        }
    }

    /**
     * 收件人模式：一个任务只能有一个模板
     */
    public void createTasksForRecipientMode(Long campaignId, EdmUmailCampaign campaign,
                                            List<EdmUmailCampaignTemplate> templates,
                                            List<EdmUmailCampaignGroupMember> recipientMembers,
                                            EdmUmailSendTaskParam sendTaskParam, Integer sendStatus, Date sendTime,
                                            boolean abEnabled) {
        Map<Long, List<EdmUmailCampaignGroupMember>> templateMemberMap =
                splitMembersByTemplate(recipientMembers, templates, abEnabled);
        for (EdmUmailCampaignTemplate template : templates) {
            List<EdmUmailCampaignGroupMember> members = templateMemberMap.get(template.getId());
            if (CollUtil.isEmpty(members)) {
                continue;
            }
            createUmailTaskForGroup(campaignId, campaign, template, members, null,
                    sendTaskParam, sendStatus, sendTime, 1);
        }
    }

    /**
     * 客群模式：先计算模板总配额，再按客群创建时间升序依次承接
     */
    public void createTasksForGroupMode(Long campaignId, EdmUmailCampaign campaign,
                                        List<EdmUmailCampaignTemplate> templates,
                                        LinkedHashMap<Long, List<EdmUmailCampaignGroupMember>> orderedGroupMemberMap,
                                        EdmUmailSendTaskParam sendTaskParam, Integer sendStatus, Date sendTime,
                                        boolean abEnabled) {
        long totalRecipients = orderedGroupMemberMap.values().stream().mapToLong(List::size).sum();
        Map<Long, Integer> templateQuotaMap = buildTemplateQuotaMap(templates, totalRecipients, abEnabled);
        for (Map.Entry<Long, List<EdmUmailCampaignGroupMember>> entry : orderedGroupMemberMap.entrySet()) {
            Long groupId = entry.getKey();
            List<EdmUmailCampaignGroupMember> groupMembers = entry.getValue();
            int groupStartIndex = 0;
            for (EdmUmailCampaignTemplate template : templates) {
                Integer remainCount = templateQuotaMap.getOrDefault(template.getId(), 0);
                if (remainCount <= 0 || groupStartIndex >= groupMembers.size()) {
                    continue;
                }
                int groupEndIndex = Math.min(groupMembers.size(), groupStartIndex + remainCount);
                List<EdmUmailCampaignGroupMember> taskMembers =
                        new ArrayList<>(groupMembers.subList(groupStartIndex, groupEndIndex));
                createUmailTaskForGroup(campaignId, campaign, template, taskMembers, groupId,
                        sendTaskParam, sendStatus, sendTime, 1);
                templateQuotaMap.put(template.getId(), remainCount - taskMembers.size());
                groupStartIndex = groupEndIndex;
            }
        }
    }

    /**
     * 更新活动统计计划发送数及活动状态为发送中
     */
    public void finishCampaignStart(EdmUmailCampaign campaign, Date taskSendTime) {
        if (Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.IMMEDIATE.getKey())
                || Objects.equals(campaign.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            // 立即/延迟发送都以实际启动时间作为活动开始时间回写主表
            campaign.setSendTime(taskSendTime);
        }
        campaign.setPauseTemplateChanged(0);
        campaign.setUpdateBy(SecurityUtil.getUser().getUserId());
        campaign.setUpdateTime(new Date());
        campaign.setStatus(EdmUmailCampaignStatusEnum.SENDING.getKey());
        campaignMapper.updateById(campaign);
    }

    /**
     * 冻结预构建任务额度，任一任务冻结失败则整体回滚
     */
    private boolean freezePreparedTasks(EdmUmailCampaign campaign, List<EdmUmailPreparedTask> preparedTasks,
                                        List<EdmUmailPreparedTask> frozenTasks) {
        for (EdmUmailPreparedTask preparedTask : preparedTasks) {
            if (preparedTask == null || preparedTask.getReservedCost() == null || preparedTask.getReservedCost() <= 0) {
                continue;
            }
            String preparedRemark = buildPreparedQuotaRemark(campaign, preparedTask);
            boolean frozen = tenantEmailMarketingQuotaService.freezeCount(
                    buildQuotaOperateContext(campaign), preparedTask.getReservedCost(), preparedRemark);
            if (!frozen) {
                releasePreparedTasks(campaign, frozenTasks);
                return false;
            }
            capturePreparedFreezeLogId(campaign, preparedTask, preparedRemark);
            frozenTasks.add(preparedTask);
        }
        return true;
    }

    /**
     * 回填本次预构建冻结日志主键，便于任务创建后绑定稳定备注
     */
    private void capturePreparedFreezeLogId(EdmUmailCampaign campaign, EdmUmailPreparedTask preparedTask, String preparedRemark) {
        if (campaign == null || preparedTask == null || campaign.getTenantId() == null || StrUtil.isBlank(preparedRemark)) {
            return;
        }
        TenantEmailMarketingQuotaLog freezeLog =
                tenantEmailMarketingQuotaLogService.findLatestFreezeLog(campaign.getTenantId(), preparedRemark);
        if (freezeLog != null && freezeLog.getLogId() != null) {
            preparedTask.setFreezeLogId(freezeLog.getLogId());
        }
    }

    /**
     * 将预构建任务真正创建为 UMail 发送任务，并落库任务结算字段
     */
    private List<EdmUmailCampaignTask> createCampaignTasksFromPrepared(EdmUmailCampaign campaign,
                                                                       List<EdmUmailPreparedTask> preparedTasks,
                                                                       EdmUmailSendTaskParam sendTaskParam,
                                                                       Date sendTime) {
        List<EdmUmailCampaignTask> createdTasks = new ArrayList<>();
        for (EdmUmailPreparedTask preparedTask : preparedTasks) {
            if (preparedTask == null) {
                continue;
            }
            if (preparedTask.getRealRecipientCount() != null && preparedTask.getRealRecipientCount() <= 0) {
                EdmUmailCampaignTask localTask = buildTaskEntity(campaign, preparedTask);
                cleanupRemoteResources(preparedTask.getUmailListId(), preparedTask.getUmailTplId());
                localTask.setUmailListId(null);
                localTask.setUmailTplId(null);
                localTask.setSendStatus(EdmUmailSendStatusEnum.SEND_FINISHED.getCode());
                localTask.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.SETTLED.getKey());
                localTask.setBillingTime(new Date());
                campaignTaskMapper.insert(localTask);
                createdTasks.add(localTask);
                continue;
            }

            Long umailTaskId = edmUmailApiClientService.taskAdd(
                    preparedTask.getTaskName(),
                    preparedTask.getUmailTplId(),
                    preparedTask.getUmailListId(),
                    campaign,
                    sendTaskParam,
                    preparedTask.getSenderName(),
                    preparedTask.getReplyAddress(),
                    1,
                    sendTime
            );
            JSONObject taskInfo = edmUmailApiClientService.taskDetail(umailTaskId);
            EdmUmailCampaignTask task = buildTaskEntity(campaign, preparedTask);
            task.setUmailTaskId(umailTaskId);
            task.setTaskIdent(resolveTaskIdent(taskInfo));
            task.setSendStatus(resolveTaskSendStatus(taskInfo));
            campaignTaskMapper.insert(task);
            createdTasks.add(task);
        }
        return createdTasks;
    }

    /**
     * 构建本地任务实体，统一回填冻结与结算字段
     */
    private EdmUmailCampaignTask buildTaskEntity(EdmUmailCampaign campaign, EdmUmailPreparedTask preparedTask) {
        EdmUmailCampaignTask task = new EdmUmailCampaignTask();
        task.setTenantId(campaign.getTenantId());
        task.setCampaignId(preparedTask.getCampaignId());
        task.setTemplateId(preparedTask.getTemplateId());
        task.setGroupId(preparedTask.getGroupId());
        task.setUmailListId(preparedTask.getUmailListId());
        task.setUmailTplId(preparedTask.getUmailTplId());
        task.setBatchNo(preparedTask.getBatchNo());
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey());
        task.setPlanCount(preparedTask.getPlanCount());
        task.setRealRecipientCount(preparedTask.getRealRecipientCount());
        task.setTemplateSizeKb(preparedTask.getTemplateSizeKb());
        task.setPointsPerMail(preparedTask.getPointsPerMail());
        task.setReservedCost(preparedTask.getReservedCost());
        task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.FROZEN.getKey());
        task.setSendCount(0);
        Date now = new Date();
        task.setCreateTime(now);
        task.setUpdateTime(now);
        return task;
    }

    /**
     * 构建本地任务计划，只落库切片和本地状态
     */
    private EdmUmailCampaignTask buildLocalTaskPlanEntity(EdmUmailCampaign campaign, EdmUmailCampaignTemplate template,
                                                          Long groupId, Integer batchNo, int planCount,
                                                          int memberStartIndex, int memberEndIndex) {
        EdmUmailCampaignTask task = new EdmUmailCampaignTask();
        task.setId(IdWorker.getId());
        task.setTenantId(campaign.getTenantId());
        task.setCampaignId(campaign.getId());
        task.setTemplateId(template.getId());
        task.setGroupId(groupId);
        task.setBatchNo(batchNo != null ? batchNo : 1);
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.WAITING.getKey());
        task.setMemberStartIndex(memberStartIndex);
        task.setMemberEndIndex(memberEndIndex);
        task.setPlanCount(planCount);
        task.setSendCount(0);
        task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.PENDING.getKey());
        Date now = new Date();
        task.setCreateTime(now);
        task.setUpdateTime(now);
        return task;
    }

    /**
     * 任务启动失败后的远程资源与额度回滚
     */
    private void rollbackPreparedTasks(EdmUmailCampaign campaign, List<EdmUmailPreparedTask> preparedTasks,
                                       List<EdmUmailPreparedTask> frozenTasks,
                                       List<EdmUmailCampaignTask> createdTasks,
                                       boolean activationAttempted) {
        cancelCreatedTasks(createdTasks);
        releasePreparedTasks(campaign, frozenTasks);
        if (!activationAttempted) {
            deleteCreatedTaskRecords(createdTasks);
            cleanupPreparedResources(preparedTasks);
        }
    }

    /**
     * 任务创建成功后，将冻结日志备注绑定到真实 taskId
     */
    private void bindPreparedQuotaLogsToCreatedTasks(EdmUmailCampaign campaign, List<EdmUmailPreparedTask> preparedTasks,
                                                     List<EdmUmailCampaignTask> createdTasks) {
        if (campaign == null || campaign.getTenantId() == null
                || CollUtil.isEmpty(preparedTasks) || CollUtil.isEmpty(createdTasks)) {
            return;
        }
        int bindSize = Math.min(preparedTasks.size(), createdTasks.size());
        for (int i = 0; i < bindSize; i++) {
            EdmUmailPreparedTask preparedTask = preparedTasks.get(i);
            EdmUmailCampaignTask createdTask = createdTasks.get(i);
            if (preparedTask == null || createdTask == null || createdTask.getId() == null
                    || preparedTask.getReservedCost() == null || preparedTask.getReservedCost() <= 0) {
                continue;
            }
            String taskRemark = buildTaskQuotaRemark(campaign, createdTask.getId());
            if (StrUtil.isBlank(taskRemark)) {
                continue;
            }
            Long freezeLogId = preparedTask.getFreezeLogId();
            if (freezeLogId == null) {
                String preparedRemark = buildPreparedQuotaRemark(campaign, preparedTask);
                TenantEmailMarketingQuotaLog freezeLog =
                        tenantEmailMarketingQuotaLogService.findLatestFreezeLog(campaign.getTenantId(), preparedRemark);
                if (freezeLog != null) {
                    freezeLogId = freezeLog.getLogId();
                    preparedTask.setFreezeLogId(freezeLogId);
                }
            }
            if (freezeLogId == null) {
                log.warn("UMail冻结日志绑定task备注失败，未找到冻结日志: campaignId={}, taskId={}",
                        campaign.getId(), createdTask.getId());
                continue;
            }
            if (!tenantEmailMarketingQuotaLogService.updateRemarkById(freezeLogId, taskRemark)) {
                log.warn("UMail冻结日志回填task备注失败: campaignId={}, taskId={}, freezeLogId={}",
                        campaign.getId(), createdTask.getId(), freezeLogId);
            }
        }
    }

    /**
     * 任务冻结日志备注
     */
    private String buildPreparedQuotaRemark(EdmUmailCampaign campaign, EdmUmailPreparedTask preparedTask) {
        if (campaign == null || preparedTask == null) {
            return null;
        }
        return campaign.getName() + " - " + preparedTask.getTaskName();
    }

    /**
     * 统一真实任务额度日志备注，便于冻结、结算、消耗三类日志对齐
     */
    public String buildTaskQuotaRemark(EdmUmailCampaign campaign, Long taskId) {
        if (campaign == null || taskId == null) {
            return null;
        }
        return campaign.getName() + " - task:" + taskId;
    }

    /**
     * 预构建链路同样属于后台自动处理，统一记录系统操作人与活动机构
     */
    private TenantEmailMarketingQuotaOperateContext buildQuotaOperateContext(EdmUmailCampaign campaign) {
        if (campaign == null) {
            return null;
        }
        return TenantEmailMarketingQuotaOperateContext.system(campaign.getTenantId(), campaign.getOrgId(), campaign.getName());
    }

    /**
     * 组装 UMail 任务名称
     */
    private String buildTaskName(EdmUmailCampaign campaign, EdmUmailCampaignTemplate template, Long groupId) {
        return campaign.getName() + "_" + template.getName() + "_" + (groupId != null ? groupId : "自定义");
    }

    /**
     * 按模板当前内容预估单封营销点数，作为前置冻结口径
     */
    private int estimateTemplatePointsPerEmail(EdmUmailCampaignTemplate template) {
        if (template == null || StrUtil.isBlank(template.getContent())) {
            return 1;
        }
        int contentBytes = template.getContent().getBytes(StandardCharsets.UTF_8).length;
        long templateSizeKb = (long) Math.ceil(contentBytes / 1024D);
        return calculatePointsPerMail(templateSizeKb);
    }

    /**
     * 冻结回滚后将任务结算状态恢复为待结算
     */
    private void resetFrozenTaskBillingStatus(List<EdmUmailCampaignTask> localTasks) {
        if (CollUtil.isEmpty(localTasks)) {
            return;
        }
        for (EdmUmailCampaignTask task : localTasks) {
            if (task == null) {
                continue;
            }
            task.setBillingStatus(EdmUmailCampaignTaskBillingStatusEnum.PENDING.getKey());
        }
    }

    /**
     * 根据真实模板大小换算单封营销点数
     */
    private int calculatePointsPerMail(long templateSizeKb) {
        if (templateSizeKb <= 0) {
            return 1;
        }
        return (int) Math.max(1L, (long) Math.ceil(templateSizeKb / 100D));
    }

    /**
     * 从 UMail 响应中提取长整型数值
     */
    private long resolveLongValue(JSONObject jsonObject, String key) {
        if (jsonObject == null || StrUtil.isBlank(key)) {
            return 0L;
        }
        Long value = jsonObject.getLong(key);
        return value == null ? 0L : value;
    }

    /**
     * 提取任务批次号
     */
    private String resolveTaskIdent(JSONObject taskInfo) {
        if (taskInfo == null) {
            return null;
        }
        String taskIdent = taskInfo.getString("sn");
        if (StrUtil.isBlank(taskIdent)) {
            taskIdent = taskInfo.getString("ident");
        }
        if (StrUtil.isBlank(taskIdent)) {
            taskIdent = taskInfo.getString("task_ident");
        }
        return taskIdent;
    }

    /**
     * 提取任务发送状态，兼容 UMail 文档中的 send_status / send_satus 拼写
     */
    private Integer resolveTaskSendStatus(JSONObject taskInfo) {
        if (taskInfo == null) {
            return 1;
        }
        Integer sendStatus = taskInfo.getInteger("send_status");
        if (sendStatus == null) {
            sendStatus = taskInfo.getInteger("send_satus");
        }
        if (sendStatus == null) {
            sendStatus = taskInfo.getInteger("status");
        }
        return sendStatus == null ? 1 : sendStatus;
    }

    /**
     * 本地任务上次失败后，下一次重试前先按发送日期反查UMail任务，避免重复创建
     */
    public boolean tryBindExistingUmailTaskBeforeRetry(EdmUmailCampaign campaign, EdmUmailCampaignTask task) {
        if (campaign == null || task == null) {
            return false;
        }
        if (!shouldQueryExistingUmailTaskBeforeRetry(task)) {
            return false;
        }
        log.info("UMail任务重试前准备反查远端任务: campaignId={}, taskId={}, dispatchExceptionCount={}, umailTaskId={}, umailListId={}, umailTplId={}",
                campaign.getId(), task.getId(), task.getDispatchExceptionCount(), task.getUmailTaskId(),
                task.getUmailListId(), task.getUmailTplId());
        Date queryDate = resolveTaskSendTime(campaign);
        List<JSONObject> matchedTaskInfos = edmUmailApiClientService.listTaskByDate(queryDate).stream()
                .filter(taskInfo -> isRetryMatchedUmailTask(taskInfo, task))
                .sorted((left, right) -> Long.compare(resolveLongValue(left, "id"), resolveLongValue(right, "id")))
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(matchedTaskInfos)) {
            return false;
        }
        if (matchedTaskInfos.size() > 1) {
            String candidateTaskIds = matchedTaskInfos.stream()
                    .map(taskInfo -> String.valueOf(resolveLongValue(taskInfo, "id")))
                    .collect(Collectors.joining(","));
            log.warn("UMail任务重试前反查命中多条远端任务，默认回填最早任务: campaignId={}, taskId={}, umailListId={}, umailTplId={}, candidateTaskIds={}",
                    campaign.getId(), task.getId(), task.getUmailListId(), task.getUmailTplId(), candidateTaskIds);
        }
        JSONObject matchedTaskInfo = matchedTaskInfos.get(0);
        Long umailTaskId = matchedTaskInfo.getLong("id");
        if (umailTaskId == null || umailTaskId <= 0) {
            return false;
        }
        JSONObject detailTaskInfo = null;
        try {
            detailTaskInfo = edmUmailApiClientService.taskDetail(umailTaskId);
        } catch (Exception e) {
            log.warn("UMail任务重试前反查已命中远端任务，但补查详情失败，继续使用列表结果回填: campaignId={}, taskId={}, umailTaskId={}",
                    campaign.getId(), task.getId(), umailTaskId, e);
        }
        JSONObject resolvedTaskInfo = detailTaskInfo == null ? matchedTaskInfo : detailTaskInfo;
        String taskIdent = resolveTaskIdent(resolvedTaskInfo);
        if (StrUtil.isBlank(taskIdent)) {
            taskIdent = resolveTaskIdent(matchedTaskInfo);
        }
        task.setUmailTaskId(umailTaskId);
        task.setTaskIdent(taskIdent);
        task.setSendStatus(resolveTaskSendStatus(resolvedTaskInfo));
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey());
        log.info("UMail任务重试前反查命中远端任务，跳过重复创建: campaignId={}, taskId={}, umailTaskId={}",
                campaign.getId(), task.getId(), umailTaskId);
        return true;
    }

    /**
     * 仅名单、模板已准备完成且历史有异常的任务，下一次重试前才需要反查远端任务
     */
    private boolean shouldQueryExistingUmailTaskBeforeRetry(EdmUmailCampaignTask task) {
        if (task == null) {
            return false;
        }
        return task.getDispatchExceptionCount() != null
                && task.getDispatchExceptionCount() > 0
                && task.getUmailTaskId() == null
                && task.getUmailListId() != null
                && task.getUmailTplId() != null;
    }

    /**
     * 按名单和模板匹配本地任务对应的远端任务
     */
    private boolean isRetryMatchedUmailTask(JSONObject taskInfo, EdmUmailCampaignTask localTask) {
        if (taskInfo == null || localTask == null) {
            return false;
        }
        return containsUmailId(taskInfo.get("list_id"), localTask.getUmailListId())
                && containsUmailId(taskInfo.get("tpl_id"), localTask.getUmailTplId());
    }

    /**
     * UMail任务列表中的模板、名单字段可能是单值或逗号分隔，这里统一兼容
     */
    private boolean containsUmailId(Object rawValue, Long expectedId) {
        if (expectedId == null || rawValue == null) {
            return false;
        }
        if (rawValue instanceof Number) {
            return expectedId.equals(((Number) rawValue).longValue());
        }
        List<String> valueList = StrUtil.splitTrim(String.valueOf(rawValue), ',');
        if (CollUtil.isEmpty(valueList)) {
            return false;
        }
        for (String value : valueList) {
            if (StrUtil.isBlank(value)) {
                continue;
            }
            try {
                if (expectedId.equals(Long.parseLong(value))) {
                    return true;
                }
            } catch (NumberFormatException e) {
                log.warn("UMail任务列表字段解析失败: rawValue={}, expectedId={}", rawValue, expectedId);
            }
        }
        return false;
    }

    /**
     * 清理远程模板与联系人分类
     */
    public void cleanupRemoteResources(Long umailListId, Long umailTplId) {
        if (umailTplId != null) {
            try {
                edmUmailApiClientService.templateDel(umailTplId);
            } catch (Exception e) {
                log.warn("删除UMail模板失败: tplId={}", umailTplId, e);
            }
        }
        if (umailListId != null) {
            try {
                edmUmailApiClientService.mailListDel(umailListId);
            } catch (Exception e) {
                log.warn("删除UMail联系人分类失败: listId={}", umailListId, e);
            }
        }
    }

    /**
     * 为本地任务上传联系人分类，并回填真实待发人数
     */
    public void prepareLocalTaskMailList(EdmUmailCampaign campaign, EdmUmailCampaignTemplate template,
                                         EdmUmailCampaignTask task, List<EdmUmailCampaignGroupMember> members) {
        List<EdmUmailCampaignGroupMember> distinctMembers = recipientSupportService.distinctMembersByMail(members);
        if (CollUtil.isEmpty(distinctMembers)) {
            task.setRealRecipientCount(0L);
            return;
        }
        String taskName = buildTaskName(campaign, template, task.getGroupId());
        List<EdmUmailCampaignVariableConfig> variableConfigs = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .eq(EdmUmailCampaignVariableConfig::getTemplateId, template.getId()));
        variableConfigs = EdmUmailTemplateVariableSupport.supplementCampaignVariableConfigs(
                template.getSubject(), template.getContent(), variableConfigs);
        Long umailListId = edmUmailApiClientService.mailListAdd(taskName);
        if (CollUtil.isNotEmpty(variableConfigs)) {
            importRecipientsWithVariables(umailListId, distinctMembers, variableConfigs, template.getSenderName());
        } else {
            List<String> emails = distinctMembers.stream()
                    .map(member -> StrUtil.trim(member.getMail()))
                    .collect(Collectors.toList());
            int batchSize = 1000;
            for (int i = 0; i < emails.size(); i += batchSize) {
                List<String> batch = emails.subList(i, Math.min(i + batchSize, emails.size()));
                edmUmailApiClientService.mailListAddAddress(umailListId, batch);
            }
        }
        JSONObject mailListDetail = edmUmailApiClientService.waitMailListReady(umailListId);
        task.setUmailListId(umailListId);
        task.setRealRecipientCount(resolveLongValue(mailListDetail, "count_real"));
    }

    /**
     * 为本地任务上传模板，并回填模板大小和预估扣点
     */
    public void prepareLocalTaskTemplate(EdmUmailCampaign campaign, EdmUmailCampaignTemplate template,
                                         EdmUmailCampaignTask task) {
        List<EdmUmailCampaignVariableConfig> variableConfigs = variableConfigMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignVariableConfig>()
                        .eq(EdmUmailCampaignVariableConfig::getTemplateId, template.getId()));
        variableConfigs = EdmUmailTemplateVariableSupport.supplementCampaignVariableConfigs(
                template.getSubject(), template.getContent(), variableConfigs);
        String subject = StrUtil.isNotBlank(template.getSubject()) ? template.getSubject() : campaign.getName();
        String content = template.getContent();
        if (CollUtil.isNotEmpty(variableConfigs)) {
            subject = recipientSupportService.replaceVariablePlaceholders(subject, variableConfigs);
            content = recipientSupportService.replaceVariablePlaceholders(content, variableConfigs);
        }
        content = normalizeTemplateHtmlForUmail(content);
        Long umailTplId = edmUmailApiClientService.templateAdd(template.getName(), subject, content);
        List<BizFileResp> attachmentFiles = resolveTemplateAttachmentFiles(template.getId(), template.getTemplateId());
//        uploadTemplateAttachments(umailTplId, attachmentFiles);
        JSONObject templateStatus = edmUmailApiClientService.waitTemplateStatusReady(umailTplId);
        long templateSizeKb = Math.max(resolveLongValue(templateStatus, "size"), 0L);
        int pointsPerMail = calculatePointsPerMail(templateSizeKb);
        long realRecipientCount = task.getRealRecipientCount() == null ? 0L : task.getRealRecipientCount();
        task.setUmailTplId(umailTplId);
        task.setTemplateSizeKb(templateSizeKb);
        if (!isTaskQuotaFrozen(task)) {
            task.setPointsPerMail(pointsPerMail);
            task.setReservedCost(realRecipientCount * pointsPerMail);
        }
    }

    /**
     * 基于本地任务创建真正的UMail任务
     */
    public void createUmailTaskFromLocalTask(EdmUmailCampaign campaign, EdmUmailCampaignTemplate template,
                                             EdmUmailCampaignTask task, EdmUmailSendTaskParam sendTaskParam,
                                             Integer sendStatus, Date sendTime) {
        Long umailTaskId = edmUmailApiClientService.taskAdd(
                buildTaskName(campaign, template, task.getGroupId()),
                task.getUmailTplId(),
                task.getUmailListId(),
                campaign,
                sendTaskParam,
                template.getSenderName(),
                template.getReplyAddress(),
                sendStatus,
                sendTime
        );
        JSONObject taskInfo = edmUmailApiClientService.taskDetail(umailTaskId);
        task.setUmailTaskId(umailTaskId);
        task.setTaskIdent(resolveTaskIdent(taskInfo));
        task.setSendStatus(resolveTaskSendStatus(taskInfo));
        task.setLocalStatus(EdmUmailCampaignTaskLocalStatusEnum.DONE.getKey());
    }

    /**
     * 保存指定域名关联（域名范围为指定域名时）
     */
    public void saveDomains(Long campaignId, Long tenantId, EdmUmailCampaignSendSettingReq req) {
        if (!Objects.equals(req.getDomainScope(), EdmUmailDomainScopeEnum.SPECIFIED.getKey())
                || CollUtil.isEmpty(req.getDomainIds())) {
            return;
        }
        for (Long domainId : req.getDomainIds()) {
            EdmUmailCampaignDomain campaignDomain = new EdmUmailCampaignDomain();
            campaignDomain.setCampaignId(campaignId);
            campaignDomain.setDomainId(domainId);
            campaignDomain.setTenantId(tenantId);
            campaignDomainMapper.insert(campaignDomain);
        }
    }

    /**
     * 保存指定账号关联（账号范围为指定账号时）
     */
    public void saveAccounts(Long campaignId, Long tenantId, EdmUmailCampaignSendSettingReq req) {
        if (!Objects.equals(req.getAccountScope(), EdmUmailAccountScopeEnum.SPECIFIED.getKey())
                || CollUtil.isEmpty(req.getAccountIds())) {
            return;
        }
        for (Long accountId : req.getAccountIds()) {
            EdmUmailCampaignAccount campaignAccount = new EdmUmailCampaignAccount();
            campaignAccount.setCampaignId(campaignId);
            campaignAccount.setAccountId(accountId);
            campaignAccount.setTenantId(tenantId);
            campaignAccountMapper.insert(campaignAccount);
        }
    }

    /**
     * 解析活动的域名ID列表
     * 全部域名：动态查询该类型下所有域名
     * 指定域名：从明细表读取
     */
    public List<Long> resolveDomainIds(EdmUmailCampaign campaign) {
        if (Objects.equals(campaign.getDomainScope(), EdmUmailDomainScopeEnum.ALL.getKey())) {
            LambdaQueryWrapper<EdmUmailDomain> wrapper = new LambdaQueryWrapper<>();
            if (EdmUmailDomainTypeEnum.getByKey(campaign.getDomainType()) != null) {
                wrapper.eq(EdmUmailDomain::getDomainType, campaign.getDomainType());
            }
            return edmUmailDomainMapper.selectList(wrapper).stream()
                    .map(EdmUmailDomain::getId)
                    .collect(Collectors.toList());
        }
        if (Objects.equals(campaign.getDomainScope(), EdmUmailDomainScopeEnum.SPECIFIED.getKey())) {
            return campaignDomainMapper.selectList(
                            new LambdaQueryWrapper<EdmUmailCampaignDomain>()
                                    .eq(EdmUmailCampaignDomain::getCampaignId, campaign.getId())
                                    .orderByAsc(EdmUmailCampaignDomain::getId))
                    .stream()
                    .map(EdmUmailCampaignDomain::getDomainId)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /**
     * 解析活动的账号ID列表
     * 全部账号：根据已解析的域名ID查询所有账号
     * 指定账号：从明细表读取
     */
    public List<Long> resolveAccountIds(EdmUmailCampaign campaign, List<Long> domainIds) {
        if (Objects.equals(campaign.getAccountScope(), EdmUmailAccountScopeEnum.ALL.getKey())) {
            if (CollUtil.isEmpty(domainIds)) {
                return Collections.emptyList();
            }
            return edmUmailAccountMapper.selectList(
                            new LambdaQueryWrapper<EdmUmailAccount>()
                                    .in(EdmUmailAccount::getDomainId, domainIds)
                                    .orderByAsc(EdmUmailAccount::getDomainId, EdmUmailAccount::getId))
                    .stream()
                    .map(EdmUmailAccount::getId)
                    .collect(Collectors.toList());
        }
        if (Objects.equals(campaign.getAccountScope(), EdmUmailAccountScopeEnum.SPECIFIED.getKey())) {
            return campaignAccountMapper.selectList(
                            new LambdaQueryWrapper<EdmUmailCampaignAccount>()
                                    .eq(EdmUmailCampaignAccount::getCampaignId, campaign.getId())
                                    .orderByAsc(EdmUmailCampaignAccount::getId))
                    .stream()
                    .map(EdmUmailCampaignAccount::getAccountId)
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    /**
     * 批量保存关联模板及变量配置
     */
    public void saveTemplates(Long campaignId, List<EdmUmailCampaignTemplateReq> templates, SimpleUserInfo user) {
        List<EdmUmailCampaignTemplate> templateList = new ArrayList<>();
        List<EdmUmailCampaignVariableConfig> variableList = new ArrayList<>();

        for (int i = 0; i < templates.size(); i++) {
            EdmUmailCampaignTemplateReq templateReq = templates.get(i);
            Long templateId = IdWorker.getId();
            EdmUmailCampaignTemplate template = new EdmUmailCampaignTemplate();
            template.setId(templateId);
            template.setCampaignId(campaignId);
            template.setTemplateId(resolveTemplateSourceId(template, templateReq));
            template.setName(StrUtil.blankToDefault(StrUtil.trim(templateReq.getName()), "模板" + (i + 1)));
            template.setSubject(StrUtil.trim(templateReq.getSubject()));
            template.setSenderName(StrUtil.trim(templateReq.getSenderName()));
            template.setReplyAddress(StrUtil.trim(templateReq.getReplyAddress()));
            template.setContent(templateReq.getContent());
            template.setAbSendRatio(templateReq.getAbSendRatio());
            template.setOptimizeStatus(TEMPLATE_OPTIMIZE_ACTIVE);
            template.setTenantId(user.getTenantId());
            templateList.add(template);

            variableList.addAll(EdmUmailTemplateVariableSupport.buildCampaignVariableConfigs(
                    templateReq.getSubject(), templateReq.getContent(), templateReq.getVariables(), templateId, user.getTenantId()));
        }

        campaignTemplateMapper.insert(templateList);
        if (CollUtil.isNotEmpty(variableList)) {
            variableConfigMapper.insert(variableList);
        }
    }

    /**
     * 增量保存活动模板及变量
     */
    public void saveOrUpdateTemplates(Long campaignId, List<EdmUmailCampaignTemplateReq> templates, SimpleUserInfo user) {
        List<EdmUmailCampaignTemplate> currentTemplates = campaignTemplateMapper.selectList(
                new LambdaQueryWrapper<EdmUmailCampaignTemplate>()
                        .eq(EdmUmailCampaignTemplate::getCampaignId, campaignId)
                        .orderByAsc(EdmUmailCampaignTemplate::getId));
        Map<Long, EdmUmailCampaignTemplate> currentTemplateMap = currentTemplates.stream()
                .collect(Collectors.toMap(EdmUmailCampaignTemplate::getId, template -> template));
        List<EdmUmailCampaignTemplate> insertTemplates = new ArrayList<>();
        List<EdmUmailCampaignVariableConfig> insertVariables = new ArrayList<>();
        List<Long> keepTemplateIds = new ArrayList<>();
        List<Long> rebuildVariableTemplateIds = new ArrayList<>();

        for (int i = 0; i < templates.size(); i++) {
            EdmUmailCampaignTemplateReq templateReq = templates.get(i);
            Long campaignTemplateId = templateReq.getId();
            EdmUmailCampaignTemplate template = campaignTemplateId == null ? null : currentTemplateMap.get(campaignTemplateId);
            if (campaignTemplateId != null && template == null) {
                throw new ServiceException(EdmUmailErrorCode.CAMPAIGN_TEMPLATE_RECORD_INVALID);
            }
            if (template == null) {
                template = new EdmUmailCampaignTemplate();
                template.setId(IdWorker.getId());
                template.setCampaignId(campaignId);
                template.setTenantId(user.getTenantId());
                fillTemplateByReq(template, templateReq, i);
                insertTemplates.add(template);
            } else {
                fillTemplateByReq(template, templateReq, i);
                campaignTemplateMapper.updateById(template);
            }
            keepTemplateIds.add(template.getId());
            rebuildVariableTemplateIds.add(template.getId());
            insertVariables.addAll(EdmUmailTemplateVariableSupport.buildCampaignVariableConfigs(
                    templateReq.getSubject(), templateReq.getContent(), templateReq.getVariables(), template.getId(), user.getTenantId()));
        }

        if (CollUtil.isNotEmpty(insertTemplates)) {
            campaignTemplateMapper.insert(insertTemplates);
        }

        if (CollUtil.isNotEmpty(rebuildVariableTemplateIds)) {
            variableConfigMapper.physicalDeleteByTemplateIds(rebuildVariableTemplateIds);
        }
        if (CollUtil.isNotEmpty(insertVariables)) {
            variableConfigMapper.insert(insertVariables);
        }

        // 同步每个模板的附件关系
        for (EdmUmailCampaignTemplateReq templateReq : templates) {
            Long tplId = templateReq.getId();
            // 新增模板的ID在前面已设置到keepTemplateIds中，按索引对应取出
            if (tplId == null) {
                continue;
            }
            BizFileReq fileReq = templateReq.getFileReq();
            if (fileReq != null) {
                fileReq.setObjType(FileObjTypeEnum.UMAIL_CAMPAIGN_TPL_CONTENT.getObjType());
                sysFileService.updateFileRelated(fileReq, tplId);
            }
        }
        // 新增模板可能还没有ID回填到req中，需单独处理
        for (int i = 0; i < templates.size(); i++) {
            EdmUmailCampaignTemplateReq templateReq = templates.get(i);
            if (templateReq.getId() != null) {
                continue;
            }
            // 新增模板的ID在keepTemplateIds中按顺序对应
            Long newTplId = keepTemplateIds.get(i);
            BizFileReq fileReq = templateReq.getFileReq();
            if (fileReq != null) {
                fileReq.setObjType(FileObjTypeEnum.UMAIL_CAMPAIGN_TPL_CONTENT.getObjType());
                sysFileService.updateFileRelated(fileReq, newTplId);
            }
        }

        Set<Long> keepTemplateIdSet = new HashSet<>(keepTemplateIds);
        List<Long> deleteTemplateIds = currentTemplates.stream()
                .map(EdmUmailCampaignTemplate::getId)
                .filter(templateId -> !keepTemplateIdSet.contains(templateId))
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(deleteTemplateIds)) {
            // 删除被移除模板的附件关联
            sysFileService.deleteFileByObjIds(deleteTemplateIds);
            variableConfigMapper.physicalDeleteByTemplateIds(deleteTemplateIds);
            campaignTemplateMapper.deleteBatchIds(deleteTemplateIds);
        }
    }

    private void fillTemplateByReq(EdmUmailCampaignTemplate template, EdmUmailCampaignTemplateReq templateReq, int index) {
        template.setTemplateId(resolveTemplateSourceId(template, templateReq));
        template.setName(StrUtil.blankToDefault(StrUtil.trim(templateReq.getName()), "模板" + (index + 1)));
        template.setSubject(StrUtil.trim(templateReq.getSubject()));
        template.setSenderName(StrUtil.trim(templateReq.getSenderName()));
        template.setReplyAddress(StrUtil.trim(templateReq.getReplyAddress()));
        template.setContent(templateReq.getContent());
        template.setAbSendRatio(templateReq.getAbSendRatio());
        template.setOptimizeStatus(TEMPLATE_OPTIMIZE_ACTIVE);
    }

    /**
     * 兼容前端未回传来源模板ID的场景：
     * 1. 优先使用前端传入的来源模板ID
     * 2. 前端未传来源模板ID时，回落到活动模板自身ID，表示当前为自定义模板
     */
    private Long resolveTemplateSourceId(EdmUmailCampaignTemplate template, EdmUmailCampaignTemplateReq templateReq) {
        if (templateReq != null && templateReq.getTemplateId() != null) {
            return templateReq.getTemplateId();
        }
        if (templateReq != null && templateReq.getId() != null) {
            return templateReq.getId();
        }
        return template == null ? null : template.getId();
    }

    /**
     * 生成模板总配额，最后一个模板兜底剩余人数，确保总数与比例一致
     */
    public Map<Long, Integer> buildTemplateQuotaMap(List<EdmUmailCampaignTemplate> templates,
                                                    long totalRecipients, boolean abEnabled) {
        Map<Long, Integer> templateQuotaMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(templates) || totalRecipients <= 0) {
            return templateQuotaMap;
        }
        if (!abEnabled) {
            templateQuotaMap.put(templates.get(0).getId(), (int) totalRecipients);
            return templateQuotaMap;
        }

        int assignedCount = 0;
        for (int i = 0; i < templates.size(); i++) {
            EdmUmailCampaignTemplate template = templates.get(i);
            int templateCount;
            if (i == templates.size() - 1) {
                templateCount = (int) totalRecipients - assignedCount;
            } else {
                templateCount = (int) (totalRecipients * template.getAbSendRatio() / 100);
                assignedCount += templateCount;
            }
            templateQuotaMap.put(template.getId(), templateCount);
        }
        return templateQuotaMap;
    }

    /**
     * 按模板比例拆分收件人，AB关闭时全部归入首个模板
     */
    public Map<Long, List<EdmUmailCampaignGroupMember>> splitMembersByTemplate(
            List<EdmUmailCampaignGroupMember> members,
            List<EdmUmailCampaignTemplate> templates,
            boolean abEnabled) {
        Map<Long, List<EdmUmailCampaignGroupMember>> templateMemberMap = new LinkedHashMap<>();
        List<EdmUmailCampaignGroupMember> distinctMembers = recipientSupportService.distinctMembersByMail(members);
        if (CollUtil.isEmpty(distinctMembers) || CollUtil.isEmpty(templates)) {
            return templateMemberMap;
        }
        if (!abEnabled) {
            templateMemberMap.put(templates.get(0).getId(), distinctMembers);
            return templateMemberMap;
        }

        int total = distinctMembers.size();
        int startIndex = 0;
        for (int i = 0; i < templates.size(); i++) {
            EdmUmailCampaignTemplate template = templates.get(i);
            int endIndex;
            if (i == templates.size() - 1) {
                endIndex = total;
            } else {
                endIndex = Math.min(total, startIndex + total * template.getAbSendRatio() / 100);
            }
            templateMemberMap.put(template.getId(), new ArrayList<>(distinctMembers.subList(startIndex, endIndex)));
            startIndex = endIndex;
        }
        return templateMemberMap;
    }

}
