package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.api.dto.migration.MigrationActionKeyConstants;
import com.huake.erp.wms.api.dto.migration.MigrationBillInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationBillLineInfoDto;
import com.huake.erp.wms.api.dto.migration.MigrationPickingSourceDto;
import com.huake.erp.wms.api.dto.migration.MigrationQuantityEvidenceDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceIdentityDto;
import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationActionDescriptor;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDryRunIssue;
import com.huake.erp.wms.migration.model.MigrationLegacyActionRecord;
import com.huake.erp.wms.migration.model.MigrationSourceDryRunResult;
import com.huake.erp.wms.migration.model.MigrationSourceScanContext;
import com.huake.erp.wms.migration.service.LegacyOutboundLineResolver;
import com.huake.erp.wms.migration.service.MigrationActionTraceAssembler;
import com.huake.erp.wms.migration.service.MigrationActionTraceQueryService;
import com.huake.erp.wms.migration.service.MigrationDigestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 历史拣货来源适配器。
 *
 * <p>旧库没有统一拣货流水时，以已出库 OBD 作为最小拣货证据；存在有效拣配包装事实时保留包装
 * 入口，否则按真实出库产品行补建。已冲回 OBD 同时形成取消拣货证据。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Component
public class LegacyPickingSourceAdapter implements MigrationSourceStageAdapter {

    private static final int DRY_RUN_PAGE_SIZE = 500;
    private static final int PROGRESS_PAGE_INTERVAL = 10;
    /**
     * 拣配包装单类型码，与 BizSourceBillTypeEnum.PACKING_SHEET 对齐。
     */
    private static final int PACKING_SHEET_TYPE = 19;

    /**
     * 段位偏移游标常数。LEGACY_PICKING 阶段包含三路来源，各自 SQL 游标列不同：
     * OBD 证据路=obd_id、已拣未发路=拣配 SKU 行 id、委外已拣未发路=委外材料行 id。
     * 三类雪花主键在 1.8e18~2.1e18 区间严重交错，而已拣未发两路的 sourcePrimaryKey=bind_id，
     * 与各自 SQL 过滤列错位——若按 sourcePrimaryKey 推进编排层单游标，同一拣配行会被跨页反复
     * 扫描（第八轮 prepare 269 组 IDENTICAL_JSON 跨分片重复的根因），且页尾游标被更大空间的
     * OBD 主键拉高时会跳过未扫行造成漏扫。
     * 修复协议：每条 DTO 携带 scanCursor=段位偏移+本路原生游标列值（不序列化、不进身份摘要），
     * 三段严格有序且不与任何雪花主键重叠；段内"SQL 过滤列=游标列"无重复无漏扫，
     * 段间在"本段产出不足 limit（段耗尽）"后由下一段从原生游标 0 接续，串行无饿死。
     */
    private static final long UNSHIPPED_CURSOR_OFFSET = 3_000_000_000_000_000_000L;
    private static final long OUTSOURCING_CURSOR_OFFSET = 6_000_000_000_000_000_000L;

    @Resource
    private MigrationDryRunMapper mapper;
    @Resource
    private MigrationDigestService digestService;
    @Resource
    private LegacyOutboundLineResolver outboundLineResolver;
    @Resource
    private MigrationActionTraceQueryService actionTraceQueryService;
    @Resource
    private MigrationActionTraceAssembler actionTraceAssembler;

