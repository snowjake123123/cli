package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsPaymentRelationBillMapper;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 付款单关联订单业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Service
public class FmsPaymentRelationBillService extends ServiceImpl<FmsPaymentRelationBillMapper, FmsPaymentRelationBill> {
    /**
     * 批量插入付款单关联订单
     *
     * @param relationBills 付款单关联订单集合
     */
    public void insertBatch(List<FmsPaymentRelationBill> relationBills) {
        baseMapper.insertBatch(relationBills);
    }

    /**
     * 批量更新是否作废
     */
    public void updateIsCancel(List<Long> ids, Integer isCancel) {
        update(new LambdaUpdateWrapper<FmsPaymentRelationBill>()
                .set(FmsPaymentRelationBill::getIsCancel, isCancel)
                .in(FmsPaymentRelationBill::getId, ids));
    }

    public void deleteRelationBillsByPaymentBillIds(List<Long> paymentBillIds) {
        baseMapper.delete(new LambdaQueryWrapper<FmsPaymentRelationBill>().in(FmsPaymentRelationBill::getBillId, paymentBillIds));
    }
}
