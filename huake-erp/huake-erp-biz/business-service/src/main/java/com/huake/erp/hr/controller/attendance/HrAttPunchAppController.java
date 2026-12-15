package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttPunchAppService;
import com.huake.erp.hr.vo.req.attendance.HrAttAutoDeviceSwitchReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttAutoTriggerReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchRecordPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchPreJudgeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPunchSubmitReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAutoDeviceSwitchRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchInitRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchPreJudgeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRecordDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRecordPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchRuleRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPunchSubmitRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 行政考勤 APP 打卡接口。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Validated
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/punch")
@Api(tags = "行政考勤-APP打卡")
public class HrAttPunchAppController {

    @Resource
    private HrAttPunchAppService hrAttPunchAppService;

    @GetMapping("/current")
    @ApiOperation("查询当前打卡页面")
    public BaseResult<HrAttPunchInitRespVo> current(@RequestParam(value = "deviceId", required = false) String deviceId) {
        return hrAttPunchAppService.current(deviceId);
    }

    @GetMapping("/device-bind-limit")
    @ApiOperation("校验当前设备绑定数量是否达到上限")
    public BaseResult<Boolean> checkDeviceBindLimit(@RequestParam(value = "deviceId", required = false) String deviceId) {
        return hrAttPunchAppService.checkDeviceBindLimit(deviceId);
    }

    @GetMapping("/patch-available")
    @ApiOperation("查询当前用户是否允许申请补卡")
    public BaseResult<Boolean> canPatch() {
        return hrAttPunchAppService.canPatch();
    }

    /**
     * 通过JSON请求体预判首次或更新打卡的节点结果。
     *
     * @param reqVo 节点、组生效修订及操作类型
     * @return 预判结果，不代表现场校验通过
     */
    @PostMapping("/pre-judge")
    @ApiOperation("预判当前打卡将被判定的节点结果")
    public BaseResult<HrAttPunchPreJudgeRespVo> preJudge(@Valid @RequestBody HrAttPunchPreJudgeReqVo reqVo) {
        return hrAttPunchAppService.preJudge(reqVo);
    }

    /**
     * 提交打卡，普通打卡由服务端按生效组配置优先匹配Wi-Fi，再匹配GPS。
     *
     * @param reqVo 节点、组版本与现场材料，不指定打卡方式
     * @return 本次打卡结果
     */
    @PostMapping
    @ApiOperation("提交首次、更新或自动打卡，服务端优先匹配Wi-Fi再匹配GPS，可上传打卡照片")
    public BaseResult<HrAttPunchSubmitRespVo> punch(@Valid @RequestBody HrAttPunchSubmitReqVo reqVo) {
        return hrAttPunchAppService.punch(reqVo);
    }

    @GetMapping("/auto-setting")
    @ApiOperation("查询当前设备自动打卡设置")
    public BaseResult<HrAttAutoDeviceSwitchRespVo> autoSetting(@RequestParam("deviceId") String deviceId) {
        return hrAttPunchAppService.autoSetting(deviceId);
    }

    @PostMapping("/auto-setting")
    @ApiOperation("保存当前设备自动打卡设置")
    public BaseResult<HrAttAutoDeviceSwitchRespVo> saveAutoSetting(@Valid @RequestBody HrAttAutoDeviceSwitchReqVo reqVo) {
        return hrAttPunchAppService.saveAutoSetting(reqVo);
    }

    @PostMapping("/auto-trigger")
    @ApiOperation("尝试自动打卡")
    public BaseResult<Boolean> autoTrigger(@Valid @RequestBody HrAttAutoTriggerReqVo reqVo) {
        return hrAttPunchAppService.autoTrigger(reqVo);
    }

    @GetMapping("/rule")
    @ApiOperation("查询当前人员考勤规则")
    public BaseResult<HrAttPunchRuleRespVo> rule() {
        return hrAttPunchAppService.rule();
    }

    @PostMapping("/record/page")
    @ApiOperation("分页查询本人打卡事实")
    public BaseResult<Page<HrAttPunchRecordPageRespVo>> recordPage(@RequestBody HrAttPunchRecordPageReqVo reqVo) {
        return hrAttPunchAppService.recordPage(reqVo);
    }

    @GetMapping("/record/{eventId}")
    @ApiOperation("查询本人打卡事实详情")
    public BaseResult<HrAttPunchRecordDetailRespVo> recordDetail(@PathVariable("eventId") Long eventId) {
        return hrAttPunchAppService.recordDetail(eventId);
    }
}
