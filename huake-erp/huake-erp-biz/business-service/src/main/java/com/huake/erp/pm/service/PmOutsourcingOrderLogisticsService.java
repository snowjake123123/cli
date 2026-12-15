package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.pm.dao.PmOutsourcingOrderLogisticsMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderLogistics;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 委外订单物流信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
public class PmOutsourcingOrderLogisticsService extends ServiceImpl<PmOutsourcingOrderLogisticsMapper, PmOutsourcingOrderLogistics> {

    /**
     * 新增委外订单物流信息
     *
     * @param orderId   委外订单Id
     * @param logistics 委外订单-物流信息
     */
    public void insert(Long orderId, PmOutsourcingOrderLogistics logistics) {
        if (Objects.isNull(logistics)) {
            return;
        }
        logistics.setOrderId(orderId);
        this.save(logistics);
    }

    /**
     * 根据委外订单Id查询委外订单物流信息
     *
     * @param orderId 委外订单Id
     * @return 委外订单物流信息
     */
    public PmOutsourcingOrderLogistics getLogisticsByOrderId(Long orderId) {
        LambdaQueryWrapper<PmOutsourcingOrderLogistics> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderLogistics>()
                .eq(PmOutsourcingOrderLogistics::getOrderId, orderId);
        return this.getOne(queryWrapper);
    }

    /**
     * 修改委外订单物流信息
     *
     * @param orderId   委外订单Id
     * @param logistics 委外订单物流信息
     */
    public void edit(Long orderId, PmOutsourcingOrderLogistics logistics) {
        if (Objects.isNull(logistics)) {
            return;
        }
        logistics.setOrderId(orderId);

        if (BizCommonCheckUtils.isNewOrder(logistics.getLogisticsId())) {
            insert(orderId, logistics);
            return;
        }
        this.updateById(logistics);

    }

    /**
     * 删除委外订单物流信息
     *
     * @param outsourcingOrderIdList 委外订单Id列表
     */
    public void deleteByOrderIds(List<Long> outsourcingOrderIdList) {
        if (CollUtil.isEmpty(outsourcingOrderIdList)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingOrderLogistics> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderLogistics>()
                .in(PmOutsourcingOrderLogistics::getOrderId, outsourcingOrderIdList);
        this.remove(queryWrapper);
    }
}
