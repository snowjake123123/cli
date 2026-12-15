package com.huake.erp.business.controller;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizSalePermissionScopeEnum;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.service.BizSaleReturnBatchService;
import com.huake.erp.business.service.BizSaleReturnOrderService;
import com.huake.erp.business.service.BizSaleReturnProductSkuService;
import com.huake.erp.business.service.BizSaleReturnProductSpuService;
import com.huake.erp.business.service.BizSaleReturnSourceProductService;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSaleReturnBatchQueryReq;
import com.huake.erp.business.vo.req.BizSaleReturnOrderListReq;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSaleReturnBatchItemResp;
import com.huake.erp.business.vo.resp.BizSaleReturnOrderVo;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSpuRespVo;
import com.huake.erp.business.vo.resp.BizSaleReturnSourceProductResp;
import com.huake.erp.business.vo.resp.BizSalesReturnOrderListResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 销售退货单
 *
 * @author wangkai
 * @since 2023-06-10
 */
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "return/sale")
@Api(tags = "销售退货单")
public class BizSaleReturnOrderController {
    /**
     * 服务对象
     */
    @Resource
    private BizSaleReturnOrderService bizSaleReturnOrderService;
    @Resource
    private BizSaleReturnBatchService bizSaleReturnBatchService;

    @Resource
    private BizSaleReturnSourceProductService bizSaleReturnSourceProductService;

    @Resource
    private BizSaleReturnProductSpuService bizSaleReturnProductSpuService;

    @Resource
    private BizSaleReturnProductSkuService bizSaleReturnProductSkuService;

    @Resource
    private BizSaleOrderService bizSaleOrderService;

    /**
     * 列表-分页查询
     *
     * @param req 销售退货单列表查询条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "列表-分页查询")
    public BaseResult<Page<BizSalesReturnOrderListResp>> pageAll(@RequestBody @Valid BizSaleReturnOrderListReq req) {
        return bizSaleReturnOrderService.pageAll(req);
    }

    /**
     * 产品信息-分页查询（SPU+SKU结构）
     *
     * @param billId 退货单 ID
     * @param pageVO 分页参数
     * @return 查询结果
     */
    @PostMapping("products/{billId}")
    @ApiOperation(value = "产品信息-分页查询")
    public BaseResult<Page<BizSaleReturnProductSpuRespVo>> pageByBill(@PathVariable("billId") Long billId,
                                                                      @RequestBody PageVO pageVO) {
        Page<BizSaleReturnProductSpuRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(bizSaleReturnProductSpuService.pageSpuDetailsByBillId(billId, page));
    }

    /**
     * 删除
     *
     * @param idList 待删除的退货单 ID 列表
     * @return 结果
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除")
    @SysLog(value = "删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return bizSaleReturnOrderService.delete(idList);
    }

    /**
     * 选择销售订单-分页查询
     *
     * @param bizSaleOrderPageVo 销售订单分页查询条件
     * @return 结果
     */
    @PostMapping("detail/sale_orders")
    @ApiOperation(value = "选择销售订单-分页查询")
    public BaseResult<Page<BizSaleOrderPageRespVo>> pageSaleOrders(
            @RequestBody @Valid BizSaleOrderPageVo bizSaleOrderPageVo) {
        if (bizSaleOrderPageVo.getShipmentStatusList() != null) {
            // 移除未出运查询
            bizSaleOrderPageVo.getShipmentStatusList().remove(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
        }
        if (CollUtil.isEmpty(bizSaleOrderPageVo.getShipmentStatusList())) {
            // 如果出运状态列表为空，查询部分出运和已出运
            bizSaleOrderPageVo.setShipmentStatusList(
                    CollUtil.toList(WmsShipmentStatusEnum.PART_OUTBOUND.getStatus(),
                            WmsShipmentStatusEnum.IS_OUTBOUND.getStatus()));
        }
        // 仅查询制单人为自己的
        bizSaleOrderPageVo.setPermissionScope(BizSalePermissionScopeEnum.ONLY_CREATE_BY.getValue());
        // 设置仅查询可退货的销售订单
        bizSaleOrderPageVo.setIsOnlyReturnable(true);
        // 设置过滤作废中和已作废
        bizSaleOrderPageVo.setDocumentStatusList(List.of(BizOrderStatusEnum.UN_COMPLETED.getValue(),
                BizOrderStatusEnum.EXECUTE.getValue(),
                BizOrderStatusEnum.COMPLETED.getValue(),
                BizOrderStatusEnum.CLOSED.getValue()));
        return bizSaleOrderService.page(bizSaleOrderPageVo);
    }

    /**
     * 按来源销售订单查询当前 SKU 可选择的原实际出库批次；
     * 退货单未保存的创建期与已保存单据的编辑态统一使用，不依赖退货单 ID。
     *
     * @param request 来源单据维度的查询条件
     * @return 结果
     */
    @PostMapping("detail/batches")
    @ApiOperation(value = "查询销售退货可退批次")
    public BaseResult<List<BizSaleReturnBatchItemResp>> batches(
            @RequestBody @Valid BizSaleReturnBatchQueryReq request) {
        return BaseResult.ofSuccess(bizSaleReturnBatchService.outboundBatches(request));
    }

    /**
     * 选择产品-分页查询
     *
     * @param req 选择产品分页查询条件
     * @return 结果
     */
    @PostMapping("detail/products")
    @ApiOperation(value = "选择产品-分页查询")
    public BaseResult<Page<BizSaleReturnSourceProductResp>> pageProductsForDetail(
            @RequestBody @Valid BizAfterSalesSelectProductReq req) {
        return bizSaleReturnSourceProductService.pageForSelect(req);
    }

    /**
     * 保存
     *
     * @param req 销售退货单保存内容
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "保存")
    @SysLog(value = "保存", logType = LogEnumType.UPDATE)
    public BaseResult<Object> save(@RequestBody @Valid BizSaleReturnOrderVo req) {
        return bizSaleReturnOrderService.save(req);
    }

    /**
     * 提交
     *
     * @param req 销售退货单提交内容
     * @return 结果
     */
    @PostMapping("submit")
    @ApiOperation(value = "提交")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody @Valid BizSaleReturnOrderVo req) {
        return bizSaleReturnOrderService.submit(req);
    }

    /**
     * 取消提交
     *
     * @param id 退货单 ID
     * @return 结果
     */
    @PostMapping("cancel/{id}")
    @ApiOperation(value = "取消提交")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return bizSaleReturnOrderService.canceled(id);
    }

    /**
     * 详情查询
     *
     * @return 结果
     */
    @PostMapping("detail/{id}")
    @ApiOperation(value = "详情查询")
    public BaseResult<BizSaleReturnOrderVo> getDetail(@PathVariable("id") Long id) {
        return bizSaleReturnOrderService.getDetail(id);
    }

}

