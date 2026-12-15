package com.huake.erp.edm.service.umail;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.base.msg.EdmUmailErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.umail.EdmUmailCampaign;
import com.huake.erp.model.edm.enums.umail.EdmUmailAccountScopeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainScopeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailDomainTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailSendTimeTypeEnum;
import com.huake.erp.model.edm.enums.umail.EdmUmailYesNoEnum;
import com.huake.erp.model.edm.vo.umail.req.EdmUmailCampaignSendSettingReq;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * UMail营销活动发送设置支撑服务
 *
 * @author 杨海生
 * @since 2026-04-03
 */
@Service
public class EdmUmailCampaignSendSettingSupportService {

    @Resource
    private EdmUmailCampaignDispatchSupportService dispatchSupportService;

    @Resource
    private EdmUmailCampaignTimeZoneService timeZoneService;

    /**
     * 规范化发送设置请求
     */
    public void normalizeSendSettingReq(EdmUmailCampaignSendSettingReq req, Integer abEnabled) {
        if (req == null) {
            return;
        }
        req.setRecipientTimeZone(StrUtil.trim(req.getRecipientTimeZone()));
        req.setSmartOptimizeEnabled(EdmUmailYesNoEnum.normalize(req.getSmartOptimizeEnabled()));
        if (req.getSendTimeType() == null) {
            req.setSendTimeType(EdmUmailSendTimeTypeEnum.IMMEDIATE.getKey());
        }
        if (Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.IMMEDIATE.getKey())) {
            req.setSendTime(null);
            req.setDelayPeriod(null);
            req.setRecipientTimeZone(null);
        } else if (Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())) {
            req.setDelayPeriod(null);
        } else if (Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            req.setSendTime(null);
            req.setRecipientTimeZone(null);
        }
        if (!EdmUmailYesNoEnum.isYes(abEnabled)) {
            req.setSmartOptimizeEnabled(EdmUmailYesNoEnum.NO.getKey());
            req.setSmartEvaluateCount(null);
            req.setSmartKeepTemplateCount(null);
        } else if (!EdmUmailYesNoEnum.isYes(req.getSmartOptimizeEnabled())) {
            req.setSmartOptimizeEnabled(EdmUmailYesNoEnum.NO.getKey());
            req.setSmartEvaluateCount(null);
            req.setSmartKeepTemplateCount(null);
        }
        req.setDomainIds(normalizeIdList(req.getDomainIds()));
        req.setAccountIds(normalizeIdList(req.getAccountIds()));
        if (Objects.equals(req.getDomainType(), EdmUmailDomainTypeEnum.SYSTEM.getKey())) {
            req.setDomainScope(EdmUmailDomainScopeEnum.ALL.getKey());
            req.setAccountScope(EdmUmailAccountScopeEnum.ALL.getKey());
            req.setDomainIds(Collections.emptyList());
            req.setAccountIds(Collections.emptyList());
            return;
        }
        if (!Objects.equals(req.getDomainScope(), EdmUmailDomainScopeEnum.SPECIFIED.getKey())) {
            req.setDomainIds(Collections.emptyList());
        }
        if (!Objects.equals(req.getAccountScope(), EdmUmailAccountScopeEnum.SPECIFIED.getKey())) {
            req.setAccountIds(Collections.emptyList());
        }
    }

    /**
     * 校验发送账号配置
     */
    public BaseResult<Void> validateSendAccountConfig(EdmUmailCampaignSendSettingReq req, boolean draft) {
        if (req == null || req.getDomainType() == null) {
            return draft ? BaseResult.ofSuccess() : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        EdmUmailDomainTypeEnum domainTypeEnum = EdmUmailDomainTypeEnum.getByKey(req.getDomainType());
        if (domainTypeEnum == null) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        if (EdmUmailDomainTypeEnum.SYSTEM.equals(domainTypeEnum)) {
            return BaseResult.ofSuccess();
        }
        EdmUmailDomainScopeEnum domainScopeEnum = EdmUmailDomainScopeEnum.getByKey(req.getDomainScope());
        if (domainScopeEnum == null) {
            return draft ? BaseResult.ofSuccess() : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        EdmUmailAccountScopeEnum accountScopeEnum = EdmUmailAccountScopeEnum.getByKey(req.getAccountScope());
        if (accountScopeEnum == null) {
            return draft ? BaseResult.ofSuccess() : BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCOUNT_CONFIG_INVALID);
        }
        if (EdmUmailDomainScopeEnum.SPECIFIED.equals(domainScopeEnum) && CollUtil.isEmpty(req.getDomainIds())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DOMAIN_CONFIG_INVALID);
        }
        if (EdmUmailAccountScopeEnum.SPECIFIED.equals(accountScopeEnum) && CollUtil.isEmpty(req.getAccountIds())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_ACCOUNT_CONFIG_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验发送设置
     */
    public BaseResult<Void> validateSendSettingConfig(EdmUmailCampaignSendSettingReq req,
                                                      Integer abEnabled,
                                                      boolean draft) {
        if (req == null || !Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.IMMEDIATE.getKey())
                && !Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())
                && !Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SEND_TIME_TYPE_INVALID);
        }
        if (Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.SCHEDULED.getKey())) {
            // 定时发送时，发送时间和收件时区都必须配置完整
            if (!draft && (req.getSendTime() == null || StrUtil.isBlank(req.getRecipientTimeZone()))) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SCHEDULED_CONFIG_INCOMPLETE);
            }
            if (StrUtil.isNotBlank(req.getRecipientTimeZone())
                    && !timeZoneService.isValidZoneId(req.getRecipientTimeZone())) {
                return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_RECIPIENT_TIME_ZONE_INVALID);
            }
        }
        if (Objects.equals(req.getSendTimeType(), EdmUmailSendTimeTypeEnum.DELAY.getKey())
                && !draft
                && (req.getDelayPeriod() == null || req.getDelayPeriod() <= 0)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_DELAY_PERIOD_ERROR);
        }
        if (req.getSendSpeed() != null && (req.getSendSpeed() < 100 || req.getSendSpeed() > 75000)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SEND_SPEED_INVALID);
        }
        if (EdmUmailYesNoEnum.isYes(req.getSmartOptimizeEnabled()) && !EdmUmailYesNoEnum.isYes(abEnabled)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_OPTIMIZE_AB_REQUIRED);
        }
        if (req.getSmartEvaluateCount() != null
                && (req.getSmartEvaluateCount() <= 0 || req.getSmartEvaluateCount() > 999999)) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_EVALUATE_COUNT_INVALID);
        }
        if (req.getSmartKeepTemplateCount() != null && req.getSmartKeepTemplateCount() <= 0) {
            return BaseResult.ofFail(EdmUmailErrorCode.CAMPAIGN_SMART_KEEP_TEMPLATE_INVALID);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 发送设置字段回填到活动主表
     */
    public void fillCampaignSendSetting(EdmUmailCampaign campaign, EdmUmailCampaignSendSettingReq req) {
        campaign.setDomainType(req.getDomainType());
        campaign.setDomainScope(req.getDomainScope());
        campaign.setAccountScope(req.getAccountScope());
        campaign.setSendTimeType(req.getSendTimeType());
        campaign.setSendTime(req.getSendTime());
        campaign.setDelayPeriod(req.getDelayPeriod());
        campaign.setRecipientTimeZone(req.getRecipientTimeZone());
        campaign.setSmartOptimizeEnabled(EdmUmailYesNoEnum.normalize(req.getSmartOptimizeEnabled()));
        campaign.setSmartEvaluateCount(req.getSmartEvaluateCount());
        campaign.setSmartKeepTemplateCount(req.getSmartKeepTemplateCount());
        campaign.setTraceType(req.getTraceType() != null ? req.getTraceType() : 1);
        campaign.setSendSpeed(req.getSendSpeed() != null ? req.getSendSpeed() : 1000);
        campaign.setTryResend(req.getTryResend() != null ? req.getTryResend() : 0);
    }

    /**
     * 基于当前活动组装发送设置校验对象
     */
    public EdmUmailCampaignSendSettingReq buildPersistedSendSettingReq(EdmUmailCampaign campaign) {
        EdmUmailCampaignSendSettingReq req = new EdmUmailCampaignSendSettingReq();
        req.setDomainType(campaign.getDomainType());
        req.setDomainScope(campaign.getDomainScope());
        req.setAccountScope(campaign.getAccountScope());
        req.setSendTimeType(campaign.getSendTimeType());
        req.setSendTime(campaign.getSendTime());
        req.setDelayPeriod(campaign.getDelayPeriod());
        req.setRecipientTimeZone(campaign.getRecipientTimeZone());
        req.setSmartOptimizeEnabled(campaign.getSmartOptimizeEnabled());
        req.setSmartEvaluateCount(campaign.getSmartEvaluateCount());
        req.setSmartKeepTemplateCount(campaign.getSmartKeepTemplateCount());
        req.setTraceType(campaign.getTraceType());
        req.setSendSpeed(campaign.getSendSpeed());
        req.setTryResend(campaign.getTryResend());
        List<Long> domainIds = dispatchSupportService.resolveDomainIds(campaign);
        req.setDomainIds(domainIds);
        req.setAccountIds(dispatchSupportService.resolveAccountIds(campaign, domainIds));
        return req;
    }

    /**
     * 统一去重ID列表
     */
    private List<Long> normalizeIdList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }
}