    /**
     * 三路来源按段位偏移游标串行扫描：OBD 证据段（obd_id 原值）→ 已拣未发段（偏移+拣配行 id）→
     * 委外已拣未发段（偏移+材料行 id）。编排层单游标按页尾 scanCursor 推进，由 scanCursor 段位
     * 解码本页应扫描的路；本段耗尽后下一段从原生游标 0 接续补足本页，保证分页单调无漏扫。
     */
    public List<MigrationPickingSourceDto> scan(MigrationSourceScanContext context, Long lastId, Integer limit) {
        java.time.LocalDateTime cutoffAt = context.sourceCutoffAt();
        long cursor = lastId == null ? 0L : lastId;
        List<MigrationPickingSourceDto> page = new ArrayList<>();
        if (cursor < UNSHIPPED_CURSOR_OFFSET) {
            page.addAll(scanObdEvidence(context, cursor, limit));
        } else if (cursor < OUTSOURCING_CURSOR_OFFSET) {
            page.addAll(scanUnshippedPage(cutoffAt, cursor - UNSHIPPED_CURSOR_OFFSET, limit));
        } else {
            page.addAll(scanOutsourcingPage(cutoffAt, cursor - OUTSOURCING_CURSOR_OFFSET, limit));
        }
        if (page.size() < limit) {
            // 当前段耗尽（本段 SQL 产出不足 limit），下一段从原生游标 0 接续补足本页
            if (cursor < UNSHIPPED_CURSOR_OFFSET) {
                page.addAll(scanUnshippedPage(cutoffAt, 0L, limit - page.size()));
            }
            if (page.size() < limit && cursor < OUTSOURCING_CURSOR_OFFSET) {
                page.addAll(scanOutsourcingPage(cutoffAt, 0L, limit - page.size()));
            }
        }
        page.sort(java.util.Comparator.comparingLong(MigrationPickingSourceDto::getScanCursor));
        return page;
    }

    /**
     * OBD 证据段：按 obd 主键游标读取拣货证据，来源主键与 SQL 游标列一致（obd_id）。
     */
    private List<MigrationPickingSourceDto> scanObdEvidence(MigrationSourceScanContext context,
                                                            long lastId, Integer limit) {
        List<MigrationLegacyActionRecord> records = mapper.selectLegacyPicking(
                context.sourceCutoffAt(), lastId, limit);
        List<MigrationLegacyActionRecord> resolved = outboundLineResolver.resolve(records);
        Map<Long, List<MigrationActionTraceSourceRecord>> traces = actionTraceQueryService.picking(
                resolved.stream().map(MigrationLegacyActionRecord::getSourceId).distinct().toList());
        return resolved.stream().peek(record -> {
            if (record.getBindingCandidateCount() == null || record.getBindingCandidateCount() != 1L) {
                throw new IllegalStateException("PICKING_BINDING_NOT_UNIQUE:" + record.getSourceId());
            }
                }).map(record -> toDto(record, traces.getOrDefault(record.getSourceId(), List.of())))
                .peek(dto -> dto.setScanCursor(Long.parseLong(dto.getSourcePrimaryKey()))).toList();
    }

    /**
     * 已拣未发段：按拣配 SKU 行原生游标读主体事实，按分配记录分摊生成逐分配切片。
     * 同一拣配行的全部切片 scanCursor 相同（同一组），整组进出页；组加入后超 budget 时
     * 强制整组入页（页可超 limit，编排层仅在返回数 < limit 时判定尾片，不受影响），
     * 避免截断点落在组中间导致下一页按行游标跳行丢切片。
     */
    private List<MigrationPickingSourceDto> scanUnshippedPage(java.time.LocalDateTime cutoffAt,
                                                              long lastId, int budget) {
        if (budget <= 0) {
            return List.of();
        }
        List<MigrationLegacyActionRecord> heads = distinctHeads(
                mapper.selectLegacyPickingUnshipped(cutoffAt, lastId, budget));
        if (heads.isEmpty()) {
            return List.of();
        }
        List<Long> sourceIds = heads.stream().map(MigrationLegacyActionRecord::getSourceId).toList();
        Map<Long, List<MigrationActionTraceSourceRecord>> traces = actionTraceQueryService.unshippedPicking(sourceIds);
        Map<Long, List<MigrationLegacyActionRecord>> candidatesBySource =
                distinctCandidates(mapper.selectLegacyPickingUnshippedAllocations(sourceIds)).stream()
                        .collect(java.util.stream.Collectors.groupingBy(MigrationLegacyActionRecord::getSourceId));
        List<MigrationPickingSourceDto> page = new ArrayList<>();
        for (MigrationLegacyActionRecord head : heads) {
            List<MigrationPickingSourceDto> group = allocateUnshipped(head,
                    candidatesBySource.getOrDefault(head.getSourceId(), List.of()),
                    traces.getOrDefault(head.getSourceId(), List.of()), UNSHIPPED_CURSOR_OFFSET);
            if (group.size() > budget) {
                throw new IllegalStateException("PICKING_UNSHIPPED_SLICE_OVERFLOW:" + head.getSourceId()
                        + ":" + group.size());
            }
            page.addAll(group);
            if (page.size() >= budget) {
                break;
            }
        }
        return page;
    }

