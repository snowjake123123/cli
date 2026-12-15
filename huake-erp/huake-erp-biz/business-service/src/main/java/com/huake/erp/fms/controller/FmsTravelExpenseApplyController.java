package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.service.FmsTravelExpenseApplyService;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.req.FmsTravelExpenseApplyVo;
import com.huake.erp.fms.vo.resp.FmsTravelExpenseApplyDetailVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 差旅费用报销申请单(FmsExpenseApply)表控制层
 *
 * @author sunxk
 * @since 2023-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.FMS + "expense/apply/travel")
@Api(tags = "差旅费用报销申请单")
public class FmsTravelExpenseApplyController {

    @Resource
    private FmsExpenseApplyService expenseApplyService;

    @Resource
    private FmsTravelExpenseApplyService travelExpenseApplyService;


    /**
     * 分页差旅费用报销申请单
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页差旅费用报销申请单")
    public BaseResult<Page<FmsExpenseApply>> getPage(@RequestBody FmsExpenseApplySearchVo searchVo) {
        searchVo.setBillType(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue());
        return expenseApplyService.getPage(searchVo);
    }


    /**
     * 查询差旅费用报销申请单详情
     *
     * @param applyId 差旅费用报销申请单id
     * @return 单条数据
     */
    @GetMapping("detail/{applyId}")
    @ApiOperation(value = "查询差旅费用报销申请单详情")
    public BaseResult<FmsTravelExpenseApplyDetailVo> queryDetailById(@PathVariable("applyId") Long applyId) {
        return travelExpenseApplyService.queryDetailById(applyId);
    }


    /**
     * 新增差旅费用报销申请单
     *
     * @param expenseApplyVo 差旅费用报销申请单
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增差旅费用报销申请单")
    @SysLog(value = "新增差旅费用报销申请单", logType = LogEnumType.INSERT)
    public BaseResult<Object> addTravel(@RequestBody FmsTravelExpenseApplyVo expenseApplyVo) {
        return travelExpenseApplyService.saveTravelExpenseApply(expenseApplyVo);
    }


    /**
     * 查询最近使用的银行账户信息
     *
     * @return 新增结果
     */
    @GetMapping(value = "getLastUsebankAccount")
    @ApiOperation(value = "查询最近使用的银行账户信息")
    public BaseResult<List<FmsExpenseApply>> getLastUseBankAccount() {
        return travelExpenseApplyService.getLastUseBankAccount();
    }

    /**
     * 差旅报销单列表-报销人漏斗
     *
     * @return 报销人列表
     */
    @PostMapping(value = "funnel/applicant")
    @ApiOperation(value = "差旅报销单列表-报销人漏斗")
    public BaseResult<Page<UserIdName>> funnelApplicant(@RequestBody FmsExpenseApplySearchVo searchVo) {
        return travelExpenseApplyService.funnelApplicant(searchVo);
    }

    /**
     * 差旅报销单列表-报销部门漏斗
     *
     * @return 报销部门列表
     */
    @PostMapping(value = "funnel/dept")
    @ApiOperation(value = "差旅报销单列表-报销部门漏斗")
    public BaseResult<Page<DeptIdName>> funnelDept(@RequestBody FmsExpenseApplySearchVo searchVo) {
        return travelExpenseApplyService.funnelDept(searchVo);
    }

    /**
     * 编辑差旅费用报销申请单
     *
     * @param applyId        差旅费用报销申请单id
     * @param expenseApplyVo 差旅费用报销申请单修改入参
     * @return 编辑结果
     */
    @PostMapping(value = "edit/{applyId}")
    @ApiOperation(value = "编辑差旅费用报销申请单")
    @SysLog(value = "编辑差旅费用报销申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> editTravel(@PathVariable("applyId") Long applyId,
                                         @RequestBody FmsTravelExpenseApplyVo expenseApplyVo) {
        return travelExpenseApplyService.editTravel(false, applyId, expenseApplyVo);
    }


    /**
     * 提交差旅费用报销申请单
     *
     * @param applyId        费用报销申请单id
     * @param expenseApplyVo 费用报销申请单提交入参
     * @return 提交结果
     */
    @PostMapping(value = "submit/{applyId}")
    @ApiOperation(value = "提交差旅费用报销申请单")
    @SysLog(value = "提交差旅费用报销申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("applyId") Long applyId,
                                     @Validated @RequestBody FmsTravelExpenseApplyVo expenseApplyVo) {
        return travelExpenseApplyService.submit(applyId, expenseApplyVo);
    }


    /**
     * 差旅费用报销申请单取消提交(只能单个取消)
     *
     * @param applyId 快递运输单id
     * @return 取消提交结果
     */
    @ApiOperation("差旅费用报销申请单取消提交")
    @PostMapping("cancel/{applyId}")
    @SysLog(value = "差旅费用报销申请单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("applyId") Long applyId) {
        return travelExpenseApplyService.cancelSubmit(applyId);
    }

    /**
     * 删除差旅费用报销申请单
     *
     * @param applyId 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/{applyId}")
    @ApiOperation(value = "删除差旅费用报销申请单")
    @SysLog(value = "删除差旅费用报销申请单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable Long applyId) {
        return travelExpenseApplyService.delete(applyId);
    }

}

