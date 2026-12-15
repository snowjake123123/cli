package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.vo.resp.SupplyChainReportAboutCustomerInfo;
import com.huake.erp.bp.vo.resp.SupplyChainReportStatisticVo;
import com.huake.erp.crm.vo.req.StatisticCommonReqVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-14
 */
@Mapper
public interface SupplyChainReportStatisticMapper extends BaseMapper<SupplyChainReportStatisticVo> {

    /**
     * 分页查询用户和部门
     *
     * @param request 查询条件
     * @param page 分页模型
     */
    Page<SupplyChainReportStatisticVo> selectUserAndDeptWithPage(Page<SupplyChainReportStatisticVo> page,
                                                                 @Param("req") StatisticCommonReqVo request);

    List<SupplyChainReportStatisticVo> selectUserAndDeptWithPage(@Param("req") StatisticCommonReqVo request);

    /**
     * 查询新增产品档案数量
     *
     * @param request 查询条件
     * @return 用户id 产品档案数量
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByNewPdNum(@Param("req") StatisticCommonReqVo request);

    List<SupplyChainReportAboutCustomerInfo> fillCustomerStatisticData(@Param("userId") Long userId,
                                                                       @Param("orgId") Long orgId,
                                                                       @Param("startDate") Date startDate,
                                                                       @Param("endDate") Date endDate);

    /**
     * 查询用户修改过的产品档案个数
     *
     * @param request 查询条件
     * @return 用户id 修改产品档案数量
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByEditPdNum(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByNewMainIndustry(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByMainIndustryFile(@Param("req") StatisticCommonReqVo request);

    /**
     * 查询新建供货商档案数量
     *
     * @param request 查询条件
     * @return 所有供货商档案集合
     */
    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByNewSupplier(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByEditSupplierNum(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countFollowUpByType(@Param("req") StatisticCommonReqVo request);




    @InterceptorIgnore(tenantLine = "true")
    long totalByNewPd(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    long totalByNewIndustry(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    long totalByNewSupplier(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    long totalByInterviewFollowUp(@Param("req") StatisticCommonReqVo request);



    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> countByEditIndustryNum(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> supplierCompletionRateByUserId(@Param("req") StatisticCommonReqVo request);

    @InterceptorIgnore(tenantLine = "true")
    List<DownListVo> productCompletionRateByUserId(@Param("req") StatisticCommonReqVo request);
}
