package com.huake.erp.business.service.trace;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.BizSupplyReturnProductService;
import com.huake.erp.business.service.BizSupplyReturnService;
import com.huake.erp.business.vo.resp.trace.BizPurchaseReturnProductVo;
import com.huake.erp.business.vo.resp.trace.BizPurchaseReturnTraceVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryService;
import com.huake.erp.wms.vo.resp.trace.WmsEntryProductSourceOrderVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 采购退货单追踪服务
 *
 * @author xiaokang
 * @since 2025-01-22
 */
@Service
@Slf4j
public class BizPurchaseReturnTraceService {

    @Resource
    private BizSupplyReturnProductService supplyReturnProductService;
    @Resource
    private BizSupplyReturnService bizSupplyReturnService;
    @Resource
    private WmsReturnOutboundDeliveryService returnOutboundDeliveryService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private WmsEntryBaseService entryBaseService;

    @Resource
    private WmsEntryProductService entryProductService;

    /**
     * 采购订单-采购退货单-跟踪记录
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link BizPurchaseReturnTraceVo }>
     */
    public List<BizPurchaseReturnProductVo> traceRecord(Long purchaseId) {
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseQueryService.getByOrderIdOrMasterOrderId(purchaseId);
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        List<BizPurchaseReturnProductVo> result = new ArrayList<>();
        // 1、通过采购id查询对应的采购退货单&出库单信息
        List<Long> purchaseIds = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        List<BizPurchaseReturnTraceVo> supplyReturnsTrace = bizSupplyReturnService.getPurchaseReturnsTrace(purchaseIds);
        if (CollUtil.isEmpty(supplyReturnsTrace)) {
            return result;
        }
        // 查询采购订单对应的入库单产品信息
        List<WmsEntryProductSourceOrderVo> entryProductVos = getBizPurchaseReturnProductVos(purchaseIds);
        Map<Long, List<WmsEntryProductSourceOrderVo>> enterySkuMap = entryProductVos.stream().collect(Collectors.groupingBy(WmsEntryProductSourceOrderVo::getSkuPdId));

        // 2、查询采购退货单对应的产品
        List<Long> supplyReturnIds = supplyReturnsTrace.stream().map(BizPurchaseReturnTraceVo::getId).toList();
        List<BizSupplyReturnProduct> supplyReturnProducts = supplyReturnProductService.listByBillIds(supplyReturnIds);
        if (CollUtil.isEmpty(supplyReturnProducts)) {
            return result;
        }
        Map<String, BizSupplyReturnProduct> pdBillMap = supplyReturnProducts.stream().collect(Collectors.toMap(p -> p.getBillId() + "_" + p.getSkuPdId(), p -> p, (p1, p2) -> p1));
        Map<String, BizSupplyReturnProduct> sourceOrderPdMap = supplyReturnProducts.stream().collect(Collectors.toMap(p -> p.getPurchaseId() + "_" + p.getSkuPdId(), p -> p, (p1, p2) -> p1));
        List<Long> outBillIds = supplyReturnsTrace.stream().map(BizPurchaseReturnTraceVo::getOutBillId).filter(Objects::nonNull).toList();
        // 采购退货单对应的出库单产品信息
        Map<Long, List<WmsReturnOutboundDeliveryProduct>> returnOutboundPdMap = returnOutboundDeliveryService.getReturnOutboundPdMap(outBillIds);
        Map<Long, List<BizSupplyReturnProduct>> skuMap = supplyReturnProducts.stream().collect(Collectors.groupingBy(BizSupplyReturnProduct::getSkuPdId));
        skuMap.forEach((skuPdId, products) -> {
            BizPurchaseReturnProductVo productVo = BeanUtil.copyProperties(products.get(0), BizPurchaseReturnProductVo.class);
            List<Long> orderIds = products.stream().map(BizSupplyReturnProduct::getBillId).toList();

            // 计算订单数量
            Map<String, BizSupplyReturnProduct> productMap = products.stream().collect(Collectors.toMap(p -> p.getPurchaseId() + "_" + p.getSkuPdId(), p -> p, (p1, p2) -> p1));
            AtomicReference<BigDecimal> orderNum = new AtomicReference<>(BigDecimal.ZERO);
            productMap.forEach((pSkuId, product) -> {
                if (sourceOrderPdMap.containsKey(pSkuId)) {
                    BigDecimal pdOrderNum = sourceOrderPdMap.get(pSkuId).getOrderNum();
                    if (Objects.nonNull(pdOrderNum)) {
                        orderNum.getAndSet(orderNum.get().add(pdOrderNum));
                    }
                }
            });
            // 订单数量
            productVo.setOrderNum(orderNum.get());
            // 采购退货单及出库单跟踪信息 ps：list被覆盖问题需要注意！！！
            List<BizPurchaseReturnTraceVo> traceList = BeanUtil.copyToList(supplyReturnsTrace.stream().filter(v -> orderIds.contains(v.getId())).toList(), BizPurchaseReturnTraceVo.class);

            if (CollUtil.isNotEmpty(traceList)) {
                Map<String, BigDecimal> sourcePdMap = new HashMap<>();
                Map<Long, BigDecimal> countMap = new HashMap<>();
                for (BizPurchaseReturnTraceVo returnTraceVo : traceList) {
                    BizSupplyReturnProduct supplyReturnProduct = pdBillMap.get(returnTraceVo.getId() + "_" + skuPdId);
                    if (Objects.nonNull(supplyReturnProduct)) {
                        returnTraceVo.setReturnReason(supplyReturnProduct.getReturnReason());
                        returnTraceVo.setReturnsCount(supplyReturnProduct.returnQuantity());
                        returnTraceVo.setReturnsNormCount(
                                supplyReturnProduct.returnQuantity(WarehouseTypeEnum.STANDARD));
                        returnTraceVo.setReturnsGiftCount(
                                supplyReturnProduct.returnQuantity(WarehouseTypeEnum.GIVEAWAYS));
                        returnTraceVo.setReturnsInferiorCount(
                                supplyReturnProduct.returnQuantity(WarehouseTypeEnum.DEFECTIVE));

                        String s = supplyReturnProduct.getPurchaseId() + "_" + supplyReturnProduct.getSkuPdId();
                        if (!sourcePdMap.containsKey(s) && Objects.nonNull(sourceOrderPdMap.get(s))) {
                            sourcePdMap.put(s, sourceOrderPdMap.get(s).getEntryCount());
                            countMap.put(skuPdId, countMap.getOrDefault(skuPdId, BigDecimal.ZERO).add(sourceOrderPdMap.get(s).getEntryCount()));
                        }
                    }
                    List<WmsReturnOutboundDeliveryProduct> outboundProductVos = returnOutboundPdMap.get(returnTraceVo.getOutBillId());
                    if (CollUtil.isNotEmpty(outboundProductVos)) {
                        outboundProductVos.stream().filter(v -> Objects.equals(v.getSkuPdId(), skuPdId)).findFirst().ifPresent(v -> returnTraceVo.setOutBillReturnsCount(v.getReturnNum()));
                    }
                }
                // 已入库数量
                List<WmsEntryProductSourceOrderVo> entryPds = enterySkuMap.getOrDefault(skuPdId, new ArrayList<>());
                productVo.setWarehouseEntryCount(entryPds.stream().map(WmsEntryProductSourceOrderVo::getWarehouseEntryCount).reduce(BigDecimal.ZERO, BigDecimal::add));
                productVo.setTraceList(traceList);
                // 过滤已完成的退货单
                List<BizPurchaseReturnTraceVo> completeOrders = traceList.stream().filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getBillStatus())).toList();
                if (CollUtil.isNotEmpty(completeOrders)) {
                    List<Long> completeOrderIds = completeOrders.stream().map(BizPurchaseReturnTraceVo::getId).toList();
                    List<BizSupplyReturnProduct> salesProducts = products.stream().filter(item -> completeOrderIds.contains(item.getBillId())).toList();
                    // 单个产品所有已完成退货数量
                    productVo.setReturnedOrderCount(salesProducts.stream()
                            .map(BizSupplyReturnProduct::returnQuantity)
                            .reduce(BigDecimal.ZERO, BigDecimal::add));
                }
            }
            result.add(productVo);
        });
        return result;
    }


    /**
     * 查询采购订单对应的所有入库产品
     *
     * @param purchaseIds 采购订单id
     * @return #{@link WmsEntryProductSourceOrderVo}
     */
    private List<WmsEntryProductSourceOrderVo> getBizPurchaseReturnProductVos(List<Long> purchaseIds) {
        List<WmsEntryBase> entryBases = entryBaseService.getOrdersByPurchaseId(purchaseIds);
        if (CollUtil.isNotEmpty(entryBases)) {
            List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
            return entryProductService.getProductListByOrderIds(entryIds);
        }
        return new ArrayList<>();
    }

}
