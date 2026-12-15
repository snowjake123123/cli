package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsReconciliationStatisticsService;
import com.huake.erp.fms.vo.req.FmsInvReconciliationStatisticsReqVo;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationBuildStatusReqVo;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationPrepareReqVo;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsListVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsRespVo;
import com.huake.erp.fms.vo.resp.FmsInventoryReconciliationBuildRespVo;
import com.huake.erp.fms.vo.resp.FmsOutboundReconciliationStatisticsPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;

/**
 * 对账
 *
 * @author kimi
 * @since 2024-04-16
 **/
@RestController
@Api(tags = "对账")
@RequestMapping(ApiUrlConstant.FMS + "reconciliation")
public class FmsReconciliationStatisticsController {
    @Resource
    private FmsReconciliationStatisticsService fmsReconciliationStatisticsService;

    /**
     * 准备库存对账结果快照。
     *
     * @param reqVo 日期区间
     * @return 构建状态
     */
    @PostMapping("inv/prepare")
    @ApiOperation(value = "库存对账-准备快照")
    public BaseResult<FmsInventoryReconciliationBuildRespVo> invReconciliationPrepare(
            @RequestBody FmsInventoryReconciliationPrepareReqVo reqVo) {
        return fmsReconciliationStatisticsService.invReconciliationPrepare(reqVo);
    }

    /**
     * 查询库存对账构建状态。
     *
     * @param reqVo 构建 ID
     * @return 构建状态
     */
    @PostMapping("inv/build/status")
    @ApiOperation(value = "库存对账-构建状态")
    public BaseResult<FmsInventoryReconciliationBuildRespVo> invReconciliationBuildStatus(
            @RequestBody FmsInventoryReconciliationBuildStatusReqVo reqVo) {
        return BaseResult.ofSuccess(fmsReconciliationStatisticsService.invReconciliationBuildStatus(reqVo));
    }

    /**
     * 库存对账
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    @PostMapping("inv/top")
    @ApiOperation(value = "库存对账-分页")
    public BaseResult<FmsInvReconciliationStatisticsRespVo> invReconciliationTop(
            @RequestBody FmsInventoryReconciliationReqVo reqVo) {
        return fmsReconciliationStatisticsService.invReconciliationTop(reqVo);
    }

    /**
     * 库存对账
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    @PostMapping("inv")
    @ApiOperation(value = "库存对账-分页")
    public BaseResult<Page<FmsInvReconciliationStatisticsListVo>> invReconciliation(
            @RequestBody FmsInventoryReconciliationReqVo reqVo) {
        return fmsReconciliationStatisticsService.invReconciliation(reqVo);
    }

    /**
     * 库存对账导出
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    @PostMapping("inv/export")
    @ApiOperation(value = "库存对账-导出")
    public BaseResult<Object> invReconciliationExport(
            @RequestBody FmsInventoryReconciliationReqVo reqVo,
            HttpServletResponse response) {
        return fmsReconciliationStatisticsService.invReconciliationExport(reqVo, response);
    }

    /**
     * 库存对账
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    @PostMapping("outbound")
    @ApiOperation(value = "出库对账-分页")
    public BaseResult<Page<FmsOutboundReconciliationStatisticsPageVo>> outboundReconciliation(
            @RequestBody FmsInvReconciliationStatisticsReqVo reqVo) {
        reqVo.setType(1);
        return fmsReconciliationStatisticsService.outboundReconciliation(reqVo);
    }

    /**
     * 库存对账导出
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    @PostMapping("outbound/export")
    @ApiOperation(value = "出库对账-导出")
    public BaseResult<Object> outboundReconciliationExport(
            @RequestBody FmsInvReconciliationStatisticsReqVo reqVo,
            HttpServletResponse response) {
        reqVo.setType(1);
        return fmsReconciliationStatisticsService.outboundReconciliationExport(reqVo, response);
    }
}
