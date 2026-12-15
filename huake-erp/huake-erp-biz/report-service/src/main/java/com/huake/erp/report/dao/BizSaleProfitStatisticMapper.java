package com.huake.erp.report.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleProfitStatisticPageReq;
import com.huake.erp.business.vo.req.BizSaleProfitStatisticSumReq;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticSaleInfoResp;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-10-29
 */
@Mapper
public interface BizSaleProfitStatisticMapper {

    @DataScope(tableAlias = "res", tableColumn = "salesCreatorId")
    Page<BizSaleProfitStatisticSaleInfoResp> accessibleSaleInfoPage(@Param("req") BizSaleProfitStatisticPageReq request,
                                                                    Page<BizSaleProfitStatisticSaleInfoResp> reqPage);

    @DataScope(tableAlias = "res", tableColumn = "salesCreatorId")
    List<BizSaleProfitStatisticSaleInfoResp> accessibleSaleInfoList(@Param("req") BizSaleProfitStatisticPageReq request);

    @InterceptorIgnore(tenantLine = "true")
    @DataScope(tableAlias = "res", tableColumn = "salesCreatorId")
    List<BizSaleProfitStatisticSaleInfoResp> accessibleSaleInfos(@Param("req") BizSaleProfitStatisticSumReq request);

    @DataScope(tableAlias = "res", tableColumn = "id")
    List<DownListVo> selectCreatorsBySaleIds(@Param("req") BizSaleProfitStatisticSumReq req);

    @DataScope(tableAlias = "res", tableColumn = "create_by")
    List<DownListVo> selectDeptBySaleIds(@Param("req") BizSaleProfitStatisticSumReq req);
}
