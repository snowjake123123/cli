package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsMatchDetail;
import com.huake.erp.fms.customs.vo.resp.CustomsAllocationRowRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsItemMatchQuantityRespVo;
import com.huake.erp.fms.customs.vo.resp.CustomsSalesOrderGroupRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 电子报关单配单关系数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsMatchDetailMapper extends BaseMapper<FmsTaxRefundCustomsMatchDetail> {

    List<CustomsAllocationRowRespVo> selectByDeclarationId(@Param("orgId") Long orgId,
                                                           @Param("declarationId") Long declarationId);

    /**
     * 先按销售订单分组分页，避免一组销售订单被明细行分页切断。
     */
    Page<CustomsSalesOrderGroupRespVo> selectSalesOrderGroupPage(Page<CustomsSalesOrderGroupRespVo> page,
                                                                 @Param("orgId") Long orgId,
                                                                 @Param("itemId") Long itemId);

    /**
     * 批量加载当前页销售订单下的配单明细，避免按分组逐组查询产生 N+1。
     */
    List<CustomsAllocationRowRespVo> selectByItemIdAndSalesOrderIds(@Param("orgId") Long orgId,
                                                                    @Param("itemId") Long itemId,
                                                                    @Param("salesOrderIds") List<Long> salesOrderIds);

    int countExceptionByDeclarationId(@Param("orgId") Long orgId, @Param("declarationId") Long declarationId);

    List<CustomsItemMatchQuantityRespVo> selectMatchedQuantityByDeclarationId(@Param("orgId") Long orgId,
                                                                              @Param("declarationId") Long declarationId);

    /**
     * 查询当前报关单已经建立有效进项发票匹配关系的商品行。
     * 当历史发票明细数量为空但匹配关系仍有效时，用于避免保存配单后把单据错误重置为未匹配。
     */
    List<Long> selectMatchedItemIdsByDeclarationId(@Param("orgId") Long orgId,
                                                   @Param("declarationId") Long declarationId);

    int deleteByDeclarationId(@Param("orgId") Long orgId, @Param("declarationId") Long declarationId);

    int deleteByDeclarationIds(@Param("orgId") Long orgId, @Param("ids") List<Long> declarationIds);

    int physicalDeleteByDeclarationIds(@Param("orgId") Long orgId,
                                        @Param("tenantId") Long tenantId,
                                        @Param("ids") List<Long> declarationIds);
}
