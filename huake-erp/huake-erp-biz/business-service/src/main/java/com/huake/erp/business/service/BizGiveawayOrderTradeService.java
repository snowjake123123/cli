package com.huake.erp.business.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizGiveawayOrderTradeMapper;
import com.huake.erp.business.entity.BizGiveawayOrderTrade;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 赠品订单交易信息(BizGiveawayOrderTrade)表服务实现类
 *
 * @author jiangzc
 * @since 2023-09-19
 */

@Service

public class BizGiveawayOrderTradeService extends ServiceImpl<BizGiveawayOrderTradeMapper, BizGiveawayOrderTrade> {


    /**
     * 新增交易信息
     *
     * @param orderTrade
     * @param orderId
     */
    public void addTradeWithOrder(BizGiveawayOrderTrade orderTrade, long orderId) {
        orderTrade.setOrderId(orderId);
        baseMapper.insert(orderTrade);
    }

    /**
     * 修改交易信息
     *
     * @param orderTrade 交易信息
     */
    public void updateTrade(BizGiveawayOrderTrade orderTrade, Long orderId) {
        baseMapper.delete(new LambdaQueryWrapper<BizGiveawayOrderTrade>()
                .eq(BizGiveawayOrderTrade::getOrderId, orderId));

        BizGiveawayOrderTrade bizGiveawayOrderTrade = new BizGiveawayOrderTrade();
        BeanUtil.copyProperties(orderTrade, bizGiveawayOrderTrade);
        bizGiveawayOrderTrade.setOrderId(orderId);
        baseMapper.insert(bizGiveawayOrderTrade);
    }

    /**
     * 根据赠品单id获取交易信息
     *
     * @param orderId 赠品单id
     * @return 交易信息
     */
    public BizGiveawayOrderTrade getTradeByOrderId(Long orderId) {
        BizGiveawayOrderTrade orderTrade = baseMapper.selectOne(new LambdaQueryWrapper<BizGiveawayOrderTrade>()
                .eq(BizGiveawayOrderTrade::getOrderId, orderId));
        if (ObjectUtil.isNull(orderTrade)) {
            return new BizGiveawayOrderTrade();
        }
        return orderTrade;
    }

    public void delTradeWithOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizGiveawayOrderTrade>().in(BizGiveawayOrderTrade::getOrderId, ids));
    }
}
