package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationActionKeyConstants;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationFreezeReleaseSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationQuantityEvidenceDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationActionDescriptor;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationLegacyActionRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.MigrationActionTraceAssembler;
import com.huake.erp.wms.migration.service.MigrationActionTraceQueryService;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 旧冻结及释放来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class LegacyFreezeReleaseSourceAdapter implements MigrationSourceStageAdapter {

    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;
    /**
     * 拆分数量保留的小数位，与冻结数量精度一致。
     */
    private static final int QUANTITY_SCALE = 6;
    @Resource
    private MigrationActionTraceQueryService actionTraceQueryService;
    @Resource
    private MigrationActionTraceAssembler actionTraceAssembler;

    /**
     * 按冻结主键读取来源。
     * <p>冻结按「订单 + SKU」粒度发生，而 WMS 占用行锚定执行行：同一冻结对应同订单同 SKU
     * 多个并行物料行（如主料 BOM 与辅料组并行）时，按物料行拆分成多条来源，
     * 数量按各行应领量占比分摊（合计守恒），供 WMS 拆分为多行占用。</p>
     */
    public List<MigrationFreezeReleaseSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        List<MigrationLegacyActionRecord> records = mapper.selectLegacyFreezeReleases(
                context.sourceCutoffAt(), lastId, limit);
        Map<Long, List<MigrationActionTraceSourceRecord>> traces = actionTraceQueryService.freeze(
                records.stream().map(MigrationLegacyActionRecord::getSourceId).distinct().toList());
        List<MigrationFreezeReleaseSourceDto> sources = new ArrayList<>(records.size());
        for (MigrationLegacyActionRecord record : records) {
            sources.addAll(toDtos(record, traces.getOrDefault(record.getSourceId(), List.of())));
        }
        return sources;
    }

    /**
     * 执行行唯一时保持单条来源；多行且业务单不同时逐行拆分，每条来源仅携带自己的执行行候选，
     * 动作链装配互不干扰，避免同动作键多轨迹歧义。
     *
     * <p>多执行行但业务单一致（动作链回溯同一业务单，如同 SKU 合并出运单的重复产品行）
     * 时收敛为单条来源：归属同一业务单的执行行没有独立的数量份额，拆分会让下游无法行级回配，
     * 执行行锚按最小 executionLineId 确定性收敛（与 LEGACY_BIND 拆分收敛口径一致）。</p>
     */
    private List<MigrationFreezeReleaseSourceDto> toDtos(MigrationLegacyActionRecord record,
                                                         List<MigrationActionTraceSourceRecord> candidates) {
        if (candidates.isEmpty()) {
            // 候选查询门禁过滤后零候选（如执行单据引用失效）：按既有门禁错误形态上报，定位来源主键。
            throw new IllegalStateException("ACTION_BILL_MISSING:stage=" + sourceKind().name()
                    + ":sourceId=" + record.getSourceId());
        }
        Map<Long, MigrationActionTraceSourceRecord> lines = new LinkedHashMap<>();
        candidates.stream()
                .filter(item -> item.getExecutionLineId() != null)
                .forEach(item -> lines.putIfAbsent(item.getExecutionLineId(), item));
        if (lines.size() <= 1) {
            // 候选 JOIN 膨胀产生的重复行在此收敛：每条来源只携带唯一的执行行候选。
            MigrationActionTraceSourceRecord only = lines.isEmpty()
                    ? candidates.get(0) : lines.values().iterator().next();
            return List.of(toDto(record, List.of(only), null));
        }
        Map<Long, List<MigrationActionTraceSourceRecord>> byBusiness = new LinkedHashMap<>();
        lines.values().forEach(item -> byBusiness
                .computeIfAbsent(item.getBusinessBillId() == null ? Long.MIN_VALUE : item.getBusinessBillId(),
                        key -> new ArrayList<>())
                .add(item));
        if (byBusiness.size() == 1) {
            MigrationActionTraceSourceRecord anchor = lines.values().stream()
                    .min(java.util.Comparator.comparing(MigrationActionTraceSourceRecord::getExecutionLineId))
                    .orElse(lines.values().iterator().next());
            return List.of(toDto(record, List.of(anchor), null));
        }
        List<MigrationActionTraceSourceRecord> lineList = new ArrayList<>(lines.values());
        BigDecimal quantityTotal = lineList.stream()
                .map(line -> nvl(line.getExecutionLineQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal freezeRemaining = nvl(record.getQuantity());
        BigDecimal releasedRemaining = nvl(record.getReleasedQuantity());
        List<MigrationFreezeReleaseSourceDto> sources = new ArrayList<>(lineList.size());
        for (int index = 0; index < lineList.size(); index++) {
            MigrationActionTraceSourceRecord line = lineList.get(index);
            BigDecimal freezeShare = BigDecimal.ZERO;
            BigDecimal releasedShare = BigDecimal.ZERO;
            if (index == lineList.size() - 1) {
                // 末行兜底余量，保证拆分数量合计与原冻结/释放量守恒；应领量合计为零时全部归末行。
                freezeShare = freezeRemaining;
                releasedShare = releasedRemaining;
            } else if (quantityTotal.signum() > 0) {
                BigDecimal ratio = nvl(line.getExecutionLineQuantity())
                        .divide(quantityTotal, QUANTITY_SCALE, RoundingMode.HALF_UP);
                freezeShare = nvl(record.getQuantity()).multiply(ratio).setScale(QUANTITY_SCALE, RoundingMode.HALF_UP);
                releasedShare = nvl(record.getReleasedQuantity()).multiply(ratio)
                        .setScale(QUANTITY_SCALE, RoundingMode.HALF_UP);
                freezeRemaining = freezeRemaining.subtract(freezeShare);
                releasedRemaining = releasedRemaining.subtract(releasedShare);
            }
            sources.add(toDto(record, List.of(line),
                    new MigrationActionLineSplit(line.getExecutionLineId(), freezeShare, releasedShare)));
        }
        return sources;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private MigrationFreezeReleaseSourceDto toDto(MigrationLegacyActionRecord record,
                                                  List<MigrationActionTraceSourceRecord> candidates,
                                                  MigrationActionLineSplit split) {
        MigrationFreezeReleaseSourceDto source = new MigrationFreezeReleaseSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_frz_record");
        // 按执行行拆分时，来源主键追加行 ID 保证幂等唯一；游标解析取 ":" 前缀的物理冻结主键推进。
        source.setSourcePrimaryKey(split == null ? String.valueOf(record.getSourceId())
                : record.getSourceId() + ":" + split.lineId());
        source.setSourceEffectiveAt(record.getEffectiveAt());
        source.setFreezeIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_frz_record", record.getFrzId(), record.getEffectiveAt()));
        source.setInboundIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_ibd_record", record.getIbdId(), record.getEffectiveAt()));
        source.setInventoryIdentity(LegacyBalanceSourceAdapter.balanceIdentity(record.getInvId(),
                record.getSystemBatchId(), record.getEffectiveAt()));
        source.setPdId(record.getPdId());
        source.setSkuPdId(record.getSkuPdId());
        source.setWarehouseId(record.getWarehouseId());
        source.setPositionId(record.getPositionId());
        source.setSystemBatchId(record.getSystemBatchId());
        source.setWarehouseType(record.getWarehouseType());
        source.setStockUpType(record.getStockUpType());
        source.setFreezeQuantity(split == null ? record.getQuantity() : split.freezeQuantity());
        source.setReleaseQuantity(split == null ? record.getReleasedQuantity() : split.releasedQuantity());
        // 占用单据行 ID：单执行行时使用冻结记录的 relation_id，拆分时锚定各自执行行；
        // WMS 占用明细行锚定与 NOT NULL 约束都依赖该字段。
        source.setReservationBillLineId(split == null ? record.getRelationOrderLineId() : split.lineId());
        MigrationBillInfoDto reservationBill = new MigrationBillInfoDto();
        reservationBill.setOrderType(record.getRelationOrderType());
        reservationBill.setOrderId(record.getRelationOrderId());
        reservationBill.setOrderCode(record.getRelationOrderCode());
        reservationBill.setCreatorId(record.getRelationOrderCreatorId());
        source.setReservationBill(reservationBill);
        MigrationQuantityEvidenceDto evidence = new MigrationQuantityEvidenceDto();
        evidence.setFreezeQuantity(source.getFreezeQuantity());
        evidence.setReservedQuantity(source.getFreezeQuantity().subtract(
                source.getReleaseQuantity() == null ? java.math.BigDecimal.ZERO : source.getReleaseQuantity()));
        // 经绑定终结的冻结量（分配出库消耗）作为已分配量透传：回放侧聚合到占用行 allocated_qty，
        // 与绑定（LEGACY_BIND→allocation_detail）回放联动，形成"占用-分配-出库"完整数量链。
        evidence.setAllocatedQuantity(record.getAllocatedQuantity());
        evidence.setReconciliationResult("PENDING_RELEASE_REPLAY");
        source.setQuantityEvidence(evidence);
        // 旧字段仅保留来源审计；V2 动作轨迹中的三层单据和行由组装器执行严格完整性校验。
        source.setOriginSourceBillType(record.getOriginSourceBillType());
        source.setOriginSourceBillId(record.getOriginSourceBillId());
        source.setOriginSourceBillCode(record.getOriginSourceBillCode());
        source.setOriginSourceBillCreatorId(record.getOriginSourceBillCreatorId());
        List<MigrationActionDescriptor> actions = new java.util.ArrayList<>();
        actions.add(new MigrationActionDescriptor(0, MigrationActionKeyConstants.RESERVE));
        if (source.getReleaseQuantity() != null && source.getReleaseQuantity().signum() > 0) {
            actions.add(new MigrationActionDescriptor(1, MigrationActionKeyConstants.RELEASE));
        }
        source.setActionTraces(actionTraceAssembler.assembleActions(
                sourceKind().name(), record.getSourceId(), candidates, actions));
        source.setSceneCode(candidates.get(0).getSceneCode());
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.LEGACY_FREEZE_RELEASE;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        // 生产关系快照：冻结/释放共用同一适配器，差集由门禁逐 bill type 输出。
        return Set.of(7, 12, 13, 15, 20, 40, 42, 43, 62, 112, 113, 135, 136);
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long count = mapper.countLegacyFreezeReleases(context.sourceCutoffAt());
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("LEGACY_FREEZE_RELEASE", count);
        if (count == 0) {
            result.getIssues().add(new MigrationDryRunIssue("LEGACY_FREEZE_RELEASE_EMPTY", "LEGACY_FREEZE_RELEASE", 1, 0L,
                    "确认冻结记录范围；空阶段必须显式发送零记录尾片"));
        }
        return result;
    }

    /**
     * 冻结释放按执行行拆分的结果。
     *
     * @param lineId           执行节点产品行 ID
     * @param freezeQuantity   该行承担的冻结数量
     * @param releasedQuantity 该行承担的已释放数量
     */
    private record MigrationActionLineSplit(Long lineId, BigDecimal freezeQuantity, BigDecimal releasedQuantity) {
    }
}

