package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderPaymentMapper;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 采购订单相关付款计划业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Service
public class BizPurchaseOrderPaymentService extends ServiceImpl<BizPurchaseOrderPaymentMapper,
        BizPurchaseOrderPayment> {

    /**
     * 批量添加采购订单相关付款计划
     *
     * @param id                  采购订单id
     * @param purchasePaymentList 付款计划集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(Long id, List<BizPurchaseOrderPayment> purchasePaymentList) {
        for (BizPurchaseOrderPayment payment : purchasePaymentList) {
            payment.setId(null);
            payment.setPurchaseId(id);
        }
        saveBatch(purchasePaymentList);
    }

    /**
     * 根据采购订单id删除相关付款计划信息
     *
     * @param purchaseIdList 采购订单id集合
     */
    public void deleteByPurchaseIds(List<Long> purchaseIdList) {
        if (CollUtil.isEmpty(purchaseIdList)) {
            return;
        }
        baseMapper.deleteByPurchaseId(purchaseIdList);
    }

}
