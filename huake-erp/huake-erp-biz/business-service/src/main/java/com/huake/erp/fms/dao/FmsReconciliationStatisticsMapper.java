package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.FmsInvReconciliationStatisticsReqVo;
import com.huake.erp.fms.vo.resp.FmsOutboundReconciliationStatisticsPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FmsReconciliationStatisticsMapper {
    List<Long> queryObdSaleIds(@Param("reqVo") FmsInvReconciliationStatisticsReqVo reqVo);

    Page<Long> queryObdSaleIds(@Param("reqVo") FmsInvReconciliationStatisticsReqVo reqVo,
                               Page<FmsOutboundReconciliationStatisticsPageVo> page);

    List<FmsOutboundReconciliationStatisticsPageVo> querySaleInfos(@Param("saleIds") List<Long> saleIds);

    List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo> querySupplyInfoBySaleIds(@Param("saleIds") List<Long> saleIds, @Param("orgId") Long orgId);

    List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo> queryOutboundInfoBySaleIds(@Param("saleIds") List<Long> saleIds);


}
