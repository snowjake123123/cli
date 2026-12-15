package com.huake.erp.business.controller.sale;

import com.huake.erp.business.service.sale.BizDomesticOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizExportOrderBaseVersionService;
import com.huake.erp.business.service.sale.BizSaleOrderChangeVersionCheckService;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityDelVerifyReqVo;
import com.huake.erp.business.vo.req.sale.BizSaleOrderQuantityVerifyReqVo;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.Serializable;

import static com.huake.erp.model.base.constants.ApiUrlConstant.BIZ;

/**
 * 销售订单校验控制层
 *
 * @author heyangyang
 * @since 2026-03-24
 */
@Api(tags = "销售变更单(校验接口)")
@RestController
@RequestMapping(BIZ + "sale/order/change/check")
public class BizSaleOrderCheckController implements Serializable {

    @Resource
    private BizExportOrderBaseVersionService bizExportOrderBaseVersionService;
    @Resource
    private BizDomesticOrderBaseVersionService bizDomesticOrderBaseVersionService;
    @Resource
    private BizSaleOrderChangeVersionCheckService bizSaleOrderChangeVersionCheckService;

    @GetMapping("permission/{versionId}")
    @ApiOperation("权限校验检查")
    public BaseResult<Void> checkPermission(@PathVariable("versionId") Long versionId) {
        bizSaleOrderChangeVersionCheckService.checkBizSaleOrderChange(versionId);
        return BaseResult.ofSuccess();
    }

    @PostMapping("/export/product/quantity")
    @ApiOperation("出口订单数量校验操作")
    public BaseResult<Void> checkExportProductQuantity(@RequestBody BizSaleOrderQuantityVerifyReqVo bizSaleOrderQuantityVerifyReqVo) {
        return bizExportOrderBaseVersionService.checkExportProductQuantity(bizSaleOrderQuantityVerifyReqVo);
    }

    @PostMapping("/export/product/del/quantity")
    @ApiOperation("出口订单数量校验操作")
    public BaseResult<Void> checkExportProductDelQuantity(@RequestBody BizSaleOrderQuantityDelVerifyReqVo bizSaleOrderQuantityDelVerifyReqVo) {
        return bizExportOrderBaseVersionService.checkExportProductDelQuantity(bizSaleOrderQuantityDelVerifyReqVo);
    }

    @PostMapping("/domestic/product/quantity")
    @ApiOperation("内销订单数量校验操作")
    public BaseResult<Void> checkDomesticProductQuantity(@RequestBody BizSaleOrderQuantityVerifyReqVo bizSaleOrderQuantityVerifyReqVo) {
        return bizDomesticOrderBaseVersionService.checkDomesticProductQuantity(bizSaleOrderQuantityVerifyReqVo);
    }

    @PostMapping("/domestic/product/del/quantity")
    @ApiOperation("内销订单数量校验操作")
    public BaseResult<Void> checkDomesticProductDelQuantity(@RequestBody BizSaleOrderQuantityDelVerifyReqVo bizSaleOrderQuantityDelVerifyReqVo) {
        return bizDomesticOrderBaseVersionService.checkDomesticProductDelQuantity(bizSaleOrderQuantityDelVerifyReqVo);
    }

}
