package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingOrderMapper;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 开票申请单关联订单 服务实现类
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Service
@Deprecated
public class FmsInvoicingOrderService extends ServiceImpl<FmsInvoicingOrderMapper, FmsInvoicingOrder> {

    /**
     * 新增/更新 开票申请单管理按订单数据
     *
     * @param applicationId 开票申请id
     * @param orders        订单
     */
    public void insertOrUpdate(Long applicationId, List<FmsInvoicingOrder> orders) {
        for (FmsInvoicingOrder order : orders) {
            order.setApplicationId(applicationId);
        }

        // 批量新增
        List<FmsInvoicingOrder> insertBatch = orders.stream()
                .filter(ord -> Objects.isNull(ord.getId()))
                .toList();
        if (CollUtil.isNotEmpty(insertBatch)) {
            saveBatch(insertBatch);
        }

        // 批量修改
        List<FmsInvoicingOrder> updateBatch = orders.stream()
                .filter(ord -> Objects.nonNull(ord.getId()))
                .toList();
        if (CollUtil.isNotEmpty(updateBatch)) {
            updateBatchById(updateBatch);
        }

        // 批量删除
        List<FmsInvoicingOrder> dbOrders = getFmsInvoicingOrderByApplication(Collections.singletonList(applicationId));
        List<Long> dbIds = dbOrders.stream().map(FmsInvoicingOrder::getId).toList();
        List<Long> updateIds = updateBatch.stream().map(FmsInvoicingOrder::getId).toList();
        List<Long> removeIds = dbIds.stream().filter(id -> !updateIds.contains(id)).toList();
        if (CollUtil.isNotEmpty(removeIds)) {
            removeByIds(removeIds);
        }
    }

    /**
     * 根据开票申请id获取开票申请关联的订单信息
     *
     * @param applicationIds 开票申请id
     * @return 开票申请关联的订单
     */
    public List<FmsInvoicingOrder> getFmsInvoicingOrderByApplication(List<Long> applicationIds) {
        LambdaQueryWrapper<FmsInvoicingOrder> queryWrapper = new LambdaQueryWrapper<FmsInvoicingOrder>()
                .in(FmsInvoicingOrder::getApplicationId, applicationIds);
        return list(queryWrapper);
    }

    /**
     * 查询销售订单关联的且已经生成销项票的开票申请单列表
     *
     * @param orderId
     * @return
     */
    public List<FmsInvoicingOrder> getFmsInvoicingOrdersByDomesticOrderId(Long orderId) {
        Assert.notNull(orderId, "订单id不能为空");
        return baseMapper.getFmsInvoicingOrdersByDomesticOrderId(orderId);
    }
}
