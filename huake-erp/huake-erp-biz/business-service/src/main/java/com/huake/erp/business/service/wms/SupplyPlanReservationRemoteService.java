package com.huake.erp.business.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizAfterSalesOrderProductSkuService;
import com.huake.erp.business.service.BizAfterSalesOrderProductSpuService;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanAggregateQueryService;
import com.huake.erp.business.service.wms.model.SupplyPlanCommitmentLine;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.NodeBillInfoDto;
import com.huake.erp.wms.api.dto.NodeBillProductInfoDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReservationCreateItemDto;
import com.huake.erp.wms.api.dto.ReservationCreateReqDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustItemDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 供货计划销售库存承诺请求组装与同步预检服务。
 *
 * <p>负责组装供货计划占用（动作 0）与销售库存承诺调整（动作 38）的完整 WMS 请求、
 * 提交前可占量同步预检；远程发送由 {@link SupplyPlanReservationSagaService}
 * 登记的 Saga 步骤按冻结报文派发，本服务不再直调 WMS。</p>
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Slf4j
@Service
public class SupplyPlanReservationRemoteService {

    private static final int SUPPLY_PLAN_BILL_TYPE = BizSourceBillTypeEnum.SUPPLY_PLAN.getValue();
    private static final int STANDARD_WAREHOUSE_TYPE = WarehouseTypeEnum.STANDARD.getValue();
    private static final int SALES_CHANGE_REASON = 1;
    private static final int SALES_CLOSE_REASON = 2;
    private static final List<Integer> DEDICATED_WAREHOUSE_TYPES = List.of(
            WarehouseTypeEnum.FACTORY_DIRECT.getValue(), WarehouseTypeEnum.STANDARD.getValue(),
            WarehouseTypeEnum.GIVEAWAYS.getValue(), WarehouseTypeEnum.DEFECTIVE.getValue());

    /**
     * 动作 38 的承诺调整策略：决定下发给 WMS 的调整原因码与目标量下限口径。
     *
     * <p>撤回与销售变更共用原因码 1（销售变更），差异只在目标量口径：变更的目标量由变更后计划量
     * 决定且不得低于已出库量，撤回的目标量是剩余生效单累计量且允许低于已出库量。用 {@code int
     * reasonCode + boolean} 两个参数表达会放行 {@code 关闭 + 下限} 这类无意义组合，故收成枚举。</p>
     */
    private enum CommitmentAdjustPolicy {

        /** 作废/关闭终止：全量承诺清零，WMS 侧保留已出库事实 */
        CLOSE(SALES_CLOSE_REASON, false),
        /** 销售变更：目标取变更后计划量，低于已出库量时阻断变更 */
        CHANGE(SALES_CHANGE_REASON, false),
        /** 撤回退出：目标取剩余已提交计划单累计量，下限为已出库量 */
        REVOKE(SALES_CHANGE_REASON, true);

        private final int reasonCode;
        private final boolean outboundFloor;

        CommitmentAdjustPolicy(int reasonCode, boolean outboundFloor) {
            this.reasonCode = reasonCode;
            this.outboundFloor = outboundFloor;
        }
    }

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private InventorySkuSnapshotAssembler inventorySkuSnapshotAssembler;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizAfterSalesOrderProductSpuService afterSalesOrderProductSpuService;
    @Resource
    private BizAfterSalesOrderProductSkuService afterSalesOrderProductSkuService;
    @Resource
    private BizSupplyPlanAggregateQueryService supplyPlanAggregateQueryService;

    /**
     * 组装供货计划创建占用（动作 0）WMS 请求。
     *
     * <p>目标占用量按销售订单维度聚合（源单下全部已提交供货计划单 + 本单本次提交行）后再扣减净出库量。
     * 不能只取本单：占用动作按绝对值覆盖销售订单行的占用总量，拆单后每次提交会把上一张单的占用丢掉。
     * 不能漏扣出库：出库确认已自行扣减占用行，重复下发会把同一批实物库存再占一次。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @param operationId 稳定操作号（事件毫秒后缀）
     * @param effectiveAt 事件冻结时间
     * @return 完整请求；无正数标准仓库存占用目标时返回 null
     */
    public WarehouseOperationReqDto<ReservationCreateReqDto> buildReserveRequest(BizSupplyPlanBase plan,
                                                                                 List<BizSupplyPlanProduct> products,
                                                                                 String operationId,
                                                                                 LocalDateTime effectiveAt) {
        List<SupplyPlanCommitmentLine> plannedLines = buildInventoryReservationLines(plan, products, Set.of(),
                sourceOrderReservationTargets(plan, products));
        if (plannedLines.isEmpty()) {
            return null;
        }
        List<SupplyPlanCommitmentLine> lines = toReservationTargets(plan, plannedLines);
        if (lines.isEmpty()) {
            return null;
        }
        ReservationCreateReqDto data = new ReservationCreateReqDto();
        data.setReservationBill(withOriginSourceBill(toReservationBill(plan), plan));
        data.setNodeBill(toNodeBill(plan));
        data.setReservationItems(lines.stream().map(this::toCreateItem).toList());
        return envelope(plan, data, operationId, effectiveAt);
    }

