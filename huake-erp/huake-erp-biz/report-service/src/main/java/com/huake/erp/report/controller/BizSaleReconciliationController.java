package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleReconciliationReqVo;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationPageVo;
import com.huake.erp.business.vo.resp.report.BizSaleReconciliationStatisticVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.service.BizSaleReconciliationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.List;


/**
 * 销售业务对账
 *
 * @author xiaokang
 * @since 2025-03-13
 */
@RestController
@Api(tags = "业务对账")
@RequestMapping(ApiUrlConstant.REPORT + "sale/reconciliation")
public class BizSaleReconciliationController {

    @Resource
    private BizSaleReconciliationService saleReconciliationService;


    /**
     * 分页列表
     *
     * @param request 请求参数
     * @return 查询结果
     */
    @ApiOperation("分页列表")
    @PostMapping("page")
    public BaseResult<Page<BizSaleReconciliationPageVo>> getPage(@RequestBody BizSaleReconciliationReqVo request) {
        return saleReconciliationService.getPage(request);
    }

    /**
     * 汇总金额
     *
     * @param reportVo 请求参数
     * @return 查询结果
     */
    @ApiOperation("汇总")
    @PostMapping("statistic")
    public BaseResult<BizSaleReconciliationStatisticVo> getStatistic(@Validated @RequestBody BizSaleReconciliationReqVo reportVo) {
        return BaseResult.ofSuccess(saleReconciliationService.getStatistic(reportVo));
    }

    /**
     * 刷新数据
     *
     * @return 查询结果
     */
    @ApiOperation("刷新数据")
    @GetMapping("refresh")
    public BaseResult<Boolean> refresh() {
        return BaseResult.ofSuccess(saleReconciliationService.refresh());
    }


    /**
     * 销售制单人列表
     *
     * @return 查询结果
     */
    @ApiOperation("销售制单人列表")
    @PostMapping("creators")
    public BaseResult<List<DownListVo>> getCreators() {
        return saleReconciliationService.getCreators();
    }


    /**
     * 销售部门列表
     *
     * @return 查询结果
     */
    @ApiOperation("销售部门列表")
    @PostMapping("depts")
    public BaseResult<List<DownListVo>> getDeptList() {
        return saleReconciliationService.getDeptList();
    }

    /**
     * 收款认领人列表
     *
     * @return 查询结果
     */
    @ApiOperation("收款认领人列表")
    @PostMapping("claimant")
    public BaseResult<List<DownListVo>> getClaimantUsers() {
        return saleReconciliationService.getClaimantUsers();
    }

    /**
     * 业务对账导出
     *
     * @param reqVo 请求参数
     * @return 库存对账
     */
    @PostMapping("export")
    @ApiOperation(value = "业务对账导出")
    public BaseResult<Object> export(@RequestBody BizSaleReconciliationReqVo reqVo, HttpServletResponse response) {
        return saleReconciliationService.export(reqVo, response);
    }

}
