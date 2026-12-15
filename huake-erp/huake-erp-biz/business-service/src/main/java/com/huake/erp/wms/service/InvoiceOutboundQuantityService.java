package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanOutboundSourceResolver;
import com.huake.erp.business.service.supply.BizSupplyPlanProcessService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductSkuService;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityLine;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 每张销售出库单完成时，将实际出库数量写入供货计划和销售订单；沿用先标品、后赠品的分摊规则。
 *
 * @author 杨海生
 * @since 2026-11-12
 */
@Slf4j
@Service
public class InvoiceOutboundQuantityService {

    @Resource
    private WmsInvRemoteQueryService inventoryQuery;
    @Resource
    private WmsOutboundDeliveryProductService outboundProducts;
    @Resource
    private WmsOutboundDeliveryProductSkuService outboundSkus;
    @Resource
    private BizSupplyPlanProcessService supplyProcess;
    @Resource
    private BizSupplyPlanOutboundSourceResolver sourceResolver;
    @Resource
    private BizSupplyPlanProductService supplyProducts;
    @Resource
    private BizSupplyPlanProductSkuService supplySkus;
    @Resource
    private BizDomesticOrderProductService domesticProducts;
    @Resource
    private BizExportOrderProductService exportProducts;

    /**
     * 取得销售订单锁并核对出库单原状态后，在出库完成及步骤成功的同一事务中，累计本张出库单的实际数量。
     *
     * @param context 登记任务时保存的本次出库请求及业务信息
     * @return 已回写明细，由调用方随 Saga 成功结果一起持久化
     */
    public List<InvoiceOutboundQuantityLine> complete(InvoiceOutboundSagaContext context) {
        log.info("开始逐张回写销售出库数量，outboundId={}", context.getOutboundBillId());
        // 1. 只读取本张出库单未被冲销的数量，不能取整张出运计划单的全部出库来源分摊。
        List<WmsOutboundDeliveryProduct> products = outboundProducts.listByBillId(context.getOutboundBillId());
        List<WmsOutboundDeliveryProductSku> skus = outboundSkus.selectSkuByProductIds(products.stream()
                .map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList());
        List<OutboundExecutionInventoryRespDto> facts = queryFacts(context, products);
        verifyQuantities(context, facts, skus, products);
        List<InvoiceOutboundQuantityLine> lines = attribute(facts, skus);
        // 2. 供货计划、销售累计出库量及本张出库单标品赠品分类一起保存；失败时，单据完成状态和步骤成功状态一起回滚。
        apply(lines, false);
        saveCategories(lines);
        log.info("逐张回写销售出库数量完成，outboundId={}，sourceCount={}", context.getOutboundBillId(), lines.size());
        return lines;
    }

