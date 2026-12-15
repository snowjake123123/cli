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
public interface BizExportOrderStatisticMapper {

    /**
     * 获取订单分析表时间轴
     *
     * @param reqVo 查询参数
     * @return 时间轴
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    BizTimeAxisRespVo getExportOrderStatisticTimeAxis(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 获取订单分析表数据
     *
     * @param reqVo 查询参数
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticRespVo> getExportOrderTopOrder(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 出口订单状态及金额分析
     *
     * @param reqVo 请求参数
     * @return 数据
     */
    @DataScope(tableAlias = "base", tableColumn = "create_by")
    List<BizOrderDateStatisticStatusRespVo> getExportOrderStatisticAnalysisStatus(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 出口订单状态及金额分析
     *
     * @param reqVo 请求参数
     * @return 数据
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticReceiveRespVo> getExportOrderStatisticAnalysisReceive(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 出口订单产品分类占比
     *
     * @param reqVo 请求参数
     * @return 出口订单以及产品
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticProductRespVo> getExportOrderStatisticAnalysisProduct(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);

    /**
     * 订单金额趋势获取
     *
     * @param reqVo 请求参数
     * @return 出口订单以及产品
     */
    @DataScope(tableAlias = "base", tableColumn = "prepared_by")
    List<BizOrderDateStatisticAmountRespVo> getExportOrderStatisticAnalysisAmount(@Param("reqVo") BizExportOrderStatisticReqVo reqVo);
}
