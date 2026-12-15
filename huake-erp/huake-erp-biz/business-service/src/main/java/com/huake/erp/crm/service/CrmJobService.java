package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.vo.resp.CrmRemovalExcessStorageCapacityRespVo;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.entity.CrmStatOperationRecord;
import com.huake.erp.crm.entity.CrmUserCustomerThreshold;
import com.huake.erp.crm.entity.CrmUserCustomerExceptionSetting;
import com.huake.erp.crm.vo.CrmFollowupRecalculatedEvent;
import com.huake.erp.crm.enums.FollowedUpCustomerEnum;
import com.huake.erp.crm.vo.resp.CrmFollowupSummaryRowVo;
import com.huake.erp.i18n.constant.crm.I18nCrmParamsConstant;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.system.dao.CrmFollowupLedgerMapper;
import com.huake.erp.system.service.CrmFollowupSettingsService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.context.event.EventListener;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.CustomerIdentityEnum;
import com.huake.erp.crm.enums.CustomerStatOperationRecordEnum;
import com.huake.erp.i18n.constant.crm.I18nCrmConstant;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.i18n.util.business.CrmI18nParamUtil;
import com.huake.erp.message.service.DelayedMessagePushService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.CrmStatArchiveCompletionRateService;
import com.huake.erp.system.service.SysParamSettingService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户定时任务处理类
 *
 * @author heyangyang
 * @since 2023-11-01
 */
@Service
@Slf4j
public class CrmJobService {

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private CrmOpenPoolService crmOpenPoolService;
    @Resource
    private CrmStatOperationRecordService crmStatOperationRecordService;
    @Resource
    private CrmStatArchiveCompletionRateService crmStatArchiveCompletionRateService;
    @Resource
    private CrmStorageCapacityService crmStorageCapacityService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private CrmOperationRecordLogService crmOperationRecordLogService;
    @Resource
    private DelayedMessagePushService delayedMessagePushService;
    @Resource
    private I18nConverter i18nConverter;

    @Resource
    private CrmFollowupLedgerMapper crmFollowupLedgerMapper;
    @Resource
    private CrmFollowupSettingsService followupSettingsService;
    @Resource
    private ObjectProvider<CrmJobService> jobServiceProvider;
    @Resource
    private CrmFollowupRecalculatedListener followupRecalculatedListener;

    @Resource
    private CrmUserCustomerExceptionSettingService crmUserCustomerExceptionSettingService;

    /**
     * 删除联系、订单失效后即时复用原强开流程，仅重算受影响的客户与人员组合。
     *
     * @param event 已完成原因重算的客户及人员
     */
    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void releaseAfterRecalculation(CrmFollowupRecalculatedEvent event) {
        if (!event.isReleaseRequired() || event.getCustomerIds().isEmpty()) {
            return;
        }
        log.debug("逆向重算强开检查开始，orgId={}, customerCount={}, ownerCount={}",
                event.getOrgId(), event.getCustomerIds().size(), event.getOwnerKeys().size());
        PermissionParamVo rules = new PermissionParamVo();
        followupSettingsService.prepare(rules, event.getOrgId(), event.getTenantId());
        if (!Boolean.TRUE.equals(rules.getParams().get("followupOpenPool"))) {
            return;
        }
        List<Long> exceptions = exceptionUsers(event.getTenantId(), event.getOrgId());
        List<CrmChargeUser> expired = crmChargeUserService.getBaseMapper().selectLiveReleaseOwners(
                        event.getOrgId(), event.getTenantId(), rules, event.getCustomerIds(), event.getReleaseReasonType(), false)
                .stream().map(this::releaseOwner)
                .filter(row -> event.getUserIds().isEmpty() || event.getUserIds().contains(row.getUserId()))
                .filter(row -> event.getOwnerKeys().isEmpty()
                        || event.getOwnerKeys().contains(row.getCustomerId() + ":" + row.getUserId())).toList();
        releaseExpiredOwners(event.getTenantId(), event.getOrgId(), exceptions, expired);
        log.info("逆向重算强开检查完成，orgId={}, candidateCount={}", event.getOrgId(), expired.size());
    }

    /**
     * 使用实时期限分批预警及强开，保持每批客户分管关系在同一事务内处理。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param scopeCustomerIds 指定客户范围，空值表示该组织
     */
    public void jobHighSeasPond(Long tenantId, Long orgId, List<Long> scopeCustomerIds) {
        if (scopeCustomerIds != null && scopeCustomerIds.isEmpty()) {
            return;
        }
        scanReleaseCandidates(tenantId, orgId, scopeCustomerIds, true);
        scanReleaseCandidates(tenantId, orgId, scopeCustomerIds, false);
    }

    /**
     * 仅取有业务动作的客户，每批按客户分组，避免切开同一客户的多人分管关系。
     */
    private void scanReleaseCandidates(Long tenantId, Long orgId, List<Long> scopeCustomerIds, boolean warning) {
        long cursor = 0L;
        PermissionParamVo rules = new PermissionParamVo();
        followupSettingsService.prepare(rules, orgId, tenantId);
        if (!Boolean.TRUE.equals(rules.getParams().get("followupOpenPool"))) {
            return;
        }
        while (true) {
            List<Long> customerIds = crmChargeUserService.getBaseMapper().selectReleaseCandidateCustomerIds(
                    orgId, tenantId, rules, scopeCustomerIds, cursor, warning);
            if (customerIds.isEmpty()) {
                return;
            }
            jobServiceProvider.getObject().processReleaseBatch(tenantId, orgId, customerIds, warning);
            cursor = customerIds.get(customerIds.size() - 1);
        }
    }