    /**
     * 批量核对旧直发任务保存的出库数量与WMS实际出库数量，算出待补记数量，此处不写业务表。
     *
     * @param contexts 原已成功出库任务保存的请求及业务信息
     * @param facts 同一销售全部未冲销的出库明细及数量
     * @return 按原出库单分组、需补记到销售和供货计划的数量
     */
    public Map<Long, List<InvoiceOutboundQuantityLine>> previewBackfill(List<InvoiceOutboundSagaContext> contexts,
                                                                      List<OutboundExecutionInventoryRespDto> facts) {
        // 1. 批量加载待补记的原出库单，逐张核对本单的完整出库记录与原任务保存的数量。
        List<WmsOutboundDeliveryProduct> products = outboundProducts.listByBillIds(contexts.stream()
                .map(InvoiceOutboundSagaContext::getOutboundBillId).toList());
        List<WmsOutboundDeliveryProductSku> skus = outboundSkus.selectSkuByProductIds(products.stream()
                .map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList());
        Map<Long, List<WmsOutboundDeliveryProduct>> byBill = products.stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProduct::getBillId));
        List<OutboundExecutionInventoryRespDto> selected = new ArrayList<>();
        for (InvoiceOutboundSagaContext context : contexts) {
            List<WmsOutboundDeliveryProduct> batch = byBill.getOrDefault(context.getOutboundBillId(), List.of());
            Set<Long> ids = batch.stream().map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).collect(Collectors.toSet());
            List<OutboundExecutionInventoryRespDto> actual = facts.stream().filter(fact -> fact.getExecutionBill() != null
                    && Objects.equals(fact.getExecutionBill().getExecutionBillId(), context.getOutboundBillId())).toList();
            verifyQuantities(context, actual, skus.stream().filter(sku -> ids.contains(sku.getOutboundDeliveryProductId())).toList(), batch);
            selected.addAll(actual);
        }
        // 2. 所有旧出库单共用供货计划的剩余可分摊数量，避免多次重复分配同一份余量。
        List<InvoiceOutboundQuantityLine> lines = attribute(selected.stream()
                .sorted(Comparator.comparing(OutboundExecutionInventoryRespDto::getAllocationDetailId)).toList(), skus);
        Map<Long, Long> billBySku = new HashMap<>();
        products.forEach(product -> skus.stream()
                .filter(sku -> Objects.equals(sku.getOutboundDeliveryProductId(), product.getOutboundDeliveryProductId()))
                .forEach(sku -> billBySku.put(sku.getOutboundDeliveryProductSkuId(), product.getBillId())));
        return lines.stream().collect(Collectors.groupingBy(line -> billBySku.get(line.outboundSkuId())));
    }

    /**
     * 批量更新原出库单的实际标品和赠品分类，不改总出库数量及来源产品行ID。
     *
     * @param lines 已核对的本张出库单标品、赠品数量及原来源行ID
     */
    public void saveCategories(List<InvoiceOutboundQuantityLine> lines) {
        Map<Long, List<InvoiceOutboundQuantityLine>> bySku = lines.stream()
                .collect(Collectors.groupingBy(InvoiceOutboundQuantityLine::outboundSkuId));
        List<WmsOutboundDeliveryProductSku> skus = outboundSkus.listByIds(bySku.keySet());
        if (skus.size() != bySku.size()) {
            throw invalid("原出库 SKU 已不存在", bySku.keySet());
        }
        for (WmsOutboundDeliveryProductSku sku : skus) {
            List<InvoiceOutboundQuantityLine> quantities = bySku.getOrDefault(sku.getOutboundDeliveryProductSkuId(), List.of());
            sku.setNormalQuantity(sum(quantities, InvoiceOutboundQuantityLine::normal));
            sku.setGiveawayQuantity(sum(quantities, InvoiceOutboundQuantityLine::giveaway));
        }
        outboundSkus.updateBatchById(skus);
    }

    private List<OutboundExecutionInventoryRespDto> queryFacts(InvoiceOutboundSagaContext context,
                                                               List<WmsOutboundDeliveryProduct> products) {
        if (products.isEmpty()) {
            throw invalid("出库产品为空", context.getOutboundBillId());
        }
        Map<Long, BusinessBillInfoDto> sources = new LinkedHashMap<>();
        for (WmsOutboundDeliveryProduct product : products) {
            BusinessBillInfoDto bill = new BusinessBillInfoDto();
            bill.setBusinessBillType(product.getSaleOrderType());
            bill.setBusinessBillId(product.getSaleOrderId());
            sources.put(product.getSaleOrderId(), bill);
        }
        OutboundExecutionInventoryBatchQueryReqDto query = new OutboundExecutionInventoryBatchQueryReqDto();
        query.setOrgId(context.getOrgId());
        query.setSourceBills(new ArrayList<>(sources.values()));
        ExecutionBillInfoDto execution = new ExecutionBillInfoDto();
        execution.setExecutionBillType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
        execution.setExecutionBillId(context.getOutboundBillId());
        query.setExecutionBill(execution);
        query.setIncludeClosed(true);
        return inventoryQuery.outboundExecutionInventoryBatchQuery(query).stream()
                .filter(fact -> AmountUtil.add(fact.getOutboundQty()).signum() > 0)
                .sorted(Comparator.comparing(OutboundExecutionInventoryRespDto::getAllocationDetailId)).toList();
    }

    private void verifyQuantities(InvoiceOutboundSagaContext context, List<OutboundExecutionInventoryRespDto> facts,
                                  List<WmsOutboundDeliveryProductSku> skus, List<WmsOutboundDeliveryProduct> products) {
        Map<Long, WmsOutboundDeliveryProduct> productMap = products.stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId, Function.identity()));
        Set<String> identities = context.getExpectedLines().stream().map(line -> line.getSourceLineId() + ":"
                + line.getExecutionLineId() + ":" + line.getPdId() + ":" + line.getSkuPdId() + ":" + line.getWarehouseType())
                .collect(Collectors.toSet());
        Map<String, BigDecimal> actual = new HashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            WmsOutboundDeliveryProduct product = productMap.get(fact.getExecutionLineId());
            if (fact.getExecutionBill() == null
                    || !Objects.equals(fact.getExecutionBill().getExecutionBillId(), context.getOutboundBillId())
                    || !Objects.equals(fact.getExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())
                    || fact.getSourceBill() == null || fact.getSourceLineId() == null || fact.getAllocationExecutionLineId() == null
                    || product == null || !Objects.equals(product.getSaleOrderId(), fact.getSourceBill().getBusinessBillId())
                    || !Objects.equals(product.getSaleOrderType(), fact.getSourceBill().getBusinessBillType())
                    || !identities.contains(fact.getSourceLineId() + ":" + fact.getExecutionLineId() + ":"
                    + fact.getPdId() + ":" + fact.getSkuPdId() + ":" + fact.getWarehouseType())) {
                throw invalid("WMS 出库身份不完整或不属于本张单据", context.getOutboundBillId());
            }
            actual.merge(key(fact.getExecutionLineId(), fact.getSkuPdId()), fact.getOutboundQty(), BigDecimal::add);
        }
        Map<String, BigDecimal> expected = new HashMap<>();
        context.getExpectedLines().forEach(line -> expected.merge(key(line.getExecutionLineId(), line.getSkuPdId()),
                line.getExpectedQuantity(), BigDecimal::add));
        Map<String, BigDecimal> planned = skus.stream().collect(Collectors.toMap(
                sku -> key(sku.getOutboundDeliveryProductId(), sku.getSkuPdId()), sku -> AmountUtil.add(sku.getSendNum())));
        if (actual.isEmpty() || !actual.keySet().equals(expected.keySet()) || !actual.keySet().equals(planned.keySet())
                || actual.entrySet().stream().anyMatch(entry -> entry.getValue().compareTo(expected.get(entry.getKey())) != 0
                || entry.getValue().compareTo(planned.get(entry.getKey())) != 0)) {
            throw invalid("本张出库事实、冻结数量与出库 SKU 数量不一致", context.getOutboundBillId());
        }
    }

    private List<InvoiceOutboundQuantityLine> attribute(List<OutboundExecutionInventoryRespDto> facts,
                                                       List<WmsOutboundDeliveryProductSku> skus) {
        List<Long> saleIds = facts.stream().map(fact -> fact.getSourceBill().getBusinessBillId()).distinct().toList();
        List<BizSupplyPlanBase> plans = supplyProcess.list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .in(BizSupplyPlanBase::getSourceOrderId, saleIds)
                .eq(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .orderByAsc(BizSupplyPlanBase::getSubmitDate).orderByAsc(BizSupplyPlanBase::getId));
        if (plans.isEmpty()) {
            throw invalid("找不到已提交的供货计划", saleIds);
        }
        Map<Long, BizSupplyPlanBase> planMap = plans.stream().collect(Collectors.toMap(BizSupplyPlanBase::getId, Function.identity()));
        Map<Long, Integer> order = new HashMap<>();
        for (int index = 0; index < plans.size(); index++) {
            order.put(plans.get(index).getId(), index);
        }
        List<BizSupplyPlanProduct> products = supplyProducts.listBySupplyPlanIdList(plans.stream().map(BizSupplyPlanBase::getId).toList());
        products.sort(Comparator.comparingInt(product -> order.get(product.getSupplyPlanId())));
        Map<OutboundExecutionInventoryRespDto, Long> origins = sourceResolver.resolveFacts(facts);
        Map<String, WmsOutboundDeliveryProductSku> skuMap = skus.stream().collect(Collectors.toMap(
                sku -> key(sku.getOutboundDeliveryProductId(), sku.getSkuPdId()), Function.identity()));
        List<InvoiceOutboundQuantityLine> result = new ArrayList<>();
        // 分摊方法会累计SKU数量，因此使用独立副本并按主键共享剩余量，避免改动查询缓存中的原始数据。
        Map<Long, BizSupplyPlanProductSku> workingSkus = new HashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            List<BizSupplyPlanProductSku> rows = products.stream()
                    .filter(product -> matchesSource(fact, product, planMap.get(product.getSupplyPlanId()), origins.get(fact)))
                    .flatMap(product -> product.getSkuList().stream())
                    .filter(sku -> Objects.equals(sku.getSkuPdId(), fact.getSkuPdId())
                            && Objects.equals(sku.getStockUp(), fact.getStockUpType()))
                    .map(sku -> workingSkus.computeIfAbsent(sku.getProductSkuId(),
                            ignored -> BeanUtil.copyProperties(sku, BizSupplyPlanProductSku.class))).toList();
            attributeFact(fact, rows, skuMap.get(key(fact.getExecutionLineId(), fact.getSkuPdId())), result);
        }
        return result;
    }

    private boolean matchesSource(OutboundExecutionInventoryRespDto fact, BizSupplyPlanProduct product,
                                  BizSupplyPlanBase plan, Long originPlanId) {
        return Objects.equals(product.getPdId(), fact.getPdId())
                && Objects.equals(plan.getSourceOrderId(), fact.getSourceBill().getBusinessBillId())
                && Objects.equals(plan.getSourceOrderType(), fact.getSourceBill().getBusinessBillType())
                && (BizPdStockUpEnum.repertoryStockUp().contains(fact.getStockUpType())
                || Objects.equals(plan.getId(), originPlanId));
    }

    private void attributeFact(OutboundExecutionInventoryRespDto fact, List<BizSupplyPlanProductSku> rows,
                               WmsOutboundDeliveryProductSku outboundSku, List<InvoiceOutboundQuantityLine> result) {
        Map<Long, BigDecimal> normalBefore = new HashMap<>();
        Map<Long, BigDecimal> giftBefore = new HashMap<>();
        rows.forEach(row -> {
            normalBefore.put(row.getProductSkuId(), AmountUtil.add(row.getNormalOutboundQuantity()));
            giftBefore.put(row.getProductSkuId(), AmountUtil.add(row.getGiveawayOutboundQuantity()));
        });
        OrderQuantityTransmissionVo.PdNum quantity = new OrderQuantityTransmissionVo.PdNum();
        quantity.setPdId(fact.getPdId());
        quantity.setSkuPdId(fact.getSkuPdId());
        quantity.setStockUp(fact.getStockUpType());
        quantity.setNormalQuantity(fact.getOutboundQty());
        quantity.setGiveawayQuantity(BigDecimal.ZERO);
        supplyProcess.attributeShippingQuantity(fact.getSourceBill().getBusinessBillId(), quantity, rows, new ArrayList<>());
        for (BizSupplyPlanProductSku row : rows) {
            BigDecimal normal = AmountUtil.add(row.getNormalOutboundQuantity()).subtract(normalBefore.get(row.getProductSkuId()));
            BigDecimal gift = AmountUtil.add(row.getGiveawayOutboundQuantity()).subtract(giftBefore.get(row.getProductSkuId()));
            if (normal.add(gift).signum() > 0) {
                result.add(new InvoiceOutboundQuantityLine(fact.getSourceBill().getBusinessBillType(),
                        fact.getSourceBill().getBusinessBillId(), fact.getSourceLineId(), row.getProductId(), row.getProductSkuId(),
                        outboundSku.getOutboundDeliveryProductSkuId(), fact.getAllocationExecutionLineId(),
                        fact.getSkuPdId(), fact.getStockUpType(), normal, gift));
            }
        }
    }

    /**
     * 按本张出库记录保存的原产品行及标品、赠品分类，累计或扣回出库数量；冲销时不重新分摊。
     * 调用方须取得销售订单锁，数量更新和任务步骤成功状态在同一事务提交。
     *
     * @param lines 已确定的原销售产品行、供货计划行及标品赠品数量
     * @param reverse 是否扣回
     */
    public void apply(List<InvoiceOutboundQuantityLine> lines, boolean reverse) {
        if (lines.isEmpty()) {
            return;
        }
        // 1. 批量更新供货计划SKU和产品合计，两者使用相同的本次增减数量。
        updateSupply(lines, reverse);
        // 2. 使用WMS返回的原销售产品行ID更新销售数量；同一产品有多行时，不能仅凭产品ID猜测如何分摊。
        updateDomestic(lines.stream().filter(line -> Objects.equals(line.saleType(),
                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())).toList(), reverse);
        updateExport(lines.stream().filter(line -> Objects.equals(line.saleType(),
                BizSourceBillTypeEnum.EXPORT_ORDER.getValue())).toList(), reverse);
    }

    private void updateSupply(List<InvoiceOutboundQuantityLine> lines, boolean reverse) {
        Map<Long, List<InvoiceOutboundQuantityLine>> bySku = lines.stream()
                .collect(Collectors.groupingBy(InvoiceOutboundQuantityLine::supplySkuId));
        List<BizSupplyPlanProductSku> skus = supplySkus.listByIds(bySku.keySet());
        if (skus.size() != bySku.size()) {
            throw invalid("原供货 SKU 已不存在", bySku.keySet());
        }
        for (BizSupplyPlanProductSku sku : skus) {
            List<InvoiceOutboundQuantityLine> delta = bySku.get(sku.getProductSkuId());
            sku.setNormalOutboundQuantity(adjust(sku.getNormalOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::normal), reverse));
            sku.setGiveawayOutboundQuantity(adjust(sku.getGiveawayOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::giveaway), reverse));
        }
        Map<Long, List<InvoiceOutboundQuantityLine>> byProduct = lines.stream()
                .collect(Collectors.groupingBy(InvoiceOutboundQuantityLine::supplyProductId));
        List<BizSupplyPlanProduct> products = supplyProducts.listByIds(byProduct.keySet());
        if (products.size() != byProduct.size()) {
            throw invalid("原供货产品已不存在", byProduct.keySet());
        }
        for (BizSupplyPlanProduct product : products) {
            List<InvoiceOutboundQuantityLine> delta = byProduct.get(product.getProductId());
            product.setNormalOutboundQuantity(adjust(product.getNormalOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::normal), reverse));
            product.setGiveawayOutboundQuantity(adjust(product.getGiveawayOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::giveaway), reverse));
        }
        supplySkus.updateBatchById(skus);
        supplyProducts.updateBatchById(products);
    }

    private void updateDomestic(List<InvoiceOutboundQuantityLine> lines, boolean reverse) {
        if (lines.isEmpty()) {
            return;
        }
        Map<Long, List<InvoiceOutboundQuantityLine>> grouped = lines.stream()
                .collect(Collectors.groupingBy(InvoiceOutboundQuantityLine::saleProductId));
        List<BizDomesticOrderProduct> products = domesticProducts.listByIds(grouped.keySet());
        if (products.size() != grouped.size()) {
            throw invalid("原内销产品行已不存在", grouped.keySet());
        }
        for (BizDomesticOrderProduct product : products) {
            List<InvoiceOutboundQuantityLine> delta = grouped.get(product.getId());
            verifySale(product.getOrderId(), delta);
            product.setNormalOutboundQuantity(adjust(product.getNormalOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::normal), reverse));
            product.setGiveawayOutboundQuantity(adjust(product.getGiveawayOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::giveaway), reverse));
        }
        // 实体中有允许更新为空的字段，必须传入锁内查询的完整产品行，避免只填ID的实体把单价和数量清空。
        domesticProducts.updateBatchById(products);
    }

    private void updateExport(List<InvoiceOutboundQuantityLine> lines, boolean reverse) {
        if (lines.isEmpty()) {
            return;
        }
        Map<Long, List<InvoiceOutboundQuantityLine>> grouped = lines.stream()
                .collect(Collectors.groupingBy(InvoiceOutboundQuantityLine::saleProductId));
        List<BizExportOrderProduct> products = exportProducts.listByIds(grouped.keySet());
        if (products.size() != grouped.size()) {
            throw invalid("原出口产品行已不存在", grouped.keySet());
        }
        for (BizExportOrderProduct product : products) {
            List<InvoiceOutboundQuantityLine> delta = grouped.get(product.getId());
            verifySale(product.getExportOdId(), delta);
            product.setNormalOutboundQuantity(adjust(product.getNormalOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::normal), reverse));
            product.setGiveawayOutboundQuantity(adjust(product.getGiveawayOutboundQuantity(), sum(delta, InvoiceOutboundQuantityLine::giveaway), reverse));
        }
        exportProducts.updateBatchById(products);
    }

    private void verifySale(Long saleId, List<InvoiceOutboundQuantityLine> lines) {
        if (lines.stream().anyMatch(line -> !Objects.equals(line.saleId(), saleId))) {
            throw invalid("出库来源产品不属于原销售单", saleId);
        }
    }

    private BigDecimal adjust(BigDecimal current, BigDecimal delta, boolean reverse) {
        BigDecimal result = reverse ? AmountUtil.add(current).subtract(delta) : AmountUtil.add(current).add(delta);
        if (result.signum() < 0) {
            throw invalid("原出库累计不足以扣回", result);
        }
        return result;
    }

    private BigDecimal sum(List<InvoiceOutboundQuantityLine> lines, Function<InvoiceOutboundQuantityLine, BigDecimal> quantity) {
        return lines.stream().map(quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String key(Long productId, Long skuId) {
        return productId + ":" + skuId;
    }

    private ServiceException invalid(String reason, Object identity) {
        log.error("将本张出库数量记入销售及供货计划失败，identity={}，reason={}", identity, reason);
        return new ServiceException(BusinessCenterErrorCode.E39593);
    }
}
