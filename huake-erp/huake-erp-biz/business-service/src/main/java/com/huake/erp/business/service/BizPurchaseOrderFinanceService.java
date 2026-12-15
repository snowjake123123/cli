package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderFinanceMapper;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 采购订单相关财务信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Service
public class BizPurchaseOrderFinanceService extends ServiceImpl<BizPurchaseOrderFinanceMapper,
        BizPurchaseOrderFinance> {


    /**
     * 根据采购订单删除财务信息
     *
     * @param purchaseIds 采购订单id集合
     */
    public void deleteByPurchaseIds(List<Long> purchaseIds) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return;
        }
        LambdaQueryWrapper<BizPurchaseOrderFinance> wrapper = new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                .in(BizPurchaseOrderFinance::getPurchaseId, purchaseIds);
        remove(wrapper);
    }
}
