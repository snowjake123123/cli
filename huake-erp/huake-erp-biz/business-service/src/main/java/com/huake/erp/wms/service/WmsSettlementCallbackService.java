package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.entity.WmsSettlementBase;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 物流结算单 - 回调
 *
 * @author wangkai
 * @since 2023-05-25
 */
@Service("wmsSettlementCallbackService")
public class WmsSettlementCallbackService extends ServiceImpl<WmsSettlementBaseMapper, WmsSettlementBase> {

    /**
     * 更新开票状态
     *
     * @param settlementIds 物流结算单ID列表
     */
    public void updateInvoicingStatus(List<Long> settlementIds, Integer invoiceStatus) {
        this.baseMapper.update(new LambdaUpdateWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSettlementId, settlementIds)
                .set(WmsSettlementBase::getInvoicingStatus, invoiceStatus));
    }

    /**
     * 更新付款状态
     *
     * @param settlementIds 物流结算单ID
     */
    public void updatePaymentStatus(List<Long> settlementIds, Integer paymentStatus) {
        this.baseMapper.update(new LambdaUpdateWrapper<WmsSettlementBase>()
                .in(WmsSettlementBase::getSettlementId, settlementIds)
                .set(WmsSettlementBase::getPaymentStatus, paymentStatus));
    }
}

