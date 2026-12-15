package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsPaymentApplyBillExt;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsPaymentApplyBillReqVo;
import com.huake.erp.fms.vo.req.FmsPaymentApplyBillVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsPaymentApplyBillPageVo;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.InsertGroup;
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
import java.math.BigDecimal;
import java.util.List;

/**
 * 付款申请单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-25
 */
@Api(tags = "付款申请单接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "payment_apply")
public class FmsPaymentApplyBillController {

    @Resource
    private FmsPaymentApplyBillService applyBillService;

    /**
     * 生成付款申请单
     *
     * @param applyBillExt 付款申请单参数
     * @return 是否成功
     */
    @ApiOperation("采购订单生成付款申请单 保存接口")
    @PostMapping("/generate")
    @SysLog(value = "生成付款申请单", logType = LogEnumType.INSERT)
    public BaseResult<Object> generate(@RequestBody FmsPaymentApplyBillExt applyBillExt) {
        return applyBillService.purchaseGenerate(applyBillExt);
    }

    @ApiOperation("获取关联订单申请金额")
    @GetMapping("/relateApplyAmount/{id}/{relateId}")
    public BaseResult<String> relateApplyAmount(@PathVariable("id") Long id, @PathVariable("relateId") Long relateId) {
        return applyBillService.relateApplyAmount(id, relateId);
    }

    /**
     * 临时-新增采购费校验申请金额
     * 仅适配新增的且费用信息是采购费的付款申请单
     *
     * @param id         付款申请单ID 新增传0 修改传付款申请单ID
     * @param purchaseId 采购订单ID
     * @return
     */
    @ApiOperation("临时-新增采购费校验申请金额")
    @GetMapping("/temp/check/applyAmount/{id}/{purchaseId}")
    public BaseResult<Long> tempCheckApplyAmount(@PathVariable("id") Long id,
                                                 @PathVariable("purchaseId") Long purchaseId,
                                                 @RequestParam("applyAmount") BigDecimal applyAmount) {
        return applyBillService.tempCheckApplyAmount(id, purchaseId, applyAmount);
    }

    /**
     * 新增付款申请单
     *
     * @param applyBillVo 付款申请单参数
     * @return 是否成功
     */
    @ApiOperation("新增付款申请单")
    @PostMapping("/insert")
    @SysLog(value = "新增付款申请单", logType = LogEnumType.INSERT)
    public BaseResult<Long> insert(@Validated({InsertGroup.class}) @RequestBody FmsPaymentApplyBillVo applyBillVo) {
        applyBillService.insert(applyBillVo, Boolean.FALSE);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除付款申请单(允许批量)
     *
     * @param ids 付款申请单ids
     * @return 是否成功
     */
    @ApiOperation("删除付款申请单(允许批量)")
    @PostMapping("/delete")
    @SysLog(value = "删除付款申请单(允许批量)", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> ids) {
        return applyBillService.delete(ids);
    }

    /**
     * 修改付款申请单
     *
     * @param id          付款申请单id
     * @param applyBillVo 付款申请单修改参数
     * @return 是否成功
     */
    @ApiOperation("修改付款申请单")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改付款申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Long> update(@PathVariable("id") Long id,
                                   @RequestBody FmsPaymentApplyBillVo applyBillVo) {
        applyBillService.edit(id, applyBillVo, Boolean.FALSE);
        return BaseResult.ofSuccess();
    }

    /**
     * 付款申请单列表
     *
     * @param reqVo 查询参数实体类
     * @return 付款申请单列表
     */
    @ApiOperation("付款申请单列表")
    @PostMapping("/list")
    public BaseResult<Page<FmsPaymentApplyBillPageVo>> findList(@RequestBody FmsPaymentApplyBillReqVo reqVo) {
        return applyBillService.listPaymentApplyBill(reqVo);
    }

    /**
     * 根据id查询详情
     *
     * @param id 付款申请单id
     * @return 付款申请单详情
     */
    @ApiOperation("根据id查询详情")
    @PostMapping("/get/{id}")
    public BaseResult<FmsPaymentApplyBillDetailVo> findById(@PathVariable("id") Long id) {
        return applyBillService.getPaymentApplyBill(id);
    }

    /**
     * 提交
     *
     * @param id          付款申请单id
     * @param applyBillVo 提交时付款申请单信息
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id,
                                     @Validated @RequestBody FmsPaymentApplyBillVo applyBillVo) {
        return applyBillService.submit(id, applyBillVo);
    }

    /**
     * 取消提交
     *
     * @param id 付款申请单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("id") Long id) {
        return applyBillService.cancelSubmit(id);
    }

    /**
     * 选单
     *
     * @param reqVo 查询参数
     * @return 选单列表
     */
    @ApiOperation("选单")
    @PostMapping("/choice_bill")
    public BaseResult<Page<FmsApplyBillSelectBillPageVO>> choiceBill(@RequestBody FmsApplyBillSelectBillReqVO reqVo) {
        return applyBillService.choiceBill(reqVo);
    }

    @ApiOperation("提交时检查是否有作废/关闭的关联订单")
    @PostMapping("/checkCancelRelationBill/{id}")
    public BaseResult<FmsBillCheckCancelVo> checkCancelRelationBill(@PathVariable("id") Long id,
                                                                    @RequestBody(required = false) FmsPaymentApplyBillVo applyBillVo) {
        return applyBillService.checkCancelRelationBill(id, applyBillVo);
    }

    @ApiOperation("漏斗-申请人")
    @PostMapping("/funnel/applicant")
    public BaseResult<List<String>> funnelApplicant() {
        return applyBillService.funnelApplicant();
    }

    @ApiOperation("处理历史付款申请单关联订单本位币金额数据")
    @PostMapping("/handleHistoryRelationOrder")
    public BaseResult<Object> handleHistoryRelationOrder() {
        return applyBillService.handleHistoryRelationOrder();
    }

}
