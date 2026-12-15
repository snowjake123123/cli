package com.huake.erp.business.service.inq;

import com.huake.erp.business.dao.inq.InqInquiryWriteMapper;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.service.inq.model.InqInquiryWriteContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.InqErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.Connection;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 询价写入的头锁；不创建新事务，不允许采购锁后再补销售锁。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InqInquiryWriteGuardService {

    private final InqInquiryWriteMapper writeMapper;
    private final InqPurInquirySheetPermissionQueryService accessService;

    /**
     * 先发现关联，再按销售头、采购头及各自主键顺序锁定。
     *
     * @param inquiryIds 采购头集合
     * @return 本次事务持有的写上下文
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public InqInquiryWriteContext lock(Collection<Long> inquiryIds) {
        requireTransaction();
        if (inquiryIds == null || inquiryIds.isEmpty() || inquiryIds.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        Set<Long> ids = new TreeSet<>(inquiryIds);
        if (ids.size() != inquiryIds.size()) {
            throw new ServiceException(InqErrorCode.E92100);
        }
        // 锁前读取只发现归属；锁后的头和权限才参与写入决策。
        List<InqPurInquirySheet> discovered = writeMapper.findPurchaseHeads(ids);
        if (discovered.size() != ids.size()) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        discovered.forEach(accessService::requireScope);
        Set<Long> saleIds = discovered.stream().map(InqPurInquirySheet::getSourceOrderId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toCollection(TreeSet::new));
        InqInquiryWriteContext context = new InqInquiryWriteContext();
        if (!saleIds.isEmpty()) {
            List<InqSaleInquiry> sales = writeMapper.lockSaleHeads(saleIds);
            if (sales.size() != saleIds.size()) {
                throw new ServiceException(InqErrorCode.E92070);
            }
            sales.forEach(head -> {
                accessService.requireSaleScope(head);
                context.getSaleHeads().put(head.getInquiryId(), head);
            });
        }
        List<InqPurInquirySheet> heads = writeMapper.lockPurchaseHeads(ids);
        if (heads.size() != ids.size()) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        for (InqPurInquirySheet head : heads) {
            accessService.requireScope(head);
            Long saleId = head.getSourceOrderId();
            if (JHLongUtil.isNotNullOrZero(saleId) && !context.getSaleHeads().containsKey(saleId)) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            if (JHLongUtil.isNotNullOrZero(saleId)
                    && !Objects.equals(context.getSaleHeads().get(saleId).getPurInquiryId(), head.getInquiryId())) {
                throw new ServiceException(InqErrorCode.E92098);
            }
            context.getPurchaseHeads().put(head.getInquiryId(), head);
        }
        return context;
    }

    private void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || !Objects.equals(TransactionSynchronizationManager.getCurrentTransactionIsolationLevel(), Connection.TRANSACTION_READ_COMMITTED)) {
            throw new IllegalStateException("Inquiry writes require an outer READ_COMMITTED transaction");
        }
    }
}
