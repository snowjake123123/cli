package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 库存成本结转持久化映射。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Mapper
public interface WmsInventoryCostSettlementMapper extends BaseMapper<WmsInventoryCostSettlement> {

    /**
     * 使用原状态和原版本更新成本结转状态。
     *
     * @param settlement 新结转状态和审计信息
     * @param oldStatus 原状态
     * @param oldVersion 原版本
     * @return 更新行数
     */
    int updateStatusByVersion(@Param("settlement") WmsInventoryCostSettlement settlement,
                              @Param("oldStatus") Integer oldStatus,
                              @Param("oldVersion") Long oldVersion);
}
