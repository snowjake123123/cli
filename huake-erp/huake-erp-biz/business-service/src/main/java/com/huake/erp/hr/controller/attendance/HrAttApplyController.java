package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.service.attendance.HrAttApplyLeaveService;
import com.huake.erp.hr.service.attendance.HrAttApplyOvertimeService;
import com.huake.erp.hr.service.attendance.HrAttApplyProcessService;
import com.huake.erp.hr.service.attendance.HrAttApplyService;
import com.huake.erp.hr.service.attendance.HrAttPatchNodeService;
import com.huake.erp.hr.service.attendance.HrAttPatchQuotaService;
import com.huake.erp.hr.service.attendance.HrAttTravelExpenseLinkService;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyCancelReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyFileReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyIdReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveDurationReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveShiftTimeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOutSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimePreviewReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPatchSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPatchValidateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpenseBindReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpensePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpenseUnbindReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelSaveReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDetailVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyLeaveTypeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyOperateRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveBalanceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveDurationRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveShiftTimeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOutMatchingApplyRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimePreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchNodeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchRemainTimesRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchValidateRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelExpensePageRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.Date;
import java.util.List;

/**
 * 考勤申请组接口，仅承载本人五类申请生命周期。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/apply")
@Api(tags = "考勤申请组")
public class HrAttApplyController {

    @Resource
    private HrAttPatchNodeService patchNodeService;
    @Resource
    private HrAttPatchQuotaService patchQuotaService;
    @Resource
    private HrAttTravelExpenseLinkService travelExpenseLinkService;
    @Resource
    private HrAttApplyService applyService;
    @Resource
    private HrAttApplyProcessService processService;
    @Resource
    private HrAttApplyLeaveService applyLeaveService;
    @Resource
    private HrAttApplyOvertimeService applyOvertimeService;


    /**
     * 验证员工档案。
     */
    @PostMapping("/validateEmployee")
    @ApiOperation("验证员工档案")
    public BaseResult<HrEmployeeFileDetailVo> validateEmployee() {
        return BaseResult.ofSuccess(applyService.validateEmployee(SecurityUtil.getSimpleUser().getUserId()));
    }

    /**
     * 查询指定假期余额
     */
    @PostMapping("/leave/balance/{leaveTypeId}")
    @ApiOperation("查询指定假期余额")
    public BaseResult<HrAttLeaveBalanceRespVo> leaveBalance(@PathVariable Long leaveTypeId) {
        return BaseResult.ofSuccess(applyLeaveService.balance(leaveTypeId));
    }

    /**
     * 查询当前员工适用的启用假期类型。
     */
    @PostMapping("/leave/types")
    @ApiOperation("查询适用假期类型")
    public BaseResult<List<HrAttApplyLeaveTypeRespVo>> leaveTypes() {
        return applyLeaveService.types();
    }

    /**
     * 根据当前员工考勤组班次计算请假时长。
     */
    @PostMapping("/leave/duration")
    @ApiOperation("计算请假时长")
    public BaseResult<HrAttLeaveDurationRespVo> leaveDuration(
            @Valid @RequestBody HrAttLeaveDurationReqVo reqVo) {
        return applyLeaveService.calculate(reqVo);
    }

    /**
     * 查询开始、结束日期上、下午对应班次的起止完整时刻。
     */
    @PostMapping("/leave/shiftTime")
    @ApiOperation("查询请假日期对应班次的起止时刻")
    public BaseResult<HrAttLeaveShiftTimeRespVo> leaveShiftTime(
            @Valid @RequestBody HrAttLeaveShiftTimeReqVo reqVo) {
        return applyLeaveService.shiftTime(reqVo);
    }

    /**
     * 保存或编辑请假申请；submitFlag=true 时保存后直接发起审批。
     */
    @PostMapping("/leave/save")
    @ApiOperation("保存请假申请或直接提交")
    public BaseResult<HrAttApplyOperateRespVo> saveLeave(@Valid @RequestBody HrAttLeaveSaveReqVo reqVo) {
        if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            return processService.saveAndSubmitLeave(reqVo);
        }
        return applyService.saveLeave(reqVo);
    }

    /**
     * 保存或编辑外出申请；submitFlag=true 时保存后直接发起审批。
     */
    @PostMapping("/out/save")
    @ApiOperation("保存外出申请或直接提交")
    public BaseResult<HrAttApplyOperateRespVo> saveOut(@Valid @RequestBody HrAttOutSaveReqVo reqVo) {
        if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            return processService.saveAndSubmitOut(reqVo);
        }
        return applyService.saveOut(reqVo);
    }

    /**
     * 保存或编辑出差申请；submitFlag=true 时保存后直接发起审批。
     */
    @PostMapping("/travel/save")
    @ApiOperation("保存出差申请或直接提交")
    public BaseResult<HrAttApplyOperateRespVo> saveTravel(@Valid @RequestBody HrAttTravelSaveReqVo reqVo) {
        if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            return processService.saveAndSubmitTravel(reqVo);
        }
        return applyService.saveTravel(reqVo);
    }

    /**
     * 分页查询本人或权限范围内可关联的差旅报销单。
     *
     * <p>查询范围为本人或数据权限范围内的差旅报销单（未作废），并排除已被其他
     * 出差申请有效绑定的报销单；编辑场景传入 excludeApplyId 后当前申请自身
     * 已绑定的不排除。</p>
     */
    @PostMapping("/travel/expense/page")
    @ApiOperation("分页查询可关联差旅报销单")
    public BaseResult<Page<HrAttTravelExpensePageRespVo>> travelExpensePage(
            @RequestBody HrAttTravelExpensePageReqVo reqVo) {
        return BaseResult.ofSuccess(travelExpenseLinkService.page(reqVo));
    }

    /**
     * 出差申请增量追加差旅报销单，空集合不变更，已有绑定不被删除。
     *
     * <p>仅本人原生、已通过且不处于取消流程的出差允许操作；
     * 报销单经组织、数据权限、作废、结算及有效占用校验后写入权威快照。</p>
     */
    @PostMapping("/travel/expense/bind")
    @ApiOperation("出差申请批量绑定差旅报销单")
    public BaseResult<Void> travelExpenseBind(@Valid @RequestBody HrAttTravelExpenseBindReqVo reqVo) {
        return travelExpenseLinkService.bind(reqVo);
    }

    /**
     * 出差申请解绑差旅报销单（单条物理删除关联）。
     */
    @PostMapping("/travel/expense/unbind")
    @ApiOperation("出差申请解绑差旅报销单")
    public BaseResult<Void> travelExpenseUnbind(@Valid @RequestBody HrAttTravelExpenseUnbindReqVo reqVo) {
        return travelExpenseLinkService.unbind(reqVo);
    }

    /**
     * 保存或编辑加班申请；submitFlag=true 时保存后直接发起审批。
     */
    @PostMapping("/overtime/save")
    @ApiOperation("保存加班申请或直接提交")
    public BaseResult<HrAttApplyOperateRespVo> saveOvertime(@Valid @RequestBody HrAttOvertimeSaveReqVo reqVo) {
        if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            return processService.saveAndSubmitOvertime(reqVo);
        }
        return applyService.saveOvertime(reqVo);
    }

    /**
     * 加班试算：按当前唯一加班规则评估所选时段，带出加班类型、时长与补偿口径。
     */
    @PostMapping("/overtime/preview")
    @ApiOperation("加班申请试算")
    public BaseResult<HrAttOvertimePreviewRespVo> overtimePreview(
            @Valid @RequestBody HrAttOvertimePreviewReqVo reqVo) {
        return applyOvertimeService.preview(reqVo);
    }

    /**
     * 保存或编辑补卡申请；submitFlag=true 时保存后直接发起审批。
     */
    @PostMapping("/patch/save")
    @ApiOperation("保存补卡申请或直接提交")
    public BaseResult<HrAttApplyOperateRespVo> savePatch(@Valid @RequestBody HrAttPatchSaveReqVo reqVo) {
        if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            return processService.saveAndSubmitPatch(reqVo);
        }
        return applyService.savePatch(reqVo);
    }

    /**
     * 查询申请人剩余补卡次数（PRD「本月剩余次数」）。
     *
     * <p>考勤组开启「限制补卡次数」时返回目标业务日期所在自然月的剩余次数（下限 0），
     * 未开启或考勤组不可补时返回 -1 表示不限制；占用口径为审批中预占＋已生效消耗。</p>
     *
     * @param targetDate 目标业务日期，决定考勤组规则及次数归属自然月；空时按当天
     */
    @PostMapping("/patch/remain-times")
    @ApiOperation("查询补卡剩余次数")
    public BaseResult<HrAttPatchRemainTimesRespVo> patchRemainTimes(
            @RequestParam(value = "targetDate", required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd") Date targetDate) {
        return BaseResult.ofSuccess(patchQuotaService.remainTimes(targetDate));
    }

    /**
     * 发起补卡申请前的资格校验（PRD 3.2.2）。
     *
     * <p>校验所选日期是否存在可补卡异常记录及是否满足补卡条件（考勤组开关、可申请
     * 日期范围、节点占位、类型一致与时间窗口），违规项逐条返回不抛出；同时返回目标
     * 自然月权威剩余次数（-1 不限制）。提交时服务端仍会权威重校验。</p>
     */
    @PostMapping("/patch/validate")
    @ApiOperation("补卡申请资格校验")
    public BaseResult<HrAttPatchValidateRespVo> patchValidate(
            @Valid @RequestBody HrAttPatchValidateReqVo reqVo) {
        return BaseResult.ofSuccess(patchNodeService.validate(reqVo));
    }

    /**
     * 查询补卡申请在该业务日下可选的异常节点。
     *
     * <p>对应 PRD「异常节点」单选列表，已过滤已被有效补卡占位、免打卡、外勤审批中、
     * 管理员已调整与结果未定的节点，并按考勤组补卡类型白名单与迟到早退时长阈值筛选。</p>
     */
    @PostMapping("/patch/available-nodes")
    @ApiOperation("查询补卡可补节点")
    public BaseResult<List<HrAttPatchNodeRespVo>> patchAvailableNodes(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") Date targetDate) {
        return BaseResult.ofSuccess(patchNodeService.listPatchableNodes(targetDate));
    }

    /**
     * 分页查询当前用户的五类申请。
     */
    @PostMapping("/page")
    @ApiOperation("分页查询本人申请")
    public BaseResult<Page<HrAttApplyPageRespVo>> page(@RequestBody HrAttApplyPageReqVo reqVo) {
        return applyService.page(reqVo);
    }

    @ApiOperation("申请人漏斗")
    @PostMapping("/funnel/employee")
    public BaseResult<Page<DownListVo>> funnelEmployee(@RequestBody HrAttApplyPageReqVo reqVo) {
        return BaseResult.ofSuccess(applyService.funnelEmployee(reqVo));
    }

    @ApiOperation("申请部门漏斗")
    @PostMapping("/funnel/dept")
    public BaseResult<Page<DownListVo>> funnelDept(@RequestBody HrAttApplyPageReqVo reqVo) {
        return BaseResult.ofSuccess(applyService.funnelDept(reqVo));
    }

    /**
     * 查询当前用户有权访问的申请详情。
     */
    @PostMapping("/detail")
    @ApiOperation("查询申请详情")
    public BaseResult<HrAttApplyDetailRespVo> detail(@Valid @RequestBody HrAttApplyIdReqVo reqVo) {
        return applyService.detail(reqVo);
    }

    /**
     * 撤回审批中的提交、修改或取消流程。
     */
    @PostMapping("/withdraw")
    @ApiOperation("撤回审批中的申请或取消流程")
    public BaseResult<HrAttApplyOperateRespVo> withdraw(@Valid @RequestBody HrAttApplyIdReqVo reqVo) {
        return processService.withdraw(reqVo);
    }

    /**
     * 物理删除草稿及其差异明细。
     */
    @PostMapping("/delete-draft")
    @ApiOperation("删除草稿")
    public BaseResult<HrAttApplyOperateRespVo> deleteDraft(@Valid @RequestBody HrAttApplyIdReqVo reqVo) {
        return applyService.deleteDraft(reqVo);
    }

    /**
     * 发起已通过申请的整单取消流程。
     */
    @PostMapping("/cancel")
    @ApiOperation("发起整单取消")
    public BaseResult<HrAttApplyOperateRespVo> cancel(@Valid @RequestBody HrAttApplyCancelReqVo reqVo) {
        return processService.cancel(reqVo);
    }

    /**
     * 发起已通过产假的整单修改审批。
     */
    @PostMapping("/leave/maternity/modify")
    @ApiOperation("申请修改已通过产假")
    public BaseResult<HrAttApplyOperateRespVo> modifyMaternity(@Valid @RequestBody HrAttLeaveSaveReqVo reqVo) {
        return processService.modifyMaternity(reqVo);
    }

    /**
     * 在允许的生命周期窗口内维护申请附件关联。
     */
    @PostMapping("/files/update")
    @ApiOperation("维护申请附件")
    public BaseResult<Void> updateFiles(@Valid @RequestBody HrAttApplyFileReqVo reqVo) {
        return applyService.updateFiles(reqVo);
    }

    /**
     * 查询当前用户覆盖此刻的已通过且未取消外出申请（APP 签到页数据源）。
     *
     * @return 匹配申请列表；空列表表示可独立签到
     */
    @GetMapping("/out/matching-current")
    @ApiOperation(value = "查询覆盖此刻的外出申请", notes = "已通过且未取消（排除取消审批中）并覆盖当前时刻；空列表=可独立签到，多张由前端单选")
    public BaseResult<List<HrAttOutMatchingApplyRespVo>> matchingOutApplies() {
        return applyService.matchingOutApplies();
    }
}