    /**
     * 委外已拣未发段：与已拣未发段同构，游标列=委外材料行 id。
     */
    private List<MigrationPickingSourceDto> scanOutsourcingPage(java.time.LocalDateTime cutoffAt,
                                                                long lastId, int budget) {
        if (budget <= 0) {
            return List.of();
        }
        List<MigrationLegacyActionRecord> heads = distinctHeads(
                mapper.selectLegacyOutsourcingPickingUnshipped(cutoffAt, lastId, budget));
        if (heads.isEmpty()) {
            return List.of();
        }
        List<Long> sourceIds = heads.stream().map(MigrationLegacyActionRecord::getSourceId).toList();
        Map<Long, List<MigrationActionTraceSourceRecord>> traces =
                actionTraceQueryService.outsourcingUnshippedPicking(sourceIds);
        Map<Long, List<MigrationLegacyActionRecord>> candidatesBySource =
                distinctCandidates(mapper.selectLegacyOutsourcingPickingUnshippedAllocations(sourceIds)).stream()
                        .collect(java.util.stream.Collectors.groupingBy(MigrationLegacyActionRecord::getSourceId));
        List<MigrationPickingSourceDto> page = new ArrayList<>();
        for (MigrationLegacyActionRecord head : heads) {
            List<MigrationPickingSourceDto> group = allocateUnshipped(head,
                    candidatesBySource.getOrDefault(head.getSourceId(), List.of()),
                    traces.getOrDefault(head.getSourceId(), List.of()), OUTSOURCING_CURSOR_OFFSET);
            if (group.size() > budget) {
                throw new IllegalStateException("PICKING_UNSHIPPED_SLICE_OVERFLOW:" + head.getSourceId()
                        + ":" + group.size());
            }
            page.addAll(group);
            if (page.size() >= budget) {
                break;
            }
        }
        return page;
    }

    /**
     * head 主体去重：同一拣配/材料行可能因拆单发货关联多个出库单（同一 pps 挂多个 bill_status=1 出库单），
     * SQL DISTINCT 无法跨列去重导致同一行在 heads 中出现多次、每次都全量分摊（拣货事实重复、量翻倍）。
     * 已拣未发只承载拣选事实（动作 7），出库细节由出库回放逐 OBD 承担，因此每个主体行只生成一次来源，
     * 保留生效时间（出库单创建时间）最早的一条，使分摊候选时间窗最保守。
     */
    private List<MigrationLegacyActionRecord> distinctHeads(List<MigrationLegacyActionRecord> heads) {
        Map<Long, MigrationLegacyActionRecord> bySource = new java.util.LinkedHashMap<>();
        for (MigrationLegacyActionRecord head : heads) {
            bySource.merge(head.getSourceId(), head, (a, b) -> earliestEffective(a, b));
        }
        return new ArrayList<>(bySource.values());
    }

