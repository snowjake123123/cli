package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.vo.req.FmsExpenseApplyEditVo;
import com.huake.erp.fms.vo.req.FmsExpenseApplySearchVo;
import com.huake.erp.fms.vo.req.FmsExpenseApplyVo;
import com.huake.erp.fms.vo.resp.FmsAccountInfoRespVo;
import com.huake.erp.fms.vo.resp.FmsExpenseApplyDetailVo;
import com.huake.erp.fms.vo.resp.SourceBillVo;
import com.huake.erp.fms.vo.resp.cancel.FmsExpenseApplyCheckCancelVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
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
 * 费用报销申请单(FmsExpenseApply)表控制层
 *
 * @author sunxk
 * @since 2023-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.FMS + "expense/apply")
@Api(tags = "费用报销申请单")
public class FmsExpenseApplyController {

    @Resource
    private FmsExpenseApplyService expenseApplyService;

    /**
     * 查询申请人近期的账户信息
     *
     * @param userId 用户id
     * @return 账户信息
     */
    @GetMapping("recent/{userId}")
    @ApiOperation(value = "查询申请人近期的账户信息")
    public BaseResult<List<FmsAccountInfoRespVo>> queryRecentByUserId(@PathVariable("userId") Long userId) {
        return expenseApplyService.queryRecentByUserId(userId);
    }
    /**
     * 分页查询费用报销单
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询费用报销单")
    public BaseResult<Page<FmsExpenseApply>> getPage(@RequestBody FmsExpenseApplySearchVo searchVo) {
        searchVo.setBillType(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue());
        return expenseApplyService.getPage(searchVo);
    }

    /**
     * 查询费用报销申请单详情
     *
     * @param applyId 费用报销申请单id
     * @return 单条数据
     */
    @GetMapping("detail/{applyId}")
    @ApiOperation(value = "查询费用报销申请单详情")
    public BaseResult<FmsExpenseApplyDetailVo> queryDetailById(@PathVariable("applyId") Long applyId) {
        return expenseApplyService.queryDetailById(applyId);
    }

    /**
     * 新增费用报销申请单
     *
     * @param expenseApplyVo 费用报销申请单
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增费用报销申请单")
    @SysLog(value = "新增费用报销申请单", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@Validated @RequestBody FmsExpenseApplyVo expenseApplyVo) {
        return expenseApplyService.saveExpenseApply(expenseApplyVo);
    }

    /**
     * 编辑费用报销申请单
     *
     * @param applyId            费用报销申请单id
     * @param expenseApplyEditVo 费用报销申请单修改入参
     * @return 编辑结果
     */
    @PostMapping(value = "edit/{applyId}")
    @ApiOperation(value = "编辑费用报销申请单")
    @SysLog(value = "编辑费用报销申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("applyId") Long applyId, @Validated @RequestBody FmsExpenseApplyEditVo expenseApplyEditVo) {
        return expenseApplyService.editExpenseApply(false, applyId, expenseApplyEditVo);
    }


    /**
     * 提交费用报销申请单
     *
     * @param applyId            费用报销申请单id
     * @param expenseApplyEditVo 费用报销申请单提交入参
     * @return 提交结果
     */
    @PostMapping(value = "submit/{applyId}")
    @ApiOperation(value = "提交费用报销申请单")
    @SysLog(value = "提交费用报销申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("applyId") Long applyId, @Validated @RequestBody FmsExpenseApplyEditVo expenseApplyEditVo) {
        return expenseApplyService.submit(applyId, expenseApplyEditVo);
    }


    /**
     * 费用报销申请单取消提交(只能单个取消)
     *
     * @param applyId 快递运输单id
     * @return 取消提交结果
     */
    @ApiOperation("费用报销申请单取消提交")
    @PostMapping("/cancel/{applyId}")
    @SysLog(value = "费用报销申请单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("applyId") Long applyId) {
        return expenseApplyService.cancelSubmit(applyId);
    }

    /**
     * 删除数据
     *
     * @param applyId 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/{applyId}")
    @ApiOperation(value = "删除费用报销申请单")
    @SysLog(value = "删除费用报销申请单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@PathVariable("applyId") Long applyId) {
        return expenseApplyService.delete(applyId);
    }

    /**
     * 获取已完成下拉源单数据
     *
     * @param sourceBillType 主键
     * @return Object
     */
    @GetMapping(value = "getSourceBill/{sourceBillType}")
    @ApiOperation(value = "获取已完成下拉源单数据")
    public BaseResult<List<SourceBillVo>> getSourceBill(@PathVariable("sourceBillType") Integer sourceBillType) {
        return expenseApplyService.getSourceBill(sourceBillType);
    }

    @ApiOperation("提交时检查是否有作废/关闭的关联订单")
    @PostMapping("/checkCancelRelationBill/{billId}")
    public BaseResult<FmsExpenseApplyCheckCancelVo> checkCancelRelationBill(@PathVariable("billId") Long billId, @RequestBody List<FmsExpenseApplyItem> items) {
        return expenseApplyService.checkCancelRelationBill(billId, items);
    }

    @ApiOperation("处理历史报销明细数据")
    @PostMapping("/handleHistoryExpenseApplyItem")
    public BaseResult<Object> handleHistoryExpenseApplyItem() {
        return expenseApplyService.handleHistoryExpenseApplyItem();
    }

    @ApiOperation("处理历史单据文件关联到明细")
    @PostMapping("/handleHistoryFile")
    public BaseResult<Object> handleHistoryFile() {
        return expenseApplyService.handleHistoryFile();
    }
}
