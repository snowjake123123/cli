package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizPurchaseReportVo;
import com.huake.erp.business.vo.resp.BizPurchaseReportBaseResp;
import com.huake.erp.business.vo.resp.BizPurchaseReportSpuResp;
import com.huake.erp.business.vo.resp.BizPurchaseReportSumResp;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2023-12-20
 */
@Mapper
public interface BizPdPurchaseStatisticMapper {

    List<Long> queryPermissionPdIdList(@Param("userId") Long userId,
                                       @Param("orgId") Long orgId,
                                       @Param("isOrgGeneralManager") boolean isOrgGeneralManager);

    BizPurchaseReportSumResp sumStatistic(@Param("reqVo") BizPurchaseReportVo reqVo);

    Page<BizPurchaseReportSpuResp> pagePurchasePdSpuStatistic(Page<BizPurchaseReportSpuResp> page, @Param("reqVo") BizPurchaseReportVo reqVo);

    List<BizPurchaseReportBaseResp> listPurchaseBySupplierStatistic(@Param("reqVo") BizPurchaseReportVo reqVo);

    List<DownListVo> funnelBrand(@Param("reqVo") BizPurchaseReportVo reqVo);

    List<DownListVo> funnelSupplier(@Param("reqVo") BizPurchaseReportVo reqVo);
}
