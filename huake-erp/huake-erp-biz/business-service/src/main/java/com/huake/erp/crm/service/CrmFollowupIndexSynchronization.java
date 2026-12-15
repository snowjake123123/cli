package com.huake.erp.crm.service;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import org.springframework.transaction.support.TransactionSynchronization;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 合并一次物理事务中的客户索引刷新范围，在提交前登记 Outbox。
 */
final class CrmFollowupIndexSynchronization implements TransactionSynchronization {

    private final CrmFollowupRecalculatedListener listener;
    private final Table<Long, Long, Map<Long, Boolean>> changes = HashBasedTable.create();

    CrmFollowupIndexSynchronization(CrmFollowupRecalculatedListener listener) {
        this.listener = listener;
    }

    void add(Long tenantId, Long orgId, List<Long> customerIds, boolean refreshCustomerDocument) {
        Map<Long, Boolean> customers = changes.row(tenantId).computeIfAbsent(orgId, ignored -> new LinkedHashMap<>());
        customerIds.forEach(customerId -> customers.merge(customerId, refreshCustomerDocument, Boolean::logicalOr));
    }

    /**
     * 在提交前登记合并后的完整刷新和局部刷新，由 Outbox 在提交后投递。
     *
     * @param readOnly 当前事务是否为只读事务
     */
    @Override
    public void beforeCommit(boolean readOnly) {
        for (var change : changes.cellSet()) {
            Map<Boolean, List<Long>> byScope = change.getValue().entrySet().stream()
                    .collect(Collectors.groupingBy(Map.Entry::getValue, Collectors.mapping(Map.Entry::getKey, Collectors.toList())));
            byScope.forEach((full, ids) -> listener.saveMessages(change.getRowKey(), change.getColumnKey(), ids, full));
        }
    }
}
