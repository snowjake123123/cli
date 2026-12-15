package com.huake.erp.business.service.supply;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizDomesticOrderProcessService;
import com.huake.erp.business.service.BizExportOrderProcessService;
import com.huake.erp.business.service.BizGiveawayOrderProcessService;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 供货计划单服务层
 *
 * @author heyangyang
 * @version 1.0
 * @since 2026-05-06
 */
@Service
@Slf4j
public class BizSupplyPlanProcessService extends ServiceImpl<BizSupplyPlanMapper, BizSupplyPlanBase> {

    @Resource
    private BizExportOrderProcessService bizExportOrderProcessService;
    @Resource
    private BizGiveawayOrderProcessService bizGiveawayOrderProcessService;
    @Resource
    private BizDomesticOrderProcessService bizDomesticOrderProcessService;
    @Resource
    private BizSupplyPlanProductService bizSupplyPlanProductService;
    @Resource
    private BizSupplyPlanProductSkuService bizSupplyPlanProductSkuService;
    @Resource
    private BizSupplyPlanOutboundSourceResolver bizSupplyPlanOutboundSourceResolver;

    /**
     * 委外入库入库触发供货计划单的入库数量调整
     *
     * @param transmission 数量调整
     */
    public void sourceOutsourcingReceiptOrder(OrderQuantityTransmissionVo transmission) {
        warehousingOrder(transmission, BizPdStockUpEnum.OUTSOURCING);
    }

    /**
     * 生产入库入库触发供货计划单的入库数量调整
     *
     * @param transmission 数量调整
     */
    public void sourceProductionReceiptOrder(OrderQuantityTransmissionVo transmission) {
        warehousingOrder(transmission, BizPdStockUpEnum.PRODUCTION);
    }

    /**
     * 采购入库触发供货计划单的入库数量调整
     *
     * @param transmission 数量调整
     */
    public void sourcePurchaseReceiptOrder(OrderQuantityTransmissionVo transmission) {
        warehousingOrder(transmission, BizPdStockUpEnum.PURCHASE);
    }

