package com.huake.erp.hr.controller.attendance;

import com.huake.erp.hr.service.attendance.HrAttAntiCheatService;
import com.huake.erp.hr.vo.req.attendance.HrAttAntiCheatSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAntiCheatRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 行政考勤防作弊设置接口（组织级全局配置，考勤组不可覆盖）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/anti-cheat")
@Api(tags = "行政考勤防作弊接口")
public class HrAttAntiCheatController {

    @Resource
    private HrAttAntiCheatService hrAttAntiCheatService;

    @GetMapping("/detail")
    @ApiOperation("查询全局防作弊设置（无配置时返回默认值）")
    public BaseResult<HrAttAntiCheatRespVo> detail() {
        return hrAttAntiCheatService.detail();
    }

    @PostMapping("/save")
    @ApiOperation("保存全局防作弊设置（保存后立即对全部考勤组生效）")
    @SysLog(value = "修改全局防作弊设置", logType = LogEnumType.UPDATE)
    public BaseResult<Long> save(@Validated @RequestBody HrAttAntiCheatSaveReqVo reqVo) {
        return hrAttAntiCheatService.save(reqVo);
    }
}
