package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOrderFinanceMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderFinance;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 委外订单财务信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
public class PmOutsourcingOrderFinanceService extends ServiceImpl<PmOutsourcingOrderFinanceMapper, PmOutsourcingOrderFinance> {

    /**
     * 新增委外订单-财务信息
     *
     * @param orderId 委外订单Id
     * @param finance 财务信息
     */
    public void insert(Long orderId, PmOutsourcingOrderFinance finance) {
        if (Objects.isNull(finance)) {
            return;
        }

        finance.setOrderId(orderId);
        this.save(finance);
    }

    /**
     * 根据订单Id获取财务信息
     *
     * @param orderId 订单Id
     * @return 财务信息
     */
    public PmOutsourcingOrderFinance getFinanceByOrderId(Long orderId) {
        LambdaQueryWrapper<PmOutsourcingOrderFinance> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderFinance>()
                .eq(PmOutsourcingOrderFinance::getOrderId, orderId);
        return this.getOne(queryWrapper);
    }

    /**
     * 修改委外订单-财务信息
     *
     * @param orderId 委外订单Id
     * @param finance 财务信息
     */
    public void edit(Long orderId, PmOutsourcingOrderFinance finance) {
        if (Objects.isNull(finance)) {
            return;
        }
        finance.setOrderId(orderId);

        // 防止多次点击修改时数据混合的状况出现
        if (Objects.isNull(finance.getFinanceId())) {
            PmOutsourcingOrderFinance finance1 = getFinanceByOrderId(orderId);
            if (Objects.nonNull(finance1)) {
                finance.setFinanceId(finance1.getFinanceId());
            }
        }
        if (Objects.isNull(finance.getFinanceId())) {
            this.insert(orderId, finance);
            return;
        }
        this.updateById(finance);
    }

    /**
     * 根据订单Id删除财务信息
     *
     * @param orderIdList 订单Id
     */
    public void deleteByOrderIds(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingOrderFinance> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderFinance>()
                .in(PmOutsourcingOrderFinance::getOrderId, orderIdList);
        this.remove(queryWrapper);
    }
}
