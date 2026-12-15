package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.service.FmsOtherReceiptService;
import com.huake.erp.fms.vo.req.FmsOtherReceiptChoiceBillPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptFunnelPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptPageVo;
import com.huake.erp.fms.vo.req.FmsOtherReceiptUpsertVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptChoiceBillRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptDetailRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptParticularsRespVo;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptSubmitRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 其他收付款单 服务类
 *
 * @author jiangzc
 * @since 2025-12-26
 */

@Api(tags = "其他收款单")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "other/receipt")
public class FmsOtherReceiptController {

    @Resource
    private FmsOtherReceiptService fmsOtherReceiptService;

    /**
     * 其他收款单-分页
     *
     * @param selVo 请求数据
     * @return 开票申请数据
     */
    @PostMapping("/page")
    @ApiOperation(value = "分页")
    public BaseResult<Page<FmsOtherPaymentReceipt>> page(@RequestBody FmsOtherReceiptPageVo selVo) {
        return fmsOtherReceiptService.page(selVo);
    }

    @PostMapping("/choice_bill")
    @ApiOperation(value = "选单")
    public BaseResult<Page<FmsOtherReceiptChoiceBillRespVo>> choiceBill(@RequestBody FmsOtherReceiptChoiceBillPageVo selVo) {
        return fmsOtherReceiptService.choiceBill(selVo);
    }


    @PostMapping("/funnel/creators")
    @ApiOperation("制单人漏斗（实时）")
    public BaseResult<Page<DownListVo>> getCreatorFunnel(@RequestBody FmsOtherReceiptFunnelPageVo funnelPageVo) {
        return fmsOtherReceiptService.getCreatorFunnel(funnelPageVo);
    }

    @PostMapping("/funnel/receiptors")
    @ApiOperation("收款人漏斗（实时）")
    public BaseResult<Page<DownListVo>> getReceiptorFunnel(@RequestBody FmsOtherReceiptFunnelPageVo funnelPageVo) {
        return fmsOtherReceiptService.getReceiptorFunnel(funnelPageVo);
    }

    @PostMapping("/funnel/receipt-dept")
    @ApiOperation("收款部门漏斗（实时）")
    public BaseResult<Page<DownListVo>> getReceiptDeptFunnel(@RequestBody FmsOtherReceiptFunnelPageVo funnelPageVo) {
        return fmsOtherReceiptService.getReceiptDeptFunnel(funnelPageVo);
    }

    @PostMapping("/funnel/currency")
    @ApiOperation("币别漏斗（实时）")
    public BaseResult<Page<DownListVo>> getCurrencyFunnel(@RequestBody FmsOtherReceiptFunnelPageVo funnelPageVo) {
        return fmsOtherReceiptService.getCurrencyFunnel(funnelPageVo);
    }

    @PostMapping("/funnel/settlement-method")
    @ApiOperation("结算方式漏斗（实时）")
    public BaseResult<Page<DownListVo>> getSettlementMethodFunnel(@RequestBody FmsOtherReceiptFunnelPageVo funnelPageVo) {
        return fmsOtherReceiptService.getSettlementMethodFunnel(funnelPageVo);
    }

    @PostMapping("/particulars/{id}")
    @ApiOperation(value = "列表-收款明细")
    public BaseResult<List<FmsOtherReceiptParticularsRespVo>> particulars(@PathVariable("id") Long id) {
        return fmsOtherReceiptService.particulars(id);
    }

    @ApiOperation("详情")
    @PostMapping("/detail/{id}")
    public BaseResult<FmsOtherReceiptDetailRespVo> detail(@PathVariable("id") Long id) {
        return fmsOtherReceiptService.detail(id);
    }

    @PostMapping("/insert")
    @ApiOperation(value = "新增")
    public BaseResult<Object> insert(@RequestBody FmsOtherReceiptUpsertVo upsertVo) {
        return fmsOtherReceiptService.insert(upsertVo);
    }

    @ApiOperation("编辑")
    @PostMapping("/edit")
    @SysLog(value = "编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody FmsOtherReceiptUpsertVo receipt) {
        return fmsOtherReceiptService.edit(receipt);
    }

    @ApiOperation("批量删除")
    @PostMapping("/delete")
    @SysLog(value = "批量删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return fmsOtherReceiptService.delete(ids);
    }

    @ApiOperation("提交")
    @PostMapping("/submit/check")
    public BaseResult<FmsOtherReceiptSubmitRespVo> submitCheck(@RequestBody FmsOtherReceiptUpsertVo receipt) {
        return fmsOtherReceiptService.submitCheck(receipt);
    }

    @ApiOperation("提交")
    @PostMapping("/submit")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody FmsOtherReceiptUpsertVo receipt) {
        return fmsOtherReceiptService.submit(receipt);
    }

    @ApiOperation("取消提交")
    @PostMapping("/countermandSubmit/{id}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@PathVariable("id") Long id) {
        return fmsOtherReceiptService.countermandSubmit(id);
    }

}
