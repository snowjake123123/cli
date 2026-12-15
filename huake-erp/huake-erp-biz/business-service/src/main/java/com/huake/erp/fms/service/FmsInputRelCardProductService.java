package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInputRelCardProductMapper;
import com.huake.erp.fms.entity.FmsInputRelCardProduct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */
@Service
@Slf4j
public class FmsInputRelCardProductService extends ServiceImpl<FmsInputRelCardProductMapper, FmsInputRelCardProduct> {

    /**
     * 根据源单卡片id查询产品信息
     *
     * @param orderCardId 源单卡片id
     * @return 产品信息列表
     */
    public List<FmsInputRelCardProduct> getProductByCardId(Long orderCardId) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputRelCardProduct>()
                .eq(FmsInputRelCardProduct::getOrderCardId, orderCardId));
    }

    /**
     * 根据源单卡片id集合批量查询产品信息
     *
     * @param orderCardIds 源单卡片id集合
     * @return 产品信息列表
     */
    public List<FmsInputRelCardProduct> getProductByCardIds(List<Long> orderCardIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<FmsInputRelCardProduct>()
                .in(FmsInputRelCardProduct::getOrderCardId, orderCardIds));
    }
}
