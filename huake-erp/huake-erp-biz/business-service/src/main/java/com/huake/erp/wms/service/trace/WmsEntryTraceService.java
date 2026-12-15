package com.huake.erp.wms.service.trace;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.vo.resp.trace.WmsEntryProductSourceOrderVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryTraceBaseVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryTraceProductVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 入库单追踪服务
 *
 * @author xiaokang
 * @since 2025-01-21
 */
@Slf4j
@Service
public class WmsEntryTraceService {
    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;


    /**
     * 采购订单-入库单跟踪记录
     *
     * @param purchaseId 采购订单id
     * @return <{@link WmsEntryTraceProductVo }>
     */
    public List<WmsEntryTraceProductVo> traceRecord(Long purchaseId) {
        log.info("采购订单入库追踪查询，purchaseId:{}", purchaseId);
        List<WmsEntryTraceProductVo> result = new ArrayList<>();
        // 1. 查询采购订单及供货计划拆分数量
        // 查询采购单对应的入库单
        List<BizPurchaseOrderBase> purchaseOrderBases = purchaseQueryService.getByOrderIdOrMasterOrderId(purchaseId);
        if (CollUtil.isEmpty(purchaseOrderBases)) {
            throw new ServiceException(WmsErrorCode.E44319);
        }
        List<Long> purchaseIds = purchaseOrderBases.stream().map(BizPurchaseOrderBase::getOrderId).toList();
        // 合并单按全部子单汇总，避免重复计入母单，并包含尚未生成入库单的子单。
        List<Long> quantityPurchaseIds = purchaseIds.size() > 1
                ? purchaseIds.stream().filter(id -> !Objects.equals(id, purchaseId)).toList() : purchaseIds;
        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseQueryService.getPurchaseOrderProducts(quantityPurchaseIds);
        if (CollUtil.isEmpty(purchaseOrderProducts)) {
            throw new ServiceException(WmsErrorCode.PRODUCT_INFORMATION_HAS_BEEN_DELETED);
        }
        Map<String, BizSupplyPlanProductSku> supplyPlanSkuMap = getSupplyPlanSkuMap(purchaseOrderBases);
        // 2. 查询订单关联的入库单及产品
        List<WmsEntryBase> entryBases = entryBaseService.getTraceOrdersByPurchaseId(purchaseIds);
        if (CollUtil.isEmpty(entryBases)) {
            return result;
        }
        // 查询入库单产品信息
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        List<WmsEntryProductSourceOrderVo> entryProducts = entryProductService.getProductListByOrderIds(entryIds);
        if (CollUtil.isEmpty(entryProducts)) {
            return result;
        }
        Map<Long, List<BizPurchaseOrderProduct>> orderProductMap = purchaseOrderProducts.stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getSkuPdId));
        Map<Long, BizPurchaseOrderBase> purchaseOrderBaseMap = purchaseOrderBases.stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderId, Function.identity()));
        Map<Long, List<WmsEntryProductSourceOrderVo>> skuMap = entryProducts.stream()
                .collect(Collectors.groupingBy(WmsEntryProductSourceOrderVo::getSkuPdId));
        Map<String, WmsEntryProductSourceOrderVo> pdEntryMap = entryProducts.stream()
                .collect(Collectors.toMap(p -> p.getSkuPdId() + "_" + p.getOrderId(), p -> p, (p1, p2) -> p1));
        Map<String, WmsEntryProductSourceOrderVo> sourceOrderPdMap = entryProducts.stream()
                .collect(Collectors.toMap(p -> p.getSourceBillId() + "_" + p.getSkuPdId(), p -> p, (p1, p2) -> p1));

        // 3. 组装产品级数量与入库单明细
        skuMap.forEach((skuPdId, products) -> {
            // 产品->入库单map
            List<Long> orderIds = products.stream().map(WmsEntryProductSourceOrderVo::getOrderId).toList();
            // 产品对应的所有入库单
            List<WmsEntryBase> entryList = entryBases.stream().filter(item -> orderIds.contains(item.getEntryId())).toList();

            WmsEntryTraceProductVo productVo = BeanUtil.copyProperties(products.get(0), WmsEntryTraceProductVo.class);
            // 已完成入库数量
            BigDecimal warehouseEntryCount = BigDecimal.ZERO;
            Map<String, BigDecimal> sourcePdMap = new HashMap<>();
            Map<Long, BigDecimal> countMap = new HashMap<>();

            List<Long> completeOrderIds = entryList.stream()
                    .filter(item -> BizOrderStatusEnum.COMPLETED.getValue().equals(item.getBillStatus()))
                    .map(WmsEntryBase::getEntryId)
                    .toList();

            if (CollUtil.isNotEmpty(entryList)) {
                List<WmsEntryTraceBaseVo> entryTraceList = BeanUtil.copyToList(entryList, WmsEntryTraceBaseVo.class);
                for (WmsEntryTraceBaseVo traceBaseVo : entryTraceList) {
                    WmsEntryProductSourceOrderVo product = pdEntryMap.get(skuPdId + "_" + traceBaseVo.getEntryId());
                    if (Objects.isNull(product)) {
                        continue;
                    }
                    String s = product.getSourceBillId() + "_" + product.getSkuPdId();
                    if (!sourcePdMap.containsKey(s) && Objects.nonNull(sourceOrderPdMap.get(s))) {
                        sourcePdMap.put(s, sourceOrderPdMap.get(s).getOrderNum());
                        countMap.put(skuPdId, countMap.getOrDefault(skuPdId, BigDecimal.ZERO).add(sourceOrderPdMap.get(s).getOrderNum()));
                    }
                    // 已完成入库数量
                    if (completeOrderIds.contains(product.getOrderId())) {
                        warehouseEntryCount = warehouseEntryCount.add(product.getWarehouseEntryCount());
                    }
                    traceBaseVo.setOrderNum(product.getOrderNum());
                    traceBaseVo.setArrivalCount(product.getArrivalCount());
                    traceBaseVo.setQualifiedNum(product.getQualifiedNum());
                    traceBaseVo.setUnEntryCount(product.getUnEntryCount());
                    traceBaseVo.setWarehouseEntryCount(product.getWarehouseEntryCount());
                }
                productVo.setEntryTraceList(entryTraceList);
            }
            List<WmsEntryProduct> completeSalesProducts = products.stream()
                    .filter(item -> completeOrderIds.contains(item.getOrderId()))
                    .collect(Collectors.toList());
            // 已入库数量
            productVo.setWarehouseEntryCount(warehouseEntryCount);
            setProductQuantities(productVo, orderProductMap.get(skuPdId), purchaseOrderBaseMap,
                    supplyPlanSkuMap, completeSalesProducts);
            result.add(productVo);
        });
        log.info("采购订单入库追踪查询完成，purchaseId:{},产品数:{}", purchaseId, result.size());
        return result;
    }

    /**
     * 批量加载供货计划采购备货 SKU 的标品和赠品数量。
     */
    private Map<String, BizSupplyPlanProductSku> getSupplyPlanSkuMap(List<BizPurchaseOrderBase> purchaseOrderBases) {
        List<Long> supplyPlanIds = purchaseOrderBases.stream()
                .filter(base -> Objects.equals(base.getSourceOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()))
                .map(BizPurchaseOrderBase::getSourceOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<BizSupplyPlanProduct> supplyPlanProducts = supplyPlanProductService.listBySupplyPlanIdList(supplyPlanIds);
        Map<String, BizSupplyPlanProductSku> supplyPlanSkuMap = new HashMap<>();
        for (BizSupplyPlanProduct supplyPlanProduct : supplyPlanProducts) {
            if (CollUtil.isEmpty(supplyPlanProduct.getSkuList())) {
                continue;
            }
            for (BizSupplyPlanProductSku supplyPlanSku : supplyPlanProduct.getSkuList()) {
                // 同一 SKU 可按备货方式拆行，避免库存、生产或委外数量覆盖采购数量。
                if (!BizPdStockUpEnum.purchaseStockUp().contains(supplyPlanSku.getStockUp())) {
                    continue;
                }
                String key = supplyPlanProduct.getSupplyPlanId() + "_" + supplyPlanSku.getSkuPdId();
                supplyPlanSkuMap.put(key, supplyPlanSku);
            }
        }
        return supplyPlanSkuMap;
    }

    /**
     * 按采购明细汇总数量，仅未填写赠品时借计划拆分并保留采购总量。
     */
    private void setProductQuantities(WmsEntryTraceProductVo productVo,
                                      List<BizPurchaseOrderProduct> purchaseOrderProducts,
                                      Map<Long, BizPurchaseOrderBase> purchaseOrderBaseMap,
                                      Map<String, BizSupplyPlanProductSku> supplyPlanSkuMap,
                                      List<WmsEntryProduct> completeSalesProducts) {
        if (CollUtil.isEmpty(purchaseOrderProducts)) {
            return;
        }
        BigDecimal purchaseNum = null;
        BigDecimal giveawayNum = null;
        for (BizPurchaseOrderProduct purchaseOrderProduct : purchaseOrderProducts) {
            BigDecimal normalQuantity = purchaseOrderProduct.getPurchaseNum();
            BigDecimal giveawayQuantity = purchaseOrderProduct.getGiveawayNum();
            BizPurchaseOrderBase purchaseOrderBase = purchaseOrderBaseMap.get(purchaseOrderProduct.getPurchaseId());
            if (Objects.isNull(giveawayQuantity) && Objects.nonNull(normalQuantity)
                    && Objects.nonNull(purchaseOrderBase)
                    && Objects.equals(purchaseOrderBase.getSourceOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
                String key = purchaseOrderBase.getSourceOrderId() + "_" + productVo.getSkuPdId();
                BizSupplyPlanProductSku supplyPlanSku = supplyPlanSkuMap.get(key);
                // 计划赠品仅辅助拆分合计数，不能覆盖采购明细已填写的赠品或增加采购总量。
                if (Objects.nonNull(supplyPlanSku) && Objects.nonNull(supplyPlanSku.getSkuGiveawayQuantity())) {
                    giveawayQuantity = supplyPlanSku.getSkuGiveawayQuantity().max(BigDecimal.ZERO)
                            .min(normalQuantity.max(BigDecimal.ZERO));
                    normalQuantity = normalQuantity.subtract(giveawayQuantity);
                }
            }
            if (Objects.nonNull(normalQuantity)) {
                purchaseNum = NumberUtil.add(purchaseNum, normalQuantity);
            }
            if (Objects.nonNull(giveawayQuantity)) {
                giveawayNum = NumberUtil.add(giveawayNum, giveawayQuantity);
            }
        }
        productVo.setPurchaseNum(purchaseNum);
        productVo.setGiveawayNum(giveawayNum);
        // 待入库数量 = 标品数量 + 赠品数量 - 已入库数量。
        BigDecimal unEntryCount = NumberUtil.add(purchaseNum, giveawayNum).subtract(completeSalesProducts.stream()
                .map(WmsEntryProduct::getWarehouseEntryCount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        productVo.setUnEntryCount(unEntryCount.max(BigDecimal.ZERO));
    }

}
