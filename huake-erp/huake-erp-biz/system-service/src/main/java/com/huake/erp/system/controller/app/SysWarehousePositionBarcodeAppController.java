package com.huake.erp.system.controller.app;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.WarehousePositionBarcodeScanReqVo;
import com.huake.erp.model.system.vo.resp.WarehousePositionBarcodeScanRespVo;
import com.huake.erp.system.service.SysWarehousePositionBarcodeService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * app端仓库/仓位位置条码（移动端采购入库扫码）。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM_APP + "warehouse/position-barcode")
@Api(tags = "app端仓库-仓位位置条码")
public class SysWarehousePositionBarcodeAppController {

    @Resource
    private SysWarehousePositionBarcodeService sysWarehousePositionBarcodeService;

    /**
     * 扫仓位条码查询仓位：返回所属仓库、区域、货架与仓位信息。
     *
     * @param req 扫码请求（条码内容 + 当前入库单仓库 ID）
     * @return 仓位层级信息
     */
    @PostMapping("scan")
    @ApiOperation(value = "扫仓位条码查询仓位")
    public BaseResult<WarehousePositionBarcodeScanRespVo> scan(@Validated @RequestBody WarehousePositionBarcodeScanReqVo req) {
        return sysWarehousePositionBarcodeService.scanPosition(req);
    }
}