    /**
     * 提交或审批前按目标占用量复核库存备货 SKU。
     *
     * <p>预检目标量与占用报文同口径（源单累计），拆单后本次提交要把已提交各单的占用一并算入，
     * 否则只检本次增量，累计量可能已超出可占量。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @return 库存不足的 SKU 产品 ID
     */
    public List<Long> insufficientReservableSkuIds(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products) {
        log.info("可占量同步预检开始，planId={}，productCount={}", plan.getId(), products.size());
        // 1. 组装承诺行并按行调用 WMS 可占量同步预检；预检量与占用报文同为扣减净出库后的目标占用量。
        List<SupplyPlanCommitmentLine> plannedLines = buildInventoryReservationLines(plan, products, Set.of(),
                sourceOrderReservationTargets(plan, products));
        if (plannedLines.isEmpty()) {
            return List.of();
        }
        List<SupplyPlanCommitmentLine> lines = toReservationTargets(plan, plannedLines);
        if (lines.isEmpty()) {
            return List.of();
        }
        ReservableQuantityCheckReqDto request = new ReservableQuantityCheckReqDto();
        request.setOrgId(plan.getOrgId());
        // 随请求携带 ERP SKU 快照：新建 SKU 首次参与库存校验时 WMS 可能尚无主数据快照，
        // 补充快照仅合并进本次只读查询缓存，避免"当前组织下 SKU 不存在"裸 ID 提示阻断提交，
        // 与在途、领料等首次库存写操作携带快照的口径一致
        request.setSkuSnapshotItems(inventorySkuSnapshotAssembler.assemble(plan.getOrgId(),
                lines.stream().map(SupplyPlanCommitmentLine::skuPdId).toList()));
        request.setItems(lines.stream().map(line -> toReservableCheckItem(plan, line)).toList());
        ReservableQuantityCheckRespDto result = wmsInvRemoteQueryService.checkReservableQuantity(request);
        // 2. 按请求键映射回 SKU 产品 ID，仅返回组织维度不足的 SKU。
        Map<String, Long> skuIdByRequestKey = lines.stream().collect(Collectors.toMap(
                SupplyPlanCommitmentLine::requestKey, SupplyPlanCommitmentLine::skuPdId, (left, right) -> left));
        List<Long> insufficientIds = result.getItems().stream()
                .filter(item -> !Boolean.TRUE.equals(item.getOrganizationEnough()))
                .map(ReservableQuantityCheckItemRespDto::getRequestKey)
                .map(skuIdByRequestKey::get)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        log.info("可占量同步预检完成，planId={}，lineCount={}，insufficientSkuCount={}",
                plan.getId(), lines.size(), insufficientIds.size());
        return insufficientIds;
    }

    /**
     * 组装销售关闭清零承诺（动作 38）WMS 请求。
     *
     * <p>全部承诺行目标清零；查询承诺汇总仅为冻结回执校验口径，关闭语义不依赖剩余占用。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @param operationId 稳定操作号（事件毫秒后缀）
     * @param effectiveAt 事件冻结时间
     * @return 完整请求；无承诺行时返回 null
     */
    public WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> buildCloseAdjustRequest(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products,
            String operationId, LocalDateTime effectiveAt) {
        // 关闭清零全量承诺行，无需目标封顶映射
        return buildAdjustRequest(plan, products, Set.of(), null, Map.of(), CommitmentAdjustPolicy.CLOSE,
                operationId, effectiveAt);
    }

    /**
     * 组装供货计划撤回承诺调整（动作 38）WMS 请求。
     *
     * <p>占用承诺归属销售订单，桶键不含供货计划单身份，源单下多张计划单共用同一桶。撤回只退出本单
     * 那一份，目标量必须取剩余已提交计划单的桶累计量；用关闭语义会让 WMS 把整桶占用连同兄弟单的量
     * 一起清零，出运计划单备货数量归 0。本单独有的桶剩余为 0，即为真正的释放；已出库量是不可回退
     * 事实，目标量以其为下限，否则撤回一张出过货的单会被承诺汇总拒绝。</p>
     *
     * @param plan 被撤回的供货计划
     * @param products 被撤回供货计划的产品
     * @param operationId 稳定操作号（事件毫秒后缀）
     * @param effectiveAt 事件冻结时间
     * @return 完整请求；无承诺行时返回 null
     */
    public WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> buildRevokeAdjustRequest(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products,
            String operationId, LocalDateTime effectiveAt) {
        return buildAdjustRequest(plan, products, Set.of(), null, remainingSourceOrderTargets(plan, products),
                CommitmentAdjustPolicy.REVOKE, operationId, effectiveAt);
    }

