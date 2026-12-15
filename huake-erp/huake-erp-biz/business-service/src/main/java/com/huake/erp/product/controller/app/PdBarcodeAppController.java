package com.huake.erp.product.controller.app;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdBarcodeService;
import com.huake.erp.product.vo.req.PdBarcodeScanReqVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * app端产品条码（移动端采购入库扫码校验）。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@RestController
@RequestMapping(ApiUrlConstant.PRODUCT_APP + "barcodes")
@Api(tags = "app端产品条码")
public class PdBarcodeAppController {

    @Resource
    private PdBarcodeService pdBarcodeService;

    /**
     * 扫产品条码校验：条码存在、启用且属于当前操作的 SKU 时返回成功，否则报错。
     *
     * @param req 扫码请求（条码内容 + 当前操作的产品 SKU ID）
     * @return 校验结果，通过时无数据回显
     */
    @PostMapping("scan")
    @ApiOperation(value = "扫产品条码校验")
    public BaseResult<Void> scan(@Validated @RequestBody PdBarcodeScanReqVo req) {
        return pdBarcodeService.scanProduct(req);
    }
}
