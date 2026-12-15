package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.vo.req.CrmDistributionStatisticReqVo;
import com.huake.erp.crm.vo.resp.CrmDistributionStatisticVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author xiaokang
 * @since 2023-08-23
 */
@Mapper
public interface CrmDistributionStatisticMapper extends BaseMapper<CrmDistributionStatisticVo> {

    /**
     * 客户分布报表统计-按洲
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CrmDistributionStatisticVo> getDistributionStatisticByRegion(@Param("condition") CrmDistributionStatisticReqVo request);

    /**
     * 客户分布报表统计-按国家
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CrmDistributionStatisticVo> getDistributionStatisticByCountry(@Param("condition") CrmDistributionStatisticReqVo request);

    /**
     * 客户分布报表统计-按省市
     *
     * @param request 查询条件
     * @return #{@link CrmOperationStatisticVo}
     */
    List<CrmDistributionStatisticVo> getDistributionStatisticByState(@Param("condition") CrmDistributionStatisticReqVo request);
}
