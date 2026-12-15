package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.vo.req.CrmOperationStatisticReqVo;
import com.huake.erp.crm.vo.req.CrmTypeStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmCountReportDataVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticChartVo;
import com.huake.erp.crm.vo.resp.CrmOperationStatisticVo;
import com.huake.erp.crm.vo.resp.CustomerAreaDistributionVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-08-23
 */
@Mapper
public interface CrmReportStatisticMapper extends BaseMapper<CrmOperationStatisticVo> {


    /**
     * 客户运营统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    CrmOperationStatisticVo getOperationStatistic(@Param("condition") CrmOperationStatisticReqVo request);

    /**
     * 客户运营统计-图表
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    CrmOperationStatisticChartVo getOperationStatisticChart(@Param("condition") CrmOperationStatisticReqVo request);

    /**
     * 客户分布报表统计-按洲
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CustomerAreaDistributionVo> getDistributionStatistic(@Param("condition") CrmOperationStatisticReqVo request);

    /**
     * 客户分布报表统计-按国家
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CustomerAreaDistributionVo> getDistributionStatisticByCountry(@Param("condition") CrmOperationStatisticReqVo request);

    /**
     * 客户来源分析统计
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CustomerAreaDistributionVo> getSourceStatistic(@Param("condition") CrmOperationStatisticReqVo request);

    List<CrmCountReportDataVo> getCrmData(@Param("condition") CrmTypeStatisticReqVo request, @Param("authCustomerIds") Set<Long> authCustomerIds);
}
