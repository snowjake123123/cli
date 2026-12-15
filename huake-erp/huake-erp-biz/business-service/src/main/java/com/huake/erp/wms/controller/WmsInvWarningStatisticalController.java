package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsInvWarningStatisticalService;
import com.huake.erp.wms.vo.req.WmsInvWarningStatisticalReq;
import com.huake.erp.wms.vo.resp.WmsInvWarningProdCountResp;
import com.huake.erp.wms.vo.resp.WmsInvWarningStatisticalDetailsVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 库存预警Controller
 */

@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.WMS + "inv-warning/statistical")
@Api(tags = "库存预警统计")
public class WmsInvWarningStatisticalController {

    @Resource
    private WmsInvWarningStatisticalService invWarningStatisticalService;

    /**
     * 查询库存预警统计指标
     */
    @PostMapping("/top")
    @ApiOperation(value = "查询库存预警统计指标")
    public BaseResult<WmsInvWarningProdCountResp> getWarningStats(@RequestBody WmsInvWarningStatisticalReq req) {
        return BaseResult.ofSuccess(invWarningStatisticalService.getWarningStats(req));
    }

    /**
     * 查询产品预警条形统计图数据
     *
     * @param req
     * @return {@link BaseResult }<{@link List }<{@link WmsInvWarningStatisticalDetailsVo }>>
     */
    @PostMapping("/bar/chart")
    @ApiOperation(value = "查询产品预警统计图数据")
    public BaseResult<List<WmsInvWarningStatisticalDetailsVo>> getWarningChart(@RequestBody WmsInvWarningStatisticalReq req) {
        return BaseResult.ofSuccess(invWarningStatisticalService.getWarningChart(req));
    }

    /**
     * 分页查询库存预警列表
     *
     * @param req
     * @return {@link BaseResult }<{@link Page }<{@link WmsInvWarningStatisticalDetailsVo }>>
     */
    @PostMapping("/list")
    @ApiOperation(value = "分页查询库存预警列表")
    public BaseResult<Page<WmsInvWarningStatisticalDetailsVo>> getWarningList(@RequestBody WmsInvWarningStatisticalReq req) {
        return BaseResult.ofSuccess(invWarningStatisticalService.getWarningList(req));
    }

}
