package com.huake.erp.workbenches.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.workbenches.service.WorkBenchesService;
import com.huake.erp.workbenches.vo.MyToDoVo2;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 工作台
 *
 * @author kimi
 * @since 2024-02-29
 */
@RestController
@Api(tags = "app工作台")
@RequestMapping(ApiUrlConstant.WORK_BENCH_APP)
public class WorkBenchesAppController {


    @Resource
    private WorkBenchesService workBenchesService;

    /**
     * 工作台-待办事项
     */
    @ApiOperation(value = "工作台-待办事项", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo")
    public BaseResult<MyToDoVo2> getToDoList(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getAppToDo(type);
    }


    /**
     * 工作台-待办事项-仓储中心
     */
    @ApiOperation(value = "工作台-待办事项-仓储中心", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/storage")
    public BaseResult<MyToDoVo2.MyStorageVo> getToDoStorageList(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToDoStorage(type);
    }

    /**
     * 工作台-待办事项-供应链
     */
    @ApiOperation(value = "工作台-待办事项-供应链", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/supply")
    public BaseResult<MyToDoVo2.MySupplyVo> getToDoSupply(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToDoSupply(type);
    }

    /**
     * 工作台-待办事项-质检
     */
    @ApiOperation(value = "工作台-待办事项-质检", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/quality")
    public BaseResult<MyToDoVo2.MyQualityVo> getToDoQuality(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToDoQuality(type);
    }

    /*
     * 工作台-待办事项-物流中心
     */
    @ApiOperation(value = "工作台-待办事项-物流中心", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/logistics")
    public BaseResult<MyToDoVo2.MyLogisticsVo> getToDoLogistics(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToDoLogistics(type);
    }

    /**
     * 工作台-待办事项-仓储中心
     */
    @ApiOperation(value = "工作台-待办事项-协同办公", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/collaborative_office")
    public BaseResult<MyToDoVo2.MyPendingVo> getToDoCollaborativeOffice(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToDoCollaborativeOffice(type);
    }

    /**
     * 待处理
     */
    @ApiOperation(value = "工作台-待处理", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/pending/process")
    public BaseResult<MyToDoVo2.MyPendingVo> getToDoPendingProcess(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getAppTodoPendingProcess(type);
    }

    /**
     * 工作台-待办事项-财务
     */
    @ApiOperation(value = "工作台-待办事项-财务", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/finance")
    public BaseResult<MyToDoVo2.MyFinanceVo> getToDoFinance(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToDoFinance(type);
    }

    /**
     * 工作台-待办事项-销售
     */
    @ApiOperation(value = "工作台-待办事项-销售", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/sale")
    public BaseResult<MyToDoVo2.MySaleVo> getToSale(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getToSale(type);
    }

    /**
     * 待处理
     */
    @ApiOperation(value = "工作台-人力资源", notes = "0:个人数据 1：全部数据")
    @GetMapping("/todo/hr")
    public BaseResult<MyToDoVo2.HrTodoVo> getToDoHr(@RequestParam(value = "type", required = false) Integer type) {
        return workBenchesService.getTodoHr(type);
    }

}