    /**
     * 强开前锁住当前分管，重新读取组织开关、例外人员、当前代次和期限。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 本批客户 ID
     * @param warning 是否仅发送释放预警
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void processReleaseBatch(Long tenantId, Long orgId, List<Long> customerIds, boolean warning) {
        Map<Long, Long> generations = warning ? Map.of() : crmFollowupLedgerMapper
                .lockAssignments(customerIds, List.of(), orgId, tenantId, Set.of()).stream()
                .collect(Collectors.toMap(CrmChargeUser::getId, owner -> Objects.requireNonNullElse(owner.getAssignmentVersion(), 1L)));
        PermissionParamVo rules = new PermissionParamVo();
        followupSettingsService.prepare(rules, orgId, tenantId);
        if (!Boolean.TRUE.equals(rules.getParams().get("followupOpenPool"))) {
            return;
        }
        List<Long> exceptions = exceptionUsers(tenantId, orgId);
        List<CrmChargeUser> candidates = crmChargeUserService.getBaseMapper()
                .selectLiveReleaseOwners(orgId, tenantId, rules, customerIds, null, warning).stream()
                .filter(row -> warning || Objects.equals(generations.get(row.getChargeUserId()), row.getAssignmentVersion()))
                .filter(row -> !exceptions.contains(row.getUserId())).map(this::releaseOwner).toList();
        if (candidates.isEmpty()) {
            return;
        }
        if (warning) {
            notifyReleaseCandidates(tenantId, orgId, candidates);
        } else {
            releaseExpiredOwners(tenantId, orgId, exceptions, candidates);
        }
    }

    /**
     * 批量取得当前公海释放例外人员。
     */
    private List<Long> exceptionUsers(Long tenantId, Long orgId) {
        return crmUserCustomerExceptionSettingService.getOrgList(orgId, tenantId)
                .stream().map(CrmUserCustomerExceptionSetting::getUserId).toList();
    }

    /**
     * 将实时规则转换为现有强开和通知所需的原因文案。
     */
    private CrmChargeUser releaseOwner(CrmFollowupSummaryRowVo row) {
        CrmChargeUser owner = new CrmChargeUser();
        owner.setId(row.getChargeUserId());
        owner.setCustomerId(row.getCustomerId());
        owner.setUserId(row.getUserId());
        owner.setCreateBy(row.getCreateBy());
        owner.setReleaseDate(row.getDeadlineAt());
        owner.setFollowedUpType(row.getRuleType());
        int days = row.getThresholdDays();
        FollowedUpCustomerEnum rule = FollowedUpCustomerEnum.values()[row.getRuleType()];
        owner.setFollowedUpReason(String.format(rule.getReason(), days));
        String i18nKey = switch (rule) {
            case FILING_OF_NEW_CUSTOMERS -> I18nCrmConstant.CRM_RECORD_NEW_CUSTOMER_NO_FOLLOWUP_IN_DAYS;
            case NOT_CONCLUDED_AND_NOT_FOLLOWED_UP -> I18nCrmConstant.CRM_FOLLOWUP_UNCONVERTED_NO_ACTION_IN_DAYS;
            case NO_TRANSACTION_AND_NO_ORDER -> I18nCrmConstant.CRM_ORDER_UNCONVERTED_NO_ORDER_IN_DAYS;
            case TRANSACTION_NOT_FOLLOWED_UP -> I18nCrmConstant.CRM_FOLLOWUP_CONVERTED_NO_ACTION_IN_DAYS;
            case NO_NEW_ORDERS -> I18nCrmConstant.CRM_ORDER_CONVERTED_NO_ORDER_IN_DAYS;
            default -> throw new IllegalArgumentException("客户期限规则无效");
        };
        owner.setFollowedUpReasonI18n(CrmI18nParamUtil.getFollowedUp(i18nKey, I18nCrmParamsConstant.CRM_DAY, days));
        return owner;
    }

