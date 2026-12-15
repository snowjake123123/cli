package com.huake.erp.crm.service;

import com.google.common.collect.Lists;
import com.huake.erp.business.api.message.BusinessMessage;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.transaction.message.OutboxMessageResult;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.crm.vo.CrmFollowupEsRefreshMessage;
import com.huake.erp.crm.vo.CrmFollowupRecalculatedEvent;
import com.huake.erp.model.base.response.ResultCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

/**
 * 在业务事务内登记客户待跟进索引消息，提交后由 Outbox 投递。
 *
 * @author 杨海生
 * @since 2026-11-02
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CrmFollowupRecalculatedListener {

    private final OutboxService outboxService;

    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;

    /**
     * 在成功事实的事务内持久化客户范围，消费时重新读取当前业务数据。
     *
     * @param event 客户待跟进事实变更事件
     */
    @EventListener
    public void refreshCustomers(CrmFollowupRecalculatedEvent event) {
        enqueue(event.getTenantId(), event.getOrgId(), event.getCustomerIds(), true);
    }

    /**
     * 普通客户写入更新分管代次或成交状态时也登记同一索引消息。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 受影响客户 ID
     */
    public void enqueue(Long tenantId, Long orgId, List<Long> customerIds) {
        enqueue(tenantId, orgId, customerIds, false);
    }

    /**
     * 在当前业务事务内登记索引消息，释放客户或移除分管时同步完整客户文档。
     *
     * @param tenantId 租户 ID
     * @param orgId 组织 ID
     * @param customerIds 受影响客户 ID
     * @param refreshCustomerDocument 是否同时同步客户基础文档
     * @throws ServiceException 消息登记失败，向上传递以回滚业务事务
     */
    public void enqueue(Long tenantId, Long orgId, List<Long> customerIds, boolean refreshCustomerDocument) {
        if (!esEnabled || customerIds.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            saveMessages(tenantId, orgId, customerIds.stream().distinct().toList(), refreshCustomerDocument);
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            log.warn("客户索引消息无法登记到当前事务，orgId={}, customerCount={}", orgId, customerIds.size());
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }

        // 同步对象随物理事务挂起和恢复，独立事务各自合并。
        CrmFollowupIndexSynchronization pending = TransactionSynchronizationManager.getSynchronizations().stream()
                .filter(CrmFollowupIndexSynchronization.class::isInstance)
                .map(CrmFollowupIndexSynchronization.class::cast)
                .findFirst().orElseGet(() -> {
                    CrmFollowupIndexSynchronization synchronization = new CrmFollowupIndexSynchronization(this);
                    TransactionSynchronizationManager.registerSynchronization(synchronization);
                    return synchronization;
                });
        pending.add(tenantId, orgId, customerIds, refreshCustomerDocument);
        log.debug("客户索引刷新已加入事务合并，orgId={}, customerCount={}", orgId, customerIds.size());
    }

    void saveMessages(Long tenantId, Long orgId, List<Long> customerIds, boolean refreshCustomerDocument) {
        for (List<Long> batch : Lists.partition(customerIds, 500)) {
            OutboxMessageResult result = outboxService.sendMessage(
                    new CrmFollowupEsRefreshMessage(tenantId, orgId, batch, refreshCustomerDocument),
                    BusinessMessage.refreshCrmFollowupIndex());
            // Outbox 以结果返回失败，向上传递才能回滚业务及已写入的消息。
            if (!result.isSuccess()) {
                log.warn("客户索引消息登记失败，orgId={}, errorCode={}", orgId, result.getErrorCode());
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
        log.debug("已登记客户索引更新消息，orgId={}, customerCount={}, refreshCustomerDocument={}",
                orgId, customerIds.size(), refreshCustomerDocument);
    }
}
