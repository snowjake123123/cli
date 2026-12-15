package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电商订单产品SKU表Mapper
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Mapper
public interface BizEcommerceOrderProductSkuMapper extends BaseMapper<BizEcommerceOrderProductSku> {

    /**
     * 根据SPU快照id集合查询SKU明细
     *
     * @param spuSnapshotIds SPU快照id集合
     * @return SKU列表
     */
    List<BizEcommerceOrderProductSku> listBySpuSnapshotIds(@Param("spuSnapshotIds") List<Long> spuSnapshotIds);
}
