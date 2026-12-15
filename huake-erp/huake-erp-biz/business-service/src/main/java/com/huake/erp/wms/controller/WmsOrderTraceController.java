package com.huake.erp.wms.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.vo.req.WmsOrderTraceReq;
import com.huake.erp.wms.vo.resp.WmsOrderTraceResp;
import com.huake.erp.wms.vo.resp.WmsOrderTraceTable;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-11-01
 */
@RestController
@Api(tags = "订单溯源")
@RequestMapping(ApiUrlConstant.WMS + "order_trace")
public class WmsOrderTraceController {

    @Resource
    private WmsOrderTraceService wmsOrderTraceService;

    /**
     * 查询关联订单-表格数据
     *
     * @return 表格数据
     */
    @PostMapping("table")
    @ApiOperation(value = "查询关联订单-表格数据")
    public BaseResult<List<WmsOrderTraceTable>> getTable(WmsOrderTraceReq req) {
        return BaseResult.ofSuccess(wmsOrderTraceService.getTable(req));
    }

    /**
     * 查询关联订单-全景图
     *
     * @return 全景图
     */
    @PostMapping("panorama")
    @ApiOperation(value = "查询关联订单-全景图")
    public BaseResult<WmsOrderTraceResp> getPanorama(WmsOrderTraceReq req) {
        return BaseResult.ofSuccess(wmsOrderTraceService.getPanorama(req));
    }
}