    /**
     * 更新出库数量
     *
     * @param ib 出运计划单基础信息
     * @param vo 数量调整；本批无数量时仅重算销售出运状态
     * @param sourceTraceInvoiceId 来源流水锚定的出运计划单 ID（合并单为根单 ID）
     * @param outboundId 合并出运对应的本次出库单 ID，其他出运可为空
     */
    public void sourceLogisticsShippingOrder(WmsInvoiceBase ib, OrderQuantityTransmissionVo vo,
                                             Long sourceTraceInvoiceId, Long outboundId) {
        log.debug("开始回写销售出运，invoiceId={}，saleId={}", ib.getInvoiceId(), ib.getSaleId());
        // 1. TX-213：母单完成仍需刷新零量子单对应的销售状态，不能因无数量而被销售回调提前跳过。
        if (CollUtil.isEmpty(vo.getPdNums())) {
            BizSourceOrderLockUtil.executeWithSourceLocks(Collections.singletonList(ib.getSourceOrderId()),
                    () -> refreshShippingOrderStatus(ib));
            log.info("本批无发货数量，已重算销售出运状态，invoiceId={}，saleId={}", ib.getInvoiceId(), ib.getSaleId());
            return;
        }
        // 2. 供货计划单数量调整（拆单后多张计划单，按入库源链/提交时间归属）；
        // 与供货计划单提交/撤回互斥，避免出库回写与拆单/撤回并发产生数量错乱
        BizSourceOrderLockUtil.executeWithSourceLocks(Collections.singletonList(ib.getSourceOrderId()),
                () -> updateBizSupplyProductSkuShippingQuantify(ib, vo, sourceTraceInvoiceId, outboundId));

        // 3. 销售订单数量调整
        List<OrderQuantityTransmissionVo.PdNum> pdNums = Lists.newArrayList();
        Map<Long, List<OrderQuantityTransmissionVo.PdNum>> pdIdMap = vo.getPdNums().stream()
                .collect(Collectors.groupingBy(OrderQuantityTransmissionVo.PdNum::getPdId));
        for (Map.Entry<Long, List<OrderQuantityTransmissionVo.PdNum>> entry : pdIdMap.entrySet()) {
            OrderQuantityTransmissionVo.PdNum pdNum = new OrderQuantityTransmissionVo.PdNum();
            pdNum.setPdId(entry.getKey());
            // 标品数量
            BigDecimal qualifiedNum = entry.getValue().stream()
                    .map(OrderQuantityTransmissionVo.PdNum::getNormalQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            pdNum.setNormalQuantity(qualifiedNum);
            // 赠品数量
            BigDecimal giveawayQuantity = entry.getValue().stream()
                    .map(OrderQuantityTransmissionVo.PdNum::getGiveawayQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            pdNum.setGiveawayQuantity(giveawayQuantity);
            pdNums.add(pdNum);
        }
        vo.setPdNums(pdNums);
        // 调用销售订单更新接口
        if (NumberUtil.equals(ib.getSaleType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            // 出口订单
            bizExportOrderProcessService.sourceLogisticsShippingOrder(vo);
        }
        if (NumberUtil.equals(ib.getSaleType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            // 内销订单
            bizDomesticOrderProcessService.sourceLogisticsShippingOrder(vo);
        }
//        if (NumberUtil.equals(ib.getSaleType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
//            // 赠品订单
//            bizGiveawayOrderProcessService.sourceLogisticsShippingOrder(vo);
//        }
    }

    /**
     * 只重算销售订单出运状态，不调整数量。出库完成、冲销或合并零量子单刷新时，在销售订单锁内调用。
     *
     * @param ib 出运计划单基础信息
     */
    public void refreshShippingOrderStatus(WmsInvoiceBase ib) {
        // 调用销售订单出运状态重算接口
        if (NumberUtil.equals(ib.getSaleType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            // 出口订单
            bizExportOrderProcessService.refreshShipmentStatus(ib.getSaleId());
        }
        if (NumberUtil.equals(ib.getSaleType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            // 内销订单
            bizDomesticOrderProcessService.refreshShipmentStatus(ib.getSaleId());
        }
    }

    /**
     * 将实际出库数量归属到已完成的供货计划，并填入实际标品、赠品数量供销售回写。
     * 专项备货按本次出库事实或出运计划的入库源链定位，库存按供货计划提交时间顺序分摊。
     *
     * @param ib           出运计划单
     * @param transmission 出库数量调整
     * @param sourceTraceInvoiceId 来源流水锚定的出运计划单 ID（合并单为根单 ID）
     * @param outboundId 合并销售出运对应的本次出库单 ID，其他出运可为空
     * @throws ServiceException 供货计划归属或数量核对失败
     */
    public void updateBizSupplyProductSkuShippingQuantify(WmsInvoiceBase ib,
                                                          OrderQuantityTransmissionVo transmission,
                                                          Long sourceTraceInvoiceId,
                                                          Long outboundId) {
        log.debug("开始将本张出库数量分摊到对应供货计划，invoiceId={}，sourceOrderId={}", ib.getInvoiceId(), ib.getSourceOrderId());
        Long sourceOrderId = ib.getSourceOrderId();
        // 1. 只读取已提交并完成审批的供货计划，草稿不分摊实际出库数量。
        List<BizSupplyPlanBase> supplyPlanBaseList = listSupplyPlanBase(sourceOrderId).stream()
                .filter(plan -> BizOrderStatusEnum.COMPLETED.getValue().equals(plan.getStatus()))
                .toList();
        if (CollUtil.isEmpty(supplyPlanBaseList) || CollUtil.isEmpty(transmission.getPdNums())) {
            return;
        }
        List<Long> planIds = supplyPlanBaseList.stream().map(BizSupplyPlanBase::getId).toList();
        // 必须走join查询：skuPdId 在实体上是 @TableField(exist=false)，MP普通查询取不到（恒为null会导致归属键匹配失败）
        List<BizSupplyPlanProduct> supplyPlanProductList = bizSupplyPlanProductService.listBySupplyPlanIdList(planIds);
        List<BizSupplyPlanProductSku> allSkuList = supplyPlanProductList.stream()
                .flatMap(product -> CollUtil.emptyIfNull(product.getSkuList()).stream()).toList();
        if (CollUtil.isEmpty(allSkuList)) {
            return;
        }
        Map<Long, BizSupplyPlanProduct> productMap = supplyPlanProductList.stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId, Function.identity(), (v1, v2) -> v1));
        // 计划单id -> 排序位（提交时间正序）
        Map<Long, Integer> planOrderMap = new HashMap<>();
        for (int i = 0; i < supplyPlanBaseList.size(); i++) {
            planOrderMap.put(supplyPlanBaseList.get(i).getId(), i);
        }
        // skuKey -> 该键下按计划单顺序排列的sku行
        Map<String, List<BizSupplyPlanProductSku>> skuRowMap = new HashMap<>();
        for (BizSupplyPlanProductSku sku : allSkuList) {
            BizSupplyPlanProduct product = productMap.get(sku.getProductId());
            if (Objects.isNull(product)) {
                continue;
            }
            skuRowMap.computeIfAbsent(getSkuIdStockUpKey(sku.getSkuPdId(), sku.getStockUp()), k -> Lists.newArrayList()).add(sku);
        }
        skuRowMap.values().forEach(rows -> rows.sort(Comparator.comparingInt(
                row -> planOrderMap.getOrDefault(Optional.ofNullable(productMap.get(row.getProductId()))
                        .map(BizSupplyPlanProduct::getSupplyPlanId).orElse(null), Integer.MAX_VALUE))));
        Map<Long, List<Long>> chainPlanMap = outboundId == null
                ? queryChainPlanOrderMap(ib, sourceTraceInvoiceId, supplyPlanBaseList) : Collections.emptyMap();
        Map<String, Map<Long, BigDecimal>> outboundPlanQuantities = outboundId == null ? Collections.emptyMap()
                : bizSupplyPlanOutboundSourceResolver.resolveOutboundFacts(
                ib.getOrgId(), ib.getSaleType(), ib.getSaleId(), outboundId);
        List<BizSupplyPlanProductSku> updateSkuList = Lists.newArrayList();
        for (OrderQuantityTransmissionVo.PdNum pdNum : transmission.getPdNums()) {
            BigDecimal pdNormal = Optional.ofNullable(pdNum.getNormalQuantity()).orElse(BigDecimal.ZERO);
            BigDecimal pdGiveaway = Optional.ofNullable(pdNum.getGiveawayQuantity()).orElse(BigDecimal.ZERO);
            boolean repertoryLine = BizPdStockUpEnum.repertoryStockUp().contains(pdNum.getStockUp());
            // 本次出库为0的行无需归属
            if (pdNormal.compareTo(BigDecimal.ZERO) <= 0 && pdGiveaway.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            List<BizSupplyPlanProductSku> rows = skuRowMap.get(getSkuIdStockUpKey(pdNum.getSkuPdId(), pdNum.getStockUp()));
            if (CollUtil.isEmpty(rows)) {
                throwAttributionError(sourceOrderId, pdNum, "已提交计划单中找不到与出库明细行匹配的sku行（skuPdId+备货方式）");
            }
            Map<Long, BigDecimal> factPlanQuantities =
                    outboundPlanQuantities.get(getSkuIdStockUpKey(pdNum.getSkuPdId(), pdNum.getStockUp()));
            if (outboundId != null && !repertoryLine) {
                attributeOutboundPlanQuantities(sourceOrderId, pdNum, rows, productMap, factPlanQuantities, updateSkuList);
                continue;
            }
            List<BizSupplyPlanProductSku> orderedRows;
            if (repertoryLine) {
                // 库存线：按计划单提交时间正序依次填充
                orderedRows = rows;
            } else {
                // 采购/生产/委外线：只能归属到入库源链定位到的供货计划单，定位不到直接报错（不兜底，避免数据错乱）
                List<Long> chainPlanIds = chainPlanMap.getOrDefault(pdNum.getSkuPdId(), Collections.emptyList());
                if (CollUtil.isEmpty(chainPlanIds)) {
                    throwAttributionError(sourceOrderId, pdNum, "出库流水的入库源链未定位到供货计划单");
                }
                orderedRows = rows.stream()
                        .filter(row -> chainPlanIds.contains(Optional.ofNullable(productMap.get(row.getProductId()))
                                .map(BizSupplyPlanProduct::getSupplyPlanId).orElse(null)))
                        .sorted(Comparator.comparingInt(row -> chainPlanIds.indexOf(Optional.ofNullable(productMap.get(row.getProductId()))
                                .map(BizSupplyPlanProduct::getSupplyPlanId).orElse(-1L))))
                        .toList();
                if (CollUtil.isEmpty(orderedRows)) {
                    throwAttributionError(sourceOrderId, pdNum, "源链定位的供货计划单（" + chainPlanIds + "）下无该sku行");
                }
            }
            // 出运只填写总量；类别由实际来源计划的剩余标品、赠品容量确定。
            attributeShippingQuantity(sourceOrderId, pdNum, orderedRows, updateSkuList);
        }
        if (CollUtil.isEmpty(updateSkuList)) {
            return;
        }
        // 2. 在同一事务批量保存供货计划的标品、赠品出库量，销售订单使用同一份分摊结果。
        int updatedSkuCount = saveShippingQuantities(allSkuList, updateSkuList);
        log.info("出库数量已记入对应供货计划，invoiceId={}，skuCount={}", ib.getInvoiceId(), updatedSkuCount);
    }

    /**
     * 按 SKU 主键去重保存累计出库量，再汇总保存供货产品的累计出库量。
     */
    private int saveShippingQuantities(List<BizSupplyPlanProductSku> allSkuList,
                                       List<BizSupplyPlanProductSku> updateSkuList) {
        Map<Long, BizSupplyPlanProductSku> distinctUpdateMap = new LinkedHashMap<>();
        updateSkuList.forEach(sku -> distinctUpdateMap.put(sku.getProductSkuId(), sku));
        Set<Long> updateProductIds = new HashSet<>();
        List<BizSupplyPlanProductSku> skuUpdates = new ArrayList<>();
        for (BizSupplyPlanProductSku sku : distinctUpdateMap.values()) {
            BizSupplyPlanProductSku update = new BizSupplyPlanProductSku();
            update.setProductSkuId(sku.getProductSkuId());
            update.setNormalOutboundQuantity(sku.getNormalOutboundQuantity());
            update.setGiveawayOutboundQuantity(sku.getGiveawayOutboundQuantity());
            skuUpdates.add(update);
            updateProductIds.add(sku.getProductId());
        }
        bizSupplyPlanProductSkuService.updateBatchById(skuUpdates);
        Map<Long, List<BizSupplyPlanProductSku>> skuByProductMap = allSkuList.stream()
                .filter(sku -> Objects.nonNull(sku.getProductId()))
                .collect(Collectors.groupingBy(BizSupplyPlanProductSku::getProductId));
        List<BizSupplyPlanProduct> productUpdates = new ArrayList<>();
        for (Long productId : updateProductIds) {
            List<BizSupplyPlanProductSku> productSkus = skuByProductMap.getOrDefault(productId, Collections.emptyList());
            BizSupplyPlanProduct update = new BizSupplyPlanProduct();
            update.setProductId(productId);
            update.setNormalOutboundQuantity(productSkus.stream().map(BizSupplyPlanProductSku::getNormalOutboundQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            update.setGiveawayOutboundQuantity(productSkus.stream().map(BizSupplyPlanProductSku::getGiveawayOutboundQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
            productUpdates.add(update);
        }
        bizSupplyPlanProductService.updateBatchById(productUpdates);
        return skuUpdates.size();
    }

    /**
     * 在指定供货来源范围内，先分摊到标品，再分摊到赠品；只修改内存数据，由调用方取得销售订单锁后批量保存。
     *
     * @param sourceOrderId 来源订单
     * @param pdNum 本次实际出库总量，方法将填入分摊后的标品和赠品数量
     * @param orderedRows 已按来源筛选并排序的供货计划SKU行
     * @param updates 被修改的 SKU
     */
    public void attributeShippingQuantity(Long sourceOrderId, OrderQuantityTransmissionVo.PdNum pdNum,
                                           List<BizSupplyPlanProductSku> orderedRows,
                                           List<BizSupplyPlanProductSku> updates) {
        BigDecimal total = AmountUtil.add(pdNum.getNormalQuantity(), pdNum.getGiveawayQuantity());
        BigDecimal normal = attributeShippingQuantity(sourceOrderId, pdNum, total, orderedRows, updates);
        pdNum.setNormalQuantity(normal);
        pdNum.setGiveawayQuantity(total.subtract(normal));
    }

    private BigDecimal attributeShippingQuantity(Long sourceOrderId, OrderQuantityTransmissionVo.PdNum pdNum,
                                                  BigDecimal total, List<BizSupplyPlanProductSku> orderedRows,
                                                  List<BizSupplyPlanProductSku> updates) {
        BigDecimal remaining = total;
        BigDecimal normal = BigDecimal.ZERO;
        for (BizSupplyPlanProductSku row : orderedRows) {
            BigDecimal outbound = AmountUtil.add(row.getNormalOutboundQuantity());
            BigDecimal add = remaining.min(AmountUtil.add(row.getSkuNormalQuantity()).subtract(outbound).max(BigDecimal.ZERO));
            if (add.signum() > 0) {
                row.setNormalOutboundQuantity(outbound.add(add));
                updates.add(row);
                normal = normal.add(add);
                remaining = remaining.subtract(add);
            }
        }
        for (BizSupplyPlanProductSku row : orderedRows) {
            BigDecimal outbound = AmountUtil.add(row.getGiveawayOutboundQuantity());
            BigDecimal add = remaining.min(AmountUtil.add(row.getSkuGiveawayQuantity()).subtract(outbound).max(BigDecimal.ZERO));
            if (add.signum() > 0) {
                row.setGiveawayOutboundQuantity(outbound.add(add));
                updates.add(row);
                remaining = remaining.subtract(add);
            }
        }
        if (remaining.signum() > 0) {
            throwAttributionError(sourceOrderId, pdNum, "出库量超出来源可归属总量，未归属数量=" + remaining);
        }
        return normal;
    }

    /**
     * 出库归属异常（链定位不到或归属不完备），先输出排查上下文（E39593 文案对使用者是"联系管理员"，
     * 日志里的定位信息是管理员排查依据），再抛出中断，避免静默兜底导致数据错乱
     *
     * @param sourceOrderId 源单id
     * @param pdNum         归属失败的出库明细行
     * @param reason        定位失败原因
     */
    private void throwAttributionError(Long sourceOrderId, OrderQuantityTransmissionVo.PdNum pdNum, String reason) {
        log.error("供货计划单出库数量归属异常, sourceOrderId = {}, skuPdId = {}, stockUp = {}, "
                        + "出库标品 = {}, 出库赠品 = {}, 原因: {}",
                sourceOrderId, pdNum.getSkuPdId(), pdNum.getStockUp(),
                pdNum.getNormalQuantity(), pdNum.getGiveawayQuantity(), reason);
        throw new ServiceException(BusinessCenterErrorCode.E39593);
    }

    /**
     * 按每张供货计划的实际消耗量分摊本次出库，合计各计划实际标品和赠品数量。
     */
    private void attributeOutboundPlanQuantities(Long sourceOrderId, OrderQuantityTransmissionVo.PdNum pdNum,
                                                  List<BizSupplyPlanProductSku> rows,
                                                  Map<Long, BizSupplyPlanProduct> productMap,
                                                  Map<Long, BigDecimal> factPlanQuantities,
                                                  List<BizSupplyPlanProductSku> updates) {
        if (CollUtil.isEmpty(factPlanQuantities)) {
            throwAttributionError(sourceOrderId, pdNum, "本次出库事实未定位到供货计划");
        }
        BigDecimal requested = AmountUtil.add(pdNum.getNormalQuantity(), pdNum.getGiveawayQuantity());
        BigDecimal actual = factPlanQuantities.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (actual.compareTo(requested) != 0) {
            throwAttributionError(sourceOrderId, pdNum,
                    "供货计划实际出库量与本次出库量不一致，计划出库=" + actual + "、本次出库=" + requested);
        }
        BigDecimal normal = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> fact : factPlanQuantities.entrySet()) {
            List<BizSupplyPlanProductSku> planRows = rows.stream()
                    .filter(row -> Objects.equals(productMap.get(row.getProductId()).getSupplyPlanId(), fact.getKey()))
                    .toList();
            if (CollUtil.isEmpty(planRows)) {
                throwAttributionError(sourceOrderId, pdNum, "实际出库归属的供货计划（" + fact.getKey() + "）下无匹配 SKU 行");
            }
            normal = normal.add(attributeShippingQuantity(sourceOrderId, pdNum, fact.getValue(), planRows, updates));
        }
        pdNum.setNormalQuantity(normal);
        pdNum.setGiveawayQuantity(actual.subtract(normal));
    }

    /**
     * 查询入库源链并按供货计划单提交时间排序（skuPdId -> 供货计划单id列表）
     * 入库源单据类型：11采购入库单->采购线、108生产入库单->生产线、111委外入库单->委外线
     *
     * @param ib                 出运计划单
     * @param sourceTraceInvoiceId 查询源链使用的出运计划单 ID
     * @param supplyPlanBaseList 已提交计划单（提交时间正序）
     * @return skuPdId -> 归属计划单id列表（按提交时间正序）
     */
    private Map<Long, List<Long>> queryChainPlanOrderMap(WmsInvoiceBase ib, Long sourceTraceInvoiceId,
                                                         List<BizSupplyPlanBase> supplyPlanBaseList) {
        Map<Long, List<Long>> result = new HashMap<>();
        Map<Long, Set<Long>> skuPlanMap =
                bizSupplyPlanOutboundSourceResolver.resolve(ib.getOrgId(), sourceTraceInvoiceId);
        if (CollUtil.isEmpty(skuPlanMap)) {
            return result;
        }
        Map<Long, Integer> planOrderMap = new HashMap<>();
        for (int i = 0; i < supplyPlanBaseList.size(); i++) {
            planOrderMap.put(supplyPlanBaseList.get(i).getId(), i);
        }
        skuPlanMap.forEach((skuPdId, planIdSet) -> {
            List<Long> ordered = new ArrayList<>(planIdSet);
            ordered.sort(Comparator.comparingInt(planId -> planOrderMap.getOrDefault(planId, Integer.MAX_VALUE)));
            result.put(skuPdId, ordered);
        });
        return result;
    }

    /**
     * 拆单后一个源单存在多张非作废供货计划单
     *
     * @param sourceOrderId 源单id
     * @return 非作废供货计划单集合（提交时间正序）
     */
    public List<BizSupplyPlanBase> listSupplyPlanBase(Long sourceOrderId) {
        return list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getSourceOrderId, sourceOrderId)
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .orderByAsc(BizSupplyPlanBase::getSubmitDate)
                .orderByAsc(BizSupplyPlanBase::getId));
    }

    /**
     * 产品入库说明
     *
     * @param transmission     入库单据以及入库数量
     * @param bizPdStockUpEnum 备货方式说明
     */
    private void warehousingOrder(OrderQuantityTransmissionVo transmission, BizPdStockUpEnum bizPdStockUpEnum) {
        BizSupplyPlanBase bizSupplyPlanBase = getById(transmission.getId());
        if (Objects.isNull(bizSupplyPlanBase)) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }

        // 要更新的数据
        List<BizSupplyPlanProduct> updateSupplyPlanProductList = Lists.newArrayList();
        List<BizSupplyPlanProductSku> updateSupplyPlanProductSkuList = Lists.newArrayList();

        // 判断是否存在产品信息
        Map<Long, List<OrderQuantityTransmissionVo.PdNum>> productIdMap = transmission.getPdNums().stream().collect(Collectors.groupingBy(OrderQuantityTransmissionVo.PdNum::getPdId));

        // 获取已有的产品数据
        List<BizSupplyPlanProduct> bizSupplyPlanProducts = bizSupplyPlanProductService.listBySupplyPlanIdList(Collections.singletonList(bizSupplyPlanBase.getId()));

        for (BizSupplyPlanProduct product : bizSupplyPlanProducts) {
            List<OrderQuantityTransmissionVo.PdNum> pdNums = productIdMap.get(product.getPdId());
            if (CollUtil.isEmpty(pdNums)) {
                continue;
            }

            Map<Long, BigDecimal> quantityTransMissionMap = pdNums.stream().collect(
                    Collectors.toMap(OrderQuantityTransmissionVo.PdNum::getSkuPdId, OrderQuantityTransmissionVo.PdNum::getNormalQuantity));

            for (BizSupplyPlanProductSku bizSupplyPlanProductSku : product.getSkuList()) {
                BigDecimal warehousingQuantity = quantityTransMissionMap.get(bizSupplyPlanProductSku.getSkuPdId());
                if (!Objects.equals(bizPdStockUpEnum.getStockUp(), bizSupplyPlanProductSku.getStockUp()) || Objects.isNull(warehousingQuantity)) {
                    continue;
                }
                BizSupplyPlanProductSku updateBizSupplyPlanProductSku = new BizSupplyPlanProductSku();
                updateBizSupplyPlanProductSku.setProductSkuId(bizSupplyPlanProductSku.getProductSkuId());
                BigDecimal receiptQuantity = Optional.ofNullable(bizSupplyPlanProductSku.getReceiptQuantity())
                        .orElse(BigDecimal.ZERO).add(Optional.of(warehousingQuantity).orElse(BigDecimal.ZERO));
                updateBizSupplyPlanProductSku.setReceiptQuantity(receiptQuantity);
                bizSupplyPlanProductSku.setReceiptQuantity(receiptQuantity);
                updateSupplyPlanProductSkuList.add(updateBizSupplyPlanProductSku);
            }

            BizSupplyPlanProduct bizSupplyPlanProduct = new BizSupplyPlanProduct();

            BigDecimal receiptQuantity = product.getSkuList().stream().map(BizSupplyPlanProductSku::getReceiptQuantity).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            bizSupplyPlanProduct.setProductId(product.getProductId());
            bizSupplyPlanProduct.setReceiptQuantity(receiptQuantity);
            updateSupplyPlanProductList.add(bizSupplyPlanProduct);
        }

        for (BizSupplyPlanProduct bizSupplyPlanProduct : updateSupplyPlanProductList) {
            LambdaUpdateWrapper<BizSupplyPlanProduct> updateWrapper = new LambdaUpdateWrapper<BizSupplyPlanProduct>()
                    .set(BizSupplyPlanProduct::getReceiptQuantity, bizSupplyPlanProduct.getReceiptQuantity())
                    .eq(BizSupplyPlanProduct::getProductId, bizSupplyPlanProduct.getProductId());
            bizSupplyPlanProductService.update(updateWrapper);
        }

        for (BizSupplyPlanProductSku bizSupplyPlanProductSku : updateSupplyPlanProductSkuList) {
            LambdaUpdateWrapper<BizSupplyPlanProductSku> updateWrapper = new LambdaUpdateWrapper<BizSupplyPlanProductSku>()
                    .set(BizSupplyPlanProductSku::getReceiptQuantity, bizSupplyPlanProductSku.getReceiptQuantity())
                    .eq(BizSupplyPlanProductSku::getProductSkuId, bizSupplyPlanProductSku.getProductSkuId());
            bizSupplyPlanProductSkuService.update(updateWrapper);
        }


        transmission.setId(bizSupplyPlanBase.getSourceOrderId());
        if (Objects.equals(bizSupplyPlanBase.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            //1.内销
            bizDomesticOrderProcessService.sourceProductionReceiptOrder(transmission);
        } else if (Objects.equals(bizSupplyPlanBase.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            //2.外销
            bizExportOrderProcessService.sourceProductionReceiptOrder(transmission);
        } else if (Objects.equals(bizSupplyPlanBase.getSourceOrderType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            //3.赠品
            bizGiveawayOrderProcessService.sourceProductionReceiptOrder(transmission);
        }
    }

    /**
     * skuId的唯一标识
     *
     * @param skuPdId skuPdId
     * @param stockUp 备货方式
     * @return sku key
     */
    private String getSkuIdStockUpKey(Long skuPdId, Integer stockUp) {
        return skuPdId + ":" + stockUp;
    }
}
