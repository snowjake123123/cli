package com.huake.erp.business.controller;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizSalePermissionScopeEnum;
import com.huake.erp.business.service.BizPurchaseGeneralService;
import com.huake.erp.business.service.BizSupplyReturnBatchService;
import com.huake.erp.business.service.BizSupplyReturnProductService;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.business.service.trace.BizPurchaseReturnTraceService;
import com.huake.erp.business.vo.req.BizPurchaseListGeneralReq;
import com.huake.erp.business.vo.req.BizPurchaseSelectProductReq;
import com.huake.erp.business.vo.req.BizSupplyReturnBatchQueryReq;
import com.huake.erp.business.vo.req.BizSupplyReturnListReq;
import com.huake.erp.business.vo.resp.BizPurchaseListGeneralResp;
import com.huake.erp.business.vo.resp.BizPurchaseReturnListResp;
import com.huake.erp.business.vo.resp.BizPurchaseReturnProductListVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnAllocatedBatchVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnBatchVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnListResp;
import com.huake.erp.business.vo.resp.BizSupplyReturnVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseReturnProductVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 采购退货单(BizSupplyReturn)表控制层
 *
 * @author wangkai
 * @since 2023-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "return/purchase")
@Api(tags = "采购退货单")
public class BizPurchaseReturnController {
    /**
     * 服务对象
     */
    @Resource
    private BizSupplyReturnService bizSupplyReturnService;

    @Resource
    private BizPurchaseGeneralService bizPurchaseGeneralService;

    @Resource
    private BizSupplyReturnProductService bizSupplyReturnProductService;

    @Resource
    private BizSupplyReturnBatchService bizSupplyReturnBatchService;

    @Resource
    private BizPurchaseReturnTraceService purchaseReturnTraceService;

    /**
     * 列表-分页查询
     *
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "列表-分页查询")
    public BaseResult<Page<BizPurchaseReturnListResp>> pageAll(@RequestBody @Valid BizSupplyReturnListReq req) {
        req.setKeywordProperties(CollUtil.toList(
                "billCode", "createName", "supplierName",
                "contactName", "sourceBillCode", "sourceBillTypeName"));
        req.setBillType(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue());

        Page<BizSupplyReturnListResp> generalPage = bizSupplyReturnService.pageAll(req);
        Page<BizPurchaseReturnListResp> rsPage = new Page<>();
        BeanUtil.copyProperties(generalPage, rsPage, "records");
        if (CollUtil.isNotEmpty(generalPage.getRecords())) {
            rsPage.setRecords(BeanUtil.copyToList(generalPage.getRecords(),
                    BizPurchaseReturnListResp.class));
        }
        return BaseResult.ofSuccess(rsPage);
    }

    /**
     * 产品信息-分页查询
     *
     * @return 查询结果
     */
    @PostMapping("products/{billId}")
    @ApiOperation(value = "产品信息-分页查询")
    public BaseResult<Page<BizPurchaseReturnProductListVo>> pageProducts(@PathVariable("billId") Long billId,
                                                                         @RequestBody PageVO pageVO) {
        Page<BizSupplyReturnProduct> page = bizSupplyReturnProductService.pageByBill(billId, pageVO).getData();
        Page<BizPurchaseReturnProductListVo> rsPage = new Page<>();
        BeanUtil.copyProperties(page, rsPage, "records");
        if (CollUtil.isNotEmpty(page.getRecords())) {
            rsPage.setRecords(BeanUtil.copyToList(page.getRecords(),
                    BizPurchaseReturnProductListVo.class));
        }
        return BaseResult.ofSuccess(rsPage);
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
        return bizSupplyReturnService.delete(idList);
    }

    /**
     * 采购退货-选择采购订单-分页查询
     *
     * @return 结果
     */
    @PostMapping("detail/purchases")
    @ApiOperation(value = "选择采购订单-分页查询")
    public BaseResult<Page<BizPurchaseListGeneralResp>> pagePurchasesForDetail(@RequestBody BizPurchaseListGeneralReq req) {
        // 设置keyword匹配字段
        req.setKeywordProperties(CollUtil.toList("code", "supplierName"));
        // 流程状态
        req.setFlowStateList(CollUtil.toList(PcsFlowStateEnum.AGREED.getCode(), PcsFlowStateEnum.EMPTY.getCode()));
        // 数据范围
        req.setPermissionScope(BizSalePermissionScopeEnum.ONLY_CREATE_BY.getValue());
        // 设置仅查询可退货的采购订单
        req.setIsOnlyReturnable(true);
        return BaseResult.ofSuccess(bizPurchaseGeneralService.pageAll(req));
    }

    /**
     * 选择产品-分页查询
     *
     * @return 结果
     */
    @PostMapping("detail/products")
    @ApiOperation(value = "选择产品-分页查询")
    public BaseResult<Page<BizPurchaseReturnProductListVo>> pageProductsForDetail(
            @RequestBody BizPurchaseSelectProductReq req) {
        return bizSupplyReturnProductService.pagePurchaseProductForSelect(req);
    }

    /**
     * 保存
     *
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "保存")
    @SysLog(value = "保存", logType = LogEnumType.UPDATE)
    public BaseResult<Long> save(@RequestBody BizSupplyReturnVo req) {
        req.getBase().setBillType(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue());
        return bizSupplyReturnService.save(req);
    }

    /**
     * 提交
     *
     * @return 结果
     */
    @PostMapping("submit")
    @ApiOperation(value = "提交")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<Long> submit(@RequestBody BizSupplyReturnVo req) {
        req.getBase().setBillType(BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue());
        return bizSupplyReturnService.submit(req);
    }

    /**
     * 详情查询
     *
     * @param id 采购退货单 ID
     * @return 结果
     */
    @PostMapping("detail/{id}")
    @ApiOperation(value = "详情查询")
    public BaseResult<BizSupplyReturnVo> getDetail(@PathVariable("id") Long id) {
        return bizSupplyReturnService.getDetail(id, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue());
    }

    /**
     * 批次候选-查询（按SKU现查已入库批次、可退数量）
     *
     * @param req 查询条件
     * @return 批次候选明细
     */
    @PostMapping("detail/batches")
    @ApiOperation(value = "批次候选-查询")
    public BaseResult<List<BizSupplyReturnBatchVo>> queryBatches(@RequestBody @Valid BizSupplyReturnBatchQueryReq req) {
        return BaseResult.ofSuccess(bizSupplyReturnBatchService.queryCandidatesForDisplay(
                req, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue()));
    }

    /**
     * 查询采购退货实际分配批次及来源入库单。
     *
     * @param id 采购退货单 ID
     * @return 实际分配批次及来源入库单
     */
    @PostMapping("detail/allocated-batches/{id}")
    @ApiOperation(value = "实际分配批次及来源入库单-查询")
    public BaseResult<List<BizSupplyReturnAllocatedBatchVo>> queryAllocatedBatches(
            @PathVariable("id") Long id) {
        return BaseResult.ofSuccess(bizSupplyReturnBatchService.queryAllocatedBatches(
                id, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue()));
    }


    /**
     * 采购订单-采购退货单-跟踪记录
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchaseReturnProductVo }>
     */
    @ApiOperation("采购订单-采购退货单-跟踪记录")
    @GetMapping("/trace/record/{purchaseId}")
    public BaseResult<List<BizPurchaseReturnProductVo>> traceRecord(@PathVariable("purchaseId") Long purchaseId) {
        return BaseResult.ofSuccess(purchaseReturnTraceService.traceRecord(purchaseId));
    }


}

