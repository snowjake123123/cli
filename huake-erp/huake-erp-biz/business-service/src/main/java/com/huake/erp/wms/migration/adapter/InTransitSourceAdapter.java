package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationActionBillDto;
import com.huake.erp.wms.api.dto.migration.MigrationActionKeyConstants;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillLineInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationDocumentReferenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationDownstreamInboundBillDto;
import com.huake.erp.wms.api.dto.migration.MigrationInTransitSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationQuantityEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSceneCodeConstants;
import com.huake.erp.wms.api.dto.migration.MigrationSkuInfoDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationActionDescriptor;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDocumentSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationActionTraceAssembler;
import com.huake.erp.wms.migration.service.MigrationActionTraceQueryService;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 历史在途来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class InTransitSourceAdapter implements MigrationSourceStageAdapter {

    /**
     * 采购来源单据类型。
     */
    public static final int PURCHASE_SOURCE_TYPE = 3;
    /**
     * 生产来源单据类型。
     */
    public static final int PRODUCTION_SOURCE_TYPE = 7;
    /**
     * 委外来源单据类型。
     */
    public static final int OUTSOURCING_SOURCE_TYPE = 112;
    /**
     * 调拨来源单据类型。
     */
    public static final int TRANSFER_SOURCE_TYPE = 20;
    private static final String STAGE = "IN_TRANSIT";
    private static final int DRY_RUN_PAGE_SIZE = 500;
    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;
    @Resource
    private MigrationActionTraceQueryService actionTraceQueryService;
    @Resource
    private MigrationActionTraceAssembler actionTraceAssembler;

    /**
     * 按单据来源类型和 IBD 游标读取在途事实。
     *
     * @param context    来源扫描上下文
     * @param sourceType 来源单据类型
     * @param lastId     上一页最后 IBD 主键
     * @param limit      单页数量
     * @return 在途来源
     */
    public List<MigrationInTransitSourceDto> scan(MigrationSourceScanContext context, int sourceType,
                                                  Long lastId, Integer limit) {
        long startedAt = System.currentTimeMillis();
        List<MigrationDocumentSourceRecord> records = selectSources(context, sourceType, lastId, limit);
        log.info("在途来源分页查询完成，orgId={}，sourceType={}，lastId={}，limit={}，rows={}，耗时={}ms",
                0L, sourceType, lastId, limit, records.size(),
                System.currentTimeMillis() - startedAt);
        Map<Long, List<MigrationActionTraceSourceRecord>> candidates = actionTraceQueryService.inTransit(sourceType,
                records.stream().map(MigrationDocumentSourceRecord::getSourceLineId).distinct().toList());
        return records.stream().map(record -> toDto(record,
                candidates.getOrDefault(record.getSourceLineId(), List.of()))).toList();
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.IN_TRANSIT;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of();
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long startedAt = System.currentTimeMillis();
        log.info("在途来源 dry-run 开始，orgId={}，cutoffAt={}", context.sourceCutoffAt());
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        long[] counts = scanDryRunPages(context, result);
        long count = counts[0];
        long mismatch = counts[1];
        long excessReceipt = counts[2];
        result.getCandidateCounts().put("IN_TRANSIT_CANDIDATES", count);
        log.info("在途来源 dry-run 分页扫描完成，orgId={}，candidateCount={}，mismatchCount={}，excessReceiptCount={}，耗时={}ms",
                0L, count, mismatch, excessReceipt, System.currentTimeMillis() - startedAt);
        if (mismatch > 0) {
            result.getIssues().add(new MigrationDryRunIssue("IN_TRANSIT_SOURCE_NOT_CLOSED", STAGE, 2, mismatch,
                    "采购单外增品/次品入库不形成在途；已作废/冲回 IBD 不计入实收；其余采购、生产、委外、调拨仅在当前产品行缺失或实际有效实收为负时阻断；超量实收不阻断"));
        }
        if (excessReceipt > 0) {
            result.getIssues().add(new MigrationDryRunIssue("IN_TRANSIT_EXCESS_RECEIPT", STAGE, 1,
                    excessReceipt, "历史 IBD 原始实收超过来源产品行数量；迁移按形成量封顶冲销，保留原始超收证据，不将超收写入在途余额"));
        }
        return result;
    }

    /**
     * 分来源类型扫描 dry-run，避免为统计结果物化所有产品派生表。
     */
    private long[] scanDryRunPages(MigrationSourceScanContext context, MigrationSourceDryRunResult result) {
        long candidateCount = 0L;
        long mismatchCount = 0L;
        long excessReceiptCount = 0L;
        for (int sourceType : supportedSourceTypes()) {
            Long lastId = 0L;
            while (true) {
                List<MigrationDocumentSourceRecord> records = selectSources(context, sourceType, lastId,
                        DRY_RUN_PAGE_SIZE);
                candidateCount += records.size();
                mismatchCount += appendInvalidRecords(sourceType, records, result);
                excessReceiptCount += appendExcessReceiptRecords(sourceType, records, result);
                if (records.isEmpty() || records.size() < DRY_RUN_PAGE_SIZE) {
                    break;
                }
                lastId = nextCursor(lastId, records, sourceType);
            }
        }
        return new long[]{candidateCount, mismatchCount, excessReceiptCount};
    }

    /**
     * 登记当前页的异常来源，并返回异常数量。
     */
    private long appendInvalidRecords(int sourceType, List<MigrationDocumentSourceRecord> records,
                                      MigrationSourceDryRunResult result) {
        return records.stream().filter(this::isInvalid).peek(record -> result.addIssueRecordId(
                "IN_TRANSIT_SOURCE_NOT_CLOSED", sourceType + ":" + sourceKey(record))).count();
    }

    /**
     * 登记原始实收超过来源数量的历史数据。该类数据只告警，回放时按形成量封顶。
     */
    private long appendExcessReceiptRecords(int sourceType, List<MigrationDocumentSourceRecord> records,
                                            MigrationSourceDryRunResult result) {
        return records.stream().filter(this::isExcessReceipt).peek(record -> result.addIssueRecordId(
                "IN_TRANSIT_EXCESS_RECEIPT", sourceType + ":" + sourceKey(record))).count();
    }

    /**
     * 确认 IBD 游标严格前进，避免异常数据造成无限分页。
     */
    private Long nextCursor(Long lastId, List<MigrationDocumentSourceRecord> records, int sourceType) {
        Long nextId = records.get(records.size() - 1).getSourceId();
        if (nextId == null || (lastId != null && nextId <= lastId)) {
            throw new IllegalStateException("IN_TRANSIT_SOURCE_CURSOR_NOT_ADVANCED:" + sourceType);
        }
        return nextId;
    }

    /**
     * 按来源类型路由到仅关联该业务链路的分页 SQL。
     */
    private List<MigrationDocumentSourceRecord> selectSources(MigrationSourceScanContext context, int sourceType,
                                                              Long lastId, Integer limit) {
        List<MigrationDocumentSourceRecord> sources = switch (sourceType) {
            case PURCHASE_SOURCE_TYPE -> mapper.selectPurchaseInTransitSources(
                    context.sourceCutoffAt(), lastId, limit);
            case PRODUCTION_SOURCE_TYPE -> mapper.selectProductionInTransitSources(
                    context.sourceCutoffAt(), lastId, limit);
            case OUTSOURCING_SOURCE_TYPE -> mapper.selectOutsourcingInTransitSources(
                    context.sourceCutoffAt(), lastId, limit);
            case TRANSFER_SOURCE_TYPE -> mapper.selectTransferInTransitSources(
                    context.sourceCutoffAt(), lastId, limit);
            default -> throw new IllegalArgumentException("IN_TRANSIT_SOURCE_TYPE_UNSUPPORTED:" + sourceType);
        };
        List<MigrationDocumentSourceRecord> formationRoots = mapper.selectInTransitFormationRoots(sourceType,
                context.sourceCutoffAt(), lastId, limit);
        Map<String, MigrationDocumentSourceRecord> merged = new LinkedHashMap<>();
        sources.forEach(record -> merged.put(sourceKey(record), record));
        formationRoots.forEach(record -> merged.putIfAbsent(sourceKey(record), record));
        return merged.values().stream()
                .sorted(Comparator.comparing(MigrationDocumentSourceRecord::getSourceId,
                        Comparator.nullsLast(Long::compareTo)))
                .limit(limit)
                .toList();
    }

    /**
     * 返回固定扫描顺序，保证每次封存产生相同的来源分片顺序。
     *
     * <p>顺序必须按类型数值升序：在途分页游标为 "sourceType:ibdId" 复合键，
     * 封存校验按字典序比较相邻分片游标，非升序遍历会在类型边界形成伪倒退。</p>
     *
     * @return 在途来源单据类型
     */
    public List<Integer> supportedSourceTypes() {
        return List.of(PURCHASE_SOURCE_TYPE, PRODUCTION_SOURCE_TYPE, TRANSFER_SOURCE_TYPE, OUTSOURCING_SOURCE_TYPE);
    }

    private boolean isInvalid(MigrationDocumentSourceRecord record) {
        return record.getFormedQuantity() == null || record.getFormedQuantity().signum() < 0
                || record.getReceivedQuantity() == null || record.getReceivedQuantity().signum() < 0;
    }

    private String sourceKey(MigrationDocumentSourceRecord record) {
        String lineKey = record.getSourceLineId() == null
                ? String.valueOf(record.getSkuPdId()) : String.valueOf(record.getSourceLineId());
        return String.valueOf(record.getOrderId()) + ":" + lineKey;
    }

    private MigrationInTransitSourceDto toDto(MigrationDocumentSourceRecord record,
                                              List<MigrationActionTraceSourceRecord> candidates) {
        BigDecimal offsetQuantity = offsetQuantity(record);
        MigrationInTransitSourceDto source = new MigrationInTransitSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable(formationSourceTable(record.getOrderType()));
        source.setSourcePrimaryKey(String.valueOf(record.getSourceLineId() == null
                ? (record.getSourceId() == null ? record.getIbdId() : record.getSourceId())
                : record.getSourceLineId()));
        source.setSourceSubKey(record.getOrderId() == null ? null : "ORDER:" + record.getOrderId());
        source.setSourceEffectiveAt(record.getEffectiveAt());
        MigrationBillInfoDto bill = new MigrationBillInfoDto();
        bill.setOrderType(record.getOrderType());
        bill.setOrderId(record.getOrderId());
        bill.setOrderCode(record.getOrderCode());
        bill.setCreatorId(record.getOrderCreatorId());
        bill.setStatus(record.getSourceStatus());
        source.setSourceBill(bill);
        MigrationBillLineInfoDto line = new MigrationBillLineInfoDto();
        line.setLineId(record.getSourceLineId());
        line.setLineKey(record.getSourceLineId() == null ? null : String.valueOf(record.getSourceLineId()));
        line.setPdId(record.getPdId());
        line.setSkuPdId(record.getSkuPdId());
        line.setQuantity(record.getFormedQuantity());
        // 四类在途均只按单据、产品行和 SKU 识别，仓库与仓位不参与在途身份。
        line.setWarehouseId(0L);
        line.setPositionId(0L);
        source.setSourceLine(line);
        MigrationQuantityEvidenceDto evidence = new MigrationQuantityEvidenceDto();
        evidence.setInventoryQuantity(record.getFormedQuantity());
        evidence.setOutboundQuantity(offsetQuantity);
        evidence.setReconciliationResult(isExcessReceipt(record)
                ? "IN_TRANSIT_OFFSET_CAPPED_WITH_EXCESS_RECEIPT" : "IN_TRANSIT_SOURCE_RECONCILED");
        source.setQuantityEvidence(evidence);
        source.setDownstreamInboundStatus(record.getDownstreamInboundStatus());
        List<MigrationDownstreamInboundBillDto> downstreamBills = parseDownstreamBills(
                record.getDownstreamInboundBills());
        source.setDownstreamInboundBills(downstreamBills);
        source.setFormedQuantity(record.getFormedQuantity());
        source.setReceivedQuantity(offsetQuantity);
        source.setGrossReceivedQuantity(record.getGrossReceivedQuantity() == null
                ? record.getReceivedQuantity() : record.getGrossReceivedQuantity());
        source.setRemainingQuantity(record.getRemainingQuantity());
        source.setCloseReleaseRule(record.getCloseReleaseRule());
        source.setReleaseAt(record.getReleaseAt());
        source.setFormationEventKey(record.getFormationEventKey());
        source.setWarehouseType(record.getWarehouseType());
        MigrationSkuInfoDto snapshot = new MigrationSkuInfoDto();
        snapshot.setPdId(record.getPdId());
        snapshot.setSkuPdId(record.getSkuPdId());
        source.setCurrentProductSnapshot(snapshot);
        // 源头单据四字段：在途来源单据即链头（采购/生产/委外订单或调拨出库单），直接取自身单据事实。
        source.setOriginSourceBillType(record.getOrderType());
        source.setOriginSourceBillId(record.getOrderId());
        source.setOriginSourceBillCode(record.getOrderCode());
        source.setOriginSourceBillCreatorId(record.getOrderCreatorId());
        applyActionTrace(source, record, candidates, downstreamBills);
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    private void applyActionTrace(MigrationInTransitSourceDto source, MigrationDocumentSourceRecord record,
                                  List<MigrationActionTraceSourceRecord> candidates,
                                  List<MigrationDownstreamInboundBillDto> downstreamBills) {
        actionTraceAssembler.assembleActions(STAGE, record.getSourceLineId(), candidates,
                List.of(new MigrationActionDescriptor(11, MigrationActionKeyConstants.TRANSIT_FORM)));
        MigrationActionTraceSourceRecord base = candidates.get(0);
        List<MigrationActionTraceSourceRecord> actions = new ArrayList<>();
        actions.add(action(base, 11, MigrationActionKeyConstants.TRANSIT_FORM, null));
        for (MigrationDownstreamInboundBillDto bill : downstreamBills) {
            BigDecimal gross = bill.getReceivedQuantity().add(bill.getReversedQuantity());
            if (gross.signum() <= 0) {
                continue;
            }
            actions.add(action(base, 13, MigrationActionKeyConstants.TRANSIT_OFFSET_PREFIX + bill.getIbdId(), bill));
            if (bill.getReversedQuantity().signum() > 0) {
                actions.add(action(base, 11,
                        MigrationActionKeyConstants.TRANSIT_RESTORE_PREFIX + bill.getIbdId(), bill));
            }
        }
        if (closeActionRequired(record, downstreamBills)) {
            actions.add(action(base, 13, MigrationActionKeyConstants.CLOSE_RELEASE, null));
        }
        source.setSceneCode(base.getSceneCode());
        source.setActionTraces(actionTraceAssembler.assemble(STAGE, record.getSourceLineId(), actions));
        boolean replenishment = MigrationSceneCodeConstants.SALE_AFTER_REPLENISHMENT.equals(base.getSceneCode());
        // 补货链分两类：经供货计划源头生成（source_order_type=76/7 或生产单 source_order_id）必须解析出计划；
        // 销售单直接生成补货采购（source_order_type=0）无供货计划环节，计划引用允许缺失。
        boolean supplyPlanRequired = replenishment && Boolean.TRUE.equals(base.getSupplyPlanRequired());
        // 行级声明随载荷下发：声明锚行 WMS 预检要求计划引用必填，B 类直采空引用属合法缺省。
        source.setSupplyPlanRequired(supplyPlanRequired);
        source.setSupplyPlanRef(reference(base, true, "SUPPLY_PLAN_BILL_MISSING",
                record.getSourceLineId(), supplyPlanRequired));
        // 关联回溯目标单据可能已被合法删除（候选行内目标单据 EXISTS 判定）：目标不存在时允许缺失，禁止伪造。
        boolean relatedOrderRequired = replenishment && Boolean.TRUE.equals(base.getRelatedOrderRequired());
        source.setRelatedOrderRequired(relatedOrderRequired);
        source.setRelatedOrderRef(reference(base, false, "RELATED_ORDER_BILL_MISSING",
                record.getSourceLineId(), relatedOrderRequired));
    }

    private MigrationActionTraceSourceRecord action(MigrationActionTraceSourceRecord base, int actionType,
                                                    String actionKey, MigrationDownstreamInboundBillDto node) {
        MigrationActionTraceSourceRecord action = new MigrationActionTraceSourceRecord();
        action.setSourceId(base.getSourceId());
        action.setSceneCode(base.getSceneCode());
        action.setActionType(actionType);
        action.setActionKey(actionKey);
        action.setOriginBillType(base.getOriginBillType());
        action.setOriginBillId(base.getOriginBillId());
        action.setOriginBillCode(base.getOriginBillCode());
        action.setOriginBillCreatorId(base.getOriginBillCreatorId());
        action.setOriginLineId(base.getOriginLineId());
        boolean transferInboundNode = node != null && Integer.valueOf(20).equals(base.getBusinessBillType());
        action.setBusinessBillType(transferInboundNode ? node.getBillType() : base.getBusinessBillType());
        action.setBusinessBillId(transferInboundNode ? node.getBillId() : base.getBusinessBillId());
        action.setBusinessBillCode(transferInboundNode ? node.getBillCode() : base.getBusinessBillCode());
        action.setBusinessBillCreatorId(transferInboundNode ? node.getCreatorId()
                : base.getBusinessBillCreatorId());
        action.setBusinessLineId(transferInboundNode ? node.getLineId() : base.getBusinessLineId());
        action.setExecutionBillType(node == null ? base.getExecutionBillType() : node.getBillType());
        action.setExecutionBillId(node == null ? base.getExecutionBillId() : node.getBillId());
        action.setExecutionBillCode(node == null ? base.getExecutionBillCode() : node.getBillCode());
        action.setExecutionBillCreatorId(node == null ? base.getExecutionBillCreatorId() : node.getCreatorId());
        action.setExecutionLineId(node == null ? base.getExecutionLineId() : node.getLineId());
        return action;
    }

    private boolean closeActionRequired(MigrationDocumentSourceRecord record,
                                        List<MigrationDownstreamInboundBillDto> bills) {
        if (!isClosed(record)) {
            return false;
        }
        BigDecimal gross = bills.stream().map(bill -> bill.getReceivedQuantity().add(bill.getReversedQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return gross.min(record.getFormedQuantity()).compareTo(record.getFormedQuantity()) < 0;
    }

    private MigrationDocumentReferenceDto reference(MigrationActionTraceSourceRecord source,
                                                    boolean supplyPlan, String issueCode,
                                                    Long sourceId, boolean required) {
        // 两分支同为 Integer，避免 int 字面量与 Integer 混合引发三元表达式对 null 自动拆箱 NPE。
        Integer type = supplyPlan ? Integer.valueOf(76) : source.getRelatedOrderBillType();
        Long id = supplyPlan ? source.getSupplyPlanBillId() : source.getRelatedOrderBillId();
        String code = supplyPlan ? source.getSupplyPlanBillCode() : source.getRelatedOrderBillCode();
        Long creatorId = supplyPlan ? source.getSupplyPlanBillCreatorId() : source.getRelatedOrderBillCreatorId();
        Long lineId = supplyPlan ? source.getSupplyPlanLineId() : source.getRelatedOrderLineId();
        // absent 只看数据字段：supplyPlan 引用的 type 是调用方常量（76），计入会使「计划缺失放行」分支永不生效。
        boolean absent = id == null && code == null && creatorId == null && lineId == null;
        if (absent && !required) {
            return null;
        }
        // 制单人 -1 是系统制单（与组装器 invalidCreator 同口径）：仅空与 0 视为缺失。
        if (type == null || id == null || id <= 0 || code == null || code.isBlank()
                || creatorId == null || creatorId == 0 || lineId == null || lineId <= 0) {
            throw new IllegalStateException(issueCode + ":stage=" + STAGE + ":sourceId=" + sourceId);
        }
        MigrationActionBillDto bill = new MigrationActionBillDto();
        bill.setOrderType(type);
        bill.setOrderId(id);
        bill.setOrderCode(code);
        bill.setCreatorId(creatorId);
        MigrationDocumentReferenceDto reference = new MigrationDocumentReferenceDto();
        reference.setBill(bill);
        reference.setLineId(lineId);
        return reference;
    }

    private boolean isExcessReceipt(MigrationDocumentSourceRecord record) {
        return record.getReceivedQuantity() != null && record.getFormedQuantity() != null
                && record.getReceivedQuantity().compareTo(record.getFormedQuantity()) > 0;
    }

    private BigDecimal offsetQuantity(MigrationDocumentSourceRecord record) {
        if (record.getFormedQuantity() == null || record.getFormedQuantity().signum() < 0
                || record.getReceivedQuantity() == null || record.getReceivedQuantity().signum() < 0) {
            throw new IllegalStateException("IN_TRANSIT_QUANTITY_INVALID:" + record.getSourceId());
        }
        // 关闭/作废节点按在线业务规则冲销尚未实收的剩余在途，WMS 现有执行器以该字段作为本次总冲销量。
        if (isClosed(record)) {
            return record.getFormedQuantity();
        }
        BigDecimal offset = record.getInTransitOffsetQuantity();
        BigDecimal value = offset == null ? record.getReceivedQuantity().min(record.getFormedQuantity()) : offset;
        if (value.signum() < 0 || value.compareTo(record.getFormedQuantity()) > 0) {
            throw new IllegalStateException("IN_TRANSIT_OFFSET_QUANTITY_INVALID:" + record.getSourceId());
        }
        return value;
    }

    private boolean isClosed(MigrationDocumentSourceRecord record) {
        Integer status = record.getSourceStatus();
        return status != null && Set.of(-2, -1, 4, 5).contains(status);
    }

    private String formationSourceTable(Integer orderType) {
        return switch (orderType == null ? 0 : orderType) {
            case PURCHASE_SOURCE_TYPE -> "biz_purchase_order_product";
            case PRODUCTION_SOURCE_TYPE -> "biz_production_order_product";
            case OUTSOURCING_SOURCE_TYPE -> "pm_outsourcing_order_product";
            case TRANSFER_SOURCE_TYPE -> "wms_transfer_out_product_detail";
            default -> "wms_inv_ibd_record";
        };
    }

    /**
     * 解析下游入库单聚合证据。
     *
     * <p>格式固定为 type|id|code|creator|lineId|ibdId|received|reversed|effectiveAt|reversalAt，
     * 多单以 ;; 分隔。字段残缺直接阻断，禁止回退到上游订单伪造入库执行节点。</p>
     */
    private List<MigrationDownstreamInboundBillDto> parseDownstreamBills(String aggregate) {
        if (aggregate == null || aggregate.isBlank()) {
            return List.of();
        }
        List<MigrationDownstreamInboundBillDto> bills = new ArrayList<>();
        for (String token : aggregate.split(";;")) {
            String[] fields = token.split("\\|", -1);
            if (fields.length != 10) {
                throw new IllegalStateException("IN_TRANSIT_DOWNSTREAM_BILL_INVALID:" + token);
            }
            MigrationDownstreamInboundBillDto bill = new MigrationDownstreamInboundBillDto();
            bill.setBillType(Integer.valueOf(fields[0]));
            bill.setBillId(Long.valueOf(fields[1]));
            bill.setBillCode(fields[2]);
            bill.setCreatorId(Long.valueOf(fields[3]));
            bill.setLineId(Long.valueOf(fields[4]));
            bill.setIbdId(Long.valueOf(fields[5]));
            bill.setReceivedQuantity(new BigDecimal(fields[6]));
            bill.setReversedQuantity(new BigDecimal(fields[7]));
            if (!fields[8].isBlank()) {
                bill.setEffectiveAt(LocalDateTime.parse(fields[8]));
            }
            if (!fields[9].isBlank()) {
                bill.setReversalAt(LocalDateTime.parse(fields[9]));
            }
            bills.add(bill);
        }
        return bills;
    }
}

