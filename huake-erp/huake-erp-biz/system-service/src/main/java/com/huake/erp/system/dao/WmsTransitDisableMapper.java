package com.huake.erp.system.dao;

import com.huake.erp.system.internal.model.WmsSagaStepAggregate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * WMS 在途关闭检查聚合查询映射，仅承载只读统计。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Mapper
public interface WmsTransitDisableMapper {

    /** 查询在途关闭相关未终态派发。 */
    WmsSagaStepAggregate selectTransitDisableAggregate(@Param("orgId") Long orgId);

    /** 查询仍未完成入库或调入的本地关系数量。 */
    Integer countUnfinishedReceiptRelations(@Param("orgId") Long orgId);
}
