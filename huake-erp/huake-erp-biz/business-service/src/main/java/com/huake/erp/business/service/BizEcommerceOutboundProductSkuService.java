package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOutboundProductSkuMapper;
import com.huake.erp.business.entity.BizEcommerceOutboundProductSku;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 电商出库单产品SKU服务
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Service
public class BizEcommerceOutboundProductSkuService extends ServiceImpl<BizEcommerceOutboundProductSkuMapper, BizEcommerceOutboundProductSku> {

    /**
     * 根据出库单id查询SKU明细
     *
     * @param outboundId 出库单id
     * @return SKU列表
     */
    public List<BizEcommerceOutboundProductSku> listByOutboundId(Long outboundId) {
        if (outboundId == null) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOutboundProductSku>()
                .eq(BizEcommerceOutboundProductSku::getOutboundId, outboundId)
                .orderByAsc(BizEcommerceOutboundProductSku::getSort, BizEcommerceOutboundProductSku::getId));
    }

    /**
     * 根据产品行id集合查询SKU明细
     *
     * @param outboundProductIds 产品行id集合
     * @return SKU列表
     */
    public List<BizEcommerceOutboundProductSku> listByOutboundProductIds(List<Long> outboundProductIds) {
        if (CollUtil.isEmpty(outboundProductIds)) {
            return Collections.emptyList();
        }
        Set<Long> distinctIds = outboundProductIds.stream().collect(Collectors.toSet());
        return list(new LambdaQueryWrapper<BizEcommerceOutboundProductSku>()
                .in(BizEcommerceOutboundProductSku::getOutboundProductId, distinctIds)
                .orderByAsc(BizEcommerceOutboundProductSku::getSort, BizEcommerceOutboundProductSku::getId));
    }

    /**
     * 根据出库单id删除SKU明细
     *
     * @param outboundId 出库单id
     */
    public void removeByOutboundId(Long outboundId) {
        if (outboundId == null) {
            return;
        }
        remove(new LambdaQueryWrapper<BizEcommerceOutboundProductSku>()
                .eq(BizEcommerceOutboundProductSku::getOutboundId, outboundId));
    }

    /**
     * 批量新增SKU明细
     *
     * @param skuList SKU列表
     */
    public void saveBatchIfPresent(List<BizEcommerceOutboundProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return;
        }
        saveBatch(skuList);
    }
}
