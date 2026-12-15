package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsForeignExchangeToBillService;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillEditReqVo;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillPageReqVo;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillShareReqVo;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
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
 * 外汇到账单控制层
 *
 * @author heyangyang
 * @since 2023-06-01
 */
@RestController
@Api(tags = "外汇到账单控制层")
@RequestMapping(ApiUrlConstant.FMS + "foreign/exchange/bill")
public class FmsForeignExchangeToBillController {

    @Resource
    private FmsForeignExchangeToBillService fmsForeignExchangeToBillService;

    /**
     * 分页获取外汇到账单数据
     *
     * @return 查询结果
     */
    @ApiOperation("外汇到账单-分页数据")
    @PostMapping("/page")
    public BaseResult<Page<FmsForeignExchangeToBillPageRespVo>> page(
            @RequestBody FmsForeignExchangeToBillPageReqVo billPageSelVo) {
        return fmsForeignExchangeToBillService.page(billPageSelVo);
    }

    /**
     * 外汇到账单详情页数据获取
     *
     * @param orderId 订单id
     * @return 外汇到账单详情
     */
    @ApiOperation("外汇到账单-获取详情")
    @GetMapping("/detail/{orderId}")
    public BaseResult<FmsForeignExchangeToBillDetailVo> detail(@PathVariable("orderId") Long orderId) {
        return fmsForeignExchangeToBillService.detail(orderId);
    }

    /**
     * 外汇到账单编辑操作
     *
     * @param reqVo 请求参数
     * @return 是否成功
     */
    @ApiOperation("外汇到账单-编辑")
    @PostMapping("/edit")
    @SysLog(value = "外汇到账单-编辑", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated FmsForeignExchangeToBillEditReqVo reqVo) {
        return fmsForeignExchangeToBillService.edit(reqVo, Boolean.FALSE);
    }

    /**
     * 分摊操作
     *
     * @param shareReqVo 请求参数
     * @return 是否成功
     */
    @ApiOperation("外汇到账单-分摊")
    @PostMapping("/share")
    @SysLog(value = "外汇到账单-分摊", logType = LogEnumType.UPDATE)
    public BaseResult<Object> share(@RequestBody @Validated FmsForeignExchangeToBillShareReqVo shareReqVo) {
        return fmsForeignExchangeToBillService.share(shareReqVo);
    }

    /**
     * 外汇到账单 单个提交
     *
     * @param reqVo 参数
     * @return 是否成功
     */
    @ApiOperation("外汇到账单-单个提交")
    @PostMapping("/submit")
    @SysLog(value = "外汇到账单-单个提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchSubmit(@RequestBody @Validated FmsForeignExchangeToBillEditReqVo reqVo) {
        return fmsForeignExchangeToBillService.submit(reqVo);
    }

    /**
     * 批量提交
     *
     * @param orderIds 订单id集合
     * @return 结果
     */
    @ApiOperation("外汇到账单-批量提交")
    @PostMapping("/batch/submit")
    @SysLog(value = "外汇到账单-批量提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> batchSubmit(@RequestBody List<Long> orderIds) {
        return fmsForeignExchangeToBillService.batchSubmit(orderIds);
    }

    /**
     * 漏斗筛选-认领人
     */
    @ApiOperation("漏斗筛选-认领人")
    @PostMapping("/list/claimant")
    @SysLog(value = "漏斗筛选-认领人", logType = LogEnumType.QUERY)
    public BaseResult<List<DownListVo>> listClaimant() {
        return fmsForeignExchangeToBillService.listClaimant();
    }

    /**
     * 漏斗筛选-收款账户
     */
    @ApiOperation("漏斗筛选-收款账户")
    @PostMapping("/list/account")
    @SysLog(value = "漏斗筛选-收款账户", logType = LogEnumType.QUERY)
    public BaseResult<List<DownListVo>> listAccount(@RequestBody FmsForeignExchangeToBillPageReqVo billPageSelVo) {
        return fmsForeignExchangeToBillService.listAccount(billPageSelVo);
    }

}
