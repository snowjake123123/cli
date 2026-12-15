package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationActionKeyConstants;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBindSourceDto;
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
 * 旧库存绑定来源适配器。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class LegacyBindSourceAdapter implements MigrationSourceStageAdapter {

    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;
    /**
     * 拆分数量保留的小数位，与绑定数量精度一致。
     */
    private static final int QUANTITY_SCALE = 6;
    @Resource
    private MigrationActionTraceQueryService actionTraceQueryService;
    @Resource
    private MigrationActionTraceAssembler actionTraceAssembler;

    /**
     * 按绑定主键读取来源。
     * <p>合并出运单上同 SKU 的产品行分属多张销售单，一条绑定对应多个执行行时，
     * 按各行订单数量占比拆分成多条来源（合计守恒），分配与取消分配同比例拆分。</p>
     */
    public List<MigrationBindSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        List<MigrationLegacyActionRecord> records = mapper.selectLegacyBinds(context.sourceCutoffAt(), lastId, limit);
        Map<Long, List<MigrationActionTraceSourceRecord>> traces = actionTraceQueryService.bind(
                records.stream().map(MigrationLegacyActionRecord::getSourceId).distinct().toList());
        List<MigrationBindSourceDto> sources = new ArrayList<>(records.size());
        for (MigrationLegacyActionRecord record : records) {
            sources.addAll(toDtos(record, traces.getOrDefault(record.getSourceId(), List.of())));
        }
        return sources;
    }

    /**
     * 执行行唯一时保持单条来源；多行时逐行拆分，每条来源仅携带自己的执行行候选，
     * 动作链装配互不干扰，避免同动作键多轨迹歧义。
     *
     * <p>多执行行且份额互补（执行行数量合计 ≤ 绑定量，如 18 线直发/非直发双轨：直发行锚直发
     * 出库单产品行、非直发行锚包装单产品行，各自份额独立）时按执行行数量占比拆分，末行兜底守恒。</p>
     *
     * <p>多执行行但份额不独立（执行行数量合计 &gt; 绑定量，或数量全缺失无法判定——同 SKU 合并出运单
     * 按销售单拆出的重复产品行，动作链回溯同一冻结业务单）时收敛为单条来源：拆分会产生无独立
     * 数量意义的份额幻觉，让拣货/出库侧无法行级回配，执行行锚按最小 executionLineId 确定性收敛。</p>
     */
    private List<MigrationBindSourceDto> toDtos(MigrationLegacyActionRecord record,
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
            // 同业务单多执行行：数量互补（合计 ≤ 绑定量，直发/非直发双轨）才逐行拆分；
            // 份额不独立（重复行重复计数或数量缺失）时收敛单条，锚最小 executionLineId（问题 43 口径）。
            BigDecimal quantitySum = lines.values().stream()
                    .map(item -> nvl(item.getExecutionLineQuantity()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (quantitySum.signum() > 0 && quantitySum.compareTo(nvl(record.getQuantity())) <= 0) {
                return splitByLines(record, new ArrayList<>(lines.values()));
            }
            MigrationActionTraceSourceRecord anchor = lines.values().stream()
                    .min(java.util.Comparator.comparing(MigrationActionTraceSourceRecord::getExecutionLineId))
                    .orElse(lines.values().iterator().next());
            return List.of(toDto(record, List.of(anchor), null));
        }
        return splitByLines(record, new ArrayList<>(lines.values()));
    }

    /**
     * 按执行行数量占比拆分来源，末行兜底余量保证合计与原绑定量守恒。
     *
     * @param record   原始绑定动作记录
     * @param lineList 参与拆分的执行行候选（已按执行行去重）
     * @return 逐执行行的拆分来源
     */
    private List<MigrationBindSourceDto> splitByLines(MigrationLegacyActionRecord record,
                                                      List<MigrationActionTraceSourceRecord> lineList) {
        BigDecimal quantityTotal = lineList.stream()
                .map(line -> nvl(line.getExecutionLineQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remaining = nvl(record.getQuantity());
        List<MigrationBindSourceDto> sources = new ArrayList<>(lineList.size());
        for (int index = 0; index < lineList.size(); index++) {
            MigrationActionTraceSourceRecord line = lineList.get(index);
            BigDecimal share = BigDecimal.ZERO;
            if (index == lineList.size() - 1) {
                // 末行兜底余量，保证拆分数量合计与原绑定量守恒；订单数量合计为零时全部归末行。
                share = remaining;
            } else if (quantityTotal.signum() > 0) {
                BigDecimal ratio = nvl(line.getExecutionLineQuantity())
                        .divide(quantityTotal, QUANTITY_SCALE, RoundingMode.HALF_UP);
                share = nvl(record.getQuantity()).multiply(ratio).setScale(QUANTITY_SCALE, RoundingMode.HALF_UP);
                remaining = remaining.subtract(share);
            }
            sources.add(toDto(record, List.of(line),
                    new MigrationBindLineSplit(line.getExecutionLineId(), share)));
        }
        return sources;
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private MigrationBindSourceDto toDto(MigrationLegacyActionRecord record,
                                         List<MigrationActionTraceSourceRecord> candidates,
                                         MigrationBindLineSplit split) {
        MigrationBindSourceDto source = new MigrationBindSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_bd_record");
        // 按执行行拆分时，来源主键追加行 ID 保证幂等唯一；游标解析取 ":" 前缀的物理绑定主键推进。
        source.setSourcePrimaryKey(split == null ? String.valueOf(record.getSourceId())
                : record.getSourceId() + ":" + split.lineId());
        source.setSourceEffectiveAt(record.getEffectiveAt());
        source.setBindIdentity(LegacyBalanceSourceAdapter.identity("wms_inv_bd_record", record.getBindId(), record.getEffectiveAt()));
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
        // 绑定/取消分配数量：拆分时按执行行占比取值，单行保持原量。
        source.setQuantity(split == null ? record.getQuantity() : split.quantity());
        source.setRecordStatus(record.getRecordStatus());
        MigrationBillInfoDto executionBill = new MigrationBillInfoDto();
        executionBill.setOrderType(record.getRelationOrderType());
        executionBill.setOrderId(record.getRelationOrderId());
        executionBill.setOrderCode(record.getRelationOrderCode());
        executionBill.setCreatorId(record.getRelationOrderCreatorId());
        source.setExecutionBill(executionBill);
        // 执行行锚点与占用来源同口径：拆分时锚定各自执行行，单行使用绑定关系链主键；
        // WMS 分配回放按 executionLineId 消费。
        source.setExecutionLineId(split == null ? record.getExecutionLineId() : split.lineId());
        source.setBindStartAt(record.getEffectiveAt());
        boolean canceled = Integer.valueOf(2).equals(record.getRecordStatus());
        source.setEndResolution(canceled ? "LEGACY_BIND_INVALIDATED" : "PENDING_NEXT_BIND_OR_RELEASE");
        source.setCanceledQuantity(canceled
                ? (split == null ? record.getQuantity() : split.quantity()) : java.math.BigDecimal.ZERO);
        // 旧字段仅保留来源审计；V2 动作轨迹中的三层单据和行由组装器执行严格完整性校验。
        source.setOriginSourceBillType(record.getOriginSourceBillType());
        source.setOriginSourceBillId(record.getOriginSourceBillId());
        source.setOriginSourceBillCode(record.getOriginSourceBillCode());
        source.setOriginSourceBillCreatorId(record.getOriginSourceBillCreatorId());
        List<MigrationActionDescriptor> actions = new java.util.ArrayList<>();
        actions.add(new MigrationActionDescriptor(5, MigrationActionKeyConstants.ALLOCATE));
        if (source.getCanceledQuantity().signum() > 0) {
            actions.add(new MigrationActionDescriptor(6, MigrationActionKeyConstants.CANCEL_ALLOCATION));
        }
        source.setActionTraces(actionTraceAssembler.assembleActions(
                sourceKind().name(), record.getSourceId(), candidates, actions));
        source.setSceneCode(candidates.get(0).getSceneCode());
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.LEGACY_BIND;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of(15, 18, 20, 42, 43, 109, 113, 137);
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long count = mapper.countLegacyBinds(context.sourceCutoffAt());
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("LEGACY_BIND", count);
        if (count == 0) {
            result.getIssues().add(new MigrationDryRunIssue("LEGACY_BIND_EMPTY", "LEGACY_BIND", 1, 0L,
                    "确认绑定记录范围；空阶段必须显式发送零记录尾片"));
        }
        return result;
    }

    /**
     * 绑定按执行行拆分的结果。
     *
     * @param lineId   执行节点产品行 ID
     * @param quantity 该行承担的绑定数量
     */
    private record MigrationBindLineSplit(Long lineId, BigDecimal quantity) {
    }
}

