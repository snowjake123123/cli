package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单运输方案 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-05-23
 */
@Mapper
public interface BizOrderTransPlanMapper extends BaseMapper<BizOrderTransPlan> {

    /**
     * 排除本次要删除的工厂发货单后，批量查询哪些销售订单仍有其他有效运输方案。
     *
     * @param saleIds 从采购订单查得的销售订单ID集合
     * @param factoryIds 本次删除的工厂发货单ID集合
     * @param orgId 当前组织ID
     * @return 仍有其他有效运输方案的销售订单ID集合
     */
    List<Long> selectSalesWithOtherTransport(@Param("saleIds") List<Long> saleIds,
                                            @Param("factoryIds") List<Long> factoryIds, @Param("orgId") Long orgId);

    DownListVo getBpIdByOrderId(@Param("moduleId") Long moduleId);

    List<String> getRelationCarrierName(@Param("bpId") Long bpId);

    List<BizOrderTransPlanCard> queryInvoiceIdBySaleIds(@Param("saleIds") List<Long> saleIds);

    List<BizOrderTransPlanCard> queryNoticeIdBySaleIds(@Param("saleIds") List<Long> saleIds);

    List<BizOrderTransPlanCard> queryOutboundOrderIdBySaleIds(@Param("saleIds") List<Long> saleIds);

    List<BizOrderTransPlanCard> getTransPlanByBillIds(@Param("billIds") List<Long> billIds);

    BizOrderTransPlanCard getTransPlanByCardId(@Param("cardId") Long transPlanCardId);

    /**
     * 查询已完成的运输方案信息(销售订单以及工厂发货单)
     *
     * @param saleId 销售订单id
     * @param orgId  组织id
     * @return 条件匹配的卡片信息
     */
    List<BizOrderTransPlanCard> queryCompletedTransPlanBySaleId(@Param("saleId") Long saleId, @Param("orgId") Long orgId);

    /**
     * 查询销售改量重建出运单所需的运输方案字段。
     *
     * @param saleId 销售订单主键
     * @param saleType 销售订单类型
     * @param orgId 出运计划单所属组织
     * @param executing 是否查询执行中出运计划，为 false 时查询已完成出运计划
     * @return 选中出运计划单的有效运输方案明细
     */
    List<BizOrderTransPlan> selectInvoiceTransportForRebuild(@Param("saleId") Long saleId,
                                                            @Param("saleType") Integer saleType,
                                                            @Param("orgId") Long orgId,
                                                            @Param("executing") boolean executing);

    /**
     * 查询销售订单名下最近一张已维护运输方案的出运计划单id（非合并、非作废，按单据日期倒序）
     *
     * @param saleId 销售订单id
     * @return 出运计划单id，无匹配时返回 null
     */
    Long selectLatestTransPlanInvoiceIdBySaleId(@Param("saleId") Long saleId);

}
