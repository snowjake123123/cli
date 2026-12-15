package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsSalesOrderRel;
import com.huake.erp.fms.customs.vo.resp.CustomsManualSalesOrderRespVo;
import com.huake.erp.fms.customs.vo.req.CustomsManualMatchSaveReqVo;
import com.huake.erp.fms.customs.vo.req.CustomsManualSalesOrderPageReqVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电子报关单人工销售订单关系数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsSalesOrderRelMapper {

    @AccessControl
    Page<CustomsManualSalesOrderRespVo> pageSalesOrders(Page<CustomsManualSalesOrderRespVo> page,
                                                        @Param("req") CustomsManualSalesOrderPageReqVo req);

    /**
     * 按服务端查询结果批量获取真实销售订单，保存时不能信任前端传入的订单编号。
     */
    @AccessControl
    List<CustomsManualSalesOrderRespVo> selectSalesOrdersByIds(
            @Param("req") CustomsManualMatchSaveReqVo req,
            @Param("orgId") Long orgId,
            @Param("salesOrderIds") List<Long> salesOrderIds);

    /**
     * 按原始合同协议号查询出口销售订单，供自动匹配建立 AUTO 关系。
     */
    @AccessControl
    List<CustomsManualSalesOrderRespVo> selectSalesOrdersByContractNos(
            @Param("orgId") Long orgId,
            @Param("contractNos") List<String> contractNos);

    /**
     * 批量读取当前页报关单的销售订单关系，避免逐条查询。
     */
    List<FmsTaxRefundCustomsSalesOrderRel> selectByDeclarationIds(
            @Param("orgId") Long orgId,
            @Param("declarationIds") List<Long> declarationIds);

    /**
     * 统计报关单原始合同协议号对应的销售订单数量，作为手动匹配部分/全部状态的判断基准。
     */
    @AccessControl
    int countSalesOrdersByContractNos(@Param("req") CustomsManualMatchSaveReqVo req,
                                      @Param("orgId") Long orgId,
                                      @Param("contractNos") List<String> contractNos);

    List<FmsTaxRefundCustomsSalesOrderRel> selectByDeclarationId(@Param("orgId") Long orgId,
                                                                 @Param("declarationId") Long declarationId);

    int countByDeclarationId(@Param("orgId") Long orgId,
                             @Param("declarationId") Long declarationId);

    List<FmsTaxRefundCustomsSalesOrderRel> selectByDeclarationAndOrderIds(@Param("orgId") Long orgId,
                                                                            @Param("declarationId") Long declarationId,
                                                                            @Param("salesOrderIds") List<Long> salesOrderIds);

    int deleteByRelationIds(@Param("orgId") Long orgId, @Param("declarationId") Long declarationId,
                            @Param("ids") List<Long> ids);

    int physicalDeleteByDeclarationIds(@Param("orgId") Long orgId,
                                       @Param("tenantId") Long tenantId,
                                       @Param("declarationIds") List<Long> declarationIds);

    int batchInsert(@Param("list") List<FmsTaxRefundCustomsSalesOrderRel> list);

    /**
     * 【备案库资料同步触发点 4】反查：销售订单 -> 关联的电子报关单 ID
     * （来源附件变更时，按订单反查受影响的报关单号集合，供触发器逐票 rebuild）。
     */
    List<Long> selectDeclarationIdsBySalesOrderIds(@Param("orgId") Long orgId,
                                                   @Param("salesOrderIds") List<Long> salesOrderIds);
}
