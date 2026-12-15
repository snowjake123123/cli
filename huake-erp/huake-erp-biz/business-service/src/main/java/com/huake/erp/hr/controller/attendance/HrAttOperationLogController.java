package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttOperationLogService;
import com.huake.erp.hr.vo.req.attendance.HrAttOperationLogReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 行政考勤操作日志接口。
 *
 * @author lwk
 * @since 2026-09-07
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/operationLog")
@Api(tags = "行政考勤操作日志接口")
public class HrAttOperationLogController {

    @Resource
    private HrAttOperationLogService hrAttOperationLogService;

    @PostMapping("/page")
    @ApiOperation("操作日志分页")
    public BaseResult<Page<HrAttOperationLogRespVo>> page(@RequestBody HrAttOperationLogReqVo reqVo) {
        return hrAttOperationLogService.page(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("操作日志详情（查看明细弹窗）")
    public BaseResult<HrAttOperationLogRespVo> detail(@PathVariable("id") Long id) {
        return hrAttOperationLogService.detail(id);
    }
}
