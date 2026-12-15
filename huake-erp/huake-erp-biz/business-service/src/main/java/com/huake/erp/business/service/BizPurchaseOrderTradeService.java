package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderTradeMapper;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.LinkedList;
import java.util.List;

/**
 * 采购订单相关交易信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Service
public class BizPurchaseOrderTradeService extends ServiceImpl<BizPurchaseOrderTradeMapper, BizPurchaseOrderTrade> {

    /**
     * 根据母单交货日期批量插入子单交货日期
     *
     * @param ids          子单id集合
     * @param deliveryDate 交货日期
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(List<Long> ids, Date deliveryDate, List<BizPurchaseOrderTrade> purchaseOrderTrades) {
        List<BizPurchaseOrderTrade> orderTrades = new LinkedList<>();
        if (CollUtil.isNotEmpty(ids)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            ids.forEach(i -> {
                BizPurchaseOrderTrade orderTrade = new BizPurchaseOrderTrade();
                orderTrade.setPurchaseId(i);
                orderTrade.setDeliveryDate(deliveryDate);
                orderTrade.setTenantId(user.getTenantId());
                orderTrades.add(orderTrade);
            });
        }
        if (CollUtil.isNotEmpty(purchaseOrderTrades)) {
            orderTrades.addAll(purchaseOrderTrades);
        }
        saveOrUpdateBatch(orderTrades);
    }

    /**
     * 删除交易信息
     *
     * @param purchaseIds 采购订单id集合
     */
    public void deleteByPurchaseIds(List<Long> purchaseIds) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return;
        }
        LambdaQueryWrapper<BizPurchaseOrderTrade> wrapper = new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                .in(BizPurchaseOrderTrade::getPurchaseId, purchaseIds);
        remove(wrapper);
    }
}
