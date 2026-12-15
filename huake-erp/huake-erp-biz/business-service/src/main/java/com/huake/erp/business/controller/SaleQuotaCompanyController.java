package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.service.SaleQuotaCompanyService;
import com.huake.erp.business.service.SaleQuotaDeptQueryService;
import com.huake.erp.business.vo.req.SaleQuotaCompanyUpsertVo;
import com.huake.erp.business.vo.resp.SaleQuotaVersionVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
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
import java.util.List;

@Api(tags = "公司目标接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "/quota/company")
public class SaleQuotaCompanyController {
    @Resource
    private SaleQuotaDeptQueryService saleQuotaDeptQueryService;
    @Resource
    private SaleQuotaCompanyService saleQuotaCompanyService;

    @GetMapping("/companyId")
    @ApiOperation(value = "公司目标页面-公司最新版本id")
    @SysLog(logType = LogEnumType.QUERY, value = "公司目标页面-公司最新版本id")
    public BaseResult<Long> queryVersionId(@RequestParam(value = "year") Integer year) {
        return BaseResult.ofSuccess(saleQuotaCompanyService.queryVersionId(year));
    }

    @PostMapping("/version/{year}")
    @ApiOperation(value = "公司目标页面-公司版本列表")
    @SysLog(logType = LogEnumType.QUERY, value = "公司目标页面-公司版本列表")
    public BaseResult<Page<SaleQuotaVersionVo>> queryList(@PathVariable(value = "year") Integer year,
                                                          @RequestBody PageVO pageVO) {
        return saleQuotaCompanyService.queryVersion(year, pageVO);
    }

    @GetMapping("/year")
    @ApiOperation(value = "公司目标页面-年份列表")
    @SysLog(logType = LogEnumType.QUERY, value = "公司目标页面-年份列表")
    public BaseResult<List<Integer>> year() {
        return saleQuotaCompanyService.year();
    }

    @GetMapping("/dept/list")
    @ApiOperation(value = "公司目标页面-部门目标拆解列表")
    @SysLog(logType = LogEnumType.QUERY, value = "公司目标页面-部门目标拆解列表")
    public BaseResult<List<SaleQuotaDept>> queryDeptList(@RequestParam(value = "year") Integer year,
                                                         @RequestParam(value = "companyId", required = false) Long companyId,
                                                         @RequestParam(value = "isEdit", required = false) Boolean isEdit) {
        return saleQuotaDeptQueryService.queryList(year, companyId, isEdit);
    }

    @GetMapping("/{year}")
    @ApiOperation(value = "公司目标页面-公司目标数据")
    @SysLog(logType = LogEnumType.QUERY, value = "公司目标页面-公司目标数据")
    public BaseResult<SaleQuotaCompany> queryCompany(@PathVariable(value = "year") Integer year,
                                                     @RequestParam(value = "companyId", required = false) Long companyId,
                                                     @RequestParam(value = "isEdit", required = false) Boolean isEdit) {
        return saleQuotaCompanyService.queryCompany(year, companyId, isEdit);
    }

    @PostMapping("/save")
    @ApiOperation(value = "公司目标页面-保存")
    @SysLog(logType = LogEnumType.UPSERT, value = "公司目标页面-保存")
    public BaseResult<Object> save(@Validated @RequestBody SaleQuotaCompanyUpsertVo upsertVo) {
        return saleQuotaCompanyService.save(upsertVo);
    }
}