    /**
     * 分摊候选去重：head 主体多版本 JOIN 绑定会产生同一 (sourceId, bindId) 的重复候选行，
     * 同一绑定被贪心分摊吃两次会造成同身份切片重复且数量错分，按 (sourceId, bindId) 保留首条。
     */
    private List<MigrationLegacyActionRecord> distinctCandidates(List<MigrationLegacyActionRecord> candidates) {
        Map<String, MigrationLegacyActionRecord> byBind = new java.util.LinkedHashMap<>();
        for (MigrationLegacyActionRecord candidate : candidates) {
            byBind.putIfAbsent(candidate.getSourceId() + ":" + candidate.getBindId(), candidate);
        }
        return new ArrayList<>(byBind.values());
    }

    /**
     * 返回生效时间较早的一条（null 视为最晚），用于 head 主体去重时保留最保守的时间窗。
     */
    private MigrationLegacyActionRecord earliestEffective(MigrationLegacyActionRecord a,
                                                          MigrationLegacyActionRecord b) {
        if (a.getEffectiveAt() == null) {
            return b;
        }
        if (b.getEffectiveAt() == null) {
            return a;
        }
        return a.getEffectiveAt().isBefore(b.getEffectiveAt()) ? a : b;
    }

    /**
     * 按分配时间升序把拣货量分摊到有效分配记录；每条分配记录生成一条拣选来源（子键带分配主键区分）。
     * 组游标 scanCursor=段位偏移+拣配/材料行 id，与段 SQL 游标列对齐，同组切片共享游标值。
     */
    private List<MigrationPickingSourceDto> allocateUnshipped(MigrationLegacyActionRecord head,
                                                              List<MigrationLegacyActionRecord> candidates,
                                                              List<MigrationActionTraceSourceRecord> traceCandidates,
                                                              long cursorOffset) {
        if (candidates.isEmpty()) {
            throw new IllegalStateException("PICKING_UNSHIPPED_ALLOCATION_MISSING:" + head.getSourceId());
        }
        BigDecimal remaining = head.getQuantity();
        List<MigrationLegacyActionRecord> allocated = new ArrayList<>();
        for (MigrationLegacyActionRecord candidate : candidates) {
            if (remaining.signum() <= 0) {
                break;
            }
            BigDecimal take = candidate.getQuantity().min(remaining);
            if (take.signum() <= 0) {
                continue;
            }
            remaining = remaining.subtract(take);
            MigrationLegacyActionRecord slice = new MigrationLegacyActionRecord();
            // 分配记录是拣货事实的稳定根；使用 bind_id 作为游标和来源主键，避免同一拣配 SKU
            // 行拆出的多个分配切片共享主键后被分页截断或幂等合并。
            slice.setSourceId(candidate.getBindId());
            slice.setSourceStableKey(head.getSourceId() + ":BD:" + candidate.getBindId());
            slice.setTenantId(head.getTenantId());
            slice.setOrgId(head.getOrgId());
            slice.setPackingId(head.getPackingId());
            slice.setPackingBillCode(head.getPackingBillCode());
            slice.setPackingBillCreatorId(head.getPackingBillCreatorId());
            slice.setPackingStatus(head.getPackingStatus());
            slice.setRelationOrderType(head.getRelationOrderType());
            slice.setRelationOrderId(head.getRelationOrderId());
            slice.setRelationOrderCode(head.getRelationOrderCode());
            slice.setRelationOrderCreatorId(head.getRelationOrderCreatorId());
            slice.setRelationOrderLineId(head.getRelationOrderLineId());
            slice.setExecutionLineId(head.getExecutionLineId());
            slice.setPdId(candidate.getPdId());
            slice.setSkuPdId(candidate.getSkuPdId());
            slice.setInvId(candidate.getInvId());
            slice.setFrzId(candidate.getFrzId());
            slice.setBindId(candidate.getBindId());
            slice.setWarehouseId(candidate.getWarehouseId());
            slice.setPositionId(candidate.getPositionId());
            slice.setSystemBatchId(candidate.getSystemBatchId());
            slice.setWarehouseType(candidate.getWarehouseType());
            slice.setStockUpType(candidate.getStockUpType());
            slice.setOwnershipType(candidate.getOwnershipType());
            slice.setInboundReceiptDetailId(candidate.getInboundReceiptDetailId());
            slice.setEffectiveAt(head.getEffectiveAt());
            slice.setQuantity(take);
            slice.setRecordStatus(0);
            allocated.add(slice);
        }
        if (remaining.signum() > 0) {
            throw new IllegalStateException("PICKING_UNSHIPPED_ALLOCATION_SHORT:" + head.getSourceId()
                    + ":" + remaining.stripTrailingZeros().toPlainString());
        }
        List<MigrationPickingSourceDto> dtos = allocated.stream()
                .map(record -> toUnshippedDto(record, rebaseCandidates(record.getSourceId(), traceCandidates)))
                .toList();
        // 组游标：同一拣配/材料行的全部切片共享 scanCursor，与段 SQL 过滤列（行 id）严格对齐
        long groupCursor = cursorOffset + head.getSourceId();
        for (MigrationPickingSourceDto dto : dtos) {
            dto.setScanCursor(groupCursor);
        }
        return dtos;
    }

