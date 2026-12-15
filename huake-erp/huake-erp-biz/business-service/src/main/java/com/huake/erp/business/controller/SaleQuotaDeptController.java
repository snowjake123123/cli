package com.huake.erp.business.controller;

import com.huake.erp.business.service.SaleQuotaDeptService;
import com.huake.erp.business.vo.req.SaleQuotaDeptReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaDeptDetailVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@Api(tags = "部门目标接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "/quota/dept")
public class SaleQuotaDeptController {

    @Resource
    private SaleQuotaDeptService saleQuotaDeptService;

    @ApiOperation("查询部门目标已经设定年份")
    @GetMapping("/getYearly")
    public BaseResult<List<Integer>> getYearly() {
        return BaseResult.ofSuccess(saleQuotaDeptService.getYearly());
    }

    @ApiOperation("查询单个部门目标详情及员工目标")
    @PostMapping("/detail")
    public BaseResult<SaleQuotaDeptDetailVo> getSaleQuotaDept(@RequestBody @Validated SaleQuotaDeptReqVo reqVo) {
        return BaseResult.ofSuccess(saleQuotaDeptService.getSaleQuotaDept(reqVo));
    }

    @ApiOperation("保存部门目标")
    @SysLog(logType = LogEnumType.UPDATE, expression = "保存部门目标")
    @PostMapping("/save")
    public BaseResult<Object> saveSaleQuotaDept(@RequestBody @Validated SaleQuotaDeptDetailVo editVo) {
        return saleQuotaDeptService.saveSaleQuotaDept(editVo);
    }
}
