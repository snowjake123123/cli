package com.huake.erp.report.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.fms.vo.resp.AmountStatisticsRespVo;
import com.huake.erp.fms.vo.resp.ReceivedAmountRankRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.report.service.FmsReportStatisticService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 客户报表统计
 *
 * @author xiaokang
 * @since 2023-08-23
 */
@RestController
@Api(tags = "财务报表统计")
@RequestMapping(ApiUrlConstant.REPORT + ApiUrlConstant.FMS)
public class FmsReportStatisticController {

    @Resource
    private FmsReportStatisticService reportStatisticService;

    @ApiOperation("收款认领统计-到账业绩排行榜【团队】")
    @PostMapping("collectionClaim/receivedAmountRankTeam")
    public BaseResult<List<ReceivedAmountRankRespVo>> receivedAmountRankTeam(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.receivedAmountRankTeam(request);
    }

    @ApiOperation("收款认领统计-到账业绩排行榜【员工】")
    @PostMapping("collectionClaim/receivedAmountRankEmployee")
    public BaseResult<List<ReceivedAmountRankRespVo>> receivedAmountRankEmployee(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.receivedAmountRankEmployee(request);
    }


    @ApiOperation("收款认领统计-金额统计【三】")
    @PostMapping("collectionClaim/amountStatisticsThree")
    public BaseResult<AmountStatisticsRespVo> amountStatisticsThree(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.amountStatisticsThree(request);
    }

    @ApiOperation("收款认领统计-金额统计【二】")
    @PostMapping("collectionClaim/amountStatisticsTwo")
    public BaseResult<AmountStatisticsRespVo> amountStatisticsTwo(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.amountStatisticsTwo(request);
    }

    @ApiOperation("收款认领统计-金额统计【一】")
    @PostMapping("collectionClaim/amountStatisticsOne")
    public BaseResult<AmountStatisticsRespVo> amountStatisticsOne(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.amountStatisticsOne(request);
    }

    @ApiOperation("收款认领统计-漏斗【认领人】")
    @PostMapping("collectionClaim/funnelClaimantIdName")
    public BaseResult<List<SysUserListVo>> funnelClaimantIdName(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.funnelClaimantIdName(request);
    }

    @ApiOperation("收款认领统计-漏斗【所属部门】")
    @PostMapping("collectionClaim/funnelDept")
    public BaseResult<List<DeptIdName>> funnelDept(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.funnelDept(request);
    }

    @ApiOperation("收款认领统计-漏斗【国家】")
    @PostMapping("collectionClaim/funnelCountryName")
    public BaseResult<List<String>> funnelCountryName(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.funnelCountryName(request);
    }

    @ApiOperation("收款认领统计-漏斗【客户名称】")
    @PostMapping("collectionClaim/funnelSaleOrderCustomerName")
    public BaseResult<List<String>> funnelSaleOrderCustomerName(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.funnelSaleOrderCustomerName(request);
    }

    /**
     * 收款认领统计
     *
     * @param request 查询条件
     * @return #{@link FmsCollectionPageRespVo}
     */
    @ApiOperation("收款认领统计")
    @PostMapping("collectionClaim")
    public BaseResult<Page<StatTimeOrderCollection>> collectionClaim(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.collectionClaim(request);
    }

    /**
     * 收款认领统计-制单人列表
     *
     * @param request 查询条件
     * @return #{@link FmsCollectionPageRespVo}
     */
    @ApiOperation("收款认领统计-制单人列表")
    @PostMapping("collectionClaim/createUser")
    public BaseResult<List<SysUserListVo>> createUser(@RequestBody FmsCollectionClaimReqVo request) {
        return reportStatisticService.createUser(request);
    }


}
