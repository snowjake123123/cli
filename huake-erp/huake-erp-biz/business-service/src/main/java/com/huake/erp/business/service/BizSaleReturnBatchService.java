package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizDomesticOrderProductMapper;
import com.huake.erp.business.dao.BizExportOrderProductMapper;
import com.huake.erp.business.dao.BizSaleReturnOrderMapper;
import com.huake.erp.business.dao.BizSaleReturnProductBatchMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.BizSaleReturnProductBatch;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.entity.BizSaleReturnProductSpu;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.BizSaleReturnBatchItemReq;
import com.huake.erp.business.vo.req.BizSaleReturnBatchQueryReq;
import com.huake.erp.business.vo.resp.BizSaleReturnBatchItemResp;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchQueryScopeDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchRespDto;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售退货多来源可退批次的查询、选择持久化和提交校验。
 *
 * @author 杨海生
 * @since 2026-08-21
 */
@Slf4j
@Service
public class BizSaleReturnBatchService
        extends ServiceImpl<BizSaleReturnProductBatchMapper, BizSaleReturnProductBatch> {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private BizSaleReturnOrderMapper saleReturnOrderMapper;
    @Resource
    private BizSaleReturnProductSkuService saleReturnProductSkuService;
    @Resource
    private BizSaleReturnProductSpuService saleReturnProductSpuService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizAfterSalesOrderProductSpuService afterSalesProductSpuService;
    @Resource
    private BizAfterSalesOrderProductSkuService afterSalesProductSkuService;
    @Resource
    private BizDomesticOrderProductMapper domesticOrderProductMapper;
    @Resource
    private BizExportOrderProductMapper exportOrderProductMapper;
    @Resource
    private BizProductSkuSnapshotService skuSnapshotService;
    @Resource
    private BizProductSpuSnapshotService spuSnapshotService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;

    /**
     * 按来源销售订单查询一个 SKU 当前可退的原实际出库批次；批次关闭时合并为 SKU 汇总行，
     * 批次开启时返回逐批次候选。退货单未保存的创建期与已保存单据的编辑态统一使用本入口，
     * 不依赖退货单 ID。
     * 可退数量 = WMS 净实际出库 − 已退，其中已退按该销售订单全部已完成销售退货单的
     * 批次退货数量聚合（不论是否已生成入库实收），不扣其他在途单占用；
     * 批次开启时弹窗不回显本单已选数量，由前端按稳定键用表单数据本地合并；关闭时返回 SKU 汇总数量。
     *
     * @param request 来源单据维度的查询条件
     * @return 批次开启时返回批次列表，关闭时返回当前 SKU 汇总行
     */
    public List<BizSaleReturnBatchItemResp> outboundBatches(BizSaleReturnBatchQueryReq request) {
        // 1. 解析销售主体：携带来源售后单时以售后单的源销售订单为准并排除该售后单自身补发行
        SaleSubject subject = subjectOf(request);
        boolean batchEnabled = batchSwitchService.enabled();
        // 2. 按销售主体与产品身份解析出库来源 scope，一次 WMS 实时查询候选
        SaleReturnSourceContext context = resolveScopes(subject, request.getPdId(), request.getSkuPdId());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 弹窗查询时退货单可能尚未保存，WMS 亦不按退货单 ID 过滤，这里传空
        List<SaleReturnableShipmentBatchRespDto> candidates = queryWms(context, user.getOrgId(), null);
        // 3. 已退数量按该销售订单全部已完成退货单聚合覆盖，可退数量同步重算
        overrideReturnedByCompletedOrders(subject, user.getOrgId(), candidates);
        // 4. 批次开启时按批次返回；关闭时只返回当前 SKU 的汇总数量
        List<BizSaleReturnBatchItemResp> result = candidates.stream()
                .map(candidate -> response(candidate, ZERO))
                .toList();
        return batchEnabled ? result : aggregateBatchItems(result);
    }

    /**
     * 按来源销售订单查询一个 SKU 的 WMS 可退批次完整候选（含产品 ID 与批次身份字段），
     * 供历史数据迁移等需要重建批次明细行的服务端链路使用；弹窗场景请使用
     * {@link #outboundBatches(BizSaleReturnBatchQueryReq)} 的收敛映射。
     * 可退数量口径与弹窗一致，以 WMS 实时出库事实为准（净出库-已退，不扣其他在途单占用）。
     *
     * @param request 来源单据维度的查询条件
     * @return WMS 可退批次完整候选列表
     */
    public List<SaleReturnableShipmentBatchRespDto> outboundBatchCandidates(BizSaleReturnBatchQueryReq request) {
        // 1. 解析销售主体：与弹窗查询同口径，携带来源售后单时以其源销售订单为准
        SaleSubject subject = subjectOf(request);
        // 2. 按销售主体与产品身份解析出库来源 scope，一次 WMS 实时查询完整候选
        SaleReturnSourceContext context = resolveScopes(subject, request.getPdId(), request.getSkuPdId());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 迁移重建不依赖退货单 ID 过滤，WMS 查询传空
        return queryWms(context, user.getOrgId(), null);
    }

    /**
     * 解析弹窗查询的销售主体：请求携带来源售后服务单时，加载售后单并以其源销售订单为准，
     * 同时排除该售后单自身的补发行，并与请求的销售订单做一致性校验；
     * 未携带时直接使用请求的销售订单身份。
     *
     * @param request 来源单据维度的查询条件
     * @return 销售主体
     */
    private SaleSubject subjectOf(BizSaleReturnBatchQueryReq request) {
        if (JHLongUtil.isNullOrZero(request.getSourceAfterSalesOrderId())) {
            return new SaleSubject(request.getSaleType(), request.getSaleId(), null);
        }
        BizAfterSalesOrder afterSales = afterSalesOrderService.getById(request.getSourceAfterSalesOrderId());
        if (afterSales == null) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SOURCE_AFTER_SALES_NOT_EXIST);
        }
        if (!Objects.equals(afterSales.getSourceBillType(), request.getSaleType())
                || !Objects.equals(afterSales.getSourceBillId(), request.getSaleId())) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SOURCE_AFTER_SALES_MISMATCH);
        }
        return new SaleSubject(afterSales.getSourceBillType(), afterSales.getSourceBillId(), afterSales.getId());
    }

    /**
     * 详情批次回显与数量刷新：未完成单据实时刷新出库事实；关闭批次时无论单据状态如何，
     * 均按 SKU 汇总 WMS 可退数量。查询失败整体降级为持久化快照，详情查看不受远端可用性影响；
     * 批次开启时已提交单据仍按批次明细表持久化的快照值回显。
     *
     * @param order 销售退货单
     * @param skuRows 整单 SKU 行引用（行 ID + 产品与 SKU 身份）
     * @return 详情批次视图
     */
    public DetailBatchView detailBatchView(BizSaleReturnOrder order, List<SaleReturnSkuRef> skuRows) {
        // 1. 未完成单据或关闭批次详情实时计算出库事实（失败整体降级为空，保持快照口径）
        boolean draft = Objects.equals(order.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue());
        // 关闭批次仍回显数量行，但隐藏系统批次号和外部批次号。
        boolean batchEnabled = batchSwitchService.enabled();
        Map<Long, OutboundQuantities> quantitiesBySkuRowId = new HashMap<>();
        Map<String, SaleReturnableShipmentBatchRespDto> candidatesByBatchKey = Map.of();
        if (draft || !batchEnabled) {
            OutboundFactCandidates facts = outboundFactCandidates(order, skuRows);
            quantitiesBySkuRowId = facts.quantitiesBySkuRowId();
            candidatesByBatchKey = facts.candidatesByBatchKey();
        }
        Map<Long, List<BizSaleReturnBatchItemResp>> batchesBySkuRowId = new LinkedHashMap<>();
        if (CollUtil.isNotEmpty(skuRows)) {
            // 2. 一次装载整单已保存批次行并组装响应：可退数量先取保存时的 WMS 实时可退快照
            Map<String, BizSaleReturnBatchItemResp> respByBatchKey = new HashMap<>();
            selectionsBySku(skuRows.stream().map(SaleReturnSkuRef::skuRowId).toList())
                    .forEach((skuRowId, rows) -> {
                        List<BizSaleReturnBatchItemResp> items = new ArrayList<>();
                        for (BizSaleReturnProductBatch row : rows) {
                            BizSaleReturnBatchItemResp resp = savedBatchResponse(row, batchEnabled);
                            items.add(resp);
                            respByBatchKey.put(batchIdentityKey(row.getPdId(), row.getSkuPdId(),
                                    row.getReturnableBatchKey()), resp);
                        }
                        batchesBySkuRowId.put(skuRowId, items);
                    });
            // 3. 批次开启的未完成单据用实时候选覆盖快照；身份变化未命中时保留持久化快照
            if (draft) {
                candidatesByBatchKey.forEach((key, candidate) -> {
                    BizSaleReturnBatchItemResp resp = respByBatchKey.get(key);
                    if (resp != null) {
                        resp.setWmsReturnableQuantity(positive(candidate.getWmsReturnableQuantity()));
                    }
                });
            }
        }
        if (!batchEnabled && CollUtil.isNotEmpty(skuRows)) {
            // 关闭批次按 SKU 展示，WMS 汇总优先；本地行仅作为远端不可用时的回退快照。
            for (SaleReturnSkuRef ref : skuRows) {
                List<BizSaleReturnBatchItemResp> items = batchesBySkuRowId
                        .getOrDefault(ref.skuRowId(), List.of());
                BizSaleReturnBatchItemResp aggregate = aggregateBatchItems(items).stream()
                        .findFirst().orElseGet(BizSaleReturnBatchItemResp::new);
                OutboundQuantities quantities = quantitiesBySkuRowId.get(ref.skuRowId());
                if (quantities != null) {
                    aggregate.setWmsReturnedQuantity(positive(quantities.returnedTotal()));
                    aggregate.setWmsReturnableQuantity(positive(quantities.netOutbound())
                            .subtract(positive(quantities.returnedTotal())).max(ZERO));
                }
                if (items.isEmpty()) {
                    aggregate.setReturnQuantity(positive(ref.returnsCount()));
                }
                batchesBySkuRowId.put(ref.skuRowId(), List.of(aggregate));
            }
        }
        log.info("销售退货单 {} 详情批次视图组装完成，单据状态 {}，批次回显 {} 行，实时刷新口径 {}",
                order.getId(), order.getBillStatus(), batchesBySkuRowId.values().stream()
                        .mapToLong(List::size).sum(), draft || !batchEnabled);
        return new DetailBatchView(batchesBySkuRowId, quantitiesBySkuRowId);
    }

    /**
     * 详情刷新用：整单一次合并查询各 SKU 行的净实际出库与 WMS 已退合计，
     * 同时产出批次级实时候选索引，供已保存批次行按稳定键回填实时可退数量。
     * 任一环节失败（单行来源解析、WMS 调用）整体降级为空结果，由调用方保留原快照值。
     *
     * @param order 销售退货单
     * @param skuRows 整单 SKU 行引用（行 ID + 产品与 SKU 身份）
     * @return 出库事实候选查询结果
     */
    private OutboundFactCandidates outboundFactCandidates(BizSaleReturnOrder order,
                                                          List<SaleReturnSkuRef> skuRows) {
        Map<Long, OutboundQuantities> result = new HashMap<>();
        Map<String, SaleReturnableShipmentBatchRespDto> candidatesByBatchKey = new HashMap<>();
        // 1. 空引用直接返回；按产品身份归并 SKU 行，同身份共享一次查询结果
        if (CollUtil.isEmpty(skuRows)) {
            return new OutboundFactCandidates(result, candidatesByBatchKey);
        }
        log.debug("销售退货单 {} 刷新出库事实，SKU 行数：{}", order.getId(), skuRows.size());
        Map<ProductIdentity, List<SaleReturnSkuRef>> refsByIdentity = new LinkedHashMap<>();
        for (SaleReturnSkuRef ref : skuRows) {
            refsByIdentity.computeIfAbsent(new ProductIdentity(ref.pdId(), ref.skuPdId()),
                    identity -> new ArrayList<>()).add(ref);
        }
        // 2. 批量解析全部身份的出库来源：销售主体解析失败整体降级，单身份解析失败仅跳过对应行
        ScopeResolution resolution;
        try {
            resolution = resolveScopesBatch(saleSubject(order), new ArrayList<>(refsByIdentity.keySet()));
        } catch (RuntimeException exception) {
            log.warn("销售退货单 {} 出库来源解析失败，数量与批次可退保持快照：{}", order.getId(),
                    exception.getMessage());
            return new OutboundFactCandidates(result, candidatesByBatchKey);
        }
        resolution.failures().forEach((identity, failure) -> refsByIdentity.get(identity).forEach(ref ->
                log.warn("销售退货单 {} SKU 行 {} 出库来源解析失败，数量与批次可退保持快照：{}", order.getId(),
                        ref.skuRowId(), failure.getMessage())));
        // 3. 同单共享销售主体，合并全部成功身份的来源 scope 一次远程查询出库事实
        List<SaleReturnableShipmentBatchQueryScopeDto> scopes = mergedScopes(resolution);
        if (scopes.isEmpty()) {
            return new OutboundFactCandidates(result, candidatesByBatchKey);
        }
        List<SaleReturnableShipmentBatchRespDto> candidates;
        try {
            candidates = queryWms(resolution.subject(), scopes, order.getOrgId(), order.getId());
        } catch (RuntimeException exception) {
            log.warn("销售退货单 {} 出库事实查询失败，数量与批次可退保持快照：{}", order.getId(),
                    exception.getMessage());
            return new OutboundFactCandidates(result, candidatesByBatchKey);
        }
        // 4. 已退数量按该销售订单全部已完成退货单聚合覆盖，可退数量同步重算
        overrideReturnedByCompletedOrders(resolution.subject(), order.getOrgId(), candidates);
        // 5. 候选按批次身份键建立索引；按产品身份聚合净出库与已退合计，回填到各 SKU 行
        candidates.forEach(candidate -> candidatesByBatchKey.put(
                batchIdentityKey(candidate.getPdId(), candidate.getSkuPdId(), candidate.getReturnableBatchKey()),
                candidate));
        Map<ProductIdentity, OutboundQuantities> sums = candidates.stream().collect(Collectors.groupingBy(
                candidate -> new ProductIdentity(candidate.getPdId(), candidate.getSkuPdId()),
                Collectors.collectingAndThen(Collectors.toList(), list -> new OutboundQuantities(
                        list.stream().map(item -> positive(item.getNetActualShipmentQuantity()))
                                .reduce(ZERO, BigDecimal::add),
                        list.stream().map(item -> positive(item.getWmsReturnedQuantity()))
                                .reduce(ZERO, BigDecimal::add)))));
        refsByIdentity.forEach((identity, refs) -> {
            OutboundQuantities quantities = sums.get(identity);
            if (quantities != null) {
                refs.forEach(ref -> result.put(ref.skuRowId(), quantities));
            }
        });
        log.info("销售退货单 {} 出库事实刷新完成，命中 {} 行", order.getId(), result.size());
        return new OutboundFactCandidates(result, candidatesByBatchKey);
    }

    /**
     * 用已完成销售退货单的批次退货数量覆盖候选的已退与可退数量。
     *
     * <p>已退口径为该销售订单下全部已完成（bill_status=3）销售退货单按批次稳定键聚合的
     * 退货数量合计，不论退货是否已生成入库实收；未完成与执行中单据不占用可退数量，
     * 超退由保存与提交校验按同一候选口径拦截。净实际出库仍以 WMS 出库事实为准，
     * 可退数量 = max(净出库 − 已退, 0)；本地聚合查询直接随异常传播。</p>
     *
     * @param subject 销售主体（源头销售订单）
     * @param orgId 组织 ID
     * @param candidates WMS 可退批次候选列表（就地覆盖）
     */
    private void overrideReturnedByCompletedOrders(SaleSubject subject, Long orgId,
                                                   List<SaleReturnableShipmentBatchRespDto> candidates) {
        if (CollUtil.isEmpty(candidates)) {
            return;
        }
        List<String> keys = candidates.stream()
                .map(SaleReturnableShipmentBatchRespDto::getReturnableBatchKey)
                .filter(StringUtils::hasText).distinct().toList();
        if (keys.isEmpty()) {
            return;
        }
        Map<String, BigDecimal> returnedByKeys = baseMapper
                .listCompletedReturnedByKeys(subject.saleType(), subject.saleId(), orgId, keys).stream()
                .collect(Collectors.toMap(BizSaleReturnProductBatch::getReturnableBatchKey,
                        row -> positive(row.getReturnQuantity()), BigDecimal::add));
        if (returnedByKeys.isEmpty()) {
            return;
        }
        for (SaleReturnableShipmentBatchRespDto candidate : candidates) {
            BigDecimal returned = returnedByKeys.get(candidate.getReturnableBatchKey());
            if (returned == null) {
                continue;
            }
            candidate.setWmsReturnedQuantity(returned);
            candidate.setWmsReturnableQuantity(
                    positive(candidate.getNetActualShipmentQuantity()).subtract(returned).max(ZERO));
        }
    }

    /**
     * 全量替换一个 SKU 的批次选择；可退量只采信 WMS 当前出库事实，不扣其他在途单占用。
     * 组织、租户与出库来源一律重读落库单据行，不使用调用方传入的内存对象，
     * 也不依赖登录上下文，供系统在无登录会话下重试保存链路复用。
     *
     * @param billId 销售退货单 ID
     * @param sku SKU 行
     * @param requestedItems 请求的批次选择列表
     * @return 本 SKU 行退货数量合计
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal replaceSelections(Long billId, BizSaleReturnProductSku sku,
                                        List<BizSaleReturnBatchItemReq> requestedItems) {
        // 1. 全量替换：先清空本 SKU 行已有选择，空请求即视为全部取消
        log.debug("销售退货单 {} SKU 行 {} 替换批次选择，请求 {} 项", billId, sku.getId(),
                CollUtil.isEmpty(requestedItems) ? 0 : requestedItems.size());
        remove(new LambdaQueryWrapper<BizSaleReturnProductBatch>()
                .eq(BizSaleReturnProductBatch::getBillProductSkuId, sku.getId()));
        if (!batchSwitchService.enabled()) {
            // 关闭批次只保存 SKU 数量，提交时由服务端 FIFO 重新生成真实批次行。
            return positive(sku.getReturnsCount());
        }
        if (CollUtil.isEmpty(requestedItems)) {
            return ZERO;
        }
        // 2. 重读落库单据行：编辑保存链路的内存对象会被 noChange 置空组织等字段，
        //    WMS 查询的组织与批次行组织/租户必须以数据库为准，避免透传 null 被 WMS 参数校验拒绝
        BizSaleReturnOrder order = requiredOrder(billId);
        Map<String, BigDecimal> requested = aggregateRequested(requestedItems);
        ProductIdentity product = productIdentity(sku);
        List<SaleReturnableShipmentBatchRespDto> candidates = queryContext(order, product);
        // 已退按该销售订单全部已完成退货单聚合覆盖，保存校验与弹窗显示同口径
        overrideReturnedByCompletedOrders(saleSubject(order), order.getOrgId(), candidates);
        Map<String, SaleReturnableShipmentBatchRespDto> candidatesByKey = candidates.stream()
                .collect(Collectors.toMap(SaleReturnableShipmentBatchRespDto::getReturnableBatchKey,
                        Function.identity()));
        Long operatorId = batchOperator(order);
        // 3. 构建选择行并批量保存，返回本 SKU 行退货数量合计
        List<BizSaleReturnProductBatch> rows = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : requested.entrySet()) {
            SaleReturnableShipmentBatchRespDto candidate = candidatesByKey.get(entry.getKey());
            if (candidate == null) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SOURCE_BATCH_NOT_EXIST);
            }
            if (entry.getValue().compareTo(positive(candidate.getWmsReturnableQuantity())) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_BATCH_RETURNABLE_EXCEEDED);
            }
            rows.add(entity(order, sku, candidate, entry.getValue(), operatorId));
        }
        BigDecimal total = rows.stream().map(BizSaleReturnProductBatch::getReturnQuantity)
                .reduce(ZERO, BigDecimal::add);
        saveBatch(rows);
        log.info("销售退货单 {} SKU 行 {} 批次选择已替换，合计退货数量 {}", billId, sku.getId(), total);
        return total;
    }

    /**
     * 解析批次选择行的操作人：优先取当前登录用户；无登录会话（系统重试等场景）时
     * 回退为单据创建人，保证审计字段有值且链路不因缺少登录态而中断。
     *
     * @param order 落库的销售退货单
     * @return 操作人用户 ID
     */
    private Long batchOperator(BizSaleReturnOrder order) {
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            if (user != null && JHLongUtil.isNotNullOrZero(user.getUserId())) {
                return user.getUserId();
            }
        } catch (RuntimeException exception) {
            log.warn("销售退货单 {} 替换批次选择时无登录上下文，操作人回退为单据创建人", order.getId());
        }
        return order.getCreateBy();
    }

    /**
     * 批次关闭组织提交时按最早出库时间先进先出自动补批次选择。
     * 仅给未选批次的 SKU 行补齐退货数量，已保存选择不覆盖；补出的行即普通批次选择行。
     *
     * @param billId 销售退货单 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void autoFillSelectionsWhenBatchDisabled(Long billId) {
        if (batchSwitchService.enabled()) {
            return;
        }
        // 1. 加载单据与全部 SKU 行，一次装载已有选择后筛出退货数量为正且未选批次的待补行
        BizSaleReturnOrder order = requiredOrder(billId);
        List<BizSaleReturnProductSku> skus = saleReturnProductSkuService.list(
                new LambdaQueryWrapper<BizSaleReturnProductSku>().eq(BizSaleReturnProductSku::getBillId, billId));
        Map<Long, List<BizSaleReturnProductBatch>> selectionsBySku = selectionsBySku(
                skus.stream().map(BizSaleReturnProductSku::getId).toList());
        List<BizSaleReturnProductSku> pendingSkus = skus.stream()
                .filter(sku -> selectionsBySku.getOrDefault(sku.getId(), List.of()).isEmpty())
                .filter(sku -> positive(sku.getReturnsCount()).compareTo(ZERO) > 0)
                .toList();
        if (pendingSkus.isEmpty()) {
            log.info("销售退货单 {} 无需自动补批次选择", billId);
            return;
        }
        // 2. 批量解析待补行产品身份与出库来源，合并 scope 一次远程查询候选
        Map<Long, ProductIdentity> identities = productIdentities(pendingSkus);
        ScopeResolution resolution = resolveScopesBatch(saleSubject(order),
                identities.values().stream().distinct().toList());
        strictResolve(resolution);
        List<SaleReturnableShipmentBatchRespDto> candidates = queryWms(resolution.subject(),
                mergedScopes(resolution), order.getOrgId(), order.getId());
        // 已退按该销售订单全部已完成退货单聚合覆盖，自动补批次分配与弹窗显示同口径
        overrideReturnedByCompletedOrders(resolution.subject(), order.getOrgId(), candidates);
        Map<ProductIdentity, List<SaleReturnableShipmentBatchRespDto>> candidatesByIdentity = candidates.stream()
                .collect(Collectors.groupingBy(candidate -> new ProductIdentity(candidate.getPdId(),
                        candidate.getSkuPdId()), LinkedHashMap::new, Collectors.toList()));
        // 3. 候选已按最早实际出库时间升序返回，逐 SKU 先进先出分配可退量，循环外统一批量落库
        Long operatorId = batchOperator(order);
        List<BizSaleReturnProductBatch> rows = new ArrayList<>();
        for (BizSaleReturnProductSku sku : pendingSkus) {
            BigDecimal required = positive(sku.getReturnsCount());
            for (SaleReturnableShipmentBatchRespDto candidate
                    : candidatesByIdentity.getOrDefault(identities.get(sku.getId()), List.of())) {
                if (required.compareTo(ZERO) <= 0) {
                    break;
                }
                BigDecimal available = positive(candidate.getWmsReturnableQuantity());
                if (available.compareTo(ZERO) <= 0) {
                    continue;
                }
                BigDecimal allocated = required.min(available);
                rows.add(entity(order, sku, candidate, allocated, operatorId));
                required = required.subtract(allocated);
            }
            if (required.compareTo(ZERO) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_ACTUAL_SHIPMENT_EXCEEDED);
            }
        }
        saveBatch(rows);
        log.info("销售退货单 {} 自动补齐 {} 个 SKU 行的批次选择", billId, pendingSkus.size());
    }

    /**
     * 提交和审核前按当前 WMS 事实重新验证所有已保存选择。
     *
     * @param billId 销售退货单 ID
     */
    public void validateOrder(Long billId) {
        // 1. 加载单据与全部 SKU 行，一次装载已保存选择，任何行缺批次选择直接终止提交
        BizSaleReturnOrder order = requiredOrder(billId);
        List<BizSaleReturnProductSku> skus = saleReturnProductSkuService.list(
                new LambdaQueryWrapper<BizSaleReturnProductSku>().eq(BizSaleReturnProductSku::getBillId, billId));
        if (skus.isEmpty()) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_PRODUCT_REQUIRED);
        }
        log.debug("销售退货单 {} 校验批次选择，SKU 行数：{}", billId, skus.size());
        Map<Long, List<BizSaleReturnProductBatch>> selectionsBySku = selectionsBySku(
                skus.stream().map(BizSaleReturnProductSku::getId).toList());
        for (BizSaleReturnProductSku sku : skus) {
            if (selectionsBySku.getOrDefault(sku.getId(), List.of()).isEmpty()) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_BATCH_REQUIRED);
            }
        }
        // 2. 批量解析产品身份与出库来源，合并 scope 一次远程查询当前候选
        Map<Long, ProductIdentity> identities = productIdentities(skus);
        ScopeResolution resolution = resolveScopesBatch(saleSubject(order),
                identities.values().stream().distinct().toList());
        strictResolve(resolution);
        List<SaleReturnableShipmentBatchRespDto> candidates = queryWms(resolution.subject(),
                mergedScopes(resolution), order.getOrgId(), order.getId());
        // 已退按该销售订单全部已完成退货单聚合覆盖，提交校验与弹窗显示同口径；
        // 本单提交时状态尚非已完成，聚合不会统计本单自身
        overrideReturnedByCompletedOrders(resolution.subject(), order.getOrgId(), candidates);
        Map<ProductIdentity, Map<String, SaleReturnableShipmentBatchRespDto>> candidatesByIdentity =
                candidates.stream().collect(Collectors.groupingBy(
                        candidate -> new ProductIdentity(candidate.getPdId(), candidate.getSkuPdId()),
                        Collectors.toMap(SaleReturnableShipmentBatchRespDto::getReturnableBatchKey,
                                Function.identity(), (left, right) -> left)));
        // 3. 逐行校验批次身份与可退量并回写 SKU 行退货数量，循环外统一批量更新
        for (BizSaleReturnProductSku sku : skus) {
            Map<String, SaleReturnableShipmentBatchRespDto> candidatesByKey = candidatesByIdentity.getOrDefault(
                    identities.get(sku.getId()), Map.of());
            BigDecimal total = ZERO;
            for (BizSaleReturnProductBatch row : selectionsBySku.get(sku.getId())) {
                SaleReturnableShipmentBatchRespDto candidate = candidatesByKey.get(row.getReturnableBatchKey());
                if (candidate == null || !sameIdentity(row, candidate)) {
                    throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_BATCH_IDENTITY_CHANGED);
                }
                if (positive(row.getReturnQuantity()).compareTo(positive(candidate.getWmsReturnableQuantity())) > 0) {
                    throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_BATCH_RETURNABLE_EXCEEDED);
                }
                total = total.add(positive(row.getReturnQuantity()));
            }
            if (total.compareTo(ZERO) <= 0) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_QUANTITY_POSITIVE_REQUIRED);
            }
            sku.setReturnsCount(total);
        }
        saleReturnProductSkuService.updateBatchById(skus);
        log.info("销售退货单 {} 批次选择校验通过，已刷新 {} 个 SKU 行退货数量", billId, skus.size());
    }

    /**
     * 按单据查询全部批次选择行。
     *
     * @param billId 销售退货单 ID
     * @return 批次选择行列表
     */
    public List<BizSaleReturnProductBatch> listByBill(Long billId) {
        return list(new LambdaQueryWrapper<BizSaleReturnProductBatch>()
                .eq(BizSaleReturnProductBatch::getBillId, billId)
                .eq(BizSaleReturnProductBatch::getDeleteFlag, false)
                .orderByAsc(BizSaleReturnProductBatch::getBillProductSkuId, BizSaleReturnProductBatch::getId));
    }

    /**
     * 按单据删除全部批次选择行。
     *
     * @param billIds 销售退货单 ID 列表
     */
    public void deleteByBillIds(List<Long> billIds) {
        if (CollUtil.isNotEmpty(billIds)) {
            remove(new LambdaQueryWrapper<BizSaleReturnProductBatch>()
                    .in(BizSaleReturnProductBatch::getBillId, billIds));
        }
    }

    private List<SaleReturnableShipmentBatchRespDto> queryContext(BizSaleReturnOrder order,
                                                                   ProductIdentity product) {
        return queryWms(sourceContext(order, product.pdId(), product.skuPdId()),
                order.getOrgId(), order.getId());
    }

    /**
     * 按出库来源上下文执行一次 WMS 可退批次实时查询。
     * 退货单 ID 仅作透传追踪，WMS 查询不使用；弹窗查询退货单可能尚未保存，允许为空。
     *
     * @param context 出库来源上下文
     * @param orgId 组织 ID
     * @param saleReturnOrderId 销售退货单 ID，弹窗创建期查询时为空
     * @return WMS 可退批次候选列表
     */
    private List<SaleReturnableShipmentBatchRespDto> queryWms(SaleReturnSourceContext context,
                                                              Long orgId, Long saleReturnOrderId) {
        return queryWms(new SaleSubject(context.saleType(), context.saleId(), context.excludedAfterSalesId()),
                context.sourceScopes(), orgId, saleReturnOrderId);
    }

    /**
     * 按销售主体与来源 scope 集合执行一次 WMS 可退批次实时查询。
     * 退货单 ID 仅作透传追踪，WMS 查询不使用；弹窗查询退货单可能尚未保存，允许为空。
     *
     * @param subject 销售主体
     * @param scopes 已合并去重的来源 scope 集合
     * @param orgId 组织 ID
     * @param saleReturnOrderId 销售退货单 ID，弹窗创建期查询时为空
     * @return WMS 可退批次候选列表
     */
    private List<SaleReturnableShipmentBatchRespDto> queryWms(SaleSubject subject,
                                                              List<SaleReturnableShipmentBatchQueryScopeDto> scopes,
                                                              Long orgId, Long saleReturnOrderId) {
        SaleReturnableShipmentBatchQueryReqDto request = new SaleReturnableShipmentBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setSaleReturnOrderId(saleReturnOrderId);
        request.setSaleType(subject.saleType());
        request.setSaleId(subject.saleId());
        request.setCurrentSourceAfterSalesOrderId(subject.excludedAfterSalesId());
        request.setSourceScopes(scopes);
        return wmsInvRemoteQueryService.saleReturnableShipmentBatchQuery(request);
    }

    private String scopeKey(SaleReturnableShipmentBatchQueryScopeDto scope) {
        return scope.getBusinessBillType() + ":" + scope.getBusinessBillId() + ":" + scope.getBusinessLineId()
                + ":" + scope.getPdId() + ":" + scope.getSkuPdId();
    }

    /**
     * 解析落库销售退货单一个产品 SKU 的可退出库来源上下文。
     *
     * @param order 销售退货单
     * @param pdId 产品 ID
     * @param skuPdId SKU 产品 ID
     * @return 出库来源上下文
     */
    public SaleReturnSourceContext sourceContext(BizSaleReturnOrder order, Long pdId, Long skuPdId) {
        return resolveScopes(saleSubject(order), pdId, skuPdId);
    }

    /**
     * 解析销售退货链路的源头单据身份，源头即最初的销售订单（内销/出口）。
     *
     * <p>源单为售后服务单时穿透取售后单记录的源销售订单四元组；否则取退货单的销售订单
     * 字段并以源单字段兜底。源头身份为可空附加字段，任何环节缺失时返回 null，
     * 由 WMS 按空处理，不阻断退货入库请求组装。</p>
     *
     * @param order 销售退货单
     * @return 源头销售订单身份，无法解析时返回 null
     */
    public OriginSourceBillInfoDto originSaleOrder(BizSaleReturnOrder order) {
        if (order == null) {
            return null;
        }
        Integer type;
        Long id;
        String code;
        Long creatorId;
        if (Objects.equals(order.getSourceBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSales = afterSalesOrderService.getById(order.getSourceBillId());
            if (afterSales == null) {
                return null;
            }
            type = afterSales.getSourceBillType();
            id = afterSales.getSourceBillId();
            code = afterSales.getSourceBillCode();
            creatorId = afterSales.getSourceCreateBy();
        } else {
            type = order.getSaleType() == null ? order.getSourceBillType() : order.getSaleType();
            id = order.getSaleId() == null ? order.getSourceBillId() : order.getSaleId();
            code = order.getSaleCode() == null ? order.getSourceBillCode() : order.getSaleCode();
            creatorId = order.getSaleCreateBy() == null ? order.getSourceCreateBy() : order.getSaleCreateBy();
        }
        if (type == null || id == null) {
            return null;
        }
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(type);
        originSourceBill.setOriginSourceBillId(id);
        originSourceBill.setOriginSourceBillCode(code);
        originSourceBill.setOriginSourceBillCreatorId(creatorId);
        return originSourceBill;
    }

    /**
     * 按销售主体与产品身份解析可退出库来源 scope：原销售单产品行（正常发货）
     * 加其他售后服务单补发行，排除本单来源售后单；弹窗查询与单据内部查询共用，
     * 保证候选口径一致。
     *
     * @param subject 销售主体
     * @param pdId 产品 ID
     * @param skuPdId SKU 产品 ID
     * @return 出库来源上下文
     */
    private SaleReturnSourceContext resolveScopes(SaleSubject subject, Long pdId, Long skuPdId) {
        ProductIdentity product = new ProductIdentity(pdId, skuPdId);
        ScopeResolution resolution = resolveScopesBatch(subject, List.of(product));
        strictResolve(resolution);
        return new SaleReturnSourceContext(subject.saleType(), subject.saleId(),
                subject.excludedAfterSalesId(), resolution.scopes().get(product));
    }

    /**
     * 按销售主体批量解析多个产品身份的可退出库来源 scope：原销售单产品行一次批量查询，
     * 售后补发行按单据一次装载 SPU 与 SKU 行后内存分组；单身份解析失败不中断批次，
     * 记入失败映射由调用方决定抛出或跳过。
     *
     * @param subject 销售主体
     * @param products 产品身份集合
     * @return 各身份的来源 scope 与失败原因
     */
    private ScopeResolution resolveScopesBatch(SaleSubject subject, List<ProductIdentity> products) {
        // 1. 去重身份后按条件各一次批量装载：原销售单产品行、售后单、售后补发 SPU 与 SKU 行
        List<ProductIdentity> identities = products.stream().distinct().toList();
        if (identities.isEmpty()) {
            return new ScopeResolution(subject, Map.of(), Map.of());
        }
        List<Long> pdIds = identities.stream().map(ProductIdentity::pdId).distinct().toList();
        List<Long> skuPdIds = identities.stream().map(ProductIdentity::skuPdId).distinct().toList();
        Map<Long, List<Long>> saleLinesByPd = saleLinesByPd(subject, pdIds);
        List<BizAfterSalesOrder> afterSalesOrders = afterSalesOrderService
                .getBizAfterSalesOrderBySaleId(subject.saleId(), subject.saleType())
                .stream().filter(afterSales -> !Objects.equals(afterSales.getId(),
                        subject.excludedAfterSalesId())).toList();
        Map<Long, Map<Long, List<BizAfterSalesOrderProductSpu>>> spusByAfterSales =
                afterSalesSpus(afterSalesOrders, pdIds);
        Set<Long> spuIds = spusByAfterSales.values().stream()
                .flatMap(spus -> spus.values().stream().flatMap(List::stream))
                .map(BizAfterSalesOrderProductSpu::getId).collect(Collectors.toSet());
        Map<Long, Map<Long, List<BizAfterSalesOrderProductSku>>> skusBySpu = afterSalesSkus(spuIds, skuPdIds);
        // 2. 逐身份装配 scope：销售单行在前、售后补发行按单据顺序在后，歧义与未命中记入失败映射
        Map<ProductIdentity, List<SaleReturnableShipmentBatchQueryScopeDto>> scopes = new LinkedHashMap<>();
        Map<ProductIdentity, ServiceException> failures = new LinkedHashMap<>();
        for (ProductIdentity product : identities) {
            List<SaleReturnableShipmentBatchQueryScopeDto> result = new ArrayList<>();
            List<Long> saleLines = saleLinesByPd.getOrDefault(product.pdId(), List.of());
            if (saleLines.size() > 1) {
                failures.put(product, new ServiceException(Objects.equals(subject.saleType(),
                        BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                        ? BusinessCenterErrorCode.SALE_RETURN_DOMESTIC_LINE_AMBIGUOUS
                        : BusinessCenterErrorCode.SALE_RETURN_EXPORT_LINE_AMBIGUOUS));
                continue;
            }
            if (saleLines.size() == 1) {
                result.add(scope(subject.saleType(), subject.saleId(), saleLines.get(0), product));
            }
            ServiceException failure = afterSalesScopes(product, afterSalesOrders, spusByAfterSales,
                    skusBySpu, result);
            if (failure == null && result.isEmpty()) {
                failure = new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SOURCE_NOT_FOUND);
            }
            if (failure != null) {
                failures.put(product, failure);
            } else {
                scopes.put(product, result);
            }
        }
        return new ScopeResolution(subject, scopes, failures);
    }

    /**
     * 一次查询原销售单中命中的产品行并按产品 ID 分组；产品 ID 来自关联 SPU 快照列回填。
     *
     * @param subject 销售主体
     * @param pdIds 产品 ID 集合
     * @return 产品 ID 到销售单产品行 ID 列表的映射
     */
    private Map<Long, List<Long>> saleLinesByPd(SaleSubject subject, List<Long> pdIds) {
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        if (Objects.equals(subject.saleType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            for (BizDomesticOrderProduct product : domesticOrderProductMapper
                    .selectProductByOrderPdId(List.of(subject.saleId()), pdIds)) {
                result.computeIfAbsent(product.getPdId(), pd -> new ArrayList<>()).add(product.getId());
            }
            return result;
        }
        if (Objects.equals(subject.saleType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            for (BizExportOrderProduct product : exportOrderProductMapper
                    .selectProductByOrderPdId(List.of(subject.saleId()), pdIds)) {
                result.computeIfAbsent(product.getPdId(), pd -> new ArrayList<>()).add(product.getId());
            }
            return result;
        }
        throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SUBJECT_UNSUPPORTED);
    }

    /**
     * 一次装载售后补发 SPU 行并按售后单与产品 ID 两级分组。
     *
     * @param afterSalesOrders 已排除本单来源售后单的售后单列表
     * @param pdIds 产品 ID 集合
     * @return 售后单 ID 到产品 ID 分组的 SPU 行映射
     */
    private Map<Long, Map<Long, List<BizAfterSalesOrderProductSpu>>> afterSalesSpus(
            List<BizAfterSalesOrder> afterSalesOrders, List<Long> pdIds) {
        List<Long> billIds = afterSalesOrders.stream().map(BizAfterSalesOrder::getId).toList();
        if (billIds.isEmpty() || pdIds.isEmpty()) {
            return Map.of();
        }
        return afterSalesProductSpuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                        .in(BizAfterSalesOrderProductSpu::getBillId, billIds)
                        .in(BizAfterSalesOrderProductSpu::getPdId, pdIds)).stream()
                .collect(Collectors.groupingBy(BizAfterSalesOrderProductSpu::getBillId, LinkedHashMap::new,
                        Collectors.groupingBy(BizAfterSalesOrderProductSpu::getPdId, LinkedHashMap::new,
                                Collectors.toList())));
    }

    /**
     * 一次装载售后补发 SKU 行并按 SPU 行与 SKU 产品 ID 两级分组。
     *
     * @param spuIds 售后补发 SPU 行 ID 集合
     * @param skuPdIds SKU 产品 ID 集合
     * @return SPU 行 ID 到 SKU 产品 ID 分组的 SKU 行映射
     */
    private Map<Long, Map<Long, List<BizAfterSalesOrderProductSku>>> afterSalesSkus(
            Collection<Long> spuIds, List<Long> skuPdIds) {
        if (spuIds.isEmpty() || skuPdIds.isEmpty()) {
            return Map.of();
        }
        return afterSalesProductSkuService.list(new LambdaQueryWrapper<BizAfterSalesOrderProductSku>()
                        .in(BizAfterSalesOrderProductSku::getBillProductSpuId, spuIds)
                        .in(BizAfterSalesOrderProductSku::getSkuPdId, skuPdIds)).stream()
                .collect(Collectors.groupingBy(BizAfterSalesOrderProductSku::getBillProductSpuId,
                        LinkedHashMap::new, Collectors.groupingBy(BizAfterSalesOrderProductSku::getSkuPdId,
                                LinkedHashMap::new, Collectors.toList())));
    }

    /**
     * 装配一个产品身份的售后补发行 scope：按售后单据顺序逐单解析，任一单据出现
     * SPU 或 SKU 歧义即返回该失败并中止装配。
     *
     * @param product 产品身份
     * @param afterSalesOrders 已排除本单来源售后单的售后单列表
     * @param spusByAfterSales 售后单 ID 到产品 ID 分组的 SPU 行映射
     * @param skusBySpu SPU 行 ID 到 SKU 产品 ID 分组的 SKU 行映射
     * @param result 装配中的来源 scope 集合
     * @return 歧义失败原因，无失败返回 null
     */
    private ServiceException afterSalesScopes(ProductIdentity product,
                                              List<BizAfterSalesOrder> afterSalesOrders,
                                              Map<Long, Map<Long, List<BizAfterSalesOrderProductSpu>>> spusByAfterSales,
                                              Map<Long, Map<Long, List<BizAfterSalesOrderProductSku>>> skusBySpu,
                                              List<SaleReturnableShipmentBatchQueryScopeDto> result) {
        for (BizAfterSalesOrder afterSales : afterSalesOrders) {
            List<BizAfterSalesOrderProductSpu> spus = spusByAfterSales
                    .getOrDefault(afterSales.getId(), Map.of()).getOrDefault(product.pdId(), List.of());
            if (spus.size() > 1) {
                return new ServiceException(BusinessCenterErrorCode.SALE_RETURN_AFTER_SALES_SPU_AMBIGUOUS);
            }
            if (spus.isEmpty()) {
                continue;
            }
            List<BizAfterSalesOrderProductSku> skus = skusBySpu
                    .getOrDefault(spus.get(0).getId(), Map.of()).getOrDefault(product.skuPdId(), List.of());
            if (skus.size() > 1) {
                return new ServiceException(BusinessCenterErrorCode.SALE_RETURN_AFTER_SALES_SKU_AMBIGUOUS);
            }
            if (skus.size() == 1) {
                result.add(scope(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(), afterSales.getId(),
                        spus.get(0).getId(), product));
            }
        }
        return null;
    }

    /**
     * 严格消费批量解析结果：任一身份解析失败即抛出首个失败原因。
     *
     * @param resolution 批量解析结果
     */
    private void strictResolve(ScopeResolution resolution) {
        for (ServiceException failure : resolution.failures().values()) {
            throw failure;
        }
    }

    /**
     * 合并批量解析结果中全部成功身份的来源 scope 并按稳定键去重，保持首次出现顺序。
     *
     * @param resolution 批量解析结果
     * @return 去重合并后的来源 scope 集合
     */
    private List<SaleReturnableShipmentBatchQueryScopeDto> mergedScopes(ScopeResolution resolution) {
        Map<String, SaleReturnableShipmentBatchQueryScopeDto> merged = new LinkedHashMap<>();
        resolution.scopes().values().forEach(scopes ->
                scopes.forEach(scope -> merged.putIfAbsent(scopeKey(scope), scope)));
        return new ArrayList<>(merged.values());
    }

    /**
     * 批量解析 SKU 行的产品身份：SPU 行、SPU 快照与 SKU 快照各一次装载后内存配对，快照缺失即抛出。
     * 产品 ID 不在退货单 SPU 行落库，统一从 SPU 快照的 pd_id 解析。
     *
     * @param skus SKU 行集合
     * @return SKU 行 ID 到产品身份的映射
     */
    private Map<Long, ProductIdentity> productIdentities(List<BizSaleReturnProductSku> skus) {
        if (skus.isEmpty()) {
            return Map.of();
        }
        Map<Long, BizSaleReturnProductSpu> spus = saleReturnProductSpuService
                .listByIds(skus.stream().map(BizSaleReturnProductSku::getBillProductSpuId).distinct().toList())
                .stream().collect(Collectors.toMap(BizSaleReturnProductSpu::getId, Function.identity()));
        List<Long> spuSnapshotIds = spus.values().stream()
                .map(BizSaleReturnProductSpu::getSpuSnapshotId).filter(Objects::nonNull).distinct().toList();
        Map<Long, BizProductSpuSnapshot> spuSnapshots = spuSnapshotIds.isEmpty() ? Map.of()
                : spuSnapshotService.listByIds(spuSnapshotIds).stream()
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, Function.identity()));
        Map<Long, BizProductSkuSnapshot> snapshots = skuSnapshotService
                .listByIds(skus.stream().map(BizSaleReturnProductSku::getSkuSnapshotId).distinct().toList())
                .stream().collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, Function.identity()));
        Map<Long, ProductIdentity> result = new LinkedHashMap<>();
        for (BizSaleReturnProductSku sku : skus) {
            BizSaleReturnProductSpu spu = spus.get(sku.getBillProductSpuId());
            BizProductSpuSnapshot spuSnapshot = spu == null ? null : spuSnapshots.get(spu.getSpuSnapshotId());
            BizProductSkuSnapshot snapshot = snapshots.get(sku.getSkuSnapshotId());
            if (spu == null || spuSnapshot == null || spuSnapshot.getPdId() == null
                    || snapshot == null || snapshot.getSkuPdId() == null) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SNAPSHOT_INCOMPLETE);
            }
            result.put(sku.getId(), new ProductIdentity(spuSnapshot.getPdId(), snapshot.getSkuPdId()));
        }
        return result;
    }

    /**
     * 一次装载多个 SKU 行的批次选择行并按 SKU 行分组，保持选择行 ID 升序。
     *
     * @param skuIds SKU 行 ID 集合
     * @return SKU 行 ID 到批次选择行列表的映射
     */
    private Map<Long, List<BizSaleReturnProductBatch>> selectionsBySku(Collection<Long> skuIds) {
        if (skuIds.isEmpty()) {
            return Map.of();
        }
        return list(new LambdaQueryWrapper<BizSaleReturnProductBatch>()
                .in(BizSaleReturnProductBatch::getBillProductSkuId, skuIds)
                .eq(BizSaleReturnProductBatch::getDeleteFlag, false)
                .orderByAsc(BizSaleReturnProductBatch::getId)).stream()
                .collect(Collectors.groupingBy(BizSaleReturnProductBatch::getBillProductSkuId,
                        LinkedHashMap::new, Collectors.toList()));
    }

    private SaleSubject saleSubject(BizSaleReturnOrder order) {
        if (Objects.equals(order.getSourceBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSales = afterSalesOrderService.getById(order.getSourceBillId());
            if (afterSales == null) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SOURCE_AFTER_SALES_NOT_EXIST);
            }
            return new SaleSubject(afterSales.getSourceBillType(), afterSales.getSourceBillId(), afterSales.getId());
        }
        Integer type = order.getSaleType() == null ? order.getSourceBillType() : order.getSaleType();
        Long id = order.getSaleId() == null ? order.getSourceBillId() : order.getSaleId();
        return new SaleSubject(type, id, null);
    }

    /**
     * 解析单个 SKU 行的产品身份：产品 ID 不在退货单 SPU 行落库，统一从 SPU 快照的 pd_id 解析；
     * SKU 产品 ID 取自 SKU 快照，任一环节缺失即视为快照不完整。
     *
     * @param sku 销售退货 SKU 行
     * @return 产品身份
     */
    private ProductIdentity productIdentity(BizSaleReturnProductSku sku) {
        BizSaleReturnProductSpu spu = saleReturnProductSpuService.getById(sku.getBillProductSpuId());
        // 退货单 SPU 行的 pdId 为 exist=false 字段，落库重查后恒为空，产品 ID 必须经 SPU 快照解析
        BizProductSpuSnapshot spuSnapshot = spu == null || spu.getSpuSnapshotId() == null
                ? null : spuSnapshotService.getById(spu.getSpuSnapshotId());
        BizProductSkuSnapshot snapshot = skuSnapshotService.getById(sku.getSkuSnapshotId());
        if (spu == null || spuSnapshot == null || spuSnapshot.getPdId() == null
                || snapshot == null || snapshot.getSkuPdId() == null) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_SNAPSHOT_INCOMPLETE);
        }
        return new ProductIdentity(spuSnapshot.getPdId(), snapshot.getSkuPdId());
    }

    private BizSaleReturnOrder requiredOrder(Long id) {
        BizSaleReturnOrder order = saleReturnOrderMapper.selectById(id);
        if (order == null || Boolean.TRUE.equals(order.getDeleteFlag())) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_ORDER_NOT_EXIST);
        }
        return order;
    }

    /**
     * 聚合请求的批次选择：批次弹窗按稳定键回传全量候选，未选行数量为 0，
     * 与"空请求即视为全部取消"同义，数量为空或非正的项直接跳过不判非法；
     * 正数量项必须携带有效稳定键，同键数量累加。
     *
     * @param items 请求的批次选择列表
     * @return 稳定键到退货数量的映射
     */
    private Map<String, BigDecimal> aggregateRequested(List<BizSaleReturnBatchItemReq> items) {
        Map<String, BigDecimal> result = new HashMap<>();
        for (BizSaleReturnBatchItemReq item : items) {
            // 未选行（数量为空或 0）等价于该批次未提交，跳过而非报错（2026-09-29 修复 39718 误报）
            if (item == null || item.getReturnQuantity() == null
                    || item.getReturnQuantity().compareTo(ZERO) <= 0) {
                continue;
            }
            if (!StringUtils.hasText(item.getReturnableBatchKey())) {
                throw new ServiceException(BusinessCenterErrorCode.SALE_RETURN_BATCH_ITEM_INVALID);
            }
            result.merge(item.getReturnableBatchKey(), item.getReturnQuantity(), BigDecimal::add);
        }
        return result;
    }

    private BizSaleReturnProductBatch entity(BizSaleReturnOrder order, BizSaleReturnProductSku sku,
                                               SaleReturnableShipmentBatchRespDto candidate, BigDecimal quantity,
                                               Long operatorId) {
        BizSaleReturnProductBatch row = new BizSaleReturnProductBatch();
        // 预生成批次选择行 ID：行在内存构建并聚合合计后统一批量落库，提前确定主键保持与历史行一致的追溯口径
        row.setId(IdWorker.getId());
        row.setBillId(order.getId());
        row.setBillProductSkuId(sku.getId());
        row.setReturnableBatchKey(candidate.getReturnableBatchKey());
        row.setPdId(candidate.getPdId());
        row.setSkuPdId(candidate.getSkuPdId());
        row.setSourceSystemBatchNo(candidate.getSystemBatchNo());
        row.setSourceSystemBatchType(candidate.getSystemBatchType());
        row.setSourceExternalBatchNo(candidate.getExternalBatchNo());
        row.setProductionDate(candidate.getProductionDate());
        row.setExpiryDate(candidate.getExpiryDate());
        row.setReturnQuantity(quantity);
        // 持久化选择当时的 WMS 实时可退数量快照：已完成、执行中单据详情回显直接使用，不再实时查询
        row.setReturnableQuantity(positive(candidate.getWmsReturnableQuantity()));
        // 组织、租户取落库单据行而非登录用户，保证与单据归属一致且不依赖登录上下文
        row.setOrgId(order.getOrgId());
        row.setTenantId(order.getTenantId());
        row.setDeleteFlag(false);
        row.setVersion(0L);
        row.setCreateBy(operatorId);
        row.setCreateTime(new Date());
        row.setUpdateBy(operatorId);
        row.setUpdateTime(new Date());
        return row;
    }

    private BizSaleReturnBatchItemResp response(SaleReturnableShipmentBatchRespDto candidate,
                                                BigDecimal selected) {
        BizSaleReturnBatchItemResp result = new BizSaleReturnBatchItemResp();
        result.setReturnableBatchKey(candidate.getReturnableBatchKey());
        result.setSourceSystemBatchNo(candidate.getSystemBatchNo());
        result.setSourceExternalBatchNo(candidate.getExternalBatchNo());
        result.setWmsReturnedQuantity(candidate.getWmsReturnedQuantity());
        // 可退上限 = WMS 真实出库事实（净出库-已退），不扣其他在途单占用
        result.setWmsReturnableQuantity(positive(candidate.getWmsReturnableQuantity()));
        result.setReturnQuantity(selected);
        return result;
    }

    private BizSaleReturnBatchItemResp savedBatchResponse(BizSaleReturnProductBatch row, boolean batchEnabled) {
        BizSaleReturnBatchItemResp result = new BizSaleReturnBatchItemResp();
        result.setReturnableBatchKey(row.getReturnableBatchKey());
        if (batchEnabled) {
            result.setSourceSystemBatchNo(row.getSourceSystemBatchNo());
            result.setSourceExternalBatchNo(row.getSourceExternalBatchNo());
        }
        // 可退数量取保存时的 WMS 实时可退快照；未完成单据由 detailBatchView 按实时出库事实覆盖
        result.setWmsReturnableQuantity(positive(row.getReturnableQuantity()));
        result.setReturnQuantity(positive(row.getReturnQuantity()));
        return result;
    }

    /**
     * 批次关闭时将同一 SKU 的明细合并为一条数量行，不向出口暴露批次身份。
     *
     * @param items 已保存或实时候选的批次行
     * @return SKU 汇总行；空输入返回空列表
     */
    private List<BizSaleReturnBatchItemResp> aggregateBatchItems(List<BizSaleReturnBatchItemResp> items) {
        if (CollUtil.isEmpty(items)) {
            return List.of();
        }
        BizSaleReturnBatchItemResp aggregate = new BizSaleReturnBatchItemResp();
        aggregate.setWmsReturnedQuantity(items.stream()
                .map(BizSaleReturnBatchItemResp::getWmsReturnedQuantity)
                .filter(Objects::nonNull)
                .reduce(BigDecimal::add)
                .orElse(null));
        aggregate.setWmsReturnableQuantity(items.stream()
                .map(item -> positive(item.getWmsReturnableQuantity()))
                .reduce(ZERO, BigDecimal::add));
        aggregate.setReturnQuantity(items.stream()
                .map(item -> positive(item.getReturnQuantity()))
                .reduce(ZERO, BigDecimal::add));
        return List.of(aggregate);
    }

    /**
     * 批次身份匹配键：产品 ID + SKU 产品 ID + 可退批次稳定键，
     * 用于已保存批次行与 WMS 实时候选按同一批次身份对齐。
     *
     * @param pdId               产品 ID
     * @param skuPdId            SKU 产品 ID
     * @param returnableBatchKey WMS 可退批次稳定键
     * @return 批次身份匹配键
     */
    private String batchIdentityKey(Long pdId, Long skuPdId, String returnableBatchKey) {
        return pdId + ":" + skuPdId + ":" + returnableBatchKey;
    }

    private boolean sameIdentity(BizSaleReturnProductBatch row, SaleReturnableShipmentBatchRespDto candidate) {
        return Objects.equals(row.getPdId(), candidate.getPdId())
                && Objects.equals(row.getSkuPdId(), candidate.getSkuPdId())
                && Objects.equals(row.getSourceSystemBatchNo(), candidate.getSystemBatchNo())
                && Objects.equals(row.getSourceSystemBatchType(), candidate.getSystemBatchType())
                && Objects.equals(row.getSourceExternalBatchNo(), candidate.getExternalBatchNo())
                && Objects.equals(row.getProductionDate(), candidate.getProductionDate())
                && Objects.equals(row.getExpiryDate(), candidate.getExpiryDate());
    }

    private SaleReturnableShipmentBatchQueryScopeDto scope(Integer type, Long id, Long lineId,
                                                            ProductIdentity product) {
        SaleReturnableShipmentBatchQueryScopeDto scope = new SaleReturnableShipmentBatchQueryScopeDto();
        scope.setBusinessBillType(type);
        scope.setBusinessBillId(id);
        scope.setBusinessLineId(lineId);
        scope.setPdId(product.pdId());
        scope.setSkuPdId(product.skuPdId());
        return scope;
    }

    private BigDecimal positive(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private record SaleSubject(Integer saleType, Long saleId, Long excludedAfterSalesId) {
    }

    /**
     * 批量来源解析结果：成功身份的 scope 集合与失败身份的失败原因。
     *
     * @author 杨海生
     * @since 2026-08-27
     * @param subject 销售主体
     * @param scopes 各成功身份的来源 scope
     * @param failures 各失败身份的失败原因
     * @return 批量解析结果
     */
    private record ScopeResolution(SaleSubject subject,
                                   Map<ProductIdentity, List<SaleReturnableShipmentBatchQueryScopeDto>> scopes,
                                   Map<ProductIdentity, ServiceException> failures) {
    }

    private record ProductIdentity(Long pdId, Long skuPdId) {
    }

    /**
     * 出库来源上下文。
     *
     * @author 杨海生
     * @since 2026-08-21
     * @param saleType 销售主体单据类型
     * @param saleId 销售主体单据 ID
     * @param excludedAfterSalesId 本单来源售后单 ID（查询时排除）
     * @param sourceScopes 可退出库来源 scope 集合
     * @return 出库来源上下文
     */
    public record SaleReturnSourceContext(Integer saleType, Long saleId, Long excludedAfterSalesId,
                                          List<SaleReturnableShipmentBatchQueryScopeDto> sourceScopes) {
    }

    /**
     * 详情批次查询用的 SKU 行引用：行 ID 加产品与 SKU 身份。
     *
     * @author 杨海生
     * @since 2026-08-21
     * @param skuRowId SKU 行 ID
     * @param pdId 产品 ID
     * @param skuPdId SKU 产品 ID
     * @param returnsCount 本单该 SKU 退货数量
     * @return SKU 行引用
     */
    public record SaleReturnSkuRef(Long skuRowId, Long pdId, Long skuPdId, BigDecimal returnsCount) {
    }

    /**
     * 草稿单数量刷新用的出库事实合计。
     *
     * @author 杨海生
     * @since 2026-08-21
     * @param netOutbound 净实际出库合计
     * @param returnedTotal WMS 已退合计
     * @return 出库事实合计
     */
    public record OutboundQuantities(BigDecimal netOutbound, BigDecimal returnedTotal) {
    }

    /**
     * 出库事实候选查询结果：SKU 行出库合计与批次级实时候选索引。
     *
     * @param quantitiesBySkuRowId SKU 行 ID 到出库事实合计的映射
     * @param candidatesByBatchKey 批次身份键到 WMS 实时候选的映射
     * @author kimi0614
     * @return 出库事实候选查询结果
     * @since 2026-10-09
     */
    private record OutboundFactCandidates(Map<Long, OutboundQuantities> quantitiesBySkuRowId,
                                          Map<String, SaleReturnableShipmentBatchRespDto> candidatesByBatchKey) {
    }

    /**
     * 销售退货单详情批次视图：各 SKU 行已保存批次响应与出库事实合计。
     *
     * @param batchesBySkuRowId    SKU 行 ID 到已保存批次响应列表的映射
     * @param quantitiesBySkuRowId SKU 行 ID 到出库事实合计的映射，未完成或关闭批次详情刷新时有值
     * @author kimi0614
     * @return 详情批次视图
     * @since 2026-10-09
     */
    public record DetailBatchView(Map<Long, List<BizSaleReturnBatchItemResp>> batchesBySkuRowId,
                                  Map<Long, OutboundQuantities> quantitiesBySkuRowId) {
    }
}
