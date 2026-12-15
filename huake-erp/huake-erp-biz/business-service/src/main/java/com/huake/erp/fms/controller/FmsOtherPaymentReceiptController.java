package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsOtherPaymentReceipt;
import com.huake.erp.fms.service.FmsOtherPaymentReceiptService;
import com.huake.erp.fms.vo.req.FmsOtherPaymentReceiptSelVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * @author heyangyang
 * @since 2023-07-19
 */

@Api(tags = "其他收款单-其他付款单")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "other/payment/receipt")
public class FmsOtherPaymentReceiptController {

    @Resource
    private FmsOtherPaymentReceiptService fmsOtherPaymentReceiptService;

    /**
     * 其他收款单/其他付款单-分页
     *
     * @param selVo 请求数据
     * @return 开票申请数据
     */
    @PostMapping("/page")
    @ApiOperation(value = "其他收款单/其他付款单-分页")
    public BaseResult<Page<FmsOtherPaymentReceipt>> page(@RequestBody FmsOtherPaymentReceiptSelVo selVo) {
        return fmsOtherPaymentReceiptService.page(selVo);
    }

    /**
     * 其他收款单/其他付款单-新增
     *
     * @param receipt 参数
     * @return 是否新增成功
     */
    @PostMapping("/insert")
    @ApiOperation(value = "其他收款单/其他付款单-新增")
    public BaseResult<Object> insert(@RequestBody FmsOtherPaymentReceipt receipt) {
        return fmsOtherPaymentReceiptService.insert(receipt);
    }

    /**
     * 其他收款单/其他付款单-获取详情
     *
     * @param id 其他收款单/其他付款单id
     * @return 其他收款单/其他付款单详情
     */
    @ApiOperation("其他收款单/其他付款单-获取详情")
    @PostMapping("/detail/{id}")
    public BaseResult<FmsOtherPaymentReceipt> detail(@PathVariable("id") Long id) {
        return fmsOtherPaymentReceiptService.detail(id);
    }

    /**
     * 其他收款单/其他付款单-编辑
     *
     * @param receipt 编辑参数
     * @return 是否编辑成功
     */
    @ApiOperation("其他收款单/其他付款单-编辑")
    @PostMapping("/edit")
    @SysLog(value = "其他收款单/其他付款单-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody FmsOtherPaymentReceipt receipt) {
        return fmsOtherPaymentReceiptService.edit(receipt);
    }

    /**
     * 其他收款单/其他付款单-批量删除
     *
     * @param ids 其他收款单/其他付款单id集合
     * @return 是否成功
     */
    @ApiOperation("其他收款单/其他付款单-批量删除")
    @PostMapping("/delete")
    @SysLog(value = "其他收款单/其他付款单-批量删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return fmsOtherPaymentReceiptService.delete(ids);
    }

    /**
     * 其他收款单/其他付款单-提交
     *
     * @param receipt 入参
     * @return 返回的信息
     */
    @ApiOperation("其他收款单/其他付款单-提交")
    @PostMapping("/submit")
    @SysLog(value = "其他收款单/其他付款单-提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody FmsOtherPaymentReceipt receipt) {
        return fmsOtherPaymentReceiptService.submit(receipt);
    }

    /**
     * 取消提交其他付款单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交其他付款单")
    @PostMapping("/countermandSubmit/{id}")
    @SysLog(value = "取消提交其他付款单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@PathVariable("id") Long id) {
        return fmsOtherPaymentReceiptService.countermandSubmit(id);
    }

    /**
     * 其他付款单-红冲
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("其他付款单-红冲")
    @PostMapping("/write/off/{id}")
    @SysLog(value = "其他付款单-红冲", logType = LogEnumType.UPDATE)
    public BaseResult<Object> writeOff(@PathVariable("id") Long id) {
        return fmsOtherPaymentReceiptService.writeOff(id);
    }

    /**
     * 其他付款单-红冲校验
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("其他付款单-红冲校验")
    @PostMapping("/write/off/check/{id}")
    @SysLog(value = "其他付款单-红冲校验", logType = LogEnumType.QUERY)
    public BaseResult<Object> checkWriteOff(@PathVariable("id") Long id) {
        fmsOtherPaymentReceiptService.checkWriteOff(id);
        return BaseResult.ofSuccess();
    }
}
