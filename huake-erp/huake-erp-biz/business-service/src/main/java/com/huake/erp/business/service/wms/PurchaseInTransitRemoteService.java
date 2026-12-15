package com.huake.erp.business.service.wms;

import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.wms.common.InTransitRelatedOrderResolver;
import com.huake.erp.business.service.wms.common.InTransitRequestFactory;
import com.huake.erp.business.service.wms.common.InTransitSupplyPlanResolver;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.InTransitInventoryAdjustReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCloseReqDto;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.TransitBillInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 采购在途 WMS 同步调用。
 *
 * <p>本阶段仅根据 WMS 的同步结果决定是否继续 ERP 后续动作；不做重试、补偿或结果查询。</p>
 */
@Service
public class PurchaseInTransitRemoteService {

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private InTransitRequestFactory inTransitRequestFactory;
    @Resource
    private InTransitSupplyPlanResolver inTransitSupplyPlanResolver;
    @Resource
    private InTransitRelatedOrderResolver inTransitRelatedOrderResolver;

    /**
     * 组装多个采购子单并通过一次 WMS 批量请求形成在途。
     *
     * <p>方法内部可以遍历采购单据组装报文，但禁止按单据循环调用 WMS。</p>
     */
    public void formInTransit(List<BizPurchaseOrderBase> purchaseOrders) {
        List<WarehouseOperationReqDto<InTransitInventoryCreateReqDto>> requests = purchaseOrders.stream()
                .map(this::assembleForm)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        formInTransitBatch(requests);
    }

    public void formInTransit(WarehouseOperationReqDto<InTransitInventoryCreateReqDto> request) {
        assertSuccess(remoteWmsOperateService.formInTransit(request));
    }

    public void formInTransitBatch(List<WarehouseOperationReqDto<InTransitInventoryCreateReqDto>> requests) {
        if (!requests.isEmpty()) {
            assertSuccess(remoteWmsOperateService.formInTransitBatch(requests));
        }
    }

    private WarehouseOperationReqDto<InTransitInventoryCreateReqDto> assembleForm(BizPurchaseOrderBase order) {
        List<BizPurchaseOrderProduct> products = purchaseOrderProductService
                .findProductByOrderIds(Collections.singletonList(order.getOrderId()));
        List<InTransitInventoryCreateItemDto> items = products.stream()
                .map(product -> toCreateItem(order, product))
                .filter(item -> item.getFormedQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toList());
        if (items.isEmpty()) {
            return null;
        }
        return inTransitRequestFactory.createForm(order.getOrgId(), toTransitBill(order), items);
    }

    private TransitBillInfoDto toTransitBill(BizPurchaseOrderBase order) {
        TransitBillInfoDto transitBill = new TransitBillInfoDto();
        transitBill.setTransitBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        transitBill.setTransitBillId(order.getOrderId());
        transitBill.setTransitBillCode(order.getOrderCode());
        transitBill.setTransitBillCreatorId(order.getPreparedBy());
        return transitBill;
    }

    private InTransitInventoryCreateItemDto toCreateItem(BizPurchaseOrderBase order,
                                                          BizPurchaseOrderProduct product) {
        InTransitInventoryCreateItemDto item = new InTransitInventoryCreateItemDto();
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        item.setTransitBillProduct(line);
        item.setInTransitInventoryType(0);
        item.setPdId(product.getPdId());
        item.setSkuPdId(product.getSkuPdId());
        item.setFormedQuantity(nullToZero(product.getPurchaseNum()).add(nullToZero(product.getGiveawayNum())));
        item.setLinkedSupplyPlanQuantity(BigDecimal.ZERO);
        if (BizSourceBillTypeEnum.SUPPLY_PLAN.getValue().equals(order.getSourceOrderType())) {
            inTransitSupplyPlanResolver.apply(item, order.getSourceOrderId(), BizPdStockUpEnum.PURCHASE.getStockUp());
        }
        // 采购单冻结的关联销售/售后订单身份一并带给 WMS，供在途展示与占用归属使用
        inTransitRelatedOrderResolver.apply(item, order, product);
        return item;
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public void adjustInTransit(WarehouseOperationReqDto<InTransitInventoryAdjustReqDto> request) {
        assertSuccess(remoteWmsOperateService.adjustInTransit(request));
    }

    public void adjustInTransitBatch(List<WarehouseOperationReqDto<InTransitInventoryAdjustReqDto>> requests) {
        if (!requests.isEmpty()) {
            assertSuccess(remoteWmsOperateService.adjustInTransitBatch(requests));
        }
    }

    public void closeInTransit(WarehouseOperationReqDto<InTransitInventoryCloseReqDto> request) {
        assertSuccess(remoteWmsOperateService.closeInTransit(request));
    }

    public void closeInTransitBatch(List<WarehouseOperationReqDto<InTransitInventoryCloseReqDto>> requests) {
        if (!requests.isEmpty()) {
            assertSuccess(remoteWmsOperateService.closeInTransitBatch(requests));
        }
    }

    private void assertSuccess(BaseResult<?> result) {
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, "WMS返回结果为空"));
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
    }
}
