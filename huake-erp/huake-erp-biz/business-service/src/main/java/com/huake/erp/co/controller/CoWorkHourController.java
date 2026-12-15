package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.service.CoWorkHourService;
import com.huake.erp.co.vo.req.work.CoWorkHourManagerReqVo;
import com.huake.erp.co.vo.req.work.CoWorkHourReqVo;
import com.huake.erp.co.vo.req.work.CoWorkItemReqVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourManagerPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkHourPageRespVo;
import com.huake.erp.co.vo.resp.work.CoWorkItemPageRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;



/**
 * 工时管理控制层
 *
 * @author zhangfan
 * @since 2024-05-15
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "work_hour/manage")
@Api(tags = "工时管理")
public class CoWorkHourController {

    @Resource
    private CoWorkHourService coWorkHourService;

    /**
     * 查询计划/任务维度的工时统计信息
     */
    @ApiOperation("查询计划/任务维度的工时统计信息")
    @PostMapping("/statistics")
    public BaseResult<Page<CoWorkHourPageRespVo>> statistics(@RequestBody CoWorkHourReqVo req) {
        return coWorkHourService.statistics(req);
    }

    /**
     * 查询负责人维度的工时统计信息
     */
    @ApiOperation("查询负责人维度的工时统计信息")
    @PostMapping("/statistics/manager")
    public BaseResult<Page<CoWorkHourManagerPageRespVo>> statisticsManager(@RequestBody CoWorkHourManagerReqVo req) {
        return coWorkHourService.statisticsManager(req);
    }

    /**
     * 根据id查询id下的所有计划和任务
     */
    @ApiOperation("根据id查询id下的所有计划和任务")
    @PostMapping("/item")
    public BaseResult<Page<CoWorkItemPageRespVo>> coWorkItem(@RequestBody CoWorkItemReqVo req) {
        return coWorkHourService.coWorkItem(req);
    }
}
