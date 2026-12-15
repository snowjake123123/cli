package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttSignInService;
import com.huake.erp.hr.service.attendance.HrAttSignInSettingService;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSignOutReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInSubmitReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInCurrentRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInSettingRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInSignOutRespVo;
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
import javax.validation.Valid;
import com.huake.erp.hr.vo.resp.attendance.HrAttSignInByOutApplyRespVo;
import java.util.List;

/**
 * 行政考勤-工作签到 APP 接口（签到提交、进行中查询、签退、跟进、本人记录、签到设置读取等）。
 *
 * <p>与 PC 侧 {@link HrAttSignInController} 共用同一 Service，
 * URL 按 placeApp/wifiApp 惯例使用 signInApp 前缀做端隔离；
 * APP 侧设置只读（PRD：不含 APP 修改签到设置）。</p>
 *
 * @author lwk
 * @since 2026-09-28
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/signInApp")
@Api(tags = "行政考勤-工作签到APP接口")
public class HrAttSignInAppController {

    @Resource
    private HrAttSignInService hrAttSignInService;

    @Resource
    private HrAttSignInSettingService hrAttSignInSettingService;

    /**
     * APP 工作签到提交。
     *
     * @param reqVo 签到参数
     * @return 新建签到记录ID
     */
    @PostMapping("/submit")
    @ApiOperation("APP工作签到提交")
    public BaseResult<Long> submit(@Valid @RequestBody HrAttSignInSubmitReqVo reqVo) {
        return hrAttSignInService.submit(reqVo);
    }

    /**
     * APP 签到设置读取（只读，驱动签到页控件：对象/图片必填、上传方式与时机、签退时限等）。
     *
     * @return 当前生效设置；组织未初始化时返回 PRD 默认值且 notInitialized=true
     */
    @GetMapping("/setting")
    @ApiOperation(value = "APP签到设置读取", notes = "只读；未初始化返回PRD默认值（notInitialized=true），APP不提供设置保存")
    public BaseResult<HrAttSignInSettingRespVo> getSetting() {
        return hrAttSignInSettingService.getSetting();
    }

    /**
     * 本人签到记录详情（全程只读，仅本人）。
     *
     * @param id 签到记录ID
     * @return 详情
     */
    @GetMapping("/my/detail/{id}")
    @ApiOperation(value = "本人签到记录详情", notes = "全程只读、仅本人；越权按「不存在或无权查看」处理")
    public BaseResult<HrAttSignInDetailRespVo> myDetail(@PathVariable("id") Long id) {
        return hrAttSignInService.myDetail(id);
    }

    /**
     * 本人签到记录分页（仅本人，筛选用单一状态字段）。
     *
     * @param reqVo 查询条件
     * @return 本人记录分页
     */
    @PostMapping("/my/page")
    @ApiOperation(value = "本人签到记录分页", notes = "服务端强制仅本人；默认最近7天，签到时间倒序；签到中记录带 signOutDeadline 供去签退判断")
    public BaseResult<Page<HrAttSignInPageRespVo>> myPage(@RequestBody HrAttSignInPageReqVo reqVo) {
        return hrAttSignInService.myPage(reqVo);
    }

    /**
     * 查询外出申请下的签到记录集合（申请详情"外出到"卡片数据源）。
     *
     * @param outApplyId 外出申请ID
     * @return 签到记录列表，按签到时间倒序；无记录返回空列表
     */
    @GetMapping("/list-by-out-apply/{outApplyId}")
    @ApiOperation(value = "查询外出申请下的签到记录集合", notes = "服务端强制仅本人；按签到时间倒序，未签退记录 signOutTime 与 signOutAddress 为空；含拜访对象ID与名称快照")
    public BaseResult<List<HrAttSignInByOutApplyRespVo>> listByOutApply(@PathVariable("outApplyId") Long outApplyId) {
        return BaseResult.ofSuccess(hrAttSignInService.listByOutApply(outApplyId));
    }

    /**
     * 查询当前用户进行中的工作签到（签退页数据源，只读）。
     *
     * @return 进行中记录；data 为空表示无进行中记录或已过签退截止时间
     */
    @GetMapping("/current")
    @ApiOperation(value = "查询进行中的工作签到", notes = "只读；无进行中或已过签退截止时间返回空（过期关单由定时任务处理）")
    public BaseResult<HrAttSignInCurrentRespVo> current() {
        return hrAttSignInService.current();
    }

    /**
     * APP 工作签到签退（跟进字段可选，与签退同事务原子提交，重复提交幂等）。
     *
     * @param reqVo 签退参数
     * @return 签退结果
     */
    @PostMapping("/sign-out")
    @ApiOperation(value = "APP工作签到签退", notes = "跟进与签退共同成功或共同失败；重复提交返回相同结果")
    public BaseResult<HrAttSignInSignOutRespVo> signOut(@Valid @RequestBody HrAttSignInSignOutReqVo reqVo) {
        return hrAttSignInService.signOut(reqVo);
    }
}
