package com.huake.erp.report.dao;

import com.huake.erp.business.vo.req.crm.CrmDealStatisticReqVo;
import com.huake.erp.business.vo.resp.crm.CrmCustomerDealStatisticRespVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CrmDealStatisticMapper {

    /**
     * 查询成交客户分析表数据
     *
     * @param reqVo 查询参数
     */
    @AccessControl
    List<CrmCustomerDealStatisticRespVo> getDealStatistic(@Param("reqVo") CrmDealStatisticReqVo reqVo);

    List<String> getMainIndustry(@Param("customerIdList") List<Long> customerIdList);
}
