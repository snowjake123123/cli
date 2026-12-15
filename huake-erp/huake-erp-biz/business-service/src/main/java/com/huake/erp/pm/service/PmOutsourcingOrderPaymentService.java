package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOrderPaymentMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderPayment;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 委外订单付款计划信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
public class PmOutsourcingOrderPaymentService extends ServiceImpl<PmOutsourcingOrderPaymentMapper, PmOutsourcingOrderPayment> {

    /**
     * 付款信息
     *
     * @param orderId     委外订单Id
     * @param paymentList 付款信息
     */
    public void insertBatch(Long orderId, List<PmOutsourcingOrderPayment> paymentList) {
        if (CollUtil.isEmpty(paymentList)) {
            return;
        }
        paymentList.forEach(payment -> payment.setOrderId(orderId));
        this.saveBatch(paymentList);
    }

    /**
     * 根据订单Id查询付款信息
     *
     * @param orderId 委外订单Id
     * @return 付款信息
     */
    public List<PmOutsourcingOrderPayment> getPaymentByOrderId(Long orderId) {
        LambdaQueryWrapper<PmOutsourcingOrderPayment> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderPayment>()
                .eq(PmOutsourcingOrderPayment::getOrderId, orderId);
        return this.list(queryWrapper);
    }

    /**
     * 修改付款信息
     *
     * @param orderId     委外订单Id
     * @param paymentList 付款信息
     */
    public void edit(Long orderId, List<PmOutsourcingOrderPayment> paymentList) {
        // 根据订单id删除付款信息
        this.remove(new LambdaQueryWrapper<PmOutsourcingOrderPayment>().eq(PmOutsourcingOrderPayment::getOrderId, orderId));
        // 新增付款信息
        this.insertBatch(orderId, paymentList);
    }

    /**
     * 根据订单Id删除付款信息
     *
     * @param orderIdList 委外订单Id
     */
    public void deleteByOrderIds(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        this.remove(new LambdaQueryWrapper<PmOutsourcingOrderPayment>().in(PmOutsourcingOrderPayment::getOrderId, orderIdList));
    }
}
