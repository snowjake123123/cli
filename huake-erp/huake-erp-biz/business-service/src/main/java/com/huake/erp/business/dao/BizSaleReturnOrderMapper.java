package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.vo.req.BizSaleReturnOrderListReq;
import com.huake.erp.business.vo.resp.BizSaleReturnOrderAndProductVo;
import com.huake.erp.business.vo.resp.BizSalesReturnOrderListResp;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 销售退货单(BizSaleReturnOrder)表数据库访问层
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Mapper
public interface BizSaleReturnOrderMapper extends BaseMapper<BizSaleReturnOrder> {

    /**
     * 查询已完成的销售退货单
     *
     * @return 查询结果
     */
    List<SourceBillVo> getCompletedSaleReturnOrders(@Param("orgId") Long orgId);

    /**
     * 销售退货单-分页查询
     *
     * @param req    查询条件
     * @param pageVo 分页参数
     * @return 查询结果
     */
    @DataScope(tableAlias = "biz_sale_return_order", tableColumn = "create_by")
    Page<BizSalesReturnOrderListResp> pageAll(@Param("req") BizSaleReturnOrderListReq req,
                                              Page<BizSalesReturnOrderListResp> pageVo);

    /**
     * 查询不可删除的单据
     *
     * @param idList 主键集合
     * @return 单据编号
     */
    List<String> getCannotBeDelete(@Param("idList") List<Long> idList);

    /**
     * 选单
     *
     * @param page  分页参数
     * @param reqVo 查询参数
     * @return 选单列表
     */
    @DataScope(tableAlias = "biz_sale_return_order", tableColumn = "create_by")
    Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                  @Param("reqVo") FmsApplyBillSelectBillReqVO reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnOrder> getAllTenantByBillIds(@Param("billIds") List<Long> billIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnOrderAndProductVo> getSaleReturnOrderAndProductsByIds(@Param("billIds") Set<Long> afterSaleIds);

    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);

    /**
     * 跨租户扫描批次明细缺失的销售退货单（TX-100 后续：待入库单批次重建专用）。
     *
     * <p>条件：存在未完成(1)/执行中(2)下游退货入库单的源销售退货单（退货单状态不限），
     * 且该退货单在批次明细表无任何批次行；退货入库单提交时需继承上游退货单批次。</p>
     *
     * @return 候选销售退货单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnOrder> selectWithoutBatchRowsForPendingEntry();

    /**
     * TX-171 补回填候选：批次行已存在（含手工保存）但下游未完成/执行中退货入库单
     * 产品行的溯源键（source_returnable_batch_key）未回填的源销售退货单（状态不限）。
     *
     * @return 候选销售退货单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleReturnOrder> selectPersistedBatchRowsMissingBackfill();
}
