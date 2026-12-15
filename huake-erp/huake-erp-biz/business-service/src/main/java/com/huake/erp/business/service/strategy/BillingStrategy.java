package com.huake.erp.business.service.strategy;

import com.huake.erp.business.vo.req.BizPurchaseOrderVo;

public interface BillingStrategy {
    void submit(Long id, BizPurchaseOrderVo purchaseOrderVo);
}