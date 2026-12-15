package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInputRelCardCostMapper;
import com.huake.erp.fms.entity.FmsInputRelCardCost;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Service
@Slf4j
public class FmsInputRelCardCostService extends ServiceImpl<FmsInputRelCardCostMapper, FmsInputRelCardCost> {

    /**
     * 根据源单卡片id查询费用信息
     *
     * @param orderCardId 源单卡片id
     * @return 费用信息列表
     */
    public List<FmsInputRelCardCost> getCostByCardId(Long orderCardId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputRelCardCost>()
                .eq(FmsInputRelCardCost::getOrderCardId, orderCardId));
    }

    /**
     * 根据源单卡片id集合批量查询费用信息
     *
     * @param orderCardIds 源单卡片id集合
     * @return 费用信息列表
     */
    public List<FmsInputRelCardCost> getCostByCardIds(List<Long> orderCardIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputRelCardCost>()
                .in(FmsInputRelCardCost::getOrderCardId, orderCardIds));
    }
}
