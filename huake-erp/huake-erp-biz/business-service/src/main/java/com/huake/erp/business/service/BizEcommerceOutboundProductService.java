package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOutboundProductMapper;
import com.huake.erp.business.entity.BizEcommerceOutboundProduct;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 电商出库单产品服务
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Service
public class BizEcommerceOutboundProductService extends ServiceImpl<BizEcommerceOutboundProductMapper, BizEcommerceOutboundProduct> {

    /**
     * 根据出库单id查询产品明细
     *
     * @param outboundId 出库单id
     * @return 产品列表
     */
    public List<BizEcommerceOutboundProduct> listByOutboundId(Long outboundId) {
        if (outboundId == null) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOutboundProduct>()
                .eq(BizEcommerceOutboundProduct::getOutboundId, outboundId)
                .orderByAsc(BizEcommerceOutboundProduct::getSort, BizEcommerceOutboundProduct::getId));
    }

    /**
     * 根据出库单id删除产品明细
     *
     * @param outboundId 出库单id
     */
    public void removeByOutboundId(Long outboundId) {
        if (outboundId == null) {
            return;
        }
        remove(new LambdaQueryWrapper<BizEcommerceOutboundProduct>()
                .eq(BizEcommerceOutboundProduct::getOutboundId, outboundId));
    }

    /**
     * 批量新增产品明细
     *
     * @param productList 产品列表
     */
    public void saveBatchIfPresent(List<BizEcommerceOutboundProduct> productList) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }
        saveBatch(productList);
    }
}
