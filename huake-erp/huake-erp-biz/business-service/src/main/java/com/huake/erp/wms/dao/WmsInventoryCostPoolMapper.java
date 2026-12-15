package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInventoryCostPool;
import com.huake.erp.wms.service.inv.model.InventoryCostPoolChange;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存成本池持久化映射。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Mapper
public interface WmsInventoryCostPoolMapper extends BaseMapper<WmsInventoryCostPool> {

    /**
     * 使用原版本、原数量和原金额更新成本池余额。
     *
     * @param pool 新成本池余额
     * @param oldCostedQty 原成本数量
     * @param oldTotalAmount 原成本金额
     * @param oldVersion 原版本
     * @return 更新行数
     */
    int updateBalanceByVersion(@Param("pool") WmsInventoryCostPool pool,
                               @Param("oldCostedQty") BigDecimal oldCostedQty,
                               @Param("oldTotalAmount") BigDecimal oldTotalAmount,
                               @Param("oldVersion") Long oldVersion);

    /**
     * 批量使用原余额和原版本更新成本池。
     *
     * @param changes 成本池变更项
     * @param updateBy 更新人
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @return 更新行数
     */
    int updateBalanceBatchByVersion(@Param("changes") List<InventoryCostPoolChange> changes,
                                    @Param("updateBy") Long updateBy,
                                    @Param("orgId") Long orgId,
                                    @Param("tenantId") Long tenantId);
}
