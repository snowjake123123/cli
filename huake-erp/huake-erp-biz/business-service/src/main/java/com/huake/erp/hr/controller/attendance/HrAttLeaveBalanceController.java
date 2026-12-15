package com.huake.erp.hr.controller.attendance;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.hr.service.attendance.HrAttLeaveBalanceService;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceBatchAdjustReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceDetailReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceExpireDateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceLeaveAdjustReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalancePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceRecordPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttBalanceRevokeReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceBatchDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalancePageResultVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttBalanceRecordPageRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
import java.util.Date;

/**
 * 行政考勤假期余额接口（余额页、发放记录、手动发放/调整/撤回）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@RestController
@RequestMapping(ApiUrlConstant.HR + "attendance/leaveBalance")
@Api(tags = "行政考勤假期余额接口")
public class HrAttLeaveBalanceController {

    @Resource
    private HrAttLeaveBalanceService hrAttLeaveBalanceService;

    /**
     * 分页查询假期余额（行=员工，列=启用且限额的假期动态列；列头随分页一并返回）。
     *
     * @param reqVo 查询条件
     * @return 动态列头 + 员工行分页
     */
    @PostMapping("/page")
    @ApiOperation(value = "假期余额分页", notes = "返回动态列头 columns（按假期展示顺序，空页同样返回）与员工行分页 page")
    public BaseResult<HrAttBalancePageResultVo> page(@RequestBody HrAttBalancePageReqVo reqVo) {
        return hrAttLeaveBalanceService.balancePage(reqVo);
    }

    /**
     * 查询员工余额详情（抽屉顶部员工信息 + 假期页签，PRD 3.4.13.3）。
     *
     * @param reqVo 详情请求
     * @return 详情响应
     */
    @PostMapping("/detail")
    @ApiOperation(value = "假期余额详情",
            notes = "顶部员工信息 + 页签集合（启用限额 ∪ 历史有余额事实）；发放记录用 /records 按页签假期单独查询")
    public BaseResult<HrAttBalanceDetailRespVo> detail(@Valid @RequestBody HrAttBalanceDetailReqVo reqVo) {
        return hrAttLeaveBalanceService.detail(reqVo);
    }

    /**
     * 分页查询发放记录（行=发放批次）。
//     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    @PostMapping("/records")
    @ApiOperation("发放记录分页")
    public BaseResult<Page<HrAttBalanceRecordPageRespVo>> records(@RequestBody HrAttBalanceRecordPageReqVo reqVo) {
        return hrAttLeaveBalanceService.recordPage(reqVo);
    }

    /**
     * 计算过期日期（弹窗选择发放日期后自动计算并只读，PRD 3.4.13.3）。
     *
     * @param reqVo 计算请求
     * @return 过期日期，空表示持续累计
     */
    @PostMapping("/expire-date")
    @ApiOperation(value = "计算假期余额过期日期", notes = "过期日期；数据为 null 表示持续累计（到期累计且不设累计上限）")
    public BaseResult<Date> expireDate(@Valid @RequestBody HrAttBalanceExpireDateReqVo reqVo) {
        return hrAttLeaveBalanceService.expireDate(reqVo);
    }

    /**
     * 修改假期余额（详情页顶部入口，按假期：增加生成正数量批次，减少生成负数量批次）。
     *
     * @param reqVo 调整请求
     * @return 本次操作新建的批次ID
     */
    @PostMapping("/adjust-leave")
    @ApiOperation(value = "修改假期余额（按假期）",
            notes = "详情页顶部入口：增加余额生成正数量的手动发放批次，减少余额生成负数量的手动发放批次。返回本次新建的批次ID")
    public BaseResult<Long> adjustLeaveBalance(@Valid @RequestBody HrAttBalanceLeaveAdjustReqVo reqVo) {
        return hrAttLeaveBalanceService.adjustLeaveBalance(reqVo);
    }

    /**
     * 发放批次详情（发放记录行修改/撤回弹窗的回显）。
     * ·
     *
     * @param balanceId 批次ID
     * @return 批次详情
     */
    @GetMapping("/batch-detail")
    @ApiOperation(value = "发放批次详情",
            notes = "发放记录行入口：修改/撤回前回显；返回展示口径数值与可修改/可撤回标志；负数量批次仅允许向非负方向调整")
    public BaseResult<HrAttBalanceBatchDetailRespVo> batchDetail(@RequestParam("balanceId") Long balanceId) {
        return hrAttLeaveBalanceService.batchDetail(balanceId);
    }

    /**
     * 修改发放记录行余额（详情页发放记录行入口，按批次：仅手动发放且未使用、未冻结的批次可修改）。
     *
     * @param reqVo 批次调整请求
     * @return 被修改的批次ID
     */
    @PostMapping("/adjust-batch")
    @ApiOperation(value = "修改发放记录行余额（按批次）",
            notes = "发放记录行入口：仅手动发放且未使用、未冻结的批次可修改；负数量批次仅允许调整到剩余非负，员工与假期类型取自批次自身")
    public BaseResult<Long> adjustBatchBalance(@Valid @RequestBody HrAttBalanceBatchAdjustReqVo reqVo) {
        return hrAttLeaveBalanceService.adjustBatchBalance(reqVo);
    }

    /**
     * 撤回假期余额批次（仅手动发放且未使用、未冻结时可撤回）。
     *
     * @param reqVo 撤回请求
     * @return 操作结果
     */
    @PostMapping("/revoke")
    @ApiOperation("撤回假期余额批次")
    public BaseResult<Void> revoke(@Valid @RequestBody HrAttBalanceRevokeReqVo reqVo) {
        return hrAttLeaveBalanceService.revoke(reqVo);
    }
}
