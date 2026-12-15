package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 供应退货批次明细数据库访问层。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Mapper
public interface BizSupplyReturnBatchMapper extends BaseMapper<BizSupplyReturnBatch> {

    /**
     * 查询退货单的批次明细
     *
     * @param billId 退货单ID
     * @param orgId 组织ID
     * @return 批次明细
     */
    List<BizSupplyReturnBatch> listByBill(@Param("billId") Long billId, @Param("orgId") Long orgId);

    List<BizSupplyReturnBatch> listByBills(@Param("billIds") List<Long> billIds, @Param("orgId") Long orgId);

    /**
     * 按来源订单和供应退货类型聚合历史已退数量(全部SKU,已完成/执行中单据)。
     *
     * @param sourceOrderId 来源订单ID
     * @param billType 供应退货单类型
     * @param orgId 组织ID
     * @return 按入库单+品级+SKU+批次聚合的已退数量
     */
    List<BizSupplyReturnBatch> listReturnedBySource(@Param("sourceOrderId") Long sourceOrderId,
                                                    @Param("billType") Integer billType,
                                                    @Param("orgId") Long orgId);

    /**
     * 查询采购订单下已完成采购入库单的产品行(入库身份+快照身份)
     *
     * @param sourceOrderId 来源订单ID
     * @param orgId 组织ID
     * @return 入库产品行身份列表
     */
    List<BizSupplyReturnBatch> listPurchaseEntryProductsBySource(@Param("sourceOrderId") Long sourceOrderId,
                                                                 @Param("orgId") Long orgId);

    /**
     * 查询生产任务下已完成生产入库单的产品行。
     */
    List<BizSupplyReturnBatch> listProductionEntryProductsBySource(@Param("sourceOrderId") Long sourceOrderId,
                                                                   @Param("orgId") Long orgId);

    /**
     * 物理删除退货单的批次明细。
     *
     * @param billId 退货单ID
     * @param orgId 组织ID
     * @return 影响行数
     */
    int deleteByBill(@Param("billId") Long billId, @Param("orgId") Long orgId);

    /**
     * 物理删除指定批次行。
     */
    int deleteByIds(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);
}
