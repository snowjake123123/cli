package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttDeviceBindService;
import com.huake.erp.hr.vo.req.attendance.HrAttDeviceBindPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttDeviceUnbindBatchReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttDeviceUnbindReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttDeviceBindPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 行政考勤设备绑定接口（防作弊设备管理）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/anti-cheat/device")
@Api(tags = "行政考勤设备绑定接口")
public class HrAttDeviceBindController {

    @Resource
    private HrAttDeviceBindService hrAttDeviceBindService;

    @PostMapping("/page")
    @ApiOperation("设备绑定分页（员工、在职状态、设备摘要、打卡时间、绑定状态）")
    public BaseResult<Page<HrAttDeviceBindPageRespVo>> page(@RequestBody HrAttDeviceBindPageReqVo reqVo) {
        return hrAttDeviceBindService.page(reqVo);
    }

    @PostMapping("/unbind")
    @ApiOperation("单个解绑（解绑后下次使用此设备打卡将重新绑定）")
    @SysLog(value = "解绑员工设备", logType = LogEnumType.UPDATE)
    public BaseResult<Void> unbind(@Validated @RequestBody HrAttDeviceUnbindReqVo reqVo) {
        return hrAttDeviceBindService.unbind(reqVo.getId(), reqVo.getReason());
    }

    @PostMapping("/unbind-batch")
    @ApiOperation("批量解绑（逐条解绑并逐条记录操作日志）")
    @SysLog(value = "批量解绑员工设备", logType = LogEnumType.UPDATE)
    public BaseResult<Void> unbindBatch(@Validated @RequestBody HrAttDeviceUnbindBatchReqVo reqVo) {
        return hrAttDeviceBindService.unbindBatch(reqVo);
    }
}
