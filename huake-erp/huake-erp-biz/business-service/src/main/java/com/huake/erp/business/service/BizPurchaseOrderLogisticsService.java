package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderLogisticsMapper;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.vo.req.BizPurchaseOrderLogisticsVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 采购订单相关物流信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Slf4j
@Service
public class BizPurchaseOrderLogisticsService extends ServiceImpl<BizPurchaseOrderLogisticsMapper,
        BizPurchaseOrderLogistics> {

    /**
     * 新增内销订单的物流信息
     *
     * @param orderLogisticsVo 物流信息对象
     * @param purchaseId       订单id
     */
    public void addLogisticsWithOrder(BizPurchaseOrderLogisticsVo orderLogisticsVo, Long purchaseId) {
        BizPurchaseOrderLogistics orderLogistics = new BizPurchaseOrderLogistics();
        BeanUtils.copyProperties(orderLogisticsVo, orderLogistics);
        orderLogistics.setId(null);
        orderLogistics.setPurchaseId(purchaseId);
        baseMapper.insert(orderLogistics);
    }

    /**
     * 修改相关物流信息
     *
     * @param orderLogisticsVo 物流信息接收参数对象
     */
    public void updateById(BizPurchaseOrderLogisticsVo orderLogisticsVo) {
        BizPurchaseOrderLogistics orderLogistics = new BizPurchaseOrderLogistics();
        BeanUtils.copyProperties(orderLogisticsVo, orderLogistics);
        baseMapper.updateById(orderLogistics);
    }

    /**
     * 根据采购订单删除物流信息
     *
     * @param purchaseIds 采购订单id集合
     */
    public void deleteByPurchaseIds(List<Long> purchaseIds) {
        if (CollUtil.isEmpty(purchaseIds)) {
            return;
        }
        LambdaQueryWrapper<BizPurchaseOrderLogistics> queryWrapper = new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                .in(BizPurchaseOrderLogistics::getPurchaseId, purchaseIds);
        remove(queryWrapper);
    }
}
