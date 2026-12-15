package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.vo.req.BizSaleQuotationSheetReqVo;
import com.huake.erp.business.vo.resp.BizSaleQuotationSheetPageVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.vo.req.sale.BizSalesQuotationAnalysisReportReqVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationSaleOrderRespVO;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Mapper
public interface BizSaleQuotationSheetBaseMapper extends BaseMapper<BizSaleQuotationSheetBase> {

    /**
     * 分页查询报价单列表
     *
     * @param page       分页模型
     * @param sheetReqVo 查询条件
     * @return 报价单列表
     */
    @AccessControl
    Page<BizSaleQuotationSheetPageVo> findList(Page<BizSaleQuotationSheetPageVo> page,
                                               @Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    @AccessControl
    List<BizSaleQuotationSheetPageVo> findList(@Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    /**
     * 批量操作（作废）
     *
     * @param ids 报价单ids
     * @return 是否成功
     */
    int cancellation(@Param("ids") List<Long> ids);

    /**
     * 批量操作（作废）
     *
     * @param ids 报价单ids
     * @return 是否成功
     */
    int regain(@Param("ids") List<Long> ids);

    /**
     * 根据id查询基本信息
     *
     * @param id 报价单id
     * @return 报价单基本信息
     */
    BizSaleQuotationSheetBase findById(@Param("id") Long id);

    /**
     * 查询集合中包含可生成的单据数量
     *
     * @param ids 报价单id集合
     * @return 可生成的单据数量
     */
    long listGenerateSheet(@Param("ids") List<Long> ids);

    BizSaleQuotationSheetBase findByIdForUpdate(@Param("id") Long id);

    boolean existsNonCancelledSaleOrder(@Param("quotationId") Long quotationId);

    /**
     * 过期提醒
     *
     * @return 过期提醒的报价单id集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleQuotationSheetBase> expirationReminder();

    @AccessControl
    Page<DownListVo> quitters(Page<DownListVo> page, @Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<BizSaleQuotationSheetBase> expirationOrders();

    @InterceptorIgnore(tenantLine = "true")
    int expirationCancel(@Param("ids") List<Long> quotationSheetIds);

    @AccessControl
    Page<DeptIdName> getDept(Page<DeptIdName> page, @Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    @DataScope(tableAlias = "bsqs", tableColumn = "prepared_by")
    List<BizSaleQuotationSheetBase> listByAnalysisReport(@Param("reqVO") BizSalesQuotationAnalysisReportReqVO reqVO);

    List<BizSalesQuotationSaleOrderRespVO> listSaleByQuotationIds(@Param("quotationIds") List<Long> quotationIds, @Param("orgId") Long orgId);

    @AccessControl
    Page<DownListVo> funnelCreator(Page<DownListVo> page, @Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    @AccessControl
    Page<DownListVo> funnelCooperation(Page<DownListVo> page, @Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    @AccessControl
    Page<DownListVo> funnelCustomerManager(Page<DownListVo> page, @Param("sheetReqVo") BizSaleQuotationSheetReqVo sheetReqVo);

    /**
     * 全景图权限查看
     *
     * @param permissionVo 查询条件
     * @return 是否有权限
     */
    boolean isPanoramaPermission(@Param("sheetReqVo") BizOrderPermissionVo permissionVo);
}
