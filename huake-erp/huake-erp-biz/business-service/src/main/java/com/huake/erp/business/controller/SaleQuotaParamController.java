package com.huake.erp.business.controller;

import com.huake.erp.business.service.SaleQuotaParamService;
import com.huake.erp.business.vo.req.SaleQuotaParamEditVo;
import com.huake.erp.business.vo.req.SaleQuotaParamReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaParamPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaParamVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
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
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@Api(tags = "目标参数接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "/quota/param")
public class SaleQuotaParamController {

    @Resource
    private SaleQuotaParamService saleQuotaParamService;

    @ApiOperation("保存目标参数")
    @PostMapping("/save")
    @SysLog(logType = LogEnumType.UPSERT, expression = "保存目标参数")
    public BaseResult<Object> saveOrUpdateAndCal(@RequestBody SaleQuotaParamEditVo saleQuotaParamEditVo) {
        return saleQuotaParamService.saveOrUpdateAndCal(saleQuotaParamEditVo);
    }

    @ApiOperation("不分页查询所有的目标参数")
    @GetMapping("/list/{year}")
    public BaseResult<List<SaleQuotaParamPageRespVo>> getList(@PathVariable Integer year) {
        return BaseResult.ofSuccess(saleQuotaParamService.getList(year));
    }

    @ApiOperation("查询目标参数是否已经设定")
    @GetMapping("/check/{year}")
    public BaseResult<Boolean> check(@PathVariable Integer year) {
        return BaseResult.ofSuccess(saleQuotaParamService.check(year));
    }

    @ApiOperation("通过用户id查询用户信息及司龄")
    @PostMapping("/getUserSeniority")
    public BaseResult<List<SaleQuotaParamVo>> getUserSeniority(@RequestBody @Validated SaleQuotaParamReqVo reqVo) {
        return BaseResult.ofSuccess(saleQuotaParamService.getUserSeniority(reqVo));
    }
}
