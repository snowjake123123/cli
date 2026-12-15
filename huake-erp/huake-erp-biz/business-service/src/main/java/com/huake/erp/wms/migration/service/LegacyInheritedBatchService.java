package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.wms.migration.adapter.LegacyInboundSourceAdapter;
import com.huake.erp.wms.migration.dao.LegacyBatchInitializationMapper;
import com.huake.erp.wms.migration.model.LegacyBatchDetailWriteRow;
import com.huake.erp.wms.migration.model.LegacyBatchQuantitySlice;
import com.huake.erp.wms.migration.model.LegacyInboundSourceRecord;
import com.huake.erp.wms.migration.model.LegacyInheritedBatchSlice;
import com.huake.erp.wms.migration.model.LegacyOutboundBatchSource;
import com.huake.erp.wms.migration.model.MaterialReturnSplitEvidence;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.model.ReturnInboundSplitClosure;
import com.huake.erp.wms.migration.model.SaleReturnSplitEvidence;
import com.huake.erp.wms.migration.model.TransferInboundSplitEvidence;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售退货、生产退料和调拨入库的历史系统批次继承服务。
 *
 * @author kimi0614
 * @since 2026-08-31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LegacyInheritedBatchService {

    private static final String PUBLIC_STOCK_MARK = "—";

    private final LegacyBatchInitializationMapper initializationMapper;
    private final LegacyInboundSourceAdapter inboundSourceAdapter;
    private final MigrationDigestService digestService;

    /**
     * 按原实际出库消费的 IBD 批次构造继承型入库明细。
     *
     * @param context          来源停写上下文
     * @param initializationNo 初始化编号
     * @param normalDetails    已生成的普通入库批次明细
     * @param operatorId       操作人 ID
     * @return 数量完全闭合的继承型批次明细
     */
    public List<LegacyBatchDetailWriteRow> build(MigrationSourceScanContext context,
                                                 String initializationNo,
                                                 List<LegacyBatchDetailWriteRow> normalDetails,
                                                 Long operatorId,
                                                 Integer limit) {
        // 快速准备模式只限制新建型批次；继承型批次必须读取完整父子集合，
        // 否则抽样结果可能只取到子 IBD 而漏掉其父 IBD，造成伪造的父批次缺失阻断。
        if (limit != null) {
            log.info("快速准备模式跳过继承型历史批次，limit={}；FULL 模式执行完整父链闭合", limit);
            return List.of();
        }
        List<LegacyInboundSourceRecord> roots = initializationMapper.selectInheritedBatchCandidates(
                context.sourceCutoffAt(), null);
        if (roots.isEmpty()) {
            return List.of();
        }
        // 1. 复用正式来源适配器建立三类入库到原 OBD 的数量闭合片。
        List<LegacyInheritedBatchSlice> inheritedSlices = buildInheritedSlices(context, roots);
        expandInheritedParents(context, roots, inheritedSlices, normalDetails);
        validateRootClosure(roots, inheritedSlices);

        // 2. 先以普通入库明细建立父批次，再按事件时间逐层解析可能多级继承的 IBD。
        Map<Long, List<LegacyBatchQuantitySlice>> inboundAllocations = toInboundAllocations(normalDetails);
        Set<Long> sourceInboundIds = inheritedSlices.stream()
                .map(LegacyInheritedBatchSlice::sourceInboundLineId).collect(Collectors.toSet());
        Map<Long, List<LegacyOutboundBatchSource>> outboundSources = initializationMapper
                .selectOutboundBatchSources(new ArrayList<>(sourceInboundIds), context.sourceCutoffAt()).stream()
                .collect(Collectors.groupingBy(LegacyOutboundBatchSource::sourceInboundLineId));
        List<LegacyBatchDetailWriteRow> details = resolveInheritedDetails(initializationNo, roots,
                inheritedSlices, inboundAllocations, outboundSources, operatorId);
        log.info("继承型历史系统批次闭合完成，rootCount={}，sourceSliceCount={}，detailCount={}",
                roots.size(), inheritedSlices.size(), details.size());
        return details;
    }

    /**
     * 批量补齐退货、退料或调拨入库引用的多级继承父 IBD。
     *
     * <p>父 IBD 若不属于普通新建批次，必须继续以继承型来源解析；不得伪造批次或跳过父链。</p>
     *
     * @param context       来源停写上下文
     * @param roots         当前继承根集合，会原位追加发现的父根
     * @param slices        当前继承片集合，会原位追加父根拆分片
     * @param normalDetails 已生成的普通入库批次明细
     */
    private void expandInheritedParents(MigrationSourceScanContext context,
                                        List<LegacyInboundSourceRecord> roots,
                                        List<LegacyInheritedBatchSlice> slices,
                                        List<LegacyBatchDetailWriteRow> normalDetails) {
        Set<Long> allocatedInboundIds = toInboundAllocations(normalDetails).keySet();
        Set<Long> knownRootIds = roots.stream().map(LegacyInboundSourceRecord::getIbdId)
                .collect(Collectors.toCollection(HashSet::new));
        while (true) {
            List<Long> missingParentIds = slices.stream().map(LegacyInheritedBatchSlice::sourceInboundLineId)
                    .filter(Objects::nonNull)
                    .filter(parentId -> !allocatedInboundIds.contains(parentId))
                    .filter(parentId -> !knownRootIds.contains(parentId)).distinct().toList();
            if (missingParentIds.isEmpty()) {
                return;
            }
            List<LegacyInboundSourceRecord> parents = initializationMapper
                    .selectInheritedBatchCandidatesByIbdIds(context.sourceCutoffAt(), missingParentIds);
            Set<Long> loadedParentIds = parents.stream().map(LegacyInboundSourceRecord::getIbdId)
                    .collect(Collectors.toSet());
            if (loadedParentIds.size() != missingParentIds.size()) {
                // 汇总缺失父 IBD 及引用它们的全部继承根，阻断后一次性修复来源证据。
                List<Long> missingParents = missingParentIds.stream()
                        .filter(parentId -> !loadedParentIds.contains(parentId)).toList();
                Map<Long, List<Long>> rootsByParent = slices.stream()
                        .filter(slice -> slice.sourceInboundLineId() != null
                                && missingParents.contains(slice.sourceInboundLineId()))
                        .collect(Collectors.groupingBy(LegacyInheritedBatchSlice::sourceInboundLineId,
                                Collectors.mapping(LegacyInheritedBatchSlice::inboundIbdId,
                                        Collectors.toList())));
                StringBuilder detail = new StringBuilder("LEGACY_INHERITED_PARENT_BATCH_MISSING:");
                for (Long missingParentId : missingParents) {
                    detail.append(missingParentId).append("<-roots=")
                            .append(rootsByParent.getOrDefault(missingParentId, List.of())).append(";");
                }
                throw new IllegalStateException(detail.toString());
            }
            roots.addAll(parents);
            knownRootIds.addAll(loadedParentIds);
            List<LegacyInheritedBatchSlice> parentSlices = buildInheritedSlices(context, parents);
            validateRootClosure(parents, parentSlices);
            slices.addAll(parentSlices);
            log.info("继承型历史批次父链扩展完成，parentCount={}，totalRootCount={}，totalSliceCount={}",
                    parents.size(), roots.size(), slices.size());
        }
    }

    private List<LegacyInheritedBatchSlice> buildInheritedSlices(MigrationSourceScanContext context,
                                                                 List<LegacyInboundSourceRecord> roots) {
        List<LegacyInheritedBatchSlice> result = new ArrayList<>();
        List<LegacyInboundSourceRecord> saleRoots = filterRoots(roots,
                BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue());
        if (!saleRoots.isEmpty()) {
            List<Long> billIds = saleRoots.stream().map(LegacyInboundSourceRecord::getBillId).distinct().toList();
            List<SaleReturnSplitEvidence> evidences = inboundSourceAdapter.scanSaleReturnEvidence(context, billIds);
            result.addAll(toInheritedSlices(inboundSourceAdapter.closeSaleReturnSplits(saleRoots, evidences)));
        }
        List<LegacyInboundSourceRecord> materialRoots = filterRoots(roots,
                BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        if (!materialRoots.isEmpty()) {
            List<Long> billIds = materialRoots.stream().map(LegacyInboundSourceRecord::getBillId).distinct().toList();
            List<MaterialReturnSplitEvidence> evidences = inboundSourceAdapter.scanMaterialReturnEvidence(
                    context, billIds);
            result.addAll(toInheritedSlices(inboundSourceAdapter.closeMaterialReturnSplits(materialRoots,
                    evidences)));
        }
        List<LegacyInboundSourceRecord> transferRoots = filterRoots(roots,
                BizSourceBillTypeEnum.TRANSFER_IN_ORDER.getValue());
        result.addAll(closeTransferSplits(transferRoots,
                initializationMapper.selectTransferInboundSplitEvidence(context.sourceCutoffAt())));
        return result;
    }

    private List<LegacyInboundSourceRecord> filterRoots(List<LegacyInboundSourceRecord> roots, Integer billType) {
        return roots.stream().filter(root -> billType.equals(root.getBillType())).toList();
    }

    private List<LegacyInheritedBatchSlice> toInheritedSlices(List<ReturnInboundSplitClosure> closures) {
        return closures.stream().map(closure -> new LegacyInheritedBatchSlice(
                closure.ibdId(), closure.inboundProductId(), closure.sourceOutboundLineId(),
                closure.sourceInboundLineId(), closure.returnQuantity(), closure.returnSplitKey())).toList();
    }

    private List<LegacyInheritedBatchSlice> closeTransferSplits(
            List<LegacyInboundSourceRecord> roots,
            List<TransferInboundSplitEvidence> evidences) {
        Map<Long, List<TransferInboundSplitEvidence>> evidenceByRoot = evidences.stream()
                .collect(Collectors.groupingBy(TransferInboundSplitEvidence::inboundIbdId));
        List<LegacyInheritedBatchSlice> result = new ArrayList<>();
        for (LegacyInboundSourceRecord root : roots) {
            List<TransferInboundSplitEvidence> candidates = evidenceByRoot.getOrDefault(root.getIbdId(), List.of())
                    .stream().sorted(Comparator.comparing(TransferInboundSplitEvidence::outboundAt)
                            .thenComparing(TransferInboundSplitEvidence::sourceOutboundLineId)).toList();
            BigDecimal remaining = root.getOperateCount();
            for (TransferInboundSplitEvidence evidence : candidates) {
                if (remaining.signum() <= 0) {
                    break;
                }
                BigDecimal quantity = remaining.min(evidence.outboundQuantity());
                String subKey = "TRANSFER_IN:" + root.getBillId() + ":" + root.getIbdId()
                        + ":OBD:" + evidence.sourceOutboundLineId();
                result.add(new LegacyInheritedBatchSlice(root.getIbdId(), evidence.inboundProductLineId(),
                        evidence.sourceOutboundLineId(), evidence.sourceInboundLineId(), quantity, subKey));
                remaining = remaining.subtract(quantity);
            }
            if (remaining.signum() > 0) {
                throw new IllegalStateException("TRANSFER_IN_BATCH_EVIDENCE_NOT_CLOSED:" + root.getIbdId());
            }
        }
        return result;
    }

    private void validateRootClosure(List<LegacyInboundSourceRecord> roots,
                                     List<LegacyInheritedBatchSlice> slices) {
        Map<Long, BigDecimal> quantities = slices.stream().collect(Collectors.groupingBy(
                LegacyInheritedBatchSlice::inboundIbdId,
                Collectors.reducing(BigDecimal.ZERO, LegacyInheritedBatchSlice::quantity, BigDecimal::add)));
        for (LegacyInboundSourceRecord root : roots) {
            if (root.getOperateCount() == null || root.getOperateCount().signum() <= 0
                    || root.getOperateCount().compareTo(quantities.getOrDefault(root.getIbdId(), BigDecimal.ZERO)) != 0) {
                throw new IllegalStateException("LEGACY_INHERITED_BATCH_QUANTITY_NOT_CLOSED:" + root.getIbdId());
            }
        }
    }

    private Map<Long, List<LegacyBatchQuantitySlice>> toInboundAllocations(
            List<LegacyBatchDetailWriteRow> details) {
        return details.stream().collect(Collectors.groupingBy(LegacyBatchDetailWriteRow::getOldIbdId,
                LinkedHashMap::new, Collectors.mapping(detail -> new LegacyBatchQuantitySlice(
                        detail.getLegacySystemBatchId(), detail.getSourceQuantity()), Collectors.toList())));
    }

    private List<LegacyBatchDetailWriteRow> resolveInheritedDetails(
            String initializationNo,
            List<LegacyInboundSourceRecord> roots,
            List<LegacyInheritedBatchSlice> inheritedSlices,
            Map<Long, List<LegacyBatchQuantitySlice>> inboundAllocations,
            Map<Long, List<LegacyOutboundBatchSource>> outboundSources,
            Long operatorId) {
        Map<Long, LegacyInboundSourceRecord> rootsById = roots.stream().collect(Collectors.toMap(
                LegacyInboundSourceRecord::getIbdId, Function.identity()));
        Map<Long, List<LegacyInheritedBatchSlice>> slicesByRoot = inheritedSlices.stream()
                .collect(Collectors.groupingBy(LegacyInheritedBatchSlice::inboundIbdId));
        Map<Long, List<LegacyBatchQuantitySlice>> outboundAllocations = new HashMap<>();
        Map<Long, BigDecimal> inheritedFromOutbound = new HashMap<>();
        List<LegacyBatchDetailWriteRow> result = new ArrayList<>();
        List<LegacyInboundSourceRecord> pending = new ArrayList<>(roots);
        // 继承批次可能多级嵌套，不能假设 SQL 返回顺序就是父子顺序；每轮只处理父批次已解析的根。
        while (!pending.isEmpty()) {
            int resolvedThisRound = 0;
            List<LegacyInboundSourceRecord> unresolved = new ArrayList<>();
            for (LegacyInboundSourceRecord root : pending) {
                List<LegacyInheritedBatchSlice> rootSlices = slicesByRoot.getOrDefault(root.getIbdId(), List.of());
                boolean parentsReady = rootSlices.stream().allMatch(slice -> {
                    List<LegacyBatchQuantitySlice> parent = inboundAllocations.get(slice.sourceInboundLineId());
                    return parent != null && !parent.isEmpty();
                });
                if (!parentsReady) {
                    unresolved.add(root);
                    continue;
                }
                List<LegacyBatchDetailWriteRow> rootDetails = resolveRoot(initializationNo, root, rootSlices,
                        inboundAllocations, outboundSources, outboundAllocations, inheritedFromOutbound, operatorId);
                result.addAll(rootDetails);
                inboundAllocations.put(root.getIbdId(), rootDetails.stream().map(detail ->
                        new LegacyBatchQuantitySlice(detail.getLegacySystemBatchId(), detail.getSourceQuantity())).toList());
                resolvedThisRound++;
            }
            if (resolvedThisRound == 0) {
                LegacyInboundSourceRecord blocked = unresolved.get(0);
                Long missingParent = slicesByRoot.getOrDefault(blocked.getIbdId(), List.of()).stream()
                        .map(LegacyInheritedBatchSlice::sourceInboundLineId)
                        .filter(parentId -> !inboundAllocations.containsKey(parentId)
                                || inboundAllocations.get(parentId).isEmpty())
                        .findFirst().orElse(null);
                if (missingParent == null) {
                    throw new IllegalStateException("LEGACY_INHERITED_BATCH_DEPENDENCY_CYCLE:root="
                            + blocked.getIbdId());
                }
                throw new IllegalStateException("LEGACY_INHERITED_PARENT_BATCH_MISSING:" + missingParent
                        + ":root=" + blocked.getIbdId());
            }
            pending = unresolved;
        }
        if (result.stream().anyMatch(detail -> !rootsById.containsKey(detail.getOldIbdId()))) {
            throw new IllegalStateException("LEGACY_INHERITED_BATCH_ROOT_NOT_FOUND");
        }
        return result;
    }

    private List<LegacyBatchDetailWriteRow> resolveRoot(
            String initializationNo,
            LegacyInboundSourceRecord root,
            List<LegacyInheritedBatchSlice> sourceSlices,
            Map<Long, List<LegacyBatchQuantitySlice>> inboundAllocations,
            Map<Long, List<LegacyOutboundBatchSource>> outboundSources,
            Map<Long, List<LegacyBatchQuantitySlice>> outboundAllocations,
            Map<Long, BigDecimal> inheritedFromOutbound,
            Long operatorId) {
        List<LegacyBatchDetailWriteRow> details = new ArrayList<>();
        BigDecimal remainingInventory = Objects.requireNonNullElse(root.getRemnantInvCount(), BigDecimal.ZERO);
        for (LegacyInheritedBatchSlice sourceSlice : sourceSlices) {
            ensureOutboundAllocations(sourceSlice.sourceInboundLineId(), inboundAllocations, outboundSources,
                    outboundAllocations);
            BigDecimal consumed = inheritedFromOutbound.getOrDefault(sourceSlice.sourceOutboundLineId(),
                    BigDecimal.ZERO);
            List<LegacyBatchQuantitySlice> inherited = takeQuantity(
                    outboundAllocations.get(sourceSlice.sourceOutboundLineId()), consumed, sourceSlice.quantity());
            inheritedFromOutbound.put(sourceSlice.sourceOutboundLineId(), consumed.add(sourceSlice.quantity()));
            for (LegacyBatchQuantitySlice batchSlice : inherited) {
                BigDecimal remaining = remainingInventory.min(batchSlice.quantity());
                details.add(buildDetail(initializationNo, root, sourceSlice, batchSlice, remaining, operatorId));
                remainingInventory = remainingInventory.subtract(remaining);
            }
        }
        return details;
    }

    private void ensureOutboundAllocations(
            Long sourceInboundId,
            Map<Long, List<LegacyBatchQuantitySlice>> inboundAllocations,
            Map<Long, List<LegacyOutboundBatchSource>> outboundSources,
            Map<Long, List<LegacyBatchQuantitySlice>> outboundAllocations) {
        List<LegacyBatchQuantitySlice> inbound = inboundAllocations.get(sourceInboundId);
        if (inbound == null || inbound.isEmpty()) {
            throw new IllegalStateException("LEGACY_INHERITED_PARENT_BATCH_MISSING:" + sourceInboundId);
        }
        if (outboundSources.getOrDefault(sourceInboundId, List.of()).stream()
                .allMatch(source -> outboundAllocations.containsKey(source.sourceOutboundLineId()))) {
            return;
        }
        BigDecimal consumed = BigDecimal.ZERO;
        for (LegacyOutboundBatchSource outbound : outboundSources.getOrDefault(sourceInboundId, List.of())) {
            List<LegacyBatchQuantitySlice> allocation = takeQuantity(inbound, consumed, outbound.outboundQuantity());
            outboundAllocations.put(outbound.sourceOutboundLineId(), allocation);
            consumed = consumed.add(outbound.outboundQuantity());
        }
    }

    private List<LegacyBatchQuantitySlice> takeQuantity(List<LegacyBatchQuantitySlice> sources,
                                                        BigDecimal skipped,
                                                        BigDecimal requested) {
        if (sources == null || requested == null || requested.signum() <= 0) {
            throw new IllegalStateException("LEGACY_INHERITED_BATCH_SOURCE_INVALID");
        }
        BigDecimal toSkip = skipped;
        BigDecimal remaining = requested;
        List<LegacyBatchQuantitySlice> result = new ArrayList<>();
        for (LegacyBatchQuantitySlice source : sources) {
            BigDecimal available = source.quantity();
            if (toSkip.signum() > 0) {
                BigDecimal skippedHere = toSkip.min(available);
                toSkip = toSkip.subtract(skippedHere);
                available = available.subtract(skippedHere);
            }
            if (available.signum() <= 0 || remaining.signum() <= 0) {
                continue;
            }
            BigDecimal quantity = available.min(remaining);
            result.add(new LegacyBatchQuantitySlice(source.legacySystemBatchId(), quantity));
            remaining = remaining.subtract(quantity);
        }
        if (toSkip.signum() > 0 || remaining.signum() > 0) {
            throw new IllegalStateException("LEGACY_INHERITED_BATCH_CAPACITY_INSUFFICIENT");
        }
        return result;
    }

    private LegacyBatchDetailWriteRow buildDetail(String initializationNo,
                                                  LegacyInboundSourceRecord root,
                                                  LegacyInheritedBatchSlice source,
                                                  LegacyBatchQuantitySlice batch,
                                                  BigDecimal remainingQuantity,
                                                  Long operatorId) {
        LegacyBatchDetailWriteRow row = new LegacyBatchDetailWriteRow();
        row.setId(IdWorker.getId());
        row.setInitializationNo(initializationNo);
        row.setLegacySystemBatchId(batch.legacySystemBatchId());
        row.setOldIbdId(root.getIbdId());
        row.setOldInvId(root.getInvId());
        row.setSourceLineId(source.inboundProductLineId());
        // 来源拆分键可能包含多级 IBD/OBD 身份，落库前使用稳定摘要控制在 varchar(128) 内，避免批量写入截断。
        row.setSourceSubKey(digestService.digest(source.sourceSubKey() + ":BATCH:" + batch.legacySystemBatchId()));
        row.setPdId(root.getPdId());
        row.setSkuPdId(root.getSkuPdId());
        row.setWarehouseType(root.getWarehouseType());
        row.setWarehouseId(root.getWarehouseId());
        row.setPositionId(root.getPositionId());
        row.setSourceQuantity(batch.quantity());
        row.setRemainingQuantity(remainingQuantity);
        row.setSourceEffectiveAt(root.getOperateTime());
        row.setLegacySaleOrderCode(root.getSaleOrderCode());
        row.setOwnershipType(PUBLIC_STOCK_MARK.equals(root.getSaleOrderCode()) ? 0 : 1);
        row.setTargetBatchRecordId(0L);
        row.setTargetPositionRecordId(0L);
        row.setOperatorId(operatorId);
        row.setOrgId(root.getOrgId());
        row.setTenantId(root.getTenantId());
        row.setSourceDigest(digestService.digest(row));
        return row;
    }
}
