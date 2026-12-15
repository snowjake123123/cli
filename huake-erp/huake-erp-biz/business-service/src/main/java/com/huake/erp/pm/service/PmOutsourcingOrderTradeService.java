package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOrderTradeMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderTrade;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 委外订单交易信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
public class PmOutsourcingOrderTradeService extends ServiceImpl<PmOutsourcingOrderTradeMapper, PmOutsourcingOrderTrade> {

    /**
     * 新增交易信息
     *
     * @param orderId 委外订单Id
     * @param trade   交易信息
     */
    public void insert(Long orderId, PmOutsourcingOrderTrade trade) {
        if (Objects.isNull(trade)) {
            return;
        }
        trade.setOrderId(orderId);
        this.baseMapper.insert(trade);
    }

    /**
     * 根据订单Id查询交易信息
     *
     * @param orderId 委外订单Id
     * @return 交易信息
     */
    public PmOutsourcingOrderTrade getTradeByOrderId(Long orderId) {
        LambdaQueryWrapper<PmOutsourcingOrderTrade> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderTrade>()
                .eq(PmOutsourcingOrderTrade::getOrderId, orderId);
        return this.getOne(queryWrapper);
    }

    /**
     * 修改交易信息
     *
     * @param orderId 委外订单Id
     * @param trade   委外订单交易信息
     */
    public void edit(Long orderId, PmOutsourcingOrderTrade trade) {
        if (Objects.isNull(trade)) {
            return;
        }
        trade.setOrderId(orderId);

        // 防止多次点击修改时数据混合的状况出现
        if (Objects.isNull(trade.getTradeId())) {
            PmOutsourcingOrderTrade trade1 = getTradeByOrderId(orderId);
            if (Objects.nonNull(trade1)) {
                trade.setTradeId(trade1.getTradeId());
            }
        }
        if (Objects.isNull(trade.getTradeId())) {
            this.insert(orderId, trade);
            return;
        }
        this.updateById(trade);
    }

    /**
     * 根据订单Id删除交易信息
     *
     * @param outsourcingOrderIdList 委外订单Id
     */
    public void deleteByOrderIds(List<Long> outsourcingOrderIdList) {
        if (CollUtil.isEmpty(outsourcingOrderIdList)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingOrderTrade> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderTrade>()
                .in(PmOutsourcingOrderTrade::getOrderId, outsourcingOrderIdList);
        this.remove(queryWrapper);
    }
}