    /**
     * 已拣未发来源 DTO：只产生拣选事实（动作 7），无出库（动作 9 由 OBD 来源承载）；
     * 拣货节点落真实拣配包装单，数量证据标记为已拣未发供对账闭环。
     */
    private MigrationPickingSourceDto toUnshippedDto(MigrationLegacyActionRecord record,
                                                     List<MigrationActionTraceSourceRecord> candidates) {
        MigrationPickingSourceDto source = new MigrationPickingSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_bd_record");
        source.setSourcePrimaryKey(String.valueOf(record.getSourceId()));
        source.setSourceSubKey("PICK:" + record.getPackingId() + ":" + record.getSourceStableKey());
        source.setSourceEffectiveAt(record.getEffectiveAt());
        MigrationBillInfoDto outbound = new MigrationBillInfoDto();
        outbound.setOrderType(record.getRelationOrderType());
        outbound.setOrderId(record.getRelationOrderId());
        outbound.setOrderCode(record.getRelationOrderCode());
        outbound.setCreatorId(record.getRelationOrderCreatorId());
        source.setOutboundBill(outbound);
        MigrationBillInfoDto packing = new MigrationBillInfoDto();
        packing.setOrderType(PACKING_SHEET_TYPE);
        packing.setOrderId(record.getPackingId());
        packing.setOrderCode(record.getPackingBillCode());
        packing.setCreatorId(record.getPackingBillCreatorId());
        source.setPackingBill(packing);
        MigrationBillInfoDto shipment = new MigrationBillInfoDto();
        shipment.setOrderType(0);
        shipment.setOrderId(0L);
        shipment.setOrderCode("PICKED_PENDING_UNSHIPPED");
        source.setShipmentBill(shipment);
        MigrationBillLineInfoDto outboundLine = new MigrationBillLineInfoDto();
        outboundLine.setLineId(record.getExecutionLineId());
        outboundLine.setLineKey(String.valueOf(record.getExecutionLineId()));
        outboundLine.setPdId(record.getPdId());
        outboundLine.setSkuPdId(record.getSkuPdId());
        outboundLine.setQuantity(record.getQuantity());
        outboundLine.setWarehouseId(record.getWarehouseId());
        outboundLine.setPositionId(record.getPositionId());
        source.setOutboundLine(outboundLine);
        source.setInventoryBalanceDetailId(record.getInvId());
        source.setInventoryIdentity(LegacyBalanceSourceAdapter.balanceIdentity(record.getInvId(),
                record.getSystemBatchId(), record.getEffectiveAt()));
        source.setSystemBatchId(record.getSystemBatchId());
        source.setWarehouseType(record.getWarehouseType());
        MigrationSourceIdentityDto bindIdentity = LegacyBalanceSourceAdapter.identity(
                "wms_inv_bd_record", record.getBindId(), record.getEffectiveAt());
        source.setBindIdentity(bindIdentity);
        source.setPickedQuantity(record.getQuantity());
        source.setCanceledPickedQuantity(BigDecimal.ZERO);
        source.setEntryNode("PACKING_FACT");
        MigrationQuantityEvidenceDto evidence = new MigrationQuantityEvidenceDto();
        evidence.setPickedQuantity(source.getPickedQuantity());
        evidence.setOutboundQuantity(BigDecimal.ZERO);
        evidence.setReconciliationResult("PICKED_PENDING_UNSHIPPED");
        source.setQuantityEvidence(evidence);
        source.setActionTraces(actionTraceAssembler.assembleActions(sourceKind().name(), record.getSourceId(),
                candidates, List.of(new MigrationActionDescriptor(7, MigrationActionKeyConstants.PICK))));
        source.setSceneCode(candidates.get(0).getSceneCode());
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    @Override
    public MigrationSourceKind sourceKind() {
        return MigrationSourceKind.LEGACY_PICKING;
    }

    @Override
    public Set<Integer> supportedBillTypes() {
        return Set.of(9, 15, 20, 109, 114, 117, 137);
    }

    @Override
    public MigrationSourceDryRunResult dryRun(MigrationSourceScanContext context) {
        long count = mapper.countLegacyPickingSources(
                context.sourceCutoffAt());
        MigrationSourceDryRunResult result = new MigrationSourceDryRunResult();
        result.getCandidateCounts().put("LEGACY_PICKING_OBD_EVIDENCE", count);
        long invalid = appendInvalidLineReasons(context, result);
        if (invalid > 0) {
            result.getIssues().add(new MigrationDryRunIssue("PICKING_BUSINESS_LINE_UNRESOLVED",
                    "LEGACY_PICKING", 2, invalid,
                    "拣货必须复用 ERP 出库真实产品行候选；候选缺失、多匹配或库存身份不一致时不得生成拣货来源"));
        }
        if (count == 0) {
            result.getIssues().add(new MigrationDryRunIssue("LEGACY_PICKING_EMPTY", "LEGACY_PICKING", 1, 0L,
                    "确认拣货来源范围；空阶段必须显式发送零记录尾片"));
        }
        return result;
    }

    /**
     * 分页复用出库业务行解析器，避免只通过 OBD 结构检查就把未闭合的拣货来源封存。
     *
     * @param context 来源扫描上下文
     * @param result  dry-run 结果
     * @return 无法唯一解析的拣货来源数量
     */
    private long appendInvalidLineReasons(MigrationSourceScanContext context,
                                          MigrationSourceDryRunResult result) {
        long startedAt = System.currentTimeMillis();
        log.info("历史拣货业务行dry-run开始，cutoffAt={}，pageSize={}",
                context.sourceCutoffAt(), DRY_RUN_PAGE_SIZE);
        Long lastId = 0L;
        long invalid = 0L;
        long scanned = 0L;
        int page = 0;
        while (true) {
            List<MigrationLegacyActionRecord> records = mapper.selectLegacyOutboundLineChecks(
                    context.sourceCutoffAt(), lastId, DRY_RUN_PAGE_SIZE);
            if (records.isEmpty()) {
                log.info("历史拣货业务行dry-run完成，pageCount={}，scannedCount={}，invalidCount={}，耗时={}ms",
                        page, scanned, invalid, System.currentTimeMillis() - startedAt);
                return invalid;
            }
            page++;
            scanned += records.size();
            Map<String, List<String>> reasons = outboundLineResolver.invalidIdsByReason(records);
            reasons.forEach((reason, ids) -> {
                result.getCandidateCounts().merge("PICKING_" + reason, (long) ids.size(), Long::sum);
                ids.forEach(id -> result.addIssueRecordId("PICKING_BUSINESS_LINE_UNRESOLVED", id));
            });
            invalid += reasons.values().stream().mapToLong(List::size).sum();
            long cursor = records.get(records.size() - 1).getSourceId();
            if (cursor <= lastId) {
                throw new IllegalStateException("LEGACY_SOURCE_CURSOR_NOT_ADVANCED:LEGACY_PICKING");
            }
            lastId = cursor;
            if (page % PROGRESS_PAGE_INTERVAL == 0) {
                log.info("历史拣货业务行dry-run进度，page={}，scannedCount={}，invalidCount={}，lastObdId={}",
                        page, scanned, invalid, lastId);
            }
            if (records.size() < DRY_RUN_PAGE_SIZE) {
                log.info("历史拣货业务行dry-run完成，pageCount={}，scannedCount={}，invalidCount={}，耗时={}ms",
                        page, scanned, invalid, System.currentTimeMillis() - startedAt);
                return invalid;
            }
        }
    }

    private MigrationPickingSourceDto toDto(MigrationLegacyActionRecord record,
                                            List<MigrationActionTraceSourceRecord> candidates) {
        boolean hasPackingEvidence = hasPackingEvidence(record);
        MigrationPickingSourceDto source = new MigrationPickingSourceDto();
        source.setTenantId(record.getTenantId());
        source.setOrgId(record.getOrgId());
        source.setSourceTable("wms_inv_obd_record");
        source.setSourcePrimaryKey(String.valueOf(record.getSourceId()));
        // 与预演阶段解析出的真实出库产品行保持一致，避免同一 OBD 下多条产品行共享空子键。
        if (record.getExecutionLineId() != null && record.getExecutionLineId() > 0) {
            source.setSourceSubKey("LINE:" + record.getExecutionLineId());
        }
        source.setSourceEffectiveAt(record.getEffectiveAt());
        MigrationBillInfoDto outbound = new MigrationBillInfoDto();
        outbound.setOrderType(record.getRelationOrderType());
        outbound.setOrderId(record.getRelationOrderId());
        outbound.setOrderCode(record.getRelationOrderCode());
        outbound.setCreatorId(record.getRelationOrderCreatorId());
        source.setOutboundBill(outbound);
        // 有拣配包装事实时节点单据落真实拣配包装单（19 拣配包装单 + 旧库真实编号/制单人），
        // 直发等无包装事实时回退出库单本身，由 WMS 拣货回放按 entryNode 选择节点槽位。
        MigrationBillInfoDto packing = new MigrationBillInfoDto();
        packing.setOrderType(hasPackingEvidence ? PACKING_SHEET_TYPE : 0);
        packing.setOrderId(hasPackingEvidence ? record.getPackingId() : 0L);
        packing.setOrderCode(hasPackingEvidence ? record.getPackingBillCode() : null);
        packing.setCreatorId(hasPackingEvidence ? record.getPackingBillCreatorId() : 0L);
        source.setPackingBill(packing);
        MigrationBillInfoDto shipment = new MigrationBillInfoDto();
        shipment.setOrderType(0);
        shipment.setOrderId(0L);
        shipment.setOrderCode("NO_SHIPMENT_FALLBACK_TO_OBD");
        source.setShipmentBill(shipment);
        MigrationBillLineInfoDto outboundLine = new MigrationBillLineInfoDto();
        outboundLine.setLineId(record.getExecutionLineId());
        outboundLine.setLineKey(record.getExecutionLineKey());
        outboundLine.setPdId(record.getPdId());
        outboundLine.setSkuPdId(record.getSkuPdId());
        outboundLine.setQuantity(record.getQuantity());
        outboundLine.setWarehouseId(record.getWarehouseId());
        outboundLine.setPositionId(record.getPositionId());
        source.setOutboundLine(outboundLine);
        source.setInventoryBalanceDetailId(record.getInvId());
        source.setInventoryIdentity(LegacyBalanceSourceAdapter.balanceIdentity(record.getInvId(),
                record.getSystemBatchId(), record.getEffectiveAt()));
        source.setInboundReceiptDetailId(record.getInboundReceiptDetailId());
        source.setSystemBatchId(record.getSystemBatchId());
        source.setWarehouseType(record.getWarehouseType());
        if (record.getBindId() != null) {
            MigrationSourceIdentityDto bindIdentity = LegacyBalanceSourceAdapter.identity(
                    "wms_inv_bd_record", record.getBindId(), record.getEffectiveAt());
            source.setBindIdentity(bindIdentity);
        }
        source.setPickedQuantity(record.getQuantity());
        source.setCanceledPickedQuantity(Integer.valueOf(2).equals(record.getRecordStatus())
                || record.getRushBackTime() != null
                ? record.getQuantity() : BigDecimal.ZERO);
        source.setEntryNode(hasPackingEvidence ? "PACKING_FACT" : "DIRECT_OUTBOUND_EVIDENCE");
        MigrationQuantityEvidenceDto evidence = new MigrationQuantityEvidenceDto();
        evidence.setPickedQuantity(source.getPickedQuantity());
        evidence.setOutboundQuantity(record.getQuantity());
        evidence.setReconciliationResult("OUTBOUND_PICKING_CLOSED");
        source.setQuantityEvidence(evidence);
        // 旧字段仅保留来源审计；V2 动作轨迹中的三层单据和行由组装器执行严格完整性校验。
        source.setOriginSourceBillType(record.getOriginSourceBillType());
        source.setOriginSourceBillId(record.getOriginSourceBillId());
        source.setOriginSourceBillCode(record.getOriginSourceBillCode());
        source.setOriginSourceBillCreatorId(record.getOriginSourceBillCreatorId());
        List<MigrationActionDescriptor> actions = new ArrayList<>();
        actions.add(new MigrationActionDescriptor(7, MigrationActionKeyConstants.PICK));
        if (source.getCanceledPickedQuantity().signum() > 0) {
            actions.add(new MigrationActionDescriptor(8, MigrationActionKeyConstants.CANCEL_PICK));
        }
        source.setActionTraces(actionTraceAssembler.assembleActions(
                sourceKind().name(), record.getSourceId(), candidates, actions));
        source.setSceneCode(candidates.get(0).getSceneCode());
        source.setRecordDigest(digestService.digest(source));
        return source;
    }

    private List<MigrationActionTraceSourceRecord> rebaseCandidates(
            Long sourceId, List<MigrationActionTraceSourceRecord> candidates) {
        return candidates.stream().map(source -> {
            MigrationActionTraceSourceRecord target = new MigrationActionTraceSourceRecord();
            target.setSourceId(sourceId);
            target.setSceneCode(source.getSceneCode());
            target.setOriginBillType(source.getOriginBillType());
            target.setOriginBillId(source.getOriginBillId());
            target.setOriginBillCode(source.getOriginBillCode());
            target.setOriginBillCreatorId(source.getOriginBillCreatorId());
            target.setBusinessBillType(source.getBusinessBillType());
            target.setBusinessBillId(source.getBusinessBillId());
            target.setBusinessBillCode(source.getBusinessBillCode());
            target.setBusinessBillCreatorId(source.getBusinessBillCreatorId());
            target.setBusinessLineId(source.getBusinessLineId());
            target.setExecutionBillType(source.getExecutionBillType());
            target.setExecutionBillId(source.getExecutionBillId());
            target.setExecutionBillCode(source.getExecutionBillCode());
            target.setExecutionBillCreatorId(source.getExecutionBillCreatorId());
            target.setExecutionLineId(source.getExecutionLineId());
            return target;
        }).toList();
    }

    private boolean hasPackingEvidence(MigrationLegacyActionRecord record) {
        return record.getPackingId() != null && record.getPackingQuantity() != null
                && record.getPackingQuantity().compareTo(record.getQuantity()) >= 0
                && record.getPackingStatus() != null && Set.of(2, 3, 4).contains(record.getPackingStatus());
    }
}
