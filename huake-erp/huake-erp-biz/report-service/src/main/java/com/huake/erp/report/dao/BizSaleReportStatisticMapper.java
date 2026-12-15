package com.huake.erp.report.dao;

import com.huake.erp.business.vo.req.BizSaleReportStatisticReqVo;
import com.huake.erp.business.vo.resp.BizCrmRespVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsCollectionClaimRespVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsDataVo;
import com.huake.erp.business.vo.resp.BizSaleStatisticsPageVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-08-23
 */
@Mapper
public interface BizSaleReportStatisticMapper {

    @DataScope(tableAlias = "bsqs", tableColumn = "prepared_by")
    List<BizSaleStatisticsPageVo> quoteInfoWithScope(@Param("req") BizSaleReportStatisticReqVo request);

    @DataScope(tableAlias = "beob", tableColumn = "prepared_by")
    List<BizSaleStatisticsDataVo> exportInfoWithScope(@Param("req") BizSaleReportStatisticReqVo request);

    @DataScope(tableAlias = "bdob", tableColumn = "prepared_by")
    List<BizSaleStatisticsDataVo> domesticInfoWithScope(@Param("req") BizSaleReportStatisticReqVo request);

    @DataScope(tableAlias = "beob", tableColumn = "prepared_by")
    List<BizSaleStatisticsPageVo> exportCountByQuote(@Param("req") BizSaleReportStatisticReqVo request);

    @DataScope(tableAlias = "bdob", tableColumn = "prepared_by")
    List<BizSaleStatisticsPageVo> domesticCountByQuote(@Param("req") BizSaleReportStatisticReqVo request);

    @DataScope(tableAlias = "beob", tableColumn = "prepared_by")
    List<BizCrmRespVo> selectExportCustomerCount(@Param("req") BizSaleReportStatisticReqVo request);

    @DataScope(tableAlias = "bdob", tableColumn = "prepared_by")
    List<BizCrmRespVo> selectDomesticCustomerCount(@Param("req") BizSaleReportStatisticReqVo request);

    @MapKey("user_id")
    Map<Long, Map<Long, Long>> selectPrivateCustomerCount(@Param("userIds") Set<Long> userIds,
                                                          @Param("orgId") Long orgId);
    @DataScope(tableAlias = "fccr", tableColumn = "claimant_id")
    List<BizSaleStatisticsCollectionClaimRespVo> collectionClaimWithScope(@Param("req")  BizSaleReportStatisticReqVo request);
}
