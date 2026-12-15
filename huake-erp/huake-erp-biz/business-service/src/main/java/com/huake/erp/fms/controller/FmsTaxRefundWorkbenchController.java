package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.workbench.FmsTaxRefundWorkbenchService;
import com.huake.erp.fms.workbench.vo.resp.OperationLogRespVo;
import com.huake.erp.fms.workbench.vo.resp.WorkbenchProgressRespVo;
import com.huake.erp.fms.workbench.vo.resp.WorkbenchStatisticsRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 退税工作台接口。
 * 提供月度统计卡（5 张统计卡）、退税业务进度（6 节点）与最近操作记录分页。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@RestController
@Api(tags = "退税工作台")
@RequestMapping(ApiUrlConstant.FMS + "taxRefund/workbench")
public class FmsTaxRefundWorkbenchController {

    @Resource
    private FmsTaxRefundWorkbenchService workbenchService;

    @PostMapping("/statistics")
    @ApiOperation("月度统计卡")
    public BaseResult<WorkbenchStatisticsRespVo> statistics(@RequestParam(value = "month", required = false) String month) {
        return BaseResult.ofSuccess(workbenchService.statistics(month));
    }

    @PostMapping("/progress")
    @ApiOperation("退税业务进度")
    public BaseResult<WorkbenchProgressRespVo> progress(@RequestParam(value = "month", required = false) String month) {
        return BaseResult.ofSuccess(workbenchService.progress(month));
    }

    @PostMapping("/operationLog/page")
    @ApiOperation("最近操作记录分页")
    public BaseResult<Page<OperationLogRespVo>> operationLogPage(@RequestParam(value = "month", required = false) String month,
                                                                 @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                                                 @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return BaseResult.ofSuccess(workbenchService.operationLogPage(month, pageNum, pageSize));
    }
}