    /**
     * 组装销售变更调整承诺（动作 38）WMS 请求。
     *
     * <p>目标数量按变更后产品行与承诺汇总实时计算并随登记冻结；
     * 目标低于已出库量时抛出业务异常阻断变更。</p>
     *
     * @param plan 供货计划
     * @param products 变更后的供货计划产品
     * @param removedSkus 本次删除的 SKU 行
     * @param changedSkus 本次数量发生变化的 SKU 行
     * @param skuCommitmentTargets SKU 承诺目标封顶映射（productSkuId -> 变更后目标量；已入库超量行
     *                             不回写计划数量，承诺目标按封顶值下发，TX-133）
     * @param operationId 稳定操作号（事件毫秒后缀）
     * @param effectiveAt 事件冻结时间
     * @return 完整请求；无删除、无数量变化且无封顶行或无承诺行时返回 null
     */
    public WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> buildChangeAdjustRequest(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products,
            Collection<BizSupplyPlanProductSku> removedSkus, Collection<BizSupplyPlanProductSku> changedSkus,
            Map<Long, BigDecimal> skuCommitmentTargets, String operationId, LocalDateTime effectiveAt) {
        if (CollUtil.isEmpty(removedSkus) && CollUtil.isEmpty(changedSkus)
                && (skuCommitmentTargets == null || skuCommitmentTargets.isEmpty())) {
            return null;
        }
        Set<Long> removedSkuIds = removedSkus == null ? Set.of() : removedSkus.stream()
                .map(BizSupplyPlanProductSku::getProductSkuId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return buildAdjustRequest(plan, products, removedSkuIds, skuCommitmentTargets, Map.of(),
                CommitmentAdjustPolicy.CHANGE, operationId, effectiveAt);
    }

    /**
     * 按目标量组装销售库存承诺调整请求；登记事务内查询承诺汇总并冻结调整目标。
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @param removedSkuIds 已移除 SKU 集合
     * @param skuCommitmentTargets SKU 承诺目标封顶映射（productSkuId -> 变更后目标量，可空）
     * @param bucketTargets 备货桶累计目标量映射（非空即按销售订单维度下发，撤回链路传入）
     * @param policy 承诺调整策略（原因码与目标量下限口径）
     * @param operationId 稳定操作号
     * @param effectiveAt 事件冻结时间
     * @return 完整请求；无承诺行时返回 null
     */
    private WarehouseOperationReqDto<SalesInventoryCommitmentAdjustReqDto> buildAdjustRequest(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products, Set<Long> removedSkuIds,
            Map<Long, BigDecimal> skuCommitmentTargets, Map<String, BigDecimal> bucketTargets,
            CommitmentAdjustPolicy policy, String operationId, LocalDateTime effectiveAt) {
        // 调整报文目标量按入参 products 展开候选桶；多单累计口径由 bucketTargets 覆盖，
        // 变更链路的跨单累计由调用方传入聚合后的产品行实现
        List<SupplyPlanCommitmentLine> candidates = buildCommitmentCandidates(plan, products,
                removedSkuIds, skuCommitmentTargets, bucketTargets);
        if (policy == CommitmentAdjustPolicy.CLOSE) {
            candidates = addPublicCloseCandidates(candidates);
        }
        if (candidates.isEmpty()) {
            return null;
        }
        requireBucketTargetsCovered(policy, bucketTargets, candidates);
        Map<String, InventoryCommitmentSummaryRespDto> summaries = queryCommitmentSummaries(plan, candidates);
        List<SupplyPlanCommitmentLine> targets = resolveCommitmentTargets(candidates, summaries, policy);
        SalesInventoryCommitmentAdjustReqDto data = new SalesInventoryCommitmentAdjustReqDto();
        data.setReservationBill(withOriginSourceBill(toReservationBill(plan), plan));
        data.setReasonCode(policy.reasonCode);
        data.setItems(targets.stream().map(this::toCommitmentAdjustItem).toList());
        return envelope(plan, data, operationId, effectiveAt);
    }

    /**
     * 撤回的桶目标必须覆盖每个候选桶。
     *
     * <p>候选展开遇到桶目标未命中会退化为"按本单计划量下发"，撤回场景下等于把刚退出的量又占回去，
     * 且账面看不出来。目标量与本单 SKU 行的展开条件由两处代码各自维护，这里把它变成硬失败。</p>
     *
     * @param policy 调整策略
     * @param bucketTargets 备货桶目标量映射
     * @param candidates 承诺候选行
     */
    private void requireBucketTargetsCovered(CommitmentAdjustPolicy policy, Map<String, BigDecimal> bucketTargets,
                                             List<SupplyPlanCommitmentLine> candidates) {
        if (policy != CommitmentAdjustPolicy.REVOKE) {
            return;
        }
        candidates.stream()
                .filter(line -> !bucketTargets.containsKey(BizSupplyPlanAggregateQueryService
                        .skuStockUpKey(line.pdId(), line.skuPdId(), line.stockUpType())))
                .findFirst()
                .ifPresent(line -> {
                    log.error("供货计划撤回承诺目标缺少备货桶，拒绝登记，bucketKey={}", line.requestKey());
                    throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
                });
    }

    /**
     * 关闭清零时补入换配后产生的库存备货桶。
     *
     * <p>供货计划仍是采购/生产/委外备货时，换配可能把部分分配迁移到库存桶；
     * 该桶不在 ERP 当前 SKU 备货方式中，关闭报文必须补齐库存维度才能清零。</p>
     *
     * @param candidates 按 ERP 备货方式展开的承诺候选行
     * @return 含库存桶候选的关闭承诺行
     */
    private List<SupplyPlanCommitmentLine> addPublicCloseCandidates(
            List<SupplyPlanCommitmentLine> candidates) {
        Map<String, SupplyPlanCommitmentLine> result = candidates.stream()
                .collect(Collectors.toMap(SupplyPlanCommitmentLine::requestKey, line -> line,
                        (left, right) -> left, LinkedHashMap::new));
        for (SupplyPlanCommitmentLine line : candidates) {
            if (Objects.equals(line.stockUpType(), 0)) {
                continue;
            }
            SupplyPlanCommitmentLine publicLine = new SupplyPlanCommitmentLine(
                    line.sourceProductId(), line.pdId(), line.skuPdId(), 0, STANDARD_WAREHOUSE_TYPE,
                    line.quantity(), line.targetGroupId(), line.nodeBillLineId());
            result.putIfAbsent(publicLine.requestKey(), publicLine);
        }
        return new ArrayList<>(result.values());
    }

    private List<SupplyPlanCommitmentLine> buildInventoryReservationLines(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products, Set<Long> removedSkuIds,
            Map<String, BigDecimal> bucketTargets) {
        return buildCommitmentCandidates(plan, products, removedSkuIds, null, bucketTargets).stream()
                .filter(line -> Objects.equals(line.stockUpType(), BizPdStockUpEnum.REPERTORY.getStockUp()))
                .filter(line -> Objects.equals(line.warehouseType(), STANDARD_WAREHOUSE_TYPE))
                // 按销售订单累计目标过滤，零数量行不查询 WMS；动作 38 的清零候选仍需保留。
                .filter(line -> line.quantity().signum() > 0)
                .toList();
    }

    /**
     * 展开供货计划产品为承诺候选行。
     *
     * <p>SKU 行缺身份（skuPdId/stockUp 为空）时视为自动生成的占位草稿行直接跳过：
     * 占位行从未登记 WMS 承诺，不参与占用、预检、清零与变更调整的候选展开。</p>
     *
     * @param plan 供货计划
     * @param products 供货计划产品
     * @param removedSkuIds 已移除 SKU 集合
     * @param skuCommitmentTargets SKU 承诺目标封顶映射（productSkuId -> 变更后目标量，仅销售变更
     *                             已入库超量行携带；提交占用与关闭清零路径传 null 维持计划量/清零口径）
     * @return 承诺候选行
     */
    /**
     * 按供货计划 SKU 行展开精确备货桶承诺行。
     *
     * @param plan 供货计划（承诺单据身份即其销售订单源单）
     * @param products 供货计划产品
     * @param removedSkuIds 已移除 SKU 行
     * @param skuCommitmentTargets SKU 承诺目标封顶映射（TX-133）
     * @param bucketTargets 备货桶累计目标量映射（pdId:skuPdId:备货方式 -&gt; 目标量）；
     *                      空表示按单张计划单口径，非空表示按销售订单累计口径
     * @return 承诺候选行
     */
    private List<SupplyPlanCommitmentLine> buildCommitmentCandidates(
            BizSupplyPlanBase plan, List<BizSupplyPlanProduct> products, Set<Long> removedSkuIds,
            Map<Long, BigDecimal> skuCommitmentTargets, Map<String, BigDecimal> bucketTargets) {
        Map<Long, Long> sourceProductByPdId = loadSourceProductLines(plan);
        Map<String, SupplyPlanCommitmentLine> lines = new LinkedHashMap<>();
        for (BizSupplyPlanProduct product : products) {
            Long sourceProductId = sourceProductByPdId.get(product.getPdId());
            if (sourceProductId == null) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
            // 跳过自动生成的占位 SKU 行（未选 SKU 与备货方式，skuPdId/stockUp 为空）：
            // 该类行是供货计划自动生成/编辑暂存的设计内草稿态，从未登记 WMS 承诺；
            // 撤回/作废/关闭/变更按库内全量行组装报文时不得进入候选展开，
            // 否则 exactStockUpTypes 对空备货方式兜底拦截"服务异常"，阻断整个业务事务。
            product.getSkuList().stream()
                    .filter(sku -> JHLongUtil.isNotNullOrZero(sku.getSkuPdId())
                            && Objects.nonNull(sku.getStockUp()))
                    .forEach(sku -> mergeSkuCommitmentLines(lines, sourceProductId, product, sku,
                            removedSkuIds, skuCommitmentTargets, bucketTargets));
        }
        return new ArrayList<>(lines.values());
    }

    /**
     * 将一个 SKU 展开为精确备货方式和仓库类型的承诺行。
     *
     * @param lines 承诺行结果
     * @param sourceProductId 来源产品行 ID
     * @param product 供货计划产品
     * @param sku 供货计划 SKU
     * @param removedSkuIds 已移除 SKU
     * @param skuCommitmentTargets SKU 承诺目标封顶映射：已入库超量行的计划量维持入库回写口径不变，
     *                             承诺目标取封顶后数量下发（TX-133），无映射行维持计划量
     */
    private void mergeSkuCommitmentLines(Map<String, SupplyPlanCommitmentLine> lines, Long sourceProductId,
                                         BizSupplyPlanProduct product, BizSupplyPlanProductSku sku,
                                         Set<Long> removedSkuIds, Map<Long, BigDecimal> skuCommitmentTargets,
                                         Map<String, BigDecimal> bucketTargets) {
        // 新增或前端回传不带持久化主键的 SKU 行不能直接调用 Set.of().contains(null)，按未删除行处理。
        boolean removed = JHLongUtil.isNotNullOrZero(sku.getProductSkuId())
                && removedSkuIds.contains(sku.getProductSkuId());
        // 总量口径：优先旧模型 pdCount，release v5.20.0 改传标品+赠品数量时退化为两者之和
        BigDecimal skuPlannedQuantity = removed ? BigDecimal.ZERO : sku.totalPlannedQuantity();
        // 已入库超量行的计划量维持入库回写口径不变，承诺目标取封顶值（TX-133）
        BigDecimal cappedQuantity = !removed && skuCommitmentTargets != null && sku.getProductSkuId() != null
                && skuCommitmentTargets.containsKey(sku.getProductSkuId())
                ? skuCommitmentTargets.get(sku.getProductSkuId()) : null;
        exactStockUpTypes(sku.getStockUp()).forEach(stockUpType -> {
            BigDecimal bucketPlannedQuantity = bucketTargetQuantity(bucketTargets, product.getPdId(),
                    sku.getSkuPdId(), stockUpType, skuPlannedQuantity);
            BigDecimal quantity = cappedQuantity == null ? bucketPlannedQuantity : cappedQuantity;
            warehouseTypes(stockUpType).forEach(
                    warehouseType -> {
                        SupplyPlanCommitmentLine line = new SupplyPlanCommitmentLine(sourceProductId,
                                product.getPdId(), sku.getSkuPdId(), stockUpType, warehouseType, quantity,
                                sku.getProductSkuId(), product.getProductId());
                        lines.merge(line.requestKey(), line,
                                (left, right) -> left.withQuantity(left.quantity().add(right.quantity())));
                    });
        });
    }

    /**
     * 取备货桶目标量：桶映射非空时按销售订单累计口径下发，命中不了或映射为空都退化为单张计划单口径。
     *
     * <p>WMS 承诺单据身份是销售订单（{@code reservationBillId = sourceOrderId}），承诺桶稳定键
     * {@code sourceProductId:skuPdId:warehouseType:stockUpType} 不含供货计划单 ID，
     * 且 targetReservationQuantity 是覆盖式的生命周期目标总量；拆单后若仍按单张计划单下发，
     * 后一次提交会把前一次已占用的量冲掉，累计占用停在首张单的数量。</p>
     */
    private static BigDecimal bucketTargetQuantity(Map<String, BigDecimal> bucketTargets, Long pdId, Long skuPdId,
                                                   Integer stockUpType, BigDecimal plannedQuantity) {
        if (bucketTargets == null || bucketTargets.isEmpty()) {
            return plannedQuantity;
        }
        return bucketTargets.getOrDefault(
                BizSupplyPlanAggregateQueryService.skuStockUpKey(pdId, skuPdId, stockUpType), plannedQuantity);
    }

    /**
     * 汇总销售订单维度的备货桶目标占用量：源单下全部已提交供货计划单 + 本单本次提交行。
     *
     * <p>提交事务内调用，本单此刻仍为未完成状态，聚合只取已完成单，故本单本次提交量需单独累加，
     * 两者合计即为该桶的目标总量；未提交草稿行（无备货方式）与作废单不计入。</p>
     *
     * @param plan 本张供货计划
     * @param products 本单本次提交的产品行（含 SKU 备货行）
     * @return 备货桶目标量映射（pdId:skuPdId:备货方式 -&gt; 标品+赠品累计量）
     */
    private Map<String, BigDecimal> sourceOrderReservationTargets(BizSupplyPlanBase plan,
                                                                 List<BizSupplyPlanProduct> products) {
        Map<String, BigDecimal> targets = new HashMap<>();
        if (plan == null || plan.getSourceOrderId() == null) {
            return targets;
        }
        // 1. 源单下其他已提交计划单（join 查询取得出 pdId/skuPdId，普通查询 pdId 恒 null）
        submittedSourceOrderBucketTargets(plan.getSourceOrderId(), List.of())
                .forEach((key, quantity) -> targets.merge(key, quantity, BigDecimal::add));
        // 2. 本单本次提交行
        plannedBucketQuantities(products).forEach((key, quantity) -> targets.merge(key, quantity, BigDecimal::add));
        return targets;
    }

    /**
     * 本单 SKU 行展开出的精确备货桶计划量。
     *
     * <p>桶目标映射必须与 {@code mergeSkuCommitmentLines} 的候选展开同源：同样的 SKU 身份过滤、
     * 同样的 {@code exactStockUpTypes} 展开。两处一旦分叉，目标量会漏键并静默退化为"按本单计划量下发"，
     * 撤回即等于把刚退出的量又占回去。提交与撤回都从本方法取键，撤回另有
     * {@code requireBucketTargetsCovered} 兜成硬失败。</p>
     *
     * @param products 本单供货计划产品
     * @return 备货桶计划量映射（pdId:skuPdId:备货方式 -&gt; 标品+赠品合计）
     */
    private Map<String, BigDecimal> plannedBucketQuantities(List<BizSupplyPlanProduct> products) {
        Map<String, BigDecimal> quantities = new LinkedHashMap<>();
        for (BizSupplyPlanProduct product : CollUtil.emptyIfNull(products)) {
            for (BizSupplyPlanProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                if (!JHLongUtil.isNotNullOrZero(sku.getSkuPdId()) || Objects.isNull(sku.getStockUp())) {
                    continue;
                }
                exactStockUpTypes(sku.getStockUp()).forEach(stockUpType -> quantities.merge(
                        BizSupplyPlanAggregateQueryService.skuStockUpKey(product.getPdId(), sku.getSkuPdId(),
                                stockUpType), sku.totalPlannedQuantity(), BigDecimal::add));
            }
        }
        return quantities;
    }

    /**
     * 源单下已提交供货计划单的备货桶累计量（精确备货方式维度）。
     *
     * @param sourceOrderId 销售订单源单
     * @param excludePlanIds 需排除的供货计划单（撤回时排除本单）
     * @return 备货桶累计量映射（pdId:skuPdId:备货方式 -&gt; 标品+赠品累计量）
     */
    private Map<String, BigDecimal> submittedSourceOrderBucketTargets(Long sourceOrderId,
                                                                      Collection<Long> excludePlanIds) {
        Map<String, BigDecimal> targets = new HashMap<>();
        supplyPlanAggregateQueryService.sumSubmittedSkuExclude(sourceOrderId, excludePlanIds)
                .values().forEach(agg -> exactStockUpTypes(agg.getStockUp())
                        .forEach(stockUpType -> targets.merge(BizSupplyPlanAggregateQueryService
                                        .skuStockUpKey(agg.getPdId(), agg.getSkuPdId(), stockUpType),
                                agg.total(), BigDecimal::add)));
        return targets;
    }

    /**
     * 撤回后仍然生效的备货桶目标量：本单触及的每个桶都显式落值，剩余无行的桶记 0。
     *
     * <p>候选行按本单 SKU 行展开，桶目标缺失会退化为"按本单计划量下发"，等于把刚撤回的量又占回去；
     * 本单与兄弟单共用同一桶时取兄弟单累计量，兄弟量即撤回后应保留的承诺。</p>
     *
     * @param plan 被撤回的供货计划
     * @param products 被撤回供货计划的产品
     * @return 备货桶目标量映射（pdId:skuPdId:备货方式 -&gt; 剩余累计量）
     */
    private Map<String, BigDecimal> remainingSourceOrderTargets(BizSupplyPlanBase plan,
                                                                List<BizSupplyPlanProduct> products) {
        Map<String, BigDecimal> remaining = plan.getSourceOrderId() == null ? Map.of()
                : submittedSourceOrderBucketTargets(plan.getSourceOrderId(), List.of(plan.getId()));
        Map<String, BigDecimal> targets = new HashMap<>();
        plannedBucketQuantities(products).keySet()
                .forEach(key -> targets.put(key, remaining.getOrDefault(key, BigDecimal.ZERO)));
        return targets;
    }

    /**
     * 把备货桶承诺总量换算为动作 0 的目标占用量。
     *
     * <p>WMS 的 reservation_qty 是"未出库占用"口径：占用动作按绝对值覆盖该行并拒绝低于现有占用的
     * 目标，出库确认时自行扣减该行；承诺总量（= 占用 + 净出库）中的已出库部分不得再次占用，
     * 故下发前按承诺汇总扣减净出库量。可占量预检与占用报文共用本口径，避免预检放行后报文被拒。</p>
     *
     * @param plan 供货计划
     * @param lines 承诺总量口径的库存备货桶行
     * @return 目标占用量口径的库存备货桶行
     */
    private List<SupplyPlanCommitmentLine> toReservationTargets(
            BizSupplyPlanBase plan, List<SupplyPlanCommitmentLine> lines) {
        Map<String, InventoryCommitmentSummaryRespDto> summaries = queryCommitmentSummaries(plan, lines);
        return lines.stream().map(line -> line.withQuantity(nullToZero(line.quantity())
                .subtract(nullToZero(summary(summaries, line).getNetOutboundQty())).max(BigDecimal.ZERO)))
                // 已全部出库的桶不再创建占用，也不参与可占量预检。
                .filter(line -> line.quantity().signum() > 0)
                .toList();
    }

    private Map<String, InventoryCommitmentSummaryRespDto> queryCommitmentSummaries(
            BizSupplyPlanBase plan, List<SupplyPlanCommitmentLine> lines) {
        InventoryCommitmentSummaryBatchQueryReqDto request = new InventoryCommitmentSummaryBatchQueryReqDto();
        request.setOrgId(plan.getOrgId());
        request.setItems(lines.stream().map(line -> toCommitmentQueryItem(plan, line)).toList());
        List<InventoryCommitmentSummaryRespDto> responses =
                wmsInvRemoteQueryService.inventoryCommitmentSummaryBatchQuery(request);
        if (responses.size() != lines.size()) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        Map<String, InventoryCommitmentSummaryRespDto> result = new HashMap<>();
        for (InventoryCommitmentSummaryRespDto response : responses) {
            if (response == null || response.getRequestKey() == null
                    || !Objects.equals(response.getDataStatus(), "NORMAL")
                    || result.putIfAbsent(response.getRequestKey(), response) != null) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
        }
        return result;
    }

    private List<SupplyPlanCommitmentLine> resolveCommitmentTargets(
            List<SupplyPlanCommitmentLine> candidates,
            Map<String, InventoryCommitmentSummaryRespDto> summaries,
            CommitmentAdjustPolicy policy) {
        Map<Long, List<SupplyPlanCommitmentLine>> byTargetGroup = candidates.stream()
                .collect(Collectors.groupingBy(SupplyPlanCommitmentLine::targetGroupId, LinkedHashMap::new,
                        Collectors.toList()));
        List<SupplyPlanCommitmentLine> result = new ArrayList<>();
        for (List<SupplyPlanCommitmentLine> group : byTargetGroup.values()) {
            if (policy == CommitmentAdjustPolicy.CLOSE) {
                group.stream().map(line -> line.withQuantity(BigDecimal.ZERO)).forEach(result::add);
                continue;
            }
            BigDecimal outboundTotal = group.stream().map(line -> summary(summaries, line).getNetOutboundQty())
                    .map(SupplyPlanReservationRemoteService::nullToZero)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // 撤回的剩余量可以低于已出库量（出过货的单仍可撤回），承诺总量下限取已出库量
            BigDecimal targetTotal = group.get(0).quantity();
            if (policy.outboundFloor && targetTotal.compareTo(outboundTotal) < 0) {
                log.info("供货计划撤回剩余承诺低于已出库量，目标量按已出库量下发，bucketKey={}，剩余量={}，已出库量={}",
                        group.get(0).requestKey(), targetTotal, outboundTotal);
                targetTotal = outboundTotal;
            }
            if (targetTotal.compareTo(outboundTotal) < 0) {
                throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
            }
            Map<String, BigDecimal> targets = allocateExistingCommitment(group, summaries,
                    targetTotal.subtract(outboundTotal));
            for (SupplyPlanCommitmentLine line : group) {
                BigDecimal outbound = nullToZero(summary(summaries, line).getNetOutboundQty());
                result.add(line.withQuantity(outbound.add(targets.getOrDefault(line.requestKey(), BigDecimal.ZERO))));
            }
        }
        return result;
    }

    private Map<String, BigDecimal> allocateExistingCommitment(
            List<SupplyPlanCommitmentLine> group,
            Map<String, InventoryCommitmentSummaryRespDto> summaries,
            BigDecimal remainingTarget) {
        Map<String, BigDecimal> targets = new HashMap<>();
        List<SupplyPlanCommitmentLine> ordered = group.stream().sorted(Comparator
                .comparing((SupplyPlanCommitmentLine line) -> Objects.equals(line.stockUpType(), 0))
                .thenComparingInt(line -> DEDICATED_WAREHOUSE_TYPES.indexOf(line.warehouseType())))
                .toList();
        BigDecimal remaining = remainingTarget;
        for (SupplyPlanCommitmentLine line : ordered) {
            InventoryCommitmentSummaryRespDto summary = summary(summaries, line);
            BigDecimal capacity = nullToZero(summary.getCurrentOccupiedQty())
                    .subtract(nullToZero(summary.getNetOutboundQty())).max(BigDecimal.ZERO);
            BigDecimal retained = capacity.min(remaining);
            targets.put(line.requestKey(), retained);
            remaining = remaining.subtract(retained);
        }
        SupplyPlanCommitmentLine publicLine = ordered.stream()
                .filter(line -> Objects.equals(line.stockUpType(), 0))
                .findFirst().orElse(null);
        if (remaining.signum() > 0 && publicLine != null) {
            targets.merge(publicLine.requestKey(), remaining, BigDecimal::add);
        }
        return targets;
    }

    private InventoryCommitmentSummaryRespDto summary(
            Map<String, InventoryCommitmentSummaryRespDto> summaries, SupplyPlanCommitmentLine line) {
        InventoryCommitmentSummaryRespDto result = summaries.get(line.requestKey());
        if (result == null) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        return result;
    }

    private List<Integer> exactStockUpTypes(Integer stockUp) {
        if (Objects.equals(stockUp, BizPdStockUpEnum.REPERTORY_PURCHASE.getStockUp())) {
            return List.of(0, 1);
        }
        if (Objects.equals(stockUp, BizPdStockUpEnum.REPERTORY_PRODUCTION.getStockUp())) {
            return List.of(0, 2);
        }
        if (Objects.equals(stockUp, BizPdStockUpEnum.REPERTORY_OUTSOURCING.getStockUp())) {
            return List.of(0, 5);
        }
        if (Objects.equals(stockUp, 0) || Objects.equals(stockUp, 1)
                || Objects.equals(stockUp, 2) || Objects.equals(stockUp, 5)) {
            return List.of(stockUp);
        }
        throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
    }

    private List<Integer> warehouseTypes(Integer stockUpType) {
        return Objects.equals(stockUpType, 0) ? List.of(STANDARD_WAREHOUSE_TYPE) : DEDICATED_WAREHOUSE_TYPES;
    }

    private Map<Long, Long> loadSourceProductLines(BizSupplyPlanBase plan) {
        Map<Long, Long> result = new HashMap<>();
        Integer type = plan.getSourceOrderType();
        // 身份映射只需产品行 ID 与 pdId，避免详情查询顺带调用 WMS 可用库存接口。
        if (Objects.equals(type, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            for (BizDomesticOrderProduct product : domesticOrderProductService
                    .listPdLightweightByOrderId(plan.getSourceOrderId())) {
                putUnique(result, product.getPdId(), product.getId());
            }
        } else if (Objects.equals(type, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            for (BizExportOrderProduct product : exportOrderProductService
                    .listPdLightweightByOrderId(plan.getSourceOrderId())) {
                putUnique(result, product.getPdId(), product.getId());
            }
        } else if (Objects.equals(type, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            loadAfterSalesSourceLines(plan, result);
        } else {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
        return result;
    }

    private void loadAfterSalesSourceLines(BizSupplyPlanBase plan, Map<Long, Long> result) {
        List<BizAfterSalesOrderProductSku> skus = afterSalesOrderProductSkuService.list(
                new LambdaQueryWrapper<BizAfterSalesOrderProductSku>().eq(BizAfterSalesOrderProductSku::getBillId,
                        plan.getSourceOrderId()));
        Map<Long, List<BizAfterSalesOrderProductSku>> skuBySpuId = skus.stream().collect(
                Collectors.groupingBy(BizAfterSalesOrderProductSku::getBillProductSpuId));
        for (BizAfterSalesOrderProductSpu product : afterSalesOrderProductSpuService.list(
                new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>().eq(BizAfterSalesOrderProductSpu::getBillId,
                        plan.getSourceOrderId()))) {
            if (CollUtil.isNotEmpty(skuBySpuId.get(product.getId()))) {
                putUnique(result, product.getPdId(), product.getId());
            }
        }
    }

    private static void putUnique(Map<Long, Long> products, Long pdId, Long lineId) {
        Long previous = products.putIfAbsent(pdId, lineId);
        if (previous != null && !Objects.equals(previous, lineId)) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
    }

    private SalesInventoryCommitmentAdjustItemDto toCommitmentAdjustItem(SupplyPlanCommitmentLine line) {
        SalesInventoryCommitmentAdjustItemDto item = new SalesInventoryCommitmentAdjustItemDto();
        item.setReservationBillProduct(toReservationBillProduct(line));
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setWarehouseType(line.warehouseType());
        item.setStockUpType(line.stockUpType());
        item.setTargetTotalQuantity(line.quantity());
        return item;
    }

    private InventoryCommitmentSummaryQueryItemDto toCommitmentQueryItem(
            BizSupplyPlanBase plan, SupplyPlanCommitmentLine line) {
        InventoryCommitmentSummaryQueryItemDto item = new InventoryCommitmentSummaryQueryItemDto();
        item.setRequestKey(line.requestKey());
        item.setReservationBill(toReservationBill(plan));
        item.setReservationBillProduct(toReservationBillProduct(line));
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setWarehouseType(line.warehouseType());
        item.setStockUpType(line.stockUpType());
        return item;
    }

    private ReservationCreateItemDto toCreateItem(SupplyPlanCommitmentLine line) {
        ReservationCreateItemDto item = new ReservationCreateItemDto();
        item.setReservationBillProduct(toReservationBillProduct(line));
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setWarehouseType(line.warehouseType());
        item.setStockUpType(line.stockUpType());
        item.setTargetReservationQuantity(line.quantity());
        NodeBillProductInfoDto nodeBillProduct = new NodeBillProductInfoDto();
        nodeBillProduct.setNodeBillPdId(line.nodeBillLineId());
        nodeBillProduct.setLineKey(line.requestKey());
        item.setNodeBillProduct(nodeBillProduct);
        return item;
    }

    private ReservableQuantityCheckItemDto toReservableCheckItem(
            BizSupplyPlanBase plan, SupplyPlanCommitmentLine line) {
        ReservableQuantityCheckItemDto item = new ReservableQuantityCheckItemDto();
        item.setRequestKey(line.requestKey());
        item.setReservationBill(toReservationBill(plan));
        item.setReservationBillProduct(toReservationBillProduct(line));
        item.setPdId(line.pdId());
        item.setSkuPdId(line.skuPdId());
        item.setWarehouseType(line.warehouseType());
        item.setStockUpType(line.stockUpType());
        item.setTargetReservationQuantity(line.quantity());
        return item;
    }

    private ReservationBillProductInfoDto toReservationBillProduct(SupplyPlanCommitmentLine line) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(line.sourceProductId());
        product.setLineKey(line.requestKey());
        return product;
    }

    private ReservationBillInfoDto toReservationBill(BizSupplyPlanBase plan) {
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(plan.getSourceOrderType());
        bill.setReservationBillId(plan.getSourceOrderId());
        bill.setReservationBillCode(plan.getSourceOrderCode());
        bill.setReservationBillCreatorId(plan.getSourceOrderBy());
        return bill;
    }

    /**
     * 为占用单据身份补充源头单据。
     *
     * <p>占用、释放、调整等占用族流水共用占用单据携带的源头单据；解析失败时保持为空，
     * 由 WMS 流水写入服务按业务单据兜底推导。</p>
     *
     * @param bill 占用单据身份
     * @param plan 供货计划
     * @return 已携带源头单据的占用单据身份
     */
    private ReservationBillInfoDto withOriginSourceBill(ReservationBillInfoDto bill, BizSupplyPlanBase plan) {
        bill.setOriginSourceBill(toOriginSourceBill(plan));
        return bill;
    }

    /**
     * 解析备货占用链路的源头单据身份，源头即销售订单（内销/出口）。
     *
     * <p>供货计划源单为销售订单时直接取源单身份四元组；源单为售后服务单（补发链路）时
     * 穿透取售后单记录的源销售订单；其余源单类型返回 null，由 WMS 按空兜底处理。</p>
     *
     * @param plan 供货计划
     * @return 源头销售订单身份，无法解析时返回 null
     */
    private OriginSourceBillInfoDto toOriginSourceBill(BizSupplyPlanBase plan) {
        Integer sourceOrderType = plan.getSourceOrderType();
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(sourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            return originSourceBill(sourceOrderType, plan.getSourceOrderId(),
                    plan.getSourceOrderCode(), plan.getSourceOrderBy());
        }
        if (Objects.equals(sourceOrderType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSales = bizAfterSalesOrderService.getById(plan.getSourceOrderId());
            if (afterSales == null) {
                return null;
            }
            return originSourceBill(afterSales.getSourceBillType(), afterSales.getSourceBillId(),
                    afterSales.getSourceBillCode(), afterSales.getSourceCreateBy());
        }
        return null;
    }

    /**
     * 按源头单据四元组构建源头单据身份。
     *
     * @param type 源头单据类型
     * @param id 源头单据 ID
     * @param code 源头单据编号快照
     * @param creatorId 源头单据制单人 ID 快照
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(Integer type, Long id, String code, Long creatorId) {
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(type);
        originSourceBill.setOriginSourceBillId(id);
        originSourceBill.setOriginSourceBillCode(code);
        originSourceBill.setOriginSourceBillCreatorId(creatorId);
        return originSourceBill;
    }

    private NodeBillInfoDto toNodeBill(BizSupplyPlanBase plan) {
        NodeBillInfoDto bill = new NodeBillInfoDto();
        bill.setNodeBillType(SUPPLY_PLAN_BILL_TYPE);
        bill.setNodeBillId(plan.getId());
        bill.setNodeBillCode(plan.getCode());
        bill.setNodeBillCreatorId(plan.getPreparedBy());
        return bill;
    }

    /**
     * 按稳定操作号与事件冻结时间填充统一远程请求字段，随 Saga 登记一次性固化。
     */
    private <T> WarehouseOperationReqDto<T> envelope(BizSupplyPlanBase plan, T data, String operationId,
                                                      LocalDateTime effectiveAt) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(plan.getOrgId());
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    private static BigDecimal nullToZero(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity;
    }
}
