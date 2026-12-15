package com.huake.erp.wms.migration.adapter;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.api.dto.migration.MigrationActionBillDto;
import com.huake.erp.wms.api.dto.migration.MigrationActionKeyConstants;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillLineInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationDocumentReferenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationInboundSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationQuantityEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSkuInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceIdentityDto;
import com.huake.erp.wms.api.dto.migration.MigrationWarehousePositionInfoDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.dao.MigrationReturnEvidenceMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.LegacyInboundSourceClosure;
import com.huake.erp.wms.migration.model.LegacyInboundSourceRecord;
import com.huake.erp.wms.migration.model.LegacyInheritedBatchMapping;
import com.huake.erp.wms.migration.model.MaterialReturnSplitEvidence;
import com.huake.erp.wms.migration.model.MigrationActionDescriptor;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.model.ReturnInboundSplitClosure;
import com.huake.erp.wms.migration.model.SaleReturnSplitEvidence;
import com.huake.erp.wms.migration.service.MigrationActionTraceAssembler;
import com.huake.erp.wms.migration.service.MigrationActionTraceQueryService;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 旧库存入库来源只读适配器。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Slf4j
@Component
public class LegacyInboundSourceAdapter implements MigrationSourceStageAdapter {

    private static final int SEVERITY_BLOCKING = 2;
    private static final String STAGE_CODE = "LEGACY_INBOUND";
    private static final Set<Integer> SUPPORTED_BILL_TYPES = Set.of(
            BizSourceBillTypeEnum.NONE.getValue(),
            BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
            BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(),
            BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue(),
            BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
            BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(),
            BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(),
            BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());

    @Resource
    private MigrationDryRunMapper migrationDryRunMapper;

    @Resource
    private MigrationReturnEvidenceMapper migrationReturnEvidenceMapper;

    @Resource
    private MigrationDigestService migrationDigestService;

    @Resource
    private MigrationActionTraceQueryService actionTraceQueryService;

    @Resource
    private MigrationActionTraceAssembler actionTraceAssembler;

