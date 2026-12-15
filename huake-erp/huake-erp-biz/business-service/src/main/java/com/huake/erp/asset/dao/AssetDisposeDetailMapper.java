package com.huake.erp.asset.dao;

import com.huake.erp.asset.entity.AssetDisposeDetail;
import com.huake.erp.base.mapper.JhBaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * 资产处置明细 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Mapper
public interface AssetDisposeDetailMapper extends JhBaseMapper<AssetDisposeDetail> {

    /**
     * 头表处置总额的重算基数：按本单明细 SUM(dispose_amount)。
     * 由服务端算而不是信任前端传值，避免明细增删行后头金额与明细对不上
     *
     * @param disposeOrderId 处置单id
     * @param orgId          单据所属组织
     * @return 明细处置金额合计，无行时返回 0
     */
    BigDecimal sumDisposeAmount(@Param("disposeOrderId") Long disposeOrderId, @Param("orgId") Long orgId);
}
