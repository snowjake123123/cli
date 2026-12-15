package com.huake.erp.business.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.vo.req.BizAfterSalesOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizAfterSalesOrderListReq;
import com.huake.erp.business.vo.req.BizAfterSalesOrderUpsertReqVo;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSelectSkuProductReq;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSkuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderDetailVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListProductRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListResp;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderSaveResp;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 售后服务单(BizAfterSalesOrder)表控制层
 *
 * @author wangkai
 * @since 2023-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "after_sales")
@Api(tags = "售后服务单")
public class BizAfterSalesOrderController {
    /**
     * 服务对象
     */
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;

    @Resource
    private BizSaleOrderService bizSaleOrderService;

    /**
     * 列表-分页查询
     *
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "列表-分页查询")
    public BaseResult<Page<BizAfterSalesOrderListResp>> pageAll(@RequestBody @Valid BizAfterSalesOrderListReq req) {
        return bizAfterSalesOrderService.pageAll(req);
    }

    /**
     * 产品信息-分页查询
     *
     * @return 查询结果
     */
    @PostMapping("products/{billId}")
    @ApiOperation(value = "产品信息-分页查询")
    public BaseResult<Page<BizAfterSalesOrderListProductRespVo>> pageByBill(@PathVariable("billId") Long billId,
                                                                            @RequestBody PageVO pageVO) {
        return bizAfterSalesOrderService.productPageForList(billId, pageVO);
    }

    /**
     * 删除
     *
     * @return 结果
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除")
    @SysLog(value = "删除", logType = LogEnumType.UPDATE)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return bizAfterSalesOrderService.delete(idList);
    }

    /**
     * 选择销售订单-分页查询
     *
     * @return 结果
     */
    @PostMapping("select/sale_orders")
    @ApiOperation(value = "选择销售订单-分页查询")
    public BaseResult<Page<BizSaleOrderPageRespVo>> pageSaleOrders(
            @RequestBody BizSaleOrderPageVo bizSaleOrderPageVo) {
        return bizSaleOrderService.pagePermissionWithCustomerChargeUser(bizSaleOrderPageVo);
    }

    /**
     * 选择产品-分页查询
     *
     * @return 结果
     */
    @PostMapping("select/sale_products/spu")
    @ApiOperation(value = "获取本单产品SPU（分页查询）")
    public BaseResult<Page<BizAfterSaleSpuProductSelectRespVo>> saleProductPageForSelect(
            @Validated @RequestBody BizAfterSalesSelectProductReq req) {
        return bizAfterSalesOrderService.saleProductPageForSelect(req);
    }

    @PostMapping("select/sale_products/sku")
    @ApiOperation(value = "获取本单所选产品的SKU列表")
    public BaseResult<List<BizAfterSaleSkuProductSelectRespVo>> saleProductSkuPageForSelect(
            @Validated @RequestBody BizAfterSalesSelectSkuProductReq req) {
        return bizAfterSalesOrderService.saleProductSkuPageForSelect(req);
    }

    @PostMapping("select/other_products/spu")
    @ApiOperation(value = "获取其他产品（分页查询）")
    public BaseResult<Page<BizAfterSaleSpuProductSelectRespVo>> unUsedProductPageForSelect(
            @Validated @RequestBody BizAfterSalesSelectProductReq req) {
        return bizAfterSalesOrderService.unUsedProductPageForSelect(req);
    }

    @PostMapping("select/other_products/sku")
    @ApiOperation(value = "获取其他产品（分页查询）")
    public BaseResult<List<BizAfterSaleSkuProductSelectRespVo>> unUsedProductSkuPageForSelect(
            @Validated @RequestBody BizAfterSalesSelectSkuProductReq req) {
        return bizAfterSalesOrderService.unUsedProductSkuPageForSelect(req);
    }

    /**
     * 保存
     *
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "保存")
    @SysLog(value = "保存-分页查询", logType = LogEnumType.UPSERT)
    public BaseResult<BizAfterSalesOrderSaveResp> upsert(@RequestBody @Validated BizAfterSalesOrderUpsertReqVo req) {
        return bizAfterSalesOrderService.upsert(req, null);
    }

    /**
     * 发起审核
     *
     * @param approvalReqVo 提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("发起审核")
    @PostMapping("/approve")
    @SysLog(value = "发起审核", logType = LogEnumType.UPDATE)
    public BaseResult<?> approve(@RequestBody BizAfterSalesOrderApprovalReqVo approvalReqVo) {
        return bizAfterSalesOrderService.approve(approvalReqVo);
    }

    /**
     * 撤销审核
     *
     * @param id 内销订单主键id
     * @return 取消结果 true-成功 false-失败
     */
    @ApiOperation("撤销审核")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "撤销审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.cancel(id);
    }

    /**
     * 提交
     *
     * @param approvalReqVo 提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交")
    @PostMapping("/submit")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<BizAfterSalesOrderSaveResp> submit(@RequestBody BizAfterSalesOrderApprovalReqVo approvalReqVo) {
        return bizAfterSalesOrderService.submit(approvalReqVo);
    }

    @PostMapping("detail/{id}")
    @ApiOperation(value = "详情查询")
    public BaseResult<BizAfterSalesOrderDetailVo> getDetail(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.getDetail(id);
    }

    @PostMapping("valid/generate/supplyPlan/{id}")
    @ApiOperation(value = "是否可以生成供货计划单")
    public BaseResult<Object> validateGenerateSupplyPlan(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.validateGenerateSupplyPlan(id);
    }

    @PostMapping("generate/supplyPlan/{id}")
    @ApiOperation(value = "生成供货计划单")
    public BaseResult<Boolean> generateSupplyPlan(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.generateSupplyPlan(id);
    }

    @PostMapping("valid/generate/salesReturn/{id}")
    @ApiOperation(value = "校验生成销售退货单")
    public BaseResult<Boolean> validateGenerateSaleReturn(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.validateGenerateSaleReturn(id);
    }

    @PostMapping("valid/generate/refundApply/{id}")
    @ApiOperation(value = "校验生成退款申请单")
    public BaseResult<Boolean> validateGenerateRefundApply(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.validateGenerateRefundApply(id);
    }

    @PostMapping("generate/refundApply/{id}")
    @ApiOperation(value = "生成退款申请单")
    public BaseResult<Boolean> generateRefundApply(@PathVariable("id") Long id) {
        return bizAfterSalesOrderService.generateRefundApply(id);
    }

}

