package com.huake.erp.wms.service.change;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.service.change.FmsExpenseApplyChangeService;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.service.change.FmsPaymentApplyBillChangeService;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.entity.WmsSettlementBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 物流结算单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-17
 */

@Service
@Slf4j
public class WmsSettlementChangeService extends ServiceImpl<WmsSettlementBaseMapper, WmsSettlementBase> {

    @Resource
    private FmsExpenseApplyChangeService fmsExpenseApplyChangeService;
    @Resource
    private FmsPaymentApplyBillChangeService fmsPaymentApplyBillChangeService;
    @Resource
    private FmsInputInvoiceChangeService fmsInputInvoiceChangeService;

    @Transactional(rollbackFor = Exception.class)
    public void freezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("WmsSettlementCancelService::freezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }
        // 物流结算单冻结
        update(new LambdaUpdateWrapper<WmsSettlementBase>()
                .set(WmsSettlementBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        // 将物流结算单的关联单据标记为冻结状态  费用报销 付款申请  以及更下游的付款  进项发票
        Set<Long> settlementIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        fmsExpenseApplyChangeService.freezeOrderWithBackward(settlementIds);
        fmsPaymentApplyBillChangeService.freezeOrderForPurchaseOrderChangeWithBackward(settlementIds);
        fmsInputInvoiceChangeService.freezeOrderForPurchaseOrderChange(settlementIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrderWithBackward(Set<Long> parentOrderIds) {
        log.info("WmsSettlementCancelService::unFreezeOrderWithBackward: {}", parentOrderIds);
        if (CollUtil.isEmpty(parentOrderIds)) {
            return;
        }
        List<WmsSettlementBase> settlementBases = list(new LambdaQueryWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        if (CollUtil.isEmpty(settlementBases)) {
            return;
        }
        // 物流结算单解除冻结
        update(new LambdaUpdateWrapper<WmsSettlementBase>()
                .set(WmsSettlementBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsSettlementBase::getSourceBillId, parentOrderIds));
        // 将物流结算单的关联单据标记为未冻结状态  费用报销 付款申请  以及更下游的付款  进项发票
        Set<Long> entryIds = settlementBases.stream().map(WmsSettlementBase::getSettlementId).collect(Collectors.toSet());
        fmsExpenseApplyChangeService.unFreezeOrderWithBackward(entryIds);
        fmsPaymentApplyBillChangeService.unFreezeOrderForPurchaseOrderChangeWithBackward(entryIds);
        fmsInputInvoiceChangeService.unFreezeOrderForPurchaseOrderChange(entryIds);
    }

}
