package com.huake.erp.report.dao;

import com.huake.erp.business.vo.req.BizExportOrderStatisticReqVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticAmountRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticProductRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticReceiveRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticRespVo;
import com.huake.erp.business.vo.resp.report.BizOrderDateStatisticStatusRespVo;
import com.huake.erp.business.vo.resp.report.BizTimeAxisRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BizDomesticOrderStatisticMapper {

    /**
     * 内销订单分析表时间轴获取
     *
     * @param reqVo 请求参数
     * @return 时间轴获取
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    BizTimeAxisRespVo getDomesticOrderStatisticTimeAxis(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 内销订单分析表获取
     *
     * @param reqVo 请求参数
     * @return 内销订单分析表获取
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticRespVo> getDomesticOrderTopOrder(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 内销订单状态及金额分析
     *
     * @param reqVo 请求参数
     * @return 数据
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticStatusRespVo> getDomesticOrderStatisticAnalysisStatus(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 内销订单状态及金额分析
     *
     * @param reqVo 请求参数
     * @return 数据
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticReceiveRespVo> getDomesticOrderStatisticAnalysisReceive(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 内销订单以及产品
     *
     * @param reqVo 请求参数
     * @return 内销订单以及产品
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticProductRespVo> getDomesticOrderStatisticAnalysisProduct(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 内销订单以及产品
     *
     * @param reqVo 请求参数
     * @return 内销订单以及产品
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticAmountRespVo> getDomesticOrderStatisticAnalysisAmount(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);
}
