package com.huake.erp.business.controller;

import com.huake.erp.business.service.SaleQuotaEmpHistoryMigrationService;
import com.huake.erp.business.vo.req.SaleQuotaHistoryRequestVo;
import com.huake.erp.business.vo.resp.SaleQuotaHistoryExecuteRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 销售目标历史修正控制器
 *
 * @author lwk
 * @date 2026-08-18
 */
@Api(tags = "销售目标历史修正接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "sale/quota/migration/history")
public class SaleQuotaEmpMigrationController {

    @Resource
    private SaleQuotaEmpHistoryMigrationService saleQuotaEmpHistoryMigrationService;

    @ApiOperation("销售目标历史修正批量执行")
    @SysLog(logType = LogEnumType.UPDATE, expression = "销售目标历史修正执行")
    @PostMapping("/execute")
    public BaseResult<SaleQuotaHistoryExecuteRespVo> execute(@RequestBody @Validated SaleQuotaHistoryRequestVo vo) {
        return BaseResult.ofSuccess(saleQuotaEmpHistoryMigrationService.execute(vo));
    }
}
