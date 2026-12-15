package com.huake.erp.hr.controller.attendance;

import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.service.attendance.HrAttGroupPunchService;
import com.huake.erp.hr.vo.req.attendance.HrAttWifiSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPunchDetailRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * APP 考勤Wi-Fi接口（考勤组 Wi-Fi 维护，PRD 考勤设置-APP-v2.8 §3.4/§3.5）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/wifiApp")
@Api(tags = "APP考勤Wi-Fi接口")
public class HrAttWifiAppController {

    @Resource
    private HrAttGroupPunchService punchService;

    /**
     * 维护页回显（GPS/Wi-Fi 开关 + Wi-Fi 列表 + 并发凭据）。
     *
     * @param groupId 考勤组ID
     * @return 维护回显
     */
    @GetMapping("/list")
    @ApiOperation(value = "考勤组GPS/Wi-Fi维护回显", notes = "返回开关、地点/Wi-Fi引用列表与主档versionNo并发凭据")
    public BaseResult<HrAttGroupPunchDetailRespVo> list(@RequestParam("groupId") Long groupId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return punchService.punchDetail(user.getOrgId(), groupId);
    }

    /**
     * 保存组内 Wi-Fi 配置（开关 + Wi-Fi 引用集合；新增现场采集/复用/删除）。
     *
     * @param reqVo 保存请求
     * @return 操作结果
     */
    @PostMapping("/save")
    @ApiOperation(value = "保存考勤组Wi-Fi配置",
            notes = "Wi-Fi开关+引用集合；同组BSSID去重；删除引用时无其他组引用则删采集；当前与次日版本同写、并发CAS")
    public BaseResult<Void> save(@Valid @RequestBody HrAttWifiSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return punchService.saveWifiConfig(user, reqVo);
    }
}