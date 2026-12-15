package com.huake.erp.report.controller;

import com.huake.erp.business.vo.req.BizSalesPerformanceGraphReqVo;
import com.huake.erp.business.vo.resp.BizSalesPerformanceGraphRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.service.BizSalesPerformanceGraphService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 销售业绩曲线图控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-27
 */
@Api(tags = "销售业绩曲线图控制层")
@RestController
@RequestMapping(ApiUrlConstant.REPORT + "sale/performance/graph")
public class BizSalesPerformanceGraphController {

    @Resource
    private BizSalesPerformanceGraphService performanceGraphService;

    /**
     * 获取销售业绩曲线图数据结果集
     *
     * @param reqVo 请求参数
     * @return 数据结果集
     */
    @ApiOperation("获取图数据集")
    @PostMapping("/get/data")
    public BaseResult<BizSalesPerformanceGraphRespVo> getGraphData(@RequestBody BizSalesPerformanceGraphReqVo reqVo) {
        return performanceGraphService.getGraphData(reqVo);
    }

}