    /**
     * 将已读取的 IBD 来源根转换为 WMS 可消费的入库来源 DTO。
     *
     * <p>该转换只复制旧库已存在的字段；成本、历史批次或产品行缺失时保持为空，
     * 交由 WMS 预检查输出阻断问题，不用默认值掩盖来源缺口。</p>
     *
     * @param records IBD 来源根
     * @return WMS 入库来源 DTO
     */
    public List<MigrationInboundSourceDto> toInboundSourceDtos(List<LegacyInboundSourceRecord> records) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        Map<Long, List<LegacyInheritedBatchMapping>> inheritedMappings = loadInheritedMappings(records);
        Map<Long, List<MigrationActionTraceSourceRecord>> actionCandidates = loadActionCandidates(records);
        return records.stream().flatMap(record -> {
            List<MigrationInboundSourceDto> values = new ArrayList<>();
            List<LegacyInheritedBatchMapping> mappings = inheritedMappings.get(record.getIbdId());
            if (mappings == null || mappings.isEmpty()) {
                addForwardAndReversal(values, record, toInboundSourceDto(record),
                        actionCandidates.getOrDefault(record.getIbdId(), List.of()));
            } else {
                for (LegacyInheritedBatchMapping mapping : mappings) {
                    addForwardAndReversal(values, record, toInheritedInboundSourceDto(record, mapping),
                            actionCandidates.getOrDefault(record.getIbdId(), List.of()));
                }
            }
            return values.stream();
        }).toList();
    }

    private void addForwardAndReversal(List<MigrationInboundSourceDto> values,
                                       LegacyInboundSourceRecord record,
                                       MigrationInboundSourceDto forward,
                                       List<MigrationActionTraceSourceRecord> candidates) {
        applyActionTrace(forward, record, candidates, 3, MigrationActionKeyConstants.INBOUND);
        values.add(forward);
        if (record.getRushBackTime() != null || Integer.valueOf(2).equals(record.getRecordStatus())) {
            MigrationInboundSourceDto reversal = toReversalSourceDto(record, forward);
            applyActionTrace(reversal, record, candidates, 4, MigrationActionKeyConstants.REVERSE_INBOUND);
            values.add(reversal);
        }
    }

    private Map<Long, List<MigrationActionTraceSourceRecord>> loadActionCandidates(
            List<LegacyInboundSourceRecord> records) {
        return actionTraceQueryService.inbound(records.stream().map(LegacyInboundSourceRecord::getIbdId)
                .filter(Objects::nonNull).distinct().toList());
    }

    private void applyActionTrace(MigrationInboundSourceDto source, LegacyInboundSourceRecord record,
                                  List<MigrationActionTraceSourceRecord> candidates,
                                  int actionType, String actionKey) {
        source.setActionTraces(actionTraceAssembler.assembleActions(STAGE_CODE, record.getIbdId(), candidates,
                List.of(new MigrationActionDescriptor(actionType, actionKey))));
        MigrationActionTraceSourceRecord candidate = candidates.get(0);
        source.setSceneCode(candidate.getSceneCode());
        source.setSourceBillRef(reference(candidate.getBusinessBillType(), candidate.getBusinessBillId(),
                candidate.getBusinessBillCode(), candidate.getBusinessBillCreatorId(),
                candidate.getBusinessLineId()));
        source.setRelatedOrderRef(reference(candidate.getOriginBillType(), candidate.getOriginBillId(),
                candidate.getOriginBillCode(), candidate.getOriginBillCreatorId(), candidate.getOriginLineId()));
        source.setRecordDigest(migrationDigestService.digest(source));
    }

    private MigrationDocumentReferenceDto reference(Integer type, Long id, String code,
                                                    Long creatorId, Long lineId) {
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

    private Map<Long, List<LegacyInheritedBatchMapping>> loadInheritedMappings(
            List<LegacyInboundSourceRecord> records) {
        List<Long> ibdIds = records.stream().map(LegacyInboundSourceRecord::getIbdId)
                .filter(Objects::nonNull).distinct().toList();
        if (ibdIds.isEmpty()) {
            return Map.of();
        }
        return migrationDryRunMapper.selectLegacyInheritedBatchMappings(ibdIds).stream()
                .collect(Collectors.groupingBy(LegacyInheritedBatchMapping::inboundIbdId));
    }

    private MigrationInboundSourceDto toInheritedInboundSourceDto(
            LegacyInboundSourceRecord record,
            LegacyInheritedBatchMapping mapping) {
        MigrationInboundSourceDto source = toInboundSourceDto(record);
        source.setSourceSubKey(mapping.sourceSubKey());
        source.setSourcePrimaryKey(record.getIbdId() + ":" + mapping.sourceSubKey());
        source.getInboundIdentity().setSourceSubKey(mapping.sourceSubKey());
        source.getInboundLine().setLineId(mapping.inboundProductLineId());
        source.getInboundLine().setQuantity(mapping.sourceQuantity());
        source.setSystemBatchId(mapping.legacySystemBatchId());
        source.setSystemBatchNo(mapping.systemBatchNo());
        source.setRecordDigest(migrationDigestService.digest(source));
        return source;
    }

    /**
     * 为已冲回 IBD 构造独立的逆向来源片，保留正向来源片并通过稳定身份引用原 IBD。
     *
     * @param record  旧 IBD 来源根
     * @param forward 正向入库来源片
     * @return 冲销入库来源片
     */
    private MigrationInboundSourceDto toReversalSourceDto(LegacyInboundSourceRecord record,
                                                          MigrationInboundSourceDto forward) {
        MigrationInboundSourceDto reversal = toInboundSourceDto(record);
        String splitKey = Objects.toString(forward.getReturnSplitKey(), "ROOT");
        reversal.setSourceSubKey("REVERSE_INBOUND:" + splitKey);
        reversal.setSourcePrimaryKey(record.getIbdId() + ":REVERSE_INBOUND:" + splitKey);
        reversal.setSourceEffectiveAt(record.getRushBackTime());
        reversal.setReversalIdentity(forward.getInboundIdentity());
        reversal.setInboundIdentity(forward.getInboundIdentity());
        reversal.setInboundLine(copyLine(forward.getInboundLine()));
        reversal.getQuantityEvidence().setReconciliationResult("LEGACY_IBD_REVERSE_SOURCE");
        reversal.setRecordDigest(migrationDigestService.digest(reversal));
        return reversal;
    }

    private MigrationBillLineInfoDto copyLine(MigrationBillLineInfoDto source) {
        MigrationBillLineInfoDto target = new MigrationBillLineInfoDto();
        target.setLineId(source.getLineId());
        target.setPdId(source.getPdId());
        target.setSkuPdId(source.getSkuPdId());
        target.setQuantity(source.getQuantity());
        target.setWarehouseId(source.getWarehouseId());
        target.setPositionId(source.getPositionId());
        return target;
    }

    /**
     * 将销售退货按已核平的原出库明细拆分证据转换为 WMS 入库来源 DTO。
     *
     * @param records  销售退货 IBD 根
     * @param closures 原出库明细拆分闭合结果
     * @return 带原出库引用的入库来源 DTO
     */
    public List<MigrationInboundSourceDto> toSaleReturnSourceDtos(
            List<LegacyInboundSourceRecord> records, List<ReturnInboundSplitClosure> closures) {
        Map<Long, List<ReturnInboundSplitClosure>> grouped = closures.stream()
                .collect(Collectors.groupingBy(ReturnInboundSplitClosure::ibdId));
        Map<Long, List<LegacyInheritedBatchMapping>> inheritedMappings = loadInheritedMappings(records);
        Map<Long, List<MigrationActionTraceSourceRecord>> actionCandidates = loadActionCandidates(records);
        List<MigrationInboundSourceDto> result = new ArrayList<>();
        for (LegacyInboundSourceRecord record : records) {
            List<ReturnInboundSplitClosure> splits = grouped.get(record.getIbdId());
            if (splits == null || splits.isEmpty()) {
                throw new IllegalStateException("RETURN_SPLIT_EVIDENCE_MISSING:" + record.getIbdId());
            }
            for (ReturnInboundSplitClosure split : splits) {
                List<LegacyInheritedBatchMapping> mappings = inheritedMappings.getOrDefault(record.getIbdId(),
                        List.of()).stream().filter(mapping -> matchesInheritedBatchMapping(split, mapping)).toList();
                if (mappings.isEmpty()) {
                    throw new IllegalStateException("RETURN_INHERITED_BATCH_MAPPING_MISSING:" + record.getIbdId());
                }
                for (LegacyInheritedBatchMapping mapping : mappings) {
                    MigrationInboundSourceDto source = toInheritedInboundSourceDto(record, mapping);
                    setOriginalOutboundReference(source, split);
                    MigrationBillLineInfoDto outboundLine = new MigrationBillLineInfoDto();
                    outboundLine.setLineId(split.sourceOutboundLineId());
                    outboundLine.setLineKey(split.sourceOutboundBillType() + ":" + split.sourceOutboundBillId());
                    outboundLine.setSkuPdId(split.skuPdId());
                    outboundLine.setQuantity(mapping.sourceQuantity());
                    source.setOriginalOutboundLine(outboundLine);
                    source.setOriginalOutboundQuantity(mapping.sourceQuantity());
                    source.setActualReturnQuantity(mapping.sourceQuantity());
                    source.setReturnSplitKey(mapping.sourceSubKey());
                    source.setRecordDigest(migrationDigestService.digest(source));
                    addForwardAndReversal(result, record, source,
                            actionCandidates.getOrDefault(record.getIbdId(), List.of()));
                }
            }
        }
        return result;
    }

    private MigrationInboundSourceDto toInboundSourceDto(LegacyInboundSourceRecord record) {
        MigrationInboundSourceDto source = new MigrationInboundSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_ibd_record");
        source.setSourcePrimaryKey(String.valueOf(record.getIbdId()));
        source.setSourceEffectiveAt(record.getOperateTime());
        source.setInventoryIdentity(balanceIdentity(record.getInvId(), record.getSystemBatchId(),
                record.getOperateTime()));
        source.setInboundIdentity(identity("wms_inv_ibd_record", record.getIbdId(), null, record.getOperateTime()));

        MigrationBillInfoDto bill = new MigrationBillInfoDto();
        bill.setOrderType(record.getBillType());
        bill.setOrderId(record.getBillId());
        bill.setOrderCode(record.getBillCode());
        bill.setCreatorId(record.getBillCreatorId());
        source.setInboundBill(bill);

        MigrationBillLineInfoDto line = new MigrationBillLineInfoDto();
        line.setLineId(record.getInboundBillLineId());
        line.setPdId(record.getPdId());
        line.setSkuPdId(record.getSkuPdId());
        line.setQuantity(record.getOperateCount());
        line.setWarehouseId(record.getWarehouseId());
        line.setPositionId(record.getPositionId());
        source.setInboundLine(line);

        MigrationSkuInfoDto sku = new MigrationSkuInfoDto();
        sku.setPdId(record.getPdId());
        sku.setSkuPdId(record.getSkuPdId());
        source.setSku(sku);

        MigrationWarehousePositionInfoDto warehousePosition = new MigrationWarehousePositionInfoDto();
        warehousePosition.setWarehouseId(record.getWarehouseId());
        warehousePosition.setWarehouseType(record.getWarehouseType());
        warehousePosition.setPositionId(record.getPositionId());
        source.setWarehousePosition(warehousePosition);

        MigrationQuantityEvidenceDto quantity = new MigrationQuantityEvidenceDto();
        quantity.setInventoryQuantity(record.getRemnantInvCount());
        quantity.setAvailableQuantity(record.getRemnantAvlCount());
        quantity.setOutboundQuantity(record.getOperateCount());
        quantity.setReconciliationResult("LEGACY_IBD_SOURCE");
        quantity.setEvidenceDigest(migrationDigestService.digest(quantity));
        source.setQuantityEvidence(quantity);
        source.setInboundSourceType(record.getBillType());
        source.setSystemBatchId(record.getSystemBatchId());
        source.setSystemBatchNo(record.getSystemBatchNo());
        source.setUnitPrice(record.getUnitPrice());
        source.setAmount(record.getCost());
        source.setSourceCostAmount(record.getCost());
        source.setDocumentCostAmount(record.getDocumentCostAmount());
        source.setCurrency("CNY");
        source.setSourceModifiedBy(record.getCostModifiedBy());
        source.setSourceModifiedAt(record.getCostModifiedAt());
        // 源头单据四字段：旧库关系链回溯的链头单据事实（销售/采购/生产/委外订单、调拨出库单等）；
        // 旧字段仅保留来源审计；V2 动作轨迹中的三层单据和行由组装器执行严格完整性校验。
        source.setOriginSourceBillType(record.getOriginSourceBillType());
        source.setOriginSourceBillId(record.getOriginSourceBillId());
        source.setOriginSourceBillCode(record.getOriginSourceBillCode());
        source.setOriginSourceBillCreatorId(record.getOriginSourceBillCreatorId());
        source.setRecordDigest(migrationDigestService.digest(source));
        return source;
    }

    private MigrationSourceIdentityDto identity(String table, Long id, String subKey,
                                                java.time.LocalDateTime effectiveAt) {
        MigrationSourceIdentityDto identity = new MigrationSourceIdentityDto();
        identity.setSourceTable(table);
        identity.setSourcePrimaryKey(String.valueOf(id));
        identity.setSourceSubKey(subKey);
        identity.setSourceEffectiveAt(effectiveAt);
        return identity;
    }

    private MigrationSourceIdentityDto balanceIdentity(Long inventoryId, Long systemBatchId,
                                                       java.time.LocalDateTime effectiveAt) {
        MigrationSourceIdentityDto identity = identity("wms_inv_base", inventoryId, null, effectiveAt);
        identity.setSourceSubKey(systemBatchId == null ? null : "BATCH:" + systemBatchId);
        return identity;
    }

    /**
     * 批量读取销售退货的原出库拆分证据；调用方负责按 SKU 和数量核平。
     *
     * @param context 来源扫描上下文
     * @param billIds 销售退货入库单 ID
     * @return 销售退货拆分证据
     */
    public List<SaleReturnSplitEvidence> scanSaleReturnEvidence(MigrationSourceScanContext context,
                                                                List<Long> billIds) {
        if (billIds == null || billIds.isEmpty()) {
            return List.of();
        }
        return migrationReturnEvidenceMapper.selectSaleReturnSplitEvidence(
                billIds);
    }

    /**
     * 按原出库批次证据核平销售退货入库来源，不执行数量比例分配。
     *
     * @param records   销售退货 IBD 来源根
     * @param evidences 原出库批次证据
     * @return 销售退货拆分片
     */
    public List<ReturnInboundSplitClosure> closeSaleReturnSplits(
            List<LegacyInboundSourceRecord> records,
            List<SaleReturnSplitEvidence> evidences) {
        List<LegacyInboundSourceRecord> distinctRecords = records.stream()
                .collect(Collectors.toMap(LegacyInboundSourceRecord::getIbdId, value -> value,
                        (left, right) -> left))
                .values().stream().toList();
        Map<String, List<LegacyInboundSourceRecord>> roots = distinctRecords.stream()
                .collect(Collectors.groupingBy(this::returnSubjectSkuKey));
        Map<String, List<SaleReturnSplitEvidence>> evidenceGroups = evidences.stream()
                .collect(Collectors.groupingBy(this::returnEvidenceSubjectSkuKey));
        List<ReturnInboundSplitClosure> closures = new ArrayList<>();
        Set<String> splitKeys = new HashSet<>();
        for (Map.Entry<String, List<LegacyInboundSourceRecord>> rootEntry : roots.entrySet()) {
            List<SaleReturnSplitEvidence> allEvidence = evidenceGroups.getOrDefault(rootEntry.getKey(), List.of());
            List<SaleReturnSplitEvidence> ordered = sortSaleReturnEvidences(allEvidence);
            List<LegacyInboundSourceRecord> matchedRoots = rootEntry.getValue();
            if (matchedRoots == null || matchedRoots.isEmpty()) {
                throw new IllegalStateException("RETURN_IBD_ROOT_NOT_UNIQUE");
            }
            if (ordered.isEmpty()) {
                throw new IllegalStateException("RETURN_OUTBOUND_EVIDENCE_MISSING");
            }
            validateReturnEvidence(ordered, matchedRoots.get(0));
            int evidenceIndex = 0;
            BigDecimal evidenceRemaining = ordered.isEmpty() ? BigDecimal.ZERO
                    : ordered.get(0).outboundQuantity();
            for (LegacyInboundSourceRecord root : matchedRoots.stream()
                    .sorted(Comparator.comparing(LegacyInboundSourceRecord::getOperateTime,
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(LegacyInboundSourceRecord::getIbdId)).toList()) {
                BigDecimal remaining = root.getOperateCount();
                while (remaining.signum() > 0 && evidenceIndex < ordered.size()) {
                    SaleReturnSplitEvidence evidence = ordered.get(evidenceIndex);
                    if (evidence.outboundAt() == null || root.getOperateTime() == null
                            || evidence.outboundAt().isAfter(root.getOperateTime())) {
                        break;
                    }
                    BigDecimal splitQuantity = remaining.min(evidenceRemaining);
                    if (splitQuantity.signum() > 0) {
                        SaleReturnSplitEvidence rootEvidence = findRootEvidence(root, evidence, allEvidence);
                        String splitKey = buildReturnSplitKey(root, evidence);
                        if (!splitKeys.add(splitKey)) {
                            throw new IllegalStateException("RETURN_SPLIT_KEY_DUPLICATE");
                        }
                        closures.add(new ReturnInboundSplitClosure(root.getIbdId(), root.getBillId(),
                                root.getSkuPdId(), rootEvidence.inboundProductId(), rootEvidence.billProductSkuId(),
                                evidence.sourceOutboundBillType(), evidence.sourceOutboundBillId(),
                                evidence.sourceOutboundLineId(), evidence.sourceInboundLineId(),
                                evidence.returnableBatchKey(),
                                splitQuantity, splitKey));
                        remaining = remaining.subtract(splitQuantity);
                        evidenceRemaining = evidenceRemaining.subtract(splitQuantity);
                    }
                    if (evidenceRemaining.signum() <= 0) {
                        evidenceIndex++;
                        if (evidenceIndex < ordered.size()) {
                            evidenceRemaining = ordered.get(evidenceIndex).outboundQuantity();
                        }
                    }
                }
                if (remaining.signum() > 0) {
                    throw new IllegalStateException("RETURN_SPLIT_QUANTITY_NOT_CLOSED");
                }
            }
        }
        if (closures.isEmpty() && !distinctRecords.isEmpty()) {
            throw new IllegalStateException("RETURN_SPLIT_EVIDENCE_MISSING");
        }
        return closures;
    }

    /**
     * 数量池按销售主体和 SKU 共享，但产品行必须回到当前退货入库单。
     * 同一 OBD 被多张退货单复用时，不能把另一张退货单的产品行 ID 写入当前拆分片。
     *
     * @param root        当前退货 IBD 根
     * @param evidence    当前 FIFO 消费的 OBD 证据
     * @param allEvidence 当前主体 SKU 的原始证据（去重前）
     * @return 当前退货入库单对应的证据
     */
    private SaleReturnSplitEvidence findRootEvidence(LegacyInboundSourceRecord root,
                                                     SaleReturnSplitEvidence evidence,
                                                     List<SaleReturnSplitEvidence> allEvidence) {
        return allEvidence.stream()
                .filter(candidate -> Objects.equals(candidate.billId(), root.getBillId())
                        && Objects.equals(candidate.sourceOutboundLineId(), evidence.sourceOutboundLineId()))
                .findFirst()
                .orElse(evidence);
    }

    /**
     * 按生产领料/委外发料的原 OBD 明细闭合退料来源。
     * 按出库时间和 OBD ID 先出先退，允许一个来源物料行对应多条 OBD。
     *
     * @param records   生产、委外退料 IBD 来源根
     * @param evidences 原实际出库证据
     * @return 退料拆分闭合结果
     */
    public List<ReturnInboundSplitClosure> closeMaterialReturnSplits(
            List<LegacyInboundSourceRecord> records, List<MaterialReturnSplitEvidence> evidences) {
        Map<String, List<MaterialReturnSplitEvidence>> evidencesByReturnLine = evidences.stream()
                .collect(Collectors.groupingBy(this::materialReturnEvidenceKey));
        Map<Long, BigDecimal> consumedOutboundQuantity = new HashMap<>();
        List<ReturnInboundSplitClosure> result = new ArrayList<>();
        List<LegacyInboundSourceRecord> orderedRoots = records.stream()
                .sorted(Comparator.comparing(this::materialReturnRootKey)
                        .thenComparing(LegacyInboundSourceRecord::getOperateTime,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(LegacyInboundSourceRecord::getIbdId))
                .toList();
        for (LegacyInboundSourceRecord root : orderedRoots) {
            List<MaterialReturnSplitEvidence> candidates = evidencesByReturnLine.get(materialReturnRootKey(root));
            if (candidates == null || candidates.isEmpty()) {
                throw new IllegalStateException("MATERIAL_RETURN_SPLIT_EVIDENCE_MISSING:" + root.getIbdId());
            }
            if (candidates.stream().anyMatch(this::invalidMaterialReturnEvidence)) {
                throw new IllegalStateException("MATERIAL_RETURN_SPLIT_EVIDENCE_INVALID:" + root.getIbdId());
            }
            result.addAll(closeMaterialReturnRoot(root, sortMaterialReturnEvidences(candidates),
                    consumedOutboundQuantity));
        }
        return result;
    }

    /**
     * 按原实际出库明细的剩余可归属数量，为一条旧退料 IBD 建立拆分片。
     *
     * <p>退料可以落到与领料或发料不同的仓位，因此仓库、仓位仅保留在原 OBD 证据中，
     * 不能参与退料根的匹配。已消费数量以 OBD 为全局维度累计，避免多个退料 IBD 重复引用
     * 同一笔旧实际出库。</p>
     *
     * @param root                     旧退料入库根
     * @param evidences                已排序的原实际出库证据
     * @param consumedOutboundQuantity 各旧 OBD 已被退料消耗的数量
     * @return 当前退料根的闭合拆分片
     */
    private List<ReturnInboundSplitClosure> closeMaterialReturnRoot(
            LegacyInboundSourceRecord root, List<MaterialReturnSplitEvidence> evidences,
            Map<Long, BigDecimal> consumedOutboundQuantity) {
        if (root.getOperateCount() == null || root.getOperateCount().signum() <= 0) {
            throw new IllegalStateException("MATERIAL_RETURN_SPLIT_QUANTITY_INVALID:" + root.getIbdId());
        }
        BigDecimal remaining = root.getOperateCount();
        List<ReturnInboundSplitClosure> closures = new ArrayList<>();
        for (MaterialReturnSplitEvidence evidence : selectRootMaterialReturnEvidences(root, evidences)) {
            if (remaining.signum() <= 0) {
                break;
            }
            BigDecimal consumed = consumedOutboundQuantity.getOrDefault(evidence.sourceOutboundLineId(), BigDecimal.ZERO);
            BigDecimal available = evidence.outboundQuantity().subtract(consumed);
            if (available.signum() <= 0) {
                continue;
            }
            BigDecimal splitQuantity = remaining.min(available);
            consumedOutboundQuantity.put(evidence.sourceOutboundLineId(), consumed.add(splitQuantity));
            closures.add(new ReturnInboundSplitClosure(root.getIbdId(), root.getBillId(), root.getSkuPdId(),
                    evidence.inboundProductId(), evidence.sourceMaterialLineId(), evidence.sourceOutboundBillType(),
                    evidence.sourceOutboundBillId(), evidence.sourceOutboundLineId(),
                    evidence.sourceInboundLineId(),
                    "OBD:" + evidence.sourceOutboundLineId(), splitQuantity,
                    buildMaterialReturnSplitKey(root, evidence)));
            remaining = remaining.subtract(splitQuantity);
        }
        if (remaining.signum() > 0) {
            throw new IllegalStateException("MATERIAL_RETURN_SPLIT_EXCEEDS_OUTBOUND:" + root.getIbdId());
        }
        return closures;
    }

    /**
     * 在退料单和 SKU 相同的证据中按退料产品行消歧；历史根缺少产品行回填时，仅允许唯一产品行继续。
     *
     * @param root      旧退料入库根
     * @param evidences 同退料单和 SKU 的来源证据
     * @return 当前根允许消费的来源证据
     */
    private List<MaterialReturnSplitEvidence> selectRootMaterialReturnEvidences(
            LegacyInboundSourceRecord root, List<MaterialReturnSplitEvidence> evidences) {
        if (root.getInboundBillLineId() != null) {
            List<MaterialReturnSplitEvidence> matched = evidences.stream()
                    .filter(evidence -> Objects.equals(root.getInboundBillLineId(), evidence.inboundProductId()))
                    .toList();
            if (!matched.isEmpty()) {
                return matched;
            }
        }
        Set<Long> productIds = evidences.stream().map(MaterialReturnSplitEvidence::inboundProductId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (productIds.size() != 1) {
            throw new IllegalStateException("MATERIAL_RETURN_SPLIT_ROOT_NOT_UNIQUE:" + root.getIbdId());
        }
        return evidences;
    }

    /**
     * 生成退料根与来源产品行的匹配键，不以退料落位限制原出库来源。
     */
    private String materialReturnRootKey(LegacyInboundSourceRecord root) {
        return root.getBillId() + ":" + root.getSkuPdId();
    }

    /**
     * 生成退料来源证据的匹配键。
     */
    private String materialReturnEvidenceKey(MaterialReturnSplitEvidence evidence) {
        return evidence.billId() + ":" + evidence.skuPdId();
    }

    /**
     * 批量读取生产、委外退料对应的原实际出库 OBD 证据。
     */
    public List<MaterialReturnSplitEvidence> scanMaterialReturnEvidence(
            MigrationSourceScanContext context, List<Long> billIds) {
        if (billIds == null || billIds.isEmpty()) {
            return List.of();
        }
        return migrationReturnEvidenceMapper.selectMaterialReturnSplitEvidence(
                billIds);
    }

    /**
     * 将生产/委外退料按 OBD 证据转换为 WMS 来源 DTO。
     */
    public List<MigrationInboundSourceDto> toMaterialReturnSourceDtos(
            List<LegacyInboundSourceRecord> records, List<ReturnInboundSplitClosure> closures) {
        Map<Long, LegacyInboundSourceRecord> roots = records.stream()
                .collect(Collectors.toMap(LegacyInboundSourceRecord::getIbdId, value -> value));
        Map<Long, List<LegacyInheritedBatchMapping>> inheritedMappings = loadInheritedMappings(records);
        Map<Long, List<MigrationActionTraceSourceRecord>> actionCandidates = loadActionCandidates(records);
        List<MigrationInboundSourceDto> result = new ArrayList<>();
        for (ReturnInboundSplitClosure split : closures) {
            LegacyInboundSourceRecord record = roots.get(split.ibdId());
            if (record == null) {
                throw new IllegalStateException("MATERIAL_RETURN_IBD_ROOT_NOT_FOUND");
            }
            List<LegacyInheritedBatchMapping> mappings = inheritedMappings.getOrDefault(record.getIbdId(),
                    List.of()).stream().filter(mapping -> matchesInheritedBatchMapping(split, mapping)).toList();
            if (mappings.isEmpty()) {
                throw new IllegalStateException("MATERIAL_RETURN_INHERITED_BATCH_MAPPING_MISSING:"
                        + record.getIbdId());
            }
            for (LegacyInheritedBatchMapping mapping : mappings) {
                MigrationInboundSourceDto source = toInheritedInboundSourceDto(record, mapping);
                setOriginalOutboundReference(source, split);
                MigrationBillLineInfoDto outboundLine = new MigrationBillLineInfoDto();
                outboundLine.setLineId(split.sourceOutboundLineId());
                outboundLine.setLineKey(split.sourceOutboundBillType() + ":" + split.sourceOutboundBillId());
                outboundLine.setSkuPdId(split.skuPdId());
                outboundLine.setQuantity(mapping.sourceQuantity());
                source.setOriginalOutboundLine(outboundLine);
                source.setOriginalOutboundQuantity(mapping.sourceQuantity());
                source.setActualReturnQuantity(mapping.sourceQuantity());
                source.setReturnSplitKey(mapping.sourceSubKey());
                source.setRecordDigest(migrationDigestService.digest(source));
                addForwardAndReversal(result, record, source,
                        actionCandidates.getOrDefault(record.getIbdId(), List.of()));
            }
        }
        return result;
    }

    private String buildMaterialReturnSplitKey(LegacyInboundSourceRecord root,
                                               MaterialReturnSplitEvidence evidence) {
        return "MATERIAL_RETURN:" + root.getIbdId() + ":" + evidence.billId() + ":" + evidence.inboundProductId()
                + ":" + evidence.sourceOutboundBillType() + ":" + evidence.sourceOutboundBillId()
                + ":" + evidence.sourceOutboundLineId() + ":" + evidence.warehouseId()
                + ":" + evidence.positionId();
    }

    /**
     * 设置原实际出库明细引用。
     *
     * <p>退货来源字段保存的是旧 OBD 事实 ID；业务单据类型和产品行另行用于候选校验，
     * 不拼入身份子键，确保与正常出库来源适配器生成的身份完全一致。</p>
     *
     * @param source 退货入库来源
     * @param split  原出库拆分证据
     */
    private void setOriginalOutboundReference(MigrationInboundSourceDto source,
                                              ReturnInboundSplitClosure split) {
        source.setOriginalOutboundId(split.sourceOutboundLineId());
        source.setOriginalOutboundIdentity(identity("wms_inv_obd_record", split.sourceOutboundLineId(),
                null, source.getSourceEffectiveAt()));
    }

    /**
     * 扫描切点内销售退货来源并执行原出库批次数量核平。
     *
     * @param context 来源扫描上下文
     * @return 退货拆分预演结果
     */
    public MigrationSourceDryRunResult dryRunSaleReturnSplits(MigrationSourceScanContext context) {
        long startTime = System.currentTimeMillis();
        log.info("销售退货拆分dry-run开始");
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        Long lastIbdId = 0L;
        long candidates = 0L;
        long invalid = 0L;
        List<LegacyInboundSourceRecord> returnRoots = new ArrayList<>();
        while (true) {
            List<LegacyInboundSourceRecord> page = scanReturns(context, lastIbdId, 500);
            if (page.isEmpty()) {
                break;
            }
            lastIbdId = page.get(page.size() - 1).getIbdId();
            List<LegacyInboundSourceRecord> returns = page.stream()
                    .filter(record -> Objects.equals(record.getBillType(),
                            BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue()))
                    .toList();
            candidates += returns.size();
            returnRoots.addAll(returns);
        }
        if (!returnRoots.isEmpty()) {
            List<Long> billIds = returnRoots.stream().map(LegacyInboundSourceRecord::getBillId)
                    .distinct().toList();
            log.info("销售退货原出库证据查询开始，rootCount={}，billCount={}", returnRoots.size(), billIds.size());
            List<SaleReturnSplitEvidence> evidences = scanSaleReturnEvidence(context, billIds);
            log.info("销售退货原出库证据查询完成，rootCount={}，evidenceCount={}，耗时={}ms",
                    returnRoots.size(), evidences.size(), System.currentTimeMillis() - startTime);
            invalid = dryRunSaleReturnRoots(context, returnRoots, evidences, result);
        }
        result.getCandidateCounts().put("SALE_RETURN_SPLIT_ROOTS", candidates);
        addBlockingIssue(result, "RETURN_INBOUND_SPLIT_NOT_CLOSED", invalid,
                "按销售退货产品SKU、原出库明细和returnable_batch_key核平，无法唯一对应时先修复来源数据");
        log.info("销售退货拆分dry-run完成，rootCount={}，invalidCount={}，耗时={}ms",
                candidates, invalid, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * 使用初始化阶段相同的摘要规则匹配退货拆分片与继承批次映射。
     *
     * @param split   退货或退料拆分片
     * @param mapping 已封存继承批次映射
     * @return 是否为同一拆分片和系统批次
     */
    private boolean matchesInheritedBatchMapping(ReturnInboundSplitClosure split,
                                                 LegacyInheritedBatchMapping mapping) {
        String mappingIdentity = split.returnSplitKey() + ":BATCH:" + mapping.legacySystemBatchId();
        return migrationDigestService.digest(mappingIdentity).equals(mapping.sourceSubKey());
    }

    /**
     * 扫描生产、委外退料来源并核验原 OBD 证据。
     */
    public MigrationSourceDryRunResult dryRunMaterialReturnSplits(MigrationSourceScanContext context) {
        long startTime = System.currentTimeMillis();
        log.info("生产/委外退料拆分dry-run开始");
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        Long lastIbdId = 0L;
        List<LegacyInboundSourceRecord> roots = new ArrayList<>();
        while (true) {
            List<LegacyInboundSourceRecord> page = scanReturns(context, lastIbdId, 500);
            if (page.isEmpty()) {
                break;
            }
            lastIbdId = page.get(page.size() - 1).getIbdId();
            roots.addAll(page.stream().filter(record -> Objects.equals(record.getBillType(),
                    BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue())).toList());
        }
        long candidates = roots.size();
        long invalid = 0L;
        if (!roots.isEmpty()) {
            List<Long> billIds = roots.stream().map(LegacyInboundSourceRecord::getBillId).distinct().toList();
            log.info("生产/委外退料原出库证据查询开始，rootCount={}，billCount={}", roots.size(), billIds.size());
            List<MaterialReturnSplitEvidence> evidences = scanMaterialReturnEvidence(context, billIds);
            log.info("生产/委外退料原出库证据查询完成，rootCount={}，evidenceCount={}，耗时={}ms",
                    roots.size(), evidences.size(), System.currentTimeMillis() - startTime);
            invalid = dryRunMaterialReturnRoots(context, roots, evidences, result);
        }
        result.getCandidateCounts().put("MATERIAL_RETURN_SPLIT_ROOTS", candidates);
        addBlockingIssue(result, "MATERIAL_RETURN_SPLIT_NOT_CLOSED", invalid,
                "生产/委外退料必须按来源物料行和原实际出库 OBD 明细闭合，无法唯一匹配时先修复来源数据");
        log.info("生产/委外退料拆分dry-run完成，rootCount={}，invalidCount={}，耗时={}ms",
                candidates, invalid, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * 逐销售退货 IBD 预演主体级 FIFO，避免单条异常扩散为整批阻断。
     *
     * @param context   来源扫描上下文
     * @param roots     销售退货 IBD 根
     * @param evidences 主体级原出库证据
     * @param result    预演结果
     * @return 无法闭合的 IBD 数量
     */
    private long dryRunSaleReturnRoots(MigrationSourceScanContext context,
                                       List<LegacyInboundSourceRecord> roots,
                                       List<SaleReturnSplitEvidence> evidences,
                                       MigrationSourceDryRunResult result) {
        Map<String, List<SaleReturnSplitEvidence>> evidenceMap = evidences.stream()
                .collect(Collectors.groupingBy(this::returnEvidenceSubjectSkuKey));
        Map<String, BigDecimal> consumed = new HashMap<>();
        long invalid = 0L;
        List<LegacyInboundSourceRecord> orderedRoots = roots.stream()
                .collect(Collectors.toMap(LegacyInboundSourceRecord::getIbdId, value -> value,
                        (left, right) -> left))
                .values().stream()
                .sorted(Comparator.comparing(this::returnSubjectSkuKey)
                        .thenComparing(LegacyInboundSourceRecord::getOperateTime,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(LegacyInboundSourceRecord::getIbdId))
                .toList();
        for (LegacyInboundSourceRecord root : orderedRoots) {
            Map<String, BigDecimal> trial = new HashMap<>(consumed);
            try {
                List<SaleReturnSplitEvidence> candidates = evidenceMap.get(returnSubjectSkuKey(root));
                if (candidates == null || candidates.isEmpty()) {
                    throw new IllegalStateException("RETURN_OUTBOUND_EVIDENCE_MISSING");
                }
                closeSaleReturnRoot(root, sortSaleReturnEvidences(candidates), trial);
                consumed = trial;
            } catch (IllegalStateException exception) {
                invalid++;
                result.addIssueRecordId("RETURN_INBOUND_SPLIT_NOT_CLOSED", root.getIbdId());
                result.addIssueRecordId(saleReturnIssueCode(exception), root.getIbdId());
                log.warn("销售退货主体级 FIFO 未闭合，orgId={}，ibdId={}，原因={}",
                        root.getOrgId(), root.getIbdId(), exception.getMessage());
            }
        }
        return invalid;
    }

    /**
     * 按主体、SKU 和出库时间排序证据。
     */
    private List<SaleReturnSplitEvidence> sortSaleReturnEvidences(List<SaleReturnSplitEvidence> evidences) {
        return evidences.stream()
                .collect(Collectors.toMap(this::returnEvidenceIdentity, value -> value,
                        (left, right) -> left))
                .values().stream()
                .sorted(Comparator.comparing(SaleReturnSplitEvidence::outboundAt,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SaleReturnSplitEvidence::sourceOutboundLineId))
                .toList();
    }

    /**
     * 对单个销售退货 IBD 执行 FIFO，并在全局消费表中累计 OBD 用量。
     */
    private void closeSaleReturnRoot(LegacyInboundSourceRecord root,
                                     List<SaleReturnSplitEvidence> evidences,
                                     Map<String, BigDecimal> consumed) {
        if (root.getOperateCount() == null || root.getOperateCount().signum() <= 0) {
            throw new IllegalStateException("RETURN_EVENT_TIME_INVALID");
        }
        validateReturnEvidence(evidences, root);
        BigDecimal remaining = root.getOperateCount();
        for (SaleReturnSplitEvidence evidence : evidences) {
            if (remaining.signum() <= 0) {
                break;
            }
            if (evidence.outboundAt() == null || root.getOperateTime() == null
                    || evidence.outboundAt().isAfter(root.getOperateTime())) {
                break;
            }
            String consumptionKey = returnSubjectSkuKey(root) + ":OBD:" + evidence.sourceOutboundLineId();
            BigDecimal used = consumed.getOrDefault(consumptionKey, BigDecimal.ZERO);
            BigDecimal available = evidence.outboundQuantity().subtract(used);
            if (available.signum() <= 0) {
                continue;
            }
            BigDecimal quantity = remaining.min(available);
            consumed.put(consumptionKey, used.add(quantity));
            remaining = remaining.subtract(quantity);
        }
        if (remaining.signum() > 0) {
            throw new IllegalStateException("RETURN_OUTBOUND_CAPACITY_INSUFFICIENT");
        }
    }

    /**
     * 将闭合异常转换为稳定诊断问题码。
     */
    private String saleReturnIssueCode(IllegalStateException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank() ? "RETURN_OUTBOUND_LIFECYCLE_CONFLICT" : message;
    }

    /**
     * 逐退料 IBD 预演来源闭合，避免一个来源问题将同批全部候选误报为阻断。
     *
     * @param context   来源扫描上下文
     * @param roots     旧退料入库根
     * @param evidences 原实际出库证据
     * @param result    预演结果
     * @return 无法闭合的退料根数量
     */
    private long dryRunMaterialReturnRoots(MigrationSourceScanContext context,
                                           List<LegacyInboundSourceRecord> roots,
                                           List<MaterialReturnSplitEvidence> evidences,
                                           MigrationSourceDryRunResult result) {
        Map<String, List<MaterialReturnSplitEvidence>> evidenceMap = evidences.stream()
                .collect(Collectors.groupingBy(this::materialReturnEvidenceKey));
        Map<Long, BigDecimal> consumedOutboundQuantity = new HashMap<>();
        long invalid = 0L;
        List<LegacyInboundSourceRecord> orderedRoots = roots.stream()
                .sorted(Comparator.comparing(this::materialReturnRootKey)
                        .thenComparing(LegacyInboundSourceRecord::getIbdId))
                .toList();
        for (LegacyInboundSourceRecord root : orderedRoots) {
            List<MaterialReturnSplitEvidence> candidates = evidenceMap.get(materialReturnRootKey(root));
            Map<Long, BigDecimal> trialConsumed = new HashMap<>(consumedOutboundQuantity);
            try {
                if (candidates == null || candidates.isEmpty()) {
                    throw new IllegalStateException("MATERIAL_RETURN_SPLIT_EVIDENCE_MISSING:" + root.getIbdId());
                }
                if (candidates.stream().anyMatch(this::invalidMaterialReturnEvidence)) {
                    throw new IllegalStateException("MATERIAL_RETURN_SPLIT_EVIDENCE_INVALID:" + root.getIbdId());
                }
                closeMaterialReturnRoot(root, sortMaterialReturnEvidences(candidates), trialConsumed);
                consumedOutboundQuantity = trialConsumed;
            } catch (IllegalStateException exception) {
                invalid++;
                result.addIssueRecordId("MATERIAL_RETURN_SPLIT_NOT_CLOSED", root.getIbdId());
                result.addIssueRecordId(materialReturnIssueCode(exception), root.getIbdId());
                log.warn("生产/委外退料来源证据未闭合，orgId={}，ibdId={}，原因={}",
                        root.getOrgId(), root.getIbdId(), exception.getMessage());
            }
        }
        return invalid;
    }

    /**
     * 从内部闭合异常提取稳定问题编码，供预检响应按 IBD 精确展示原因。
     *
     * @param exception 闭合失败异常
     * @return 稳定问题编码
     */
    private String materialReturnIssueCode(IllegalStateException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "MATERIAL_RETURN_SPLIT_EVIDENCE_INVALID";
        }
        int delimiterIndex = message.indexOf(':');
        return delimiterIndex > 0 ? message.substring(0, delimiterIndex) : message;
    }

    /**
     * 按原实际出库发生时间和主键固定退料闭合的消费顺序。
     */
    private List<MaterialReturnSplitEvidence> sortMaterialReturnEvidences(
            List<MaterialReturnSplitEvidence> evidences) {
        return evidences.stream()
                .sorted(Comparator.comparing(MaterialReturnSplitEvidence::outboundAt,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(MaterialReturnSplitEvidence::sourceOutboundLineId))
                .toList();
    }

    private void validateReturnEvidence(List<SaleReturnSplitEvidence> evidences,
                                        LegacyInboundSourceRecord root) {
        if (evidences.stream().anyMatch(this::invalidReturnEvidence)) {
            throw new IllegalStateException("RETURN_SPLIT_EVIDENCE_INVALID");
        }
        BigDecimal evidenceTotal = evidences.stream()
                .map(SaleReturnSplitEvidence::outboundQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (evidenceTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("RETURN_SPLIT_QUANTITY_NOT_CLOSED");
        }
        for (SaleReturnSplitEvidence evidence : evidences) {
            if (!Objects.equals(root.getTenantId(), evidence.tenantId())
                    || !Objects.equals(root.getOrgId(), evidence.orgId())) {
                throw new IllegalStateException("RETURN_SPLIT_SCOPE_NOT_MATCHED");
            }
            if (!Objects.equals(root.getSkuPdId(), evidence.skuPdId())
                    || !Objects.equals(root.getPdId(), evidence.pdId())) {
                throw new IllegalStateException("RETURN_SPLIT_SKU_NOT_MATCHED");
            }
            if (root.getSaleType() == null || root.getSaleId() == null
                    || !Objects.equals(root.getSaleType(), evidence.saleType())
                    || !Objects.equals(root.getSaleId(), evidence.saleId())) {
                throw new IllegalStateException("RETURN_SPLIT_SUBJECT_NOT_MATCHED");
            }
        }
    }

    private boolean invalidReturnEvidence(SaleReturnSplitEvidence evidence) {
        return evidence.outboundQuantity() == null || evidence.outboundQuantity().signum() <= 0
                || evidence.inboundProductId() == null
                || evidence.billProductSkuId() == null
                || evidence.skuPdId() == null
                || evidence.sourceOutboundBillType() == null
                || evidence.sourceOutboundBillId() == null
                || evidence.sourceOutboundLineId() == null
                || evidence.sourceInboundLineId() == null
                || evidence.returnableBatchKey() == null
                || evidence.returnableBatchKey().isBlank();
    }

    /**
     * 校验生产/委外退料证据是否具备唯一闭合所需的关键字段。
     */
    private boolean invalidMaterialReturnEvidence(MaterialReturnSplitEvidence evidence) {
        return evidence.sourceMaterialLineId() == null
                || evidence.sourceOutboundBillType() == null
                || evidence.sourceOutboundBillId() == null
                || evidence.sourceOutboundLineId() == null
                || evidence.sourceInboundLineId() == null
                || evidence.skuPdId() == null
                || evidence.warehouseId() == null
                || evidence.positionId() == null
                || evidence.outboundQuantity() == null
                || evidence.outboundQuantity().signum() <= 0;
    }

    private String returnSkuKey(LegacyInboundSourceRecord record) {
        return record.getBillId() + ":" + record.getSkuPdId();
    }

    private String returnEvidenceSkuKey(SaleReturnSplitEvidence evidence) {
        return evidence.billId() + ":" + evidence.skuPdId();
    }

    /**
     * 以原销售主体和 SKU 建立跨退货单的全局消费池。
     */
    private String returnSubjectSkuKey(LegacyInboundSourceRecord record) {
        return record.getTenantId() + ":" + record.getOrgId() + ":" + record.getSaleType() + ":"
                + record.getSaleId() + ":" + record.getPdId() + ":" + record.getSkuPdId();
    }

    /**
     * 以原销售主体和 SKU 归并原出库证据。
     */
    private String returnEvidenceSubjectSkuKey(SaleReturnSplitEvidence evidence) {
        return evidence.tenantId() + ":" + evidence.orgId() + ":" + evidence.saleType() + ":"
                + evidence.saleId() + ":" + evidence.pdId() + ":" + evidence.skuPdId();
    }

    /**
     * OBD 是跨退货入库单共享的事实，按 OBD 主键去重。
     */
    private String returnEvidenceIdentity(SaleReturnSplitEvidence evidence) {
        return evidence.tenantId() + ":" + evidence.orgId() + ":"
                + evidence.sourceOutboundLineId();
    }

    private String buildReturnSplitKey(LegacyInboundSourceRecord root, SaleReturnSplitEvidence evidence) {
        return "SALE_RETURN:" + root.getBillId() + ":" + root.getIbdId()
                + ":" + evidence.skuPdId()
                + ":" + evidence.sourceOutboundBillType() + ":"
                + evidence.sourceOutboundBillId() + ":" + evidence.sourceOutboundLineId()
                + ":" + evidence.returnableBatchKey();
    }

    /**
     * 获取旧入库来源阶段。
     *
     * @return 旧入库来源阶段
     */
    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.LEGACY_INBOUND;
    }

    /**
     * 获取旧库存可能形成入库事实的固定单据类型。
     *
     * @return 固定入库单据类型
     */
    @Override
    public Set<Integer> supportedBillTypes() {
        return SUPPORTED_BILL_TYPES;
    }

    /**
     * 按 IBD 主键游标读取一批旧入库来源根。
     *
     * @param context   来源扫描上下文
     * @param lastIbdId 上一批最后的 IBD ID
     * @param limit     批量大小
     * @return 入库来源根批次
     */
    public List<LegacyInboundSourceRecord> scan(MigrationSourceScanContext context,
                                                Long lastIbdId, Integer limit) {
        return migrationDryRunMapper.selectLegacyInboundSources(
                context.sourceCutoffAt(), lastIbdId, limit);
    }

    /**
     * 只读取退货拆分预演需要的 IBD、库存和来源单字段。
     */
    private List<LegacyInboundSourceRecord> scanReturns(MigrationSourceScanContext context,
                                                        Long lastIbdId, Integer limit) {
        return migrationDryRunMapper.selectLegacyReturnSources(
                context.sourceCutoffAt(), lastIbdId, limit);
    }

    /**
     * 将普通入库来源根转换为可封存的闭合结果。
     *
     * @param records 已批量读取的来源根
     * @return 闭合来源结果
     */
    public List<LegacyInboundSourceClosure> closeNormalInboundSources(
            List<LegacyInboundSourceRecord> records) {
        return records.stream()
                .map(this::closeNormalInboundSource)
                .toList();
    }

    private LegacyInboundSourceClosure closeNormalInboundSource(LegacyInboundSourceRecord record) {
        if (record == null || record.getIbdId() == null || record.getInvId() == null
                || record.getOperateCount() == null || record.getOperateCount().signum() < 0
                || record.getOperateTime() == null || record.getBillType() == null
                || record.getWarehouseId() == null
                || record.getPositionId() == null || record.getSkuPdId() == null) {
            throw new IllegalStateException("LEGACY_INBOUND_SOURCE_NOT_CLOSED");
        }
        if (!BizSourceBillTypeEnum.NONE.getValue().equals(record.getBillType())
                && record.getBillId() == null) {
            throw new IllegalStateException("LEGACY_INBOUND_SOURCE_NOT_CLOSED");
        }
        if (isReturnOrMaterialReturn(record.getBillType())) {
            throw new IllegalStateException("RETURN_INBOUND_SPLIT_REQUIRES_EVIDENCE");
        }
        return new LegacyInboundSourceClosure(record.getIbdId(), record.getInvId(),
                record.getRelationId(), record.getBillType(), record.getBillId(),
                record.getOperateCount(), record.getOperateTime(), record.getRecordStatus(),
                record.getRushBackTime(), record.getWarehouseId(), record.getPositionId(),
                record.getSkuPdId());
    }

    private boolean isReturnOrMaterialReturn(Integer billType) {
        return Set.of(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(),
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue()).contains(billType);
    }

    /**
     * 检查旧 IBD 来源根和退货、退料拆分候选。
     *
     * @param context 来源扫描上下文
     * @return 入库来源预演结果
     */
    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long startTime = System.currentTimeMillis();
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        long inboundRoots = migrationDryRunMapper.countLegacyInboundRoots(
                context.sourceCutoffAt());
        long sourceMismatch = migrationDryRunMapper.countLegacyInboundSourceMismatch(
                context.sourceCutoffAt());
        long reversalMismatch = migrationDryRunMapper.countLegacyInboundReversalMismatch(
                context.sourceCutoffAt());
        long returnCandidates = migrationDryRunMapper.countReturnInboundCandidates(
                context.sourceCutoffAt());

        result.getCandidateCounts().put("LEGACY_INBOUND_ROOTS", inboundRoots);
        result.getCandidateCounts().put("RETURN_INBOUND_ROOTS", returnCandidates);
        addBlockingIssue(result, "LEGACY_INBOUND_SOURCE_NOT_CLOSED", sourceMismatch,
                "修复IBD、库存身份、关系单据、数量或生效时间缺失后重新预演");
        addBlockingIssue(result, "INBOUND_REVERSE_TIME_NOT_CLOSED", reversalMismatch,
                "已冲回 IBD 必须补齐不早于入库生效时间的 rush_back_time；状态和时间冲突时先修复旧库");
        result.merge(dryRunSaleReturnSplits(context));
        result.merge(dryRunMaterialReturnSplits(context));
        log.info("旧入库来源dry-run完成，orgId={}，inboundRoots={}，returnCandidates={}，耗时={}ms",
                0L, inboundRoots, returnCandidates, System.currentTimeMillis() - startTime);
        return result;
    }

    private void addBlockingIssue(MigrationSourceDryRunResult result, String issueCode,
                                  long affectedCount, String repairHint) {
        if (affectedCount <= 0) {
            return;
        }
        result.getIssues().add(new MigrationDryRunIssue(
                issueCode, STAGE_CODE, SEVERITY_BLOCKING, affectedCount, repairHint));
    }
}