    /**
     * 只读预警候选并沿用通知协议，不更新待跟进标记。
     */
    private void notifyReleaseCandidates(Long tenantId, Long orgId, List<CrmChargeUser> chargeUserList) {
        List<Long> customerIds = chargeUserList.stream().map(CrmChargeUser::getCustomerId).toList();
        List<CrmCustomerBase> customerBaseList =
                crmCustomerBaseService.getBaseMapper().selectCustomerByCustomerIds(customerIds);
        Map<Long, String> customerMap = customerBaseList.stream()
                .collect(Collectors.toMap(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerCode));

        Map<String, List<CrmChargeUser>> crmFollowUpResonMap = chargeUserList.stream()
                .collect(Collectors.groupingBy(CrmChargeUser::getFollowedUpDescJob));
        for (Map.Entry<String, List<CrmChargeUser>> entry : crmFollowUpResonMap.entrySet()) {
            List<CrmChargeUser> chargeUsers = entry.getValue();
            List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
            List<String> customerCodeList = Lists.newArrayList();
            for (CrmChargeUser customer : chargeUsers) {
                String customerCodeTmp = customerMap.get(customer.getCustomerId());
                if (StringUtils.isNotBlank(customerCodeTmp)) {
                    customerCodeList.add(customerCodeTmp);
                    messageJumpParamVos.add(new MessageJumpParamVo(customer.getCustomerId(),
                            BizSourceBillTypeEnum.CUSTOMER.getValue(), customerCodeTmp, customer.getCreateBy()));
                }
            }

            CrmChargeUser chargeUserTmp = chargeUsers.get(0);
            Object[] contentParams = {Objects.isNull(chargeUserTmp.getFollowedUpReasonI18n())
                    ? chargeUserTmp.getFollowedUpReason() : chargeUserTmp.getFollowedUpReasonI18n(),
                    CrmI18nParamUtil.getI18nAboutToBeReleased(chargeUserTmp.getReleaseDate()), CharSequenceUtil.join(StrPool.COMMA, customerCodeList)};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(chargeUserTmp.getUserId()), tenantId, orgId);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.CRM_ABOUT_RELEASE_MSG, pushParam);
            log.info("组织id：{}, 接收人：{}, 接收消息：{}", orgId, chargeUserTmp.getUserId(), chargeUserTmp.getFollowedUpReason());
        }
    }

    /**
     * 复用原记录、消息、公海和逐人释放逻辑。
     */
    private void releaseExpiredOwners(Long tenantId, Long orgId, List<Long> exceptionUserIds,
                                      List<CrmChargeUser> chargeUserList) {
        if (CollUtil.isEmpty(chargeUserList)) {
            return;
        }
        List<Long> customerIds = chargeUserList.stream().map(CrmChargeUser::getCustomerId)
                .collect(Collectors.toSet())
                .stream().toList();

        // 客户分管人信息
        Map<Long, List<Long>> userMap = getChargeUserMap(customerIds);

        // 客户信息
        List<CrmCustomerBase> customerBaseList =
                crmCustomerBaseService.getBaseMapper().selectCustomerByCustomerIds(customerIds);
        Map<Long, CrmCustomerBase> customerBaseMap =
                customerBaseList.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, Function.identity()));

        // 需要释放客户的分管人
        List<CrmChargeUser> releaseCustomerList = Lists.newArrayList();

        // 单纯移除分管人的客户
        List<CrmChargeUser> removeCustomerChargeUserList = Lists.newArrayList();

        // 判断自动释放的客户
        extracted(chargeUserList, userMap, customerBaseMap, releaseCustomerList, removeCustomerChargeUserList, exceptionUserIds);

        // 强开记录
        List<CrmStatOperationRecord> recordList = Lists.newArrayList();
        List<Long> releaseRecordCustomerIds = Lists.newArrayList();

        for (CrmChargeUser chargeUser : releaseCustomerList) {
            CrmCustomerBase customerBase = customerBaseMap.get(chargeUser.getCustomerId());

            Object[] contentParams = {customerBase.getCustomerCode(),
                    Objects.isNull(chargeUser.getFollowedUpReasonI18n()) ? chargeUser.getFollowedUpReason() : chargeUser.getFollowedUpReasonI18n()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(chargeUser.getUserId()), tenantId, orgId);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(customerBase.getCustomerId(),
                    BizSourceBillTypeEnum.CUSTOMER, customerBase.getCustomerCode(), chargeUser.getCreateBy()));
            messageHanding(MessageKeyEnum.CRM_AUTOMATIC_RELEASE_MSG, pushParam);
            // 增加强开记录
            recordList.add(getRecord(chargeUser, customerBase));
            releaseRecordCustomerIds.add(chargeUser.getCustomerId());
            // 释放客户分管人
            crmChargeUserService.releaseCustomer(Collections.singletonList(customerBase.getCustomerId()),
                    chargeUser.getFollowedUpReason(), chargeUser.getFollowedUpReasonI18n(), tenantId, orgId);

            // 更新客户变为公海客户原因
            customerBase.setFollowedUpReason(chargeUser.getFollowedUpReason());
        }

        // 标记最后分管人信息
        Map<Long, Long> customerLastUserIdMap = new HashMap<>();
        if (CollUtil.isNotEmpty(releaseCustomerList)) {
            Map<Long, List<CrmChargeUser>> customerIdMap =
                    releaseCustomerList.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));
            // 标记最后分管人信息
            List<Long> lastChargeUserIdList = Lists.newArrayList();
            for (Map.Entry<Long, List<CrmChargeUser>> entry : customerIdMap.entrySet()) {
                Long chargeUserId = entry.getValue().get(NumberConstants.ZERO).getId();
                lastChargeUserIdList.add(chargeUserId);
                customerLastUserIdMap.put(entry.getKey(), entry.getValue().get(NumberConstants.ZERO).getUserId());
            }
            // 更新数据
            CrmChargeUser chargeUser = new CrmChargeUser();
            chargeUser.setLastPersonCharge(Boolean.TRUE);
            chargeUser.setUpdateTime(new Date());
            crmChargeUserService.getBaseMapper().updateByPrimaryKeySelective(chargeUser, lastChargeUserIdList);
            crmOpenPoolService.updateCustomerRelationDeptsAfterRelease(customerLastUserIdMap, orgId);
        }

        // 移除分管人消息提醒
        List<Long> removeChargeUserIdList = Lists.newArrayList();
        for (CrmChargeUser chargeUser : removeCustomerChargeUserList) {
            CrmCustomerBase customerBase = customerBaseMap.get(chargeUser.getCustomerId());
            Object[] contentParams = {Objects.isNull(chargeUser.getFollowedUpReasonI18n()) ? chargeUser.getFollowedUpReason() : chargeUser.getFollowedUpReasonI18n(), customerBase.getCustomerCode()};
            MessagePushParam pushParam = new MessagePushParam(Collections.singleton(chargeUser.getUserId()), tenantId, orgId);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(customerBase.getCustomerId(), BizSourceBillTypeEnum.CUSTOMER, customerBase.getCustomerCode(), chargeUser.getCreateBy()));

            messageHanding(MessageKeyEnum.CRM_CHARGE_USER_MSG, pushParam);

            // 增加强开记录
            recordList.add(getRecord(chargeUser, customerBase));
            releaseRecordCustomerIds.add(chargeUser.getCustomerId());
            removeChargeUserIdList.add(chargeUser.getId());
        }
        // 移除分管人
        crmChargeUserService.deleteLogicalChargeUser(removeChargeUserIdList);


        List<Long> releaseCustomerIds = releaseCustomerList.stream().map(CrmChargeUser::getCustomerId)
                .collect(Collectors.toSet())
                .stream().toList();
        // 增加公海池原因
        List<CrmCustomerBase> crmCustomerBases = customerBaseList.stream()
                .filter(base -> releaseCustomerIds.contains(base.getCustomerId()))
                .toList();
        // 设置公海池原因
        crmOpenPoolService.insertBatchJob(tenantId, crmCustomerBases);
        // 客户更新为公海客户
        crmCustomerBaseService.updateCustomerOpenPool(releaseCustomerIds);

        //增加系统释放记录
        doAddOperationRecord(releaseRecordCustomerIds, customerBaseMap);

        // 增加强开记录
        if (CollUtil.isNotEmpty(recordList)) {
            crmStatOperationRecordService.saveBatch(recordList);
        }

        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                customerIds, CrmCompletionRateEnum.CONTACTS_FORCED_OPENING);
        // 即时强开和每日释放都在本事务登记，完整同步公海状态及剩余分管关系。
        followupRecalculatedListener.enqueue(tenantId, orgId, releaseRecordCustomerIds, true);
    }

    /**
     * 消息处理
     *
     * @param crmChargeUserMsg
     * @param pushParam
     */
    private void messageHanding(MessageKeyEnum crmChargeUserMsg, MessagePushParam pushParam) {
        Date now = new Date();
        if (isInSilentPeriod(now)) {
            // 夜间 → 存入缓存表，延迟发送
            Date scheduledPushTime = calculateMorningPushTime(now);
            delayedMessagePushService.saveDelayedMessage(crmChargeUserMsg, pushParam, scheduledPushTime);
        } else {
            MessagePushUtil.asyncPushMessage(crmChargeUserMsg, pushParam);
        }
    }

    /**
     * 判断给定时间是否在夜间静默时段：22:00（含） ~ 次日 06:00（不含）
     */
    public boolean isInSilentPeriod(Date time) {
        LocalDateTime ldt = DateUtil.date(time).toLocalDateTime();
        int hour = ldt.getHour();
        // 22:00 到 23:59 或 00:00 到 05:59
        return hour >= 22 || hour < 6;
    }

    /**
     * 计算合理的早晨推送时间（避开静默期）
     */
    private Date calculateMorningPushTime(Date now) {
        LocalDateTime nowLdt = DateUtil.date(now).toLocalDateTime();
        LocalDateTime target;

        if (nowLdt.getHour() >= 22) {
            // 22:00 ~ 23:59 → 推送到明天 08:00
            target = nowLdt.toLocalDate().plusDays(1).atTime(8, 0);
        } else {
            // 00:00 ~ 06:59 → 推送到今天 08:00
            target = nowLdt.toLocalDate().atTime(8, 0);
        }

        return Date.from(target.atZone(ZoneId.systemDefault()).toInstant());
    }

    private void doAddOperationRecord(List<Long> releaseRecordCustomerIds, Map<Long, CrmCustomerBase> customerBaseMap) {
        List<CrmOperationRecord> insertBatch = Lists.newArrayList();
        for (Long releaseRecordCustomerId : releaseRecordCustomerIds) {
            CrmOperationRecord r = new CrmOperationRecord();
            r.setCustomerId(releaseRecordCustomerId);
            CrmCustomerBase crmCustomerBase = customerBaseMap.get(releaseRecordCustomerId);
            r.setCustomerCode(crmCustomerBase.getCustomerCode());
            r.setUserId(CommonConstants.SYSTEM_BY);
            r.setUserName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, null));
            r.setTypeValue(OperateTypeEnum.RELEASE.getValue());
            r.setType(OperateTypeEnum.RELEASE.getOperateType());
            r.setReason(crmCustomerBase.getFollowedUpReason());
            r.setOperationTime(new Date());
            r.setOrgId(crmCustomerBase.getOrgId());
            r.setTenantId(crmCustomerBase.getTenantId());
            r.setId(IdWorker.getId(r));
            insertBatch.add(r);
        }
        crmOperationRecordLogService.insertBatch(insertBatch);
    }

    /**
     * 多余库容移除操作
     *
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    @Transactional(rollbackFor = Exception.class)
    public void removalExcessStorageCapacity(Long tenantId, Long orgId) {
        // 根据组织查询客户以及分管人信息 (客户id、联系时间、分管人信息)
        List<CrmRemovalExcessStorageCapacityRespVo> removalExcessStorageCapacityList =
                crmCustomerBaseService.getBaseMapper().selectStorageCapacityCustomerByOrgId(orgId);
        if (CollUtil.isEmpty(removalExcessStorageCapacityList)) {
            return;
        }

        // 获取分管人信息
        Set<Long> userIds = Sets.newHashSet();
        for (CrmRemovalExcessStorageCapacityRespVo vo : removalExcessStorageCapacityList) {
            List<Long> userIdList = vo.getChargeUserList().stream().map(CrmChargeUser::getUserId).toList();
            userIds.addAll(userIdList);
        }

        List<CrmUserCustomerThreshold> userThresholdList =
                crmStorageCapacityService.getUserThresholdList(orgId, tenantId, Lists.newArrayList(userIds));
        // 用户对应的成交客户信息
        Map<Long, List<Long>> dealUserCustomerMap = handlerDealUserCustomer(userIds,
                removalExcessStorageCapacityList, CustomerDealStatusEnum.CLOSED.getDealStatus());
        // 用户对应的未成交客户
        Map<Long, List<Long>> noDealUserCustomerMap = handlerDealUserCustomer(userIds,
                removalExcessStorageCapacityList, CustomerDealStatusEnum.UNSETTLED.getDealStatus());

        // 成交客户要删除的客户分管人id
        List<Long> removeClosedChargeUser = handlerRemoveChargeUserId(userThresholdList, dealUserCustomerMap,
                removalExcessStorageCapacityList, CustomerDealStatusEnum.CLOSED.getDealStatus());

        // 未成交客要删除的客户分管人id
        List<Long> removeUnsettledChargeUser = handlerRemoveChargeUserId(userThresholdList, noDealUserCustomerMap,
                removalExcessStorageCapacityList, CustomerDealStatusEnum.UNSETTLED.getDealStatus());

        // 处理分管私海的客户分管人id
        List<Long> removeChargeUserIds = CollUtil.unionAll(removeClosedChargeUser, removeUnsettledChargeUser);
        List<Long> removePrivateSeaChargeUser = handlerRemoveAllCustomerChargeUserId(userThresholdList,
                removalExcessStorageCapacityList, removeChargeUserIds);

        removeChargeUserIds.addAll(removePrivateSeaChargeUser);

        // 需要释放到公海的分管人信息
        List<Long> releaseChargeUserIds = Lists.newArrayList();
        // 标记最后分管人的信息
        List<Long> lastChargeUserIds = Lists.newArrayList();
        Map<Long, Long> customerLastUserIdMap = new HashMap<>();
        for (CrmRemovalExcessStorageCapacityRespVo vo : removalExcessStorageCapacityList) {
            List<CrmChargeUser> chargeUserList = vo.getChargeUserList();
            List<Long> chargeUserIds = vo.getChargeUserList().stream().map(CrmChargeUser::getId).toList();
            if (new HashSet<>(removeChargeUserIds).containsAll(chargeUserIds)) {
                releaseChargeUserIds.addAll(chargeUserIds);
                lastChargeUserIds.add(chargeUserIds.get(NumberConstants.ZERO));
                lastChargeUserIds.add(chargeUserList.get(NumberConstants.ZERO).getId());
                removeChargeUserIds.removeIf(chargeUserIds::contains);
                customerLastUserIdMap.put(vo.getCustomerId(), chargeUserList.get(NumberConstants.ZERO).getUserId());
            }
        }

        log.info("定时任务：清除库容信息，释放到公海的客户：{}", JSON.toJSONString(releaseChargeUserIds));
        jobStorageCapacityBaseReleaseCustomer(tenantId, orgId, releaseChargeUserIds,
                removalExcessStorageCapacityList, removePrivateSeaChargeUser);
        log.info("定时任务：清除库容信息，需要删除的分管人id：{}", JSON.toJSONString(removeChargeUserIds));
        jobStorageCapacityBaseUpdateChargeUser(tenantId, orgId, removeChargeUserIds,
                removalExcessStorageCapacityList, removePrivateSeaChargeUser);

        if (CollUtil.isNotEmpty(lastChargeUserIds)) {
            log.info("定时任务：标记最后分管人id：{}", JSON.toJSONString(lastChargeUserIds));
            // 更新数据
            CrmChargeUser chargeUser = new CrmChargeUser();
            chargeUser.setLastPersonCharge(Boolean.TRUE);
            chargeUser.setUpdateTime(new Date());
            crmChargeUserService.getBaseMapper().updateByPrimaryKeySelective(chargeUser, lastChargeUserIds);
            crmOpenPoolService.updateCustomerRelationDeptsAfterRelease(customerLastUserIdMap, orgId);
        }
        // 库容释放及仅移除部分分管均需同步，消费时读取提交后的最终部门和公海信息。
        Set<Long> changedChargeUserIds = new HashSet<>(releaseChargeUserIds);
        changedChargeUserIds.addAll(removeChargeUserIds);
        List<Long> changedCustomerIds = removalExcessStorageCapacityList.stream()
                .filter(vo -> vo.getChargeUserList().stream().anyMatch(cu -> changedChargeUserIds.contains(cu.getId())))
                .map(CrmRemovalExcessStorageCapacityRespVo::getCustomerId).toList();
        followupRecalculatedListener.enqueue(tenantId, orgId, changedCustomerIds, true);
    }

    /**
     * 库容超量释放客户
     *
     * @param tenantId                   租户id
     * @param orgId                      组织id
     * @param releaseChargeUserIds       需要释放的分管人集合
     * @param list                       客户信息
     * @param removePrivateSeaChargeUser 需要删除的私海客户分管人id集合
     */
    private void jobStorageCapacityBaseReleaseCustomer(Long tenantId, Long orgId, List<Long> releaseChargeUserIds,
                                                       List<CrmRemovalExcessStorageCapacityRespVo> list, List<Long> removePrivateSeaChargeUser) {
        if (CollUtil.isEmpty(releaseChargeUserIds)) {
            return;
        }
        Set<Long> updateCustomerIdList = Sets.newHashSet();
        for (Long chargeUserId : releaseChargeUserIds) {
            // 遍历客户获取匹配到分管人的客户信息
            for (CrmRemovalExcessStorageCapacityRespVo vo : list) {
                // 获取匹配到的分管人数据
                List<CrmChargeUser> cus = vo.getChargeUserList().stream()
                        .filter(cu -> Objects.equals(cu.getId(), chargeUserId)).toList();
                for (CrmChargeUser crmChargeUser : cus) {
                    updateCustomerIdList.add(vo.getCustomerId());
                    // 判断是由于设置中的哪个库容设置导致的库容释放
                    MessagePushParam messagePushParam = getStorageCapacityMsg(tenantId, orgId,
                            removePrivateSeaChargeUser, vo, crmChargeUser);
                    messageHanding(MessageKeyEnum.CRM_TRANSACTION_RELEASE_MSG, messagePushParam);
                }
                List<Long> userIds = cus.stream().map(CrmChargeUser::getUserId).toList();
                // 增加强开记录
                crmStatOperationRecordService.insertBatch(Collections.singletonList(vo.getCustomerId()),
                        userIds, orgId, tenantId, CustomerStatOperationRecordEnum.FORCED_OPENING_CUSTOMER);
            }
        }

        List<CrmCustomerBase> crmCustomerBaseList = Lists.newArrayList();
        for (Long customerId : updateCustomerIdList) {
            CrmCustomerBase crmCustomerBase = new CrmCustomerBase();
            crmCustomerBase.setCustomerId(customerId);
            crmCustomerBase.setFollowedUpReason("客户数量超出库容阈值");
            crmCustomerBaseList.add(crmCustomerBase);
        }
        // 公海客户设置
        handlerCommonReleaseCustomer(Lists.newArrayList(updateCustomerIdList), tenantId, orgId);

        // 设置公海池原因
        crmOpenPoolService.insertBatchJob(tenantId, crmCustomerBaseList);

        // 增加释放公海记录(公海列表查看操作记录)
        addCustomerReleaseRecord(updateCustomerIdList);

        // 更新档案完善率
        crmStatArchiveCompletionRateService.customerArchiveCompletionRate(
                Lists.newArrayList(updateCustomerIdList), CrmCompletionRateEnum.CONTACTS_FORCED_OPENING);
    }

    /**
     * 库容超出数量 自动移除分管人操作
     *
     * @param tenantId                   租户id
     * @param orgId                      组织id
     * @param removeChargeUserIds        移除的分管人id
     * @param list                       客户以及分管人对应信息
     * @param removePrivateSeaChargeUser 因私海超出的库容
     */
    private void jobStorageCapacityBaseUpdateChargeUser(Long tenantId, Long orgId, List<Long> removeChargeUserIds,
                                                        List<CrmRemovalExcessStorageCapacityRespVo> list,
                                                        List<Long> removePrivateSeaChargeUser) {
        if (CollUtil.isEmpty(removeChargeUserIds)) {
            return;
        }

        for (Long chargeUserId : removeChargeUserIds) {
            // 遍历客户获取匹配到分管人的客户信息
            for (CrmRemovalExcessStorageCapacityRespVo vo : list) {
                // 获取匹配到的分管人数据
                List<CrmChargeUser> cus = vo.getChargeUserList().stream()
                        .filter(cu -> Objects.equals(cu.getId(), chargeUserId)).toList();
                for (CrmChargeUser crmChargeUser : cus) {
                    MessagePushParam pushParam = getStorageCapacityMsg(tenantId, orgId,
                            removePrivateSeaChargeUser, vo, crmChargeUser);
                    messageHanding(MessageKeyEnum.CRM_CHARGE_USER_MSG, pushParam);
                }
                List<Long> userIds = cus.stream().map(CrmChargeUser::getUserId).toList();
                // 增加强开记录
                crmStatOperationRecordService.insertBatch(Collections.singletonList(vo.getCustomerId()),
                        userIds, orgId, tenantId, CustomerStatOperationRecordEnum.FORCED_OPENING_CUSTOMER);
            }
        }
        crmChargeUserService.deleteLogicalChargeUser(removeChargeUserIds);
    }

    /**
     * 发送消息的消息体
     *
     * @param tenantId                   租户id
     * @param orgId                      组织的id
     * @param removePrivateSeaChargeUser 因私海客户需要删除的分管人id集合
     * @param vo                         客户对应的分管人信息
     * @param crmChargeUser              当前分管人信息
     */
    private MessagePushParam getStorageCapacityMsg(Long tenantId, Long orgId, List<Long> removePrivateSeaChargeUser,
                                                   CrmRemovalExcessStorageCapacityRespVo vo, CrmChargeUser crmChargeUser) {
        String dealDesc = CommonI18nParamUtil.getCurlyBracesParam(I18nCrmConstant.CRM_CUSTOMER_STATUS_PRIVATE_SEA_SHORT);
        if (!removePrivateSeaChargeUser.contains(crmChargeUser.getId())) {
            dealDesc = CommonI18nParamUtil.getCurlyBracesParam(I18nCrmConstant.CRM_DEAL_STATUS_UNCONVERTED);
            if (CustomerDealStatusEnum.isClosed(vo.getDealStatus())) {
                dealDesc = CommonI18nParamUtil.getCurlyBracesParam(I18nCrmConstant.CRM_DEAL_STATUS_CONVERTED);
            }
        }
        Object[] contentParams = {CrmI18nParamUtil.getCrmJobRelease(dealDesc), vo.getCustomerCode()};
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(crmChargeUser.getUserId()), tenantId, orgId);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(vo.getCustomerId(), BizSourceBillTypeEnum.CUSTOMER, vo.getCustomerCode(), crmChargeUser.getCreateBy()));
        return pushParam;
    }


    /**
     * 获取用户分管人信息
     *
     * @param customerIds 客户id集合
     * @return 客户以及分管人信息
     */
    Map<Long, List<Long>> getChargeUserMap(List<Long> customerIds) {
        List<CrmChargeUser> chargeUsers = crmChargeUserService.asyncCrmChargeUserByCustomIds(customerIds);
        return chargeUsers.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId,
                Collectors.mapping(CrmChargeUser::getUserId, Collectors.toList())));
    }

    /**
     * 获取要删除的分管人信息
     *
     * @param userThresholdList   用户对应的库容信息
     * @param dealUserCustomerMap 用户对应的客户信息
     * @param list                客户信息
     * @param dealStatus          客户成交状态
     */
    private List<Long> handlerRemoveChargeUserId(List<CrmUserCustomerThreshold> userThresholdList,
                                                 Map<Long, List<Long>> dealUserCustomerMap,
                                                 List<CrmRemovalExcessStorageCapacityRespVo> list, String dealStatus) {
        // 要删除的分管人信息
        List<Long> removeChargeUserIds = Lists.newArrayList();
        for (CrmUserCustomerThreshold crmUserCustomerThreshold : userThresholdList) {
            // 未成交客户处理
            Integer threshold = crmUserCustomerThreshold.getUncompletedCustomerThreshold();
            if (CustomerDealStatusEnum.CLOSED.getDealStatus().equals(dealStatus)) {
                threshold = crmUserCustomerThreshold.getTransactionCustomerThreshold();
            }
            // 无库容设置
            if (Objects.isNull(threshold)) {
                continue;
            }

            // 在库容允许范围之内
            List<Long> customerList = dealUserCustomerMap.get(crmUserCustomerThreshold.getUserId());
            if (CollUtil.isNotEmpty(customerList) && customerList.size() > threshold) {
                // 处理需要删除的分管人信息
                return handlerBaseRemoveChangeUser(list, crmUserCustomerThreshold,
                        threshold, customerList);
            }
        }
        return removeChargeUserIds;
    }

    /**
     * 分管人的客户数据删除
     *
     * @param userThresholdList   用户对应的库容信息
     * @param list                用户对应的客户信息
     * @param removeChargeUserIds 要删除得分管人信息
     */
    private List<Long> handlerRemoveAllCustomerChargeUserId(
            List<CrmUserCustomerThreshold> userThresholdList, List<CrmRemovalExcessStorageCapacityRespVo> list,
            List<Long> removeChargeUserIds) {
        for (CrmUserCustomerThreshold crmUserCustomerThreshold : userThresholdList) {
            Integer threshold = crmUserCustomerThreshold.getCustomerFilingThreshold();
            // 没有对分管人库容设置
            if (Objects.isNull(threshold)) {
                continue;
            }

            List<Long> customerIds = Lists.newArrayList();
            // 获取最新用户
            for (CrmRemovalExcessStorageCapacityRespVo vo : list) {
                for (CrmChargeUser crmChargeUser : vo.getChargeUserList()) {
                    if (!removeChargeUserIds.contains(crmChargeUser.getId())
                            && Objects.equals(crmChargeUser.getUserId(), crmUserCustomerThreshold.getUserId())) {
                        customerIds.add(vo.getCustomerId());
                    }
                }
            }
            if (customerIds.size() > threshold) {
                // 处理需要删除的分管人信息
                return handlerBaseRemoveChangeUser(list, crmUserCustomerThreshold, threshold, customerIds);
            }
        }
        return Lists.newArrayList();
    }

    /**
     * 获取要删除的分管人信息
     *
     * @param list                     客户信息
     * @param crmUserCustomerThreshold 用户对应的库容阈值
     * @param threshold                跳过的客户数
     * @param customerIds              用户所拥有的客户信息
     */
    private List<Long> handlerBaseRemoveChangeUser(
            List<CrmRemovalExcessStorageCapacityRespVo> list, CrmUserCustomerThreshold crmUserCustomerThreshold,
            Integer threshold,
            List<Long> customerIds) {
        List<Long> result = Lists.newArrayList();
        List<Long> removeCustomerIds = customerIds.stream().skip(threshold).toList();
        for (Long customerId : removeCustomerIds) {
            // 客户匹配
            List<List<CrmChargeUser>> chargeUserlist = list.stream()
                    .filter(crm -> Objects.equals(crm.getCustomerId(), customerId))
                    .map(CrmRemovalExcessStorageCapacityRespVo::getChargeUserList)
                    .toList();
            // 用户匹配
            for (List<CrmChargeUser> chargeUsers : chargeUserlist) {
                List<Long> removeIds = chargeUsers.stream()
                        .filter(cu -> Objects.equals(cu.getUserId(), crmUserCustomerThreshold.getUserId()))
                        .map(CrmChargeUser::getId).toList();
                result.addAll(removeIds);
            }
        }
        return result;
    }

    /**
     * 获取用户成对应的成交客户
     *
     * @param userIds    用户id
     * @param list       客户信息
     * @param dealStatus 客户成交状态
     * @return 用户对应的成交客户信息
     */
    private Map<Long, List<Long>> handlerDealUserCustomer(Set<Long> userIds,
                                                          List<CrmRemovalExcessStorageCapacityRespVo> list,
                                                          String dealStatus) {
        Map<Long, List<Long>> result = Maps.newHashMap();
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }

        // 成交 | 未成交客户
        List<CrmRemovalExcessStorageCapacityRespVo> filterCustomer = list.stream()
                .filter(crm -> StringUtils.equals(crm.getDealStatus(), dealStatus)).toList();
        for (Long userId : userIds) {
            List<Long> customerIds = Lists.newArrayList();
            for (CrmRemovalExcessStorageCapacityRespVo vo : filterCustomer) {
                if (vo.getChargeUserList().stream().anyMatch(cu -> Objects.equals(userId, cu.getUserId()))) {
                    customerIds.add(vo.getCustomerId());
                }
            }
            result.put(userId, customerIds);
        }
        return result;
    }

    /**
     * 公用代码处理
     *
     * @param customerIds 客户id集合
     */
    private void handlerCommonReleaseCustomer(List<Long> customerIds, Long tenantId, Long orgId) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        // 更新客户为公海池客户
        crmCustomerBaseService.updateCustomerOpenPool(customerIds);

        // 客户分管人释放
        List<CrmChargeUser> chargeUsers = crmChargeUserService.asyncCrmChargeUserByCustomIds(customerIds);
        for (CrmChargeUser chargeUser : chargeUsers) {
            crmChargeUserService.releaseCustomer(Collections.singletonList(chargeUser.getCustomerId()), chargeUser.getFreeReason(),
                    chargeUser.getFollowedUpReasonI18n(), tenantId, orgId);
        }
    }

    /**
     * 获取操作记录
     *
     * @param chargeUser   客户分管人信息
     * @param customerBase 客户基础信息
     * @return 操作记录
     */
    private CrmStatOperationRecord getRecord(CrmChargeUser chargeUser,
                                             CrmCustomerBase customerBase) {
        CrmStatOperationRecord r = new CrmStatOperationRecord();
        r.setUserId(chargeUser.getUserId());
        r.setCustomerId(chargeUser.getCustomerId());
        r.setOperationType(CustomerStatOperationRecordEnum.FORCED_OPENING_CUSTOMER.getKey());
        r.setCreateTime(new Date());
        r.setOrgId(customerBase.getOrgId());
        r.setTenantId(customerBase.getTenantId());
        return r;
    }

    /**
     * 处理客户分管人
     *
     * @param chargeUserList               设置待释放的客户信息
     * @param userMap                      客户对应的分管人信息  key： 客户id  value：分管人id
     * @param customerBaseMap              客户信息  key：客户id  value： 客户信息
     * @param releaseCustomerList          需要释放客户的分管人
     * @param removeCustomerChargeUserList 单纯移除客户的分管人信息
     */
    private static void extracted(List<CrmChargeUser> chargeUserList, Map<Long, List<Long>> userMap,
                                  Map<Long, CrmCustomerBase> customerBaseMap, List<CrmChargeUser> releaseCustomerList,
                                  List<CrmChargeUser> removeCustomerChargeUserList, List<Long> exceptionUserIds) {
        for (Map.Entry<Long, List<Long>> entry : userMap.entrySet()) {
            CrmCustomerBase customerBase = customerBaseMap.get(entry.getKey());
            if (Objects.isNull(customerBase)) {
                continue;
            }
            List<CrmChargeUser> chargeUsers = chargeUserList.stream()
                    .filter(chargeUser -> Objects.equals(chargeUser.getCustomerId(), entry.getKey()))
                    .filter(chargeUser -> entry.getValue().contains(chargeUser.getUserId()))
                    .toList();
            // 强开客户
            if (chargeUsers.size() == entry.getValue().size()) {
                //此处如果该分管人被添加了例外权限，则直接跳过
                List<CrmChargeUser> needReleaseChargeUsers = chargeUsers.stream()
                        .filter(chargeUser -> !exceptionUserIds.contains(chargeUser.getUserId())).toList();
                // 释放消息发送
                releaseCustomerList.addAll(needReleaseChargeUsers);
            } else {
                //此处如果该分管人被添加了例外权限，则直接跳过
                List<CrmChargeUser> needDeleteChargeUsers = chargeUsers.stream()
                        .filter(chargeUser -> !exceptionUserIds.contains(chargeUser.getUserId())).toList();
                // 删除分管人
                removeCustomerChargeUserList.addAll(needDeleteChargeUsers);
            }
        }
    }

    /**
     * 标记老客户
     *
     * @param orgId
     * @param tenantId
     * @param maskOldRule
     */
    public void handleMaskOldCustomers(Long orgId, Long tenantId, String maskOldRule) {
        List<Long> allCustomerIds = new ArrayList<>();
        Date today = new Date();
        // 当客户状态由未成交变为已成交，系统自动标注客户为老客户
        if (maskOldRule.equals(SysParamKeyEnum.CRM_MASK_OLD_UNDEAL_TO_DEALED.getParamKey())) {
            // 获取参数
            SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.CRM_MASK_OLD_UNDEAL_TO_DEALED.getParamKey(),
                    orgId, tenantId);
            if (Objects.isNull(paramSetting)) {
                log.error("标记老客户失败，未找到参数配置:{}", SysParamKeyEnum.CRM_MASK_OLD_UNDEAL_TO_DEALED.getParamKey());
                return;
            }
            // 查询所有成交的新客户
            List<CrmCustomerBase> allDealNewCustomers = crmCustomerBaseService.getBaseMapper()
                    .selectAllNewCustomers(orgId, CustomerDealStatusEnum.CLOSED.getDealStatus());
            if (CollUtil.isEmpty(allDealNewCustomers)) {
                return;
            }
            allCustomerIds = allDealNewCustomers.stream().map(CrmCustomerBase::getCustomerId).toList();
        } else if (maskOldRule.equals(SysParamKeyEnum.CRM_MASK_OLD_NO_TRANSACTION_DAYS.getParamKey())) {
            // 获取参数
            SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.CRM_MASK_OLD_NO_TRANSACTION_DAYS.getParamKey(),
                    orgId, tenantId);
            if (Objects.isNull(paramSetting)) {
                log.error("标记老客户失败，未找到参数配置:{}", SysParamKeyEnum.CRM_MASK_OLD_NO_TRANSACTION_DAYS.getParamKey());
                return;
            }
            // 查询所有未成交的新客户
            List<CrmCustomerBase> allUnDealNewCustomers = crmCustomerBaseService.getBaseMapper()
                    .selectAllNewCustomers(orgId, CustomerDealStatusEnum.UNSETTLED.getDealStatus());
            if (CollUtil.isEmpty(allUnDealNewCustomers)) {
                return;
            }
            int days = Integer.parseInt(paramSetting.getParamValue());
            for (CrmCustomerBase unDealNewCustomer : allUnDealNewCustomers) {
                // 未成交客户标记为老客户
                if (DateUtil.betweenDay(unDealNewCustomer.getCreateTime(), today, false) >= days) {
                    allCustomerIds.add(unDealNewCustomer.getCustomerId());
                }
            }
        } else if (maskOldRule.equals(SysParamKeyEnum.CRM_MASK_OLD_CUMULATIVE_TURNOVER.getParamKey())) {
            // 获取参数
            SysParamSetting paramSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.CRM_MASK_OLD_CUMULATIVE_TURNOVER.getParamKey(),
                    orgId, tenantId);
            if (Objects.isNull(paramSetting)) {
                log.error("标记老客户失败，未找到参数配置:{}", SysParamKeyEnum.CRM_MASK_OLD_CUMULATIVE_TURNOVER.getParamKey());
                return;
            }
            // 查询所有成交的新客户
            List<CrmCustomerBase> allDealNewCustomers = crmCustomerBaseService.getBaseMapper()
                    .selectAllNewCustomers(orgId, CustomerDealStatusEnum.CLOSED.getDealStatus());
            if (CollUtil.isEmpty(allDealNewCustomers)) {
                return;
            }
            BigDecimal turnover = new BigDecimal(paramSetting.getParamValue());
            for (CrmCustomerBase dealNewCustomer : allDealNewCustomers) {
                // 成交客户标记为老客户
                BigDecimal totalAmount = bizDomesticOrderBaseService.getBaseMapper()
                        .selectTotalAmountByCustomerId(dealNewCustomer.getCustomerId());
                if (totalAmount.compareTo(turnover) >= 0) {
                    allCustomerIds.add(dealNewCustomer.getCustomerId());
                }
            }
        }
        // 批量更新老客户身份
        if (CollUtil.isNotEmpty(allCustomerIds)) {
            batchUpdateOldCustomers(allCustomerIds);
        }

    }

    /**
     * 批量更新老客户
     *
     * @param customerIds
     */
    public void batchUpdateOldCustomers(List<Long> customerIds) {
        CrmCustomerBase crmCustomerBase = new CrmCustomerBase();
        crmCustomerBase.setCustomerIdentity(CustomerIdentityEnum.OLD_CUSTOMER.getCode());
        crmCustomerBaseService.getBaseMapper().updateByPrimaryKeySelective(crmCustomerBase, customerIds);
    }

    /**
     * 增加释放公海原因
     *
     * @param updateCustomerIdList 需要释放的客户id集合
     */
    private void addCustomerReleaseRecord(Set<Long> updateCustomerIdList) {
        if (CollUtil.isEmpty(updateCustomerIdList)) {
            return;
        }
        List<CrmCustomerBase> crmCustomerBaseList = crmCustomerBaseService.getBaseMapper()
                .selectCustomerByCustomerIds(updateCustomerIdList.stream().toList());
        if (CollUtil.isEmpty(crmCustomerBaseList)) {
            return;
        }

        for (CrmCustomerBase crmCustomerBase : crmCustomerBaseList) {
            crmCustomerBase.setFollowedUpReason("客户数量超出库容阈值");
        }

        Map<Long, CrmCustomerBase> customerBaseMap = crmCustomerBaseList.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, Function.identity()));
        doAddOperationRecord(updateCustomerIdList.stream().toList(), customerBaseMap);

    }
}
