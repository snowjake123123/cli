package com.huake.erp.crm.service;

import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.crm.dao.CrmFollowupOrderMapper;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.crm.enums.CrmFollowupReasonTypeEnum;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.vo.CrmFollowupRecalculatedEvent;
import com.huake.erp.system.service.CrmFollowedUpCommonService;
import com.huake.erp.system.service.CrmFollowupLedgerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 订单成功提交与失效的 CRM 事实登记，不改变原订单审批或撤回业务。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CrmFollowupOrderService {

    private final CrmFollowupOrderMapper mapper;
    private final CrmFollowupLedgerService ledgerService;
    private final CrmFollowedUpCommonService commonService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 在成交状态和个人下单时间改变前保留原周期，再登记真实提交人。
     *
     * @param customerId 原订单客户
     * @param orderId 订单主键
     * @param sourceType 内销、出口、跨境或在线订单类型
     * @param submitterId 本次实际提交人
     */
    @Transactional(rollbackFor = Exception.class)
    public void submitted(Long customerId, Long orderId, Integer sourceType, Long submitterId) {
        if (!validSource(customerId, orderId, sourceType) || !JHLongUtil.isNotNullOrZero(submitterId)) {
            return;
        }
        CrmFollowupAction action = mapper.selectOrder(orderId, sourceType);
        if (action == null || action.getEffectiveAt() == null
                || !Objects.equals(customerId, action.getCustomerId())) {
            return;
        }
        if (JHLongUtil.isNotNullOrZero(action.getUserId())) {
            return;
        }
        ledgerService.lockWarningOrganization(action.getOrgId(), action.getTenantId());
        boolean firstDeal = CustomerDealStatusEnum.UNSETTLED.getDealStatus().equals(mapper.lockDealStatus(action));
        log.debug("准备保存订单提交前的预警，orderId={}, firstDeal={}", orderId, firstDeal);
        // 1. 成交状态切换前保留各分管人正在使用的未跟进期限。
        if (firstDeal) {
            commonService.recalculateContactDeadlinesBeforeOrder(action);
            ledgerService.captureOrderWarnings(action, true);
        }
        // 2. 保留真实提交人的原周期，再登记本次提交和切换下单时钟。
        action.setUserId(submitterId);
        action.setOperatorId(submitterId);
        CrmChargeUser assignment = ledgerService.lockOrderOwner(action);
        if (assignment == null) {
            return;
        }
        if (!ledgerService.preserveLegacyOrderDeadline(assignment)) {
            commonService.recalculateOrderDeadline(action);
        }
        if (!ledgerService.record(List.of(action)).isEmpty()) {
            ledgerService.captureOrderWarnings(action, false);
            if (!firstDeal) {
                commonService.recalculateOrderDeadline(action);
            }
            log.debug("订单成功事实已登记，orderId={}，sourceType={}，submitterId={}", orderId, sourceType, submitterId);
        }
    }

    /**
     * 在成交状态重算前失效原订单依据。
     *
     * @param customerId 原订单客户
     * @param orderId 原订单主键
     * @param sourceType 原订单类型
     * @return 已失效订单。没有原个人事实时仅保留客户范围
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmFollowupAction invalidateOrderFact(Long customerId, Long orderId, Integer sourceType) {
        if (!validSource(customerId, orderId, sourceType)) {
            return null;
        }
        CrmFollowupAction order = mapper.selectOrder(orderId, sourceType);
        if (order == null || order.getEffectiveAt() != null || !Objects.equals(customerId, order.getCustomerId())) {
            return null;
        }
        ledgerService.lockWarningOrganization(order.getOrgId(), order.getTenantId());
        mapper.lockDealStatus(order);
        if (JHLongUtil.isNotNullOrZero(order.getId())) {
            ledgerService.lockOrderOwner(order);
            if (!ledgerService.invalidateOrderAction(order)) {
                order.setId(null);
            }
        }
        log.debug("已核对失效订单的原动作，orderId={}, actionId={}", orderId, order.getId());
        return order;
    }

    /**
     * 按客户状态和剩余下单依据恢复期限，用当前配置重算截止和预警，再检查强开。
     *
     * @param order 本次已失效的订单
     * @param dealStatusChanged 状态切换后是否已重算全部期限
     */
    public void recalculateInvalidatedOrder(CrmFollowupAction order, boolean dealStatusChanged) {
        log.debug("按订单失效重算客户预警，orderId={}, dealStatusChanged={}", order.getSourceId(), dealStatusChanged);
        boolean currentOwner = JHLongUtil.isNotNullOrZero(order.getId()) && ledgerService.lockOrderOwner(order) != null;
        if (!dealStatusChanged && !currentOwner) {
            return;
        }
        if (!dealStatusChanged) {
            commonService.recalculateOrderDeadline(order);
        }
        ledgerService.recalculateActiveDeadlines(order.getOrgId(), order.getTenantId(), order.getCustomerId(),
                dealStatusChanged ? null : order.getChargeUserId(), null);
        log.debug("订单失效期限重算完成，orderId={}, currentOwner={}", order.getSourceId(), currentOwner);
        Integer reasonType = dealStatusChanged ? null : CrmFollowupReasonTypeEnum.NO_ORDER.getValue();
        eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                List.of(order.getCustomerId()), dealStatusChanged ? List.of() : List.of(order.getUserId()),
                order.getOrgId(), order.getTenantId(), Set.of(), true, reasonType));
    }

    /**
     * 仅接受已接入的四类销售订单，散客单不产生 CRM 事实。
     */
    private boolean validSource(Long customerId, Long orderId, Integer sourceType) {
        return JHLongUtil.isNotNullOrZero(customerId) && JHLongUtil.isNotNullOrZero(orderId)
                && sourceType != null && List.of(12, 13, 135, 136).contains(sourceType);
    }
}
