package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.vo.req.BizSaleReconciliationReqVo;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationExportVo;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationPageVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务对账 mapper
 *
 * @author xiaokang
 * @since 2025-03-13
 */
@Mapper
public interface BizSaleReconciliationMapper {


    /**
     * 查询组织所有销售订单数据
     *
     * @param request 查询条件
     * @param baseCurrency 当前组织本位币，用于历史金额回退
     * @return 组织销售订单及收款、供货、费用明细
     */
    List<BizSaleReconciliationPageVo> queryOrgAllSales(@Param("condition") BizSaleReconciliationReqVo request,
                                                      @Param("baseCurrency") String baseCurrency);

    /**
     * 获取列表
     */
    List<BizSaleReconciliationPageVo> getData(@Param("condition") BizSaleReconciliationReqVo request);

    /**
     * 获取销售制单人列表
     */
    List<DownListVo> getSalesCreators(@Param("condition") BizSaleReconciliationReqVo request);

    /**
     * 获取销售部门列表
     */
    List<DownListVo> getSalesDepts(@Param("condition") BizSaleReconciliationReqVo request);

    /**
     * 获取认领人列表
     */
    List<DownListVo> getClaimantUsers(@Param("condition") BizSaleReconciliationReqVo request);

    long getCountByOrgId(@Param("orgId") Long orgId);

    /**
     * 判断组织是否存在符合销售对账统计范围的国内或出口订单。
     *
     * @param orgId 当前登录组织ID
     * @return 是否存在可统计源单，不受页面筛选条件影响
     */
    boolean hasSourceOrdersByOrgId(@Param("orgId") Long orgId);

    void saveData(@Param("records") List<BizSaleReconciliationExportVo> exportVos);

    /**
     * 获取分页总记录数
     *
     * @param request 查询条件
     * @return 总记录数
     */
    int getPageCount(@Param("condition") BizSaleReconciliationReqVo request);

    void deleteData(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    void emptyData();
}
