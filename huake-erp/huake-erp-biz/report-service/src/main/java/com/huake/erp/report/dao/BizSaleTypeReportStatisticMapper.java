package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleTypeReportStatisticReqVo;
import com.huake.erp.business.vo.resp.BizSaleTypeStatisticsRespVo;
import com.huake.erp.business.vo.resp.BizSaleTypeStatisticsSummaryVo;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-20
 */
@Mapper
public interface BizSaleTypeReportStatisticMapper {

    @DataScope(tableAlias = "su", tableColumn = "user_id")
    Page<BizSaleTypeStatisticsRespVo> selectUserAndDeptWithPage(@Param("req") BizSaleTypeReportStatisticReqVo request,
                                                                @Param("page") Page<BizSaleTypeStatisticsRespVo> page,
                                                                @Param("userId") Long userId,
                                                                @Param("orgId") Long orgId);


    @DataScope(tableAlias = "res", tableColumn = "prepared_by")
    List<BizSaleTypeStatisticsSummaryVo> selectSaleOrders(@Param("req") BizSaleTypeReportStatisticReqVo request,
                                                          @Param("orgId") Long orgId);


    @DataScope(tableAlias = "su", tableColumn = "user_id")
    List<BizSaleTypeStatisticsRespVo> selectAllUserAndDeptWithPage(@Param("req") BizSaleTypeReportStatisticReqVo request,
                                                                   @Param("userId") Long userId,
                                                                   @Param("orgId") Long orgId);


    /**
     * 填充数据
     *
     * @param orderType 单据类型
     * @param userId    用户id
     * @param deptId    部门id
     * @param orgId     组织id
     * @param request   请求参数
     * @return
     */
    BizSaleTypeStatisticsRespVo fillStatisticData(@Param("orderType") Integer orderType,
                                                  @Param("userId") Long userId,
                                                  @Param("deptId") Long deptId,
                                                  @Param("orgId") Long orgId,
                                                  @Param("req") BizSaleTypeReportStatisticReqVo request);

    @DataScope(tableAlias = "su", tableColumn = "user_id")
    List<SysUser> selectCreators(@Param("req") BizSaleTypeReportStatisticReqVo request, @Param("userId") Long userId);

    List<FmsCollectionClaimRelate> selectCollectionClaimExChangeSettlementAmount(@Param("saleOrderIds") List<Long> saleOrderIds,
                                                                                 @Param("orgId")Long orgId);
}
