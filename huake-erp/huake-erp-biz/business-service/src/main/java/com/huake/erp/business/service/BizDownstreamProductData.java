package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import lombok.Getter;
import lombok.Setter;

/**
 * 下游生成使用的产品数据。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Getter
public class BizDownstreamProductData {

    private final Long skuPdId;
    private final BizProductionOrderProduct entity;

    @Setter
    private PdSkuPageVo sku;

    /**
     * 包装生产订单产品。
     *
     * @param entity 生产订单产品
     */
    public BizDownstreamProductData(BizProductionOrderProduct entity) {
        this.entity = entity;
        this.skuPdId = entity.getSkuPdId();
    }

    /**
     * 将委外订单产品转换为统一生产产品结构，便于复用产品字段复制逻辑。
     *
     * @param entity 委外订单产品
     */
    public BizDownstreamProductData(PmOutsourcingOrderProduct entity) {
        this.entity = new BizProductionOrderProduct();
        BeanUtil.copyProperties(entity, this.entity);
        this.skuPdId = entity.getSkuPdId();
    }
}
