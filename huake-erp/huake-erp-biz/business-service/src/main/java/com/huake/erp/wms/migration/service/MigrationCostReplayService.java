package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostResultDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostReversalSliceDto;
import com.huake.erp.wms.migration.model.MigrationCostEvidence;
import com.huake.erp.wms.migration.model.MigrationCostPairState;
import com.huake.erp.wms.migration.model.MigrationCostReplayResult;
import com.huake.erp.wms.migration.model.MigrationFifoConsumptionSlice;
import com.huake.erp.wms.migration.model.MigrationFifoLayerState;
import com.huake.erp.wms.migration.model.MigrationMwamPoolState;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ERP 历史成本事实回放内核。
 *
 * <p>该服务只操作已经封存的成本事实和 ERP 成本证据，不访问 WMS，也不在循环中访问数据库。
 * 每个事实生成 FIFO、MWAM 两条结果，供后续结果分片交换服务发送。</p>
 */
@Service
@Slf4j
public class MigrationCostReplayService {

    private static final int MWAM = 0;
    private static final int FIFO = 1;
    private static final int SCALE = 6;
    private static final String DEFAULT_CURRENCY = "CNY";

    @Resource
    private MigrationDigestService digestService;

    /**
     * 回放成本事实。evidence 的 key 必须等于 migrationSourceTable + primaryKey + subKey。
     */
    public MigrationCostReplayResult replay(Long batchId, List<MigrationCostFactDto> facts,
                                            Map<String, MigrationCostEvidence> evidence) {
        if (batchId == null || facts == null || evidence == null) {
            throw new IllegalArgumentException("成本回放参数不能为空");
        }
        facts.forEach(this::validateFact);
        List<MigrationCostFactDto> ordered = facts.stream().sorted(Comparator
                .comparing(MigrationCostFactDto::getEffectiveAt)
                // 同刻先增后减（TX-026）：同一业务时刻的红冲对（冲销出库 INCREASE 与冲销入库
                // DECREASE）若先减后增，FIFO 池会出现人为不足；先增后减保证池冲减始终有量可扣，
                // 且同刻内成本层选择不受movement主键次序的偶然影响。
                .thenComparing(fact -> "DECREASE".equalsIgnoreCase(fact.getChangeDirection()) ? 1 : 0)
                .thenComparing(MigrationCostFactDto::getInventoryMovementId,
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(MigrationCostFactDto::getInventoryMovementDetailId,
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(MigrationCostFactDto::getCostFactKey)).toList();
        Map<String, Deque<MigrationFifoLayerState>> fifoPools = new HashMap<>();
        Map<String, MigrationMwamPoolState> mwamPools = new HashMap<>();
        Map<String, MigrationCostPairState> completed = new HashMap<>();
        Map<String, BigDecimal> reversedQuantities = new HashMap<>();
        Map<Long, MigrationFifoLayerState> fifoLayersBySettlement = new HashMap<>();
        List<MigrationCostResultDto> results = new ArrayList<>(ordered.size() * 2);
        for (MigrationCostFactDto fact : ordered) {
            MigrationCostEvidence sourceIdentity = requireSourceIdentity(fact, evidence);
            String dimension = dimension(fact, sourceIdentity);
            boolean increase = "INCREASE".equalsIgnoreCase(fact.getChangeDirection());
            MigrationCostPairState pair;
            if (increase) {
                pair = increase(fact, dimension, evidence, completed, reversedQuantities,
                        mwamPools);
            } else {
                pair = decrease(fact, dimension, completed, fifoPools, mwamPools);
            }
            MigrationCostResultDto fifo = buildResult(batchId, fact, FIFO, pair.getFifoAmount(),
                    pair.getOriginalFifoSettlementId(), pair.getCurrency());
            MigrationCostResultDto mwam = buildResult(batchId, fact, MWAM, pair.getMwamAmount(),
                    pair.getOriginalMwamSettlementId(), pair.getCurrency());
            if (increase) {
                applyFifoLayer(fact, dimension, pair, fifo, fifoPools, fifoLayersBySettlement);
                // 冲销回写透传池层切片（TX-026）：持久化侧按切片回溯原层恢复余量。
                // 必须在 resultDigest 计算之前设置，保证 WMS 重算摘要口径一致。
                if (pair.getFifoSlices() != null && !pair.getFifoSlices().isEmpty()) {
                    fifo.setReversalSlices(pair.getFifoSlices().stream()
                            .map(slice -> {
                                MigrationCostReversalSliceDto sliceDto = new MigrationCostReversalSliceDto();
                                sliceDto.setLayerSettlementId(slice.getLayerSettlementId());
                                sliceDto.setQuantity(slice.getQuantity());
                                sliceDto.setAmount(slice.getAmount());
                                return sliceDto;
                            }).toList());
                }
            }
            applyAuthoritativeOutboundCost(fact, fifo, evidence);
            applyAuthoritativeOutboundCost(fact, mwam, evidence);
            enrichBusinessCostEvidence(fact, mwam, evidence, pair);
            enrichBusinessCostEvidence(fact, fifo, evidence, pair);
            appendSourceIdentity(fifo, sourceIdentity);
            appendSourceIdentity(mwam, sourceIdentity);
            fifo.setResultPayload(mergeFifoLayerEvidence(fifo.getResultPayload(), pair.getFifoSlices()));
            fifo.setResultDigest(digestService.digestRequestCanonical(fifo, "resultDigest"));
            mwam.setResultDigest(digestService.digestRequestCanonical(mwam, "resultDigest"));
            if (fifo.getReversalSlices() != null && !fifo.getReversalSlices().isEmpty()) {
                // 诊断（TX-026）：对比两侧 resultDigest 计算口径。
                log.info("TX-026摘要对比 ERP侧 factKey={} digest={} canonicalLen={}",
                        fifo.getCostFactKey(), fifo.getResultDigest(),
                        digestService.canonicalize(fifo).length());
            }
            results.add(mwam);
            results.add(fifo);
            completed.put(fact.getCostFactKey(), new MigrationCostPairState(pair.getFifoAmount(), pair.getMwamAmount(),
                    pair.getOriginalFifoSettlementId(), pair.getOriginalMwamSettlementId(),
                    pair.getCurrency(), fact.getQuantity(),
                    fifo.getSettlementId(), mwam.getSettlementId(), pair.getFifoSlices()));
        }
        MigrationCostReplayResult replay = new MigrationCostReplayResult();
        replay.setRecords(List.copyOf(results));
        replay.setCostFactDigest(digestService.digest(ordered.stream().map(this::factIdentity).toList()));
        // 结果总摘要用逐条 resultDigest 排序拼接后哈希：全量结果序列化可达 60MB+，
        // 超出 fastjson2 默认大对象限制（TX-026）。
        replay.setResultDigest(digestService.digest(results.stream()
                .map(MigrationCostResultDto::getResultDigest)
                .filter(Objects::nonNull).sorted().toList()));
        return replay;
    }

    /**
     * 出库迁移结果以旧 OBD 成本为准；冲回事实没有独立 OBD 成本证据，沿用原事实成本。
     *
     * @param fact     成本事实
     * @param result   待写入的成本结果
     * @param evidence ERP 成本来源证据
     */
    private void applyAuthoritativeOutboundCost(MigrationCostFactDto fact,
                                                MigrationCostResultDto result,
                                                Map<String, MigrationCostEvidence> evidence) {
        if (!"DECREASE".equalsIgnoreCase(fact.getChangeDirection())
                || (fact.getOriginalFactId() != null && !fact.getOriginalFactId().isBlank())) {
            return;
        }
        MigrationCostEvidence source = lookupEvidence(evidence, fact);
        if (source == null || source.getSourceCostAmount() == null) {
            throw new IllegalStateException("COST_SOURCE_AMOUNT_MISSING:" + evidenceKey(fact));
        }
        result.setInventoryCostAmount(source.getSourceCostAmount().setScale(SCALE, RoundingMode.HALF_UP));
    }

    /**
     * 以旧库存收发记录作为业务成本基准，保留单据不一致形成的差异及审计原因。
     */
    private void enrichBusinessCostEvidence(MigrationCostFactDto fact, MigrationCostResultDto result,
                                            Map<String, MigrationCostEvidence> evidence,
                                            MigrationCostPairState pair) {
        BigDecimal sourceAmount = null;
        BigDecimal documentAmount = null;
        String reason = null;
        if (fact.getOriginalFactId() != null && !fact.getOriginalFactId().isBlank()) {
            sourceAmount = result.getInventoryCostAmount();
            documentAmount = sourceAmount;
        } else {
            MigrationCostEvidence source = lookupEvidence(evidence, fact);
            if (source != null) {
                sourceAmount = source.getSourceCostAmount();
                if (sourceAmount == null && source.getUnitPrice() != null) {
                    sourceAmount = source.getUnitPrice().multiply(fact.getQuantity());
                }
                documentAmount = source.getDocumentCostAmount();
            }
            reason = fact.getMigrationSourceTable() != null
                    && fact.getMigrationSourceTable().toLowerCase().contains("obd")
                    ? "出库成本迁移：手动改动出库单导致差异"
                    : "入库成本迁移：期初设置修改成本导致差异";
        }
        if (sourceAmount == null) {
            throw new IllegalStateException("COST_SOURCE_AMOUNT_MISSING:" + evidenceKey(fact));
        }
        sourceAmount = sourceAmount.setScale(SCALE, RoundingMode.HALF_UP);
        result.setOriginalBusinessAmount(sourceAmount);
        if (documentAmount == null) {
            // 历史出库来源缺失单据成本金额时按迁移成本兜底：期初回放以迁移成本为准，差异记 0（TX-025）。
            documentAmount = sourceAmount;
        }
        BigDecimal variance = sourceAmount.subtract(documentAmount).setScale(SCALE, RoundingMode.HALF_UP);
        result.setCostVarianceAmount(variance);
        if (reason != null && variance.signum() != 0) {
            MigrationCostEvidence sourceEvidence = lookupEvidence(evidence, fact);
            result.setDifferenceModifiedBy(sourceEvidence == null ? null : sourceEvidence.getModifiedBy());
            result.setDifferenceModifiedAt(sourceEvidence == null ? null : sourceEvidence.getModifiedAt());
            result.setCostDifferenceReason(reason);
            Map<String, Object> payload = new HashMap<>();
            payload.put("migration", true);
            payload.put("costDifferenceReason", reason);
            payload.put("sourceTable", fact.getMigrationSourceTable());
            payload.put("sourcePrimaryKey", fact.getMigrationSourcePrimaryKey());
            payload.put("modifiedBy", result.getDifferenceModifiedBy());
            payload.put("modifiedAt", result.getDifferenceModifiedAt());
            result.setResultPayload(JSON.toJSONString(payload));
        }
    }

    private MigrationCostPairState increase(MigrationCostFactDto fact, String dimension,
                                            Map<String, MigrationCostEvidence> evidence,
                                            Map<String, MigrationCostPairState> completed,
                                            Map<String, BigDecimal> reversedQuantities,
                                            Map<String, MigrationMwamPoolState> mwamPools) {
        BigDecimal fifoAmount;
        BigDecimal mwamAmount;
        String currency;
        List<MigrationFifoConsumptionSlice> slices = List.of();
        if (fact.getOriginalFactId() != null && !fact.getOriginalFactId().isBlank()) {
            MigrationCostPairState original = completed.get(fact.getOriginalFactId());
            if (original == null) {
                throw new IllegalStateException("COST_REVERSE_ORIGINAL_FACT_MISSING:" + fact.getCostFactKey());
            }
            BigDecimal reversed = reversedQuantities.getOrDefault(fact.getOriginalFactId(), BigDecimal.ZERO);
            if (original.getQuantity() == null || original.getQuantity().signum() <= 0
                    || reversed.add(fact.getQuantity()).compareTo(original.getQuantity()) > 0) {
                throw new IllegalStateException("COST_REVERSE_QUANTITY_INVALID:" + fact.getCostFactKey());
            }
            reversedQuantities.put(fact.getOriginalFactId(), reversed.add(fact.getQuantity()));
            slices = selectReversalSlices(original.getFifoSlices(), reversed, fact.getQuantity(), fact.getCostFactKey());
            fifoAmount = slices.stream().map(MigrationFifoConsumptionSlice::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            mwamAmount = original.getMwamAmount().multiply(fact.getQuantity()).divide(original.getQuantity(),
                    SCALE, RoundingMode.HALF_UP);
            currency = original.getCurrency();
        } else {
            MigrationCostEvidence source = findEvidence(fact, evidence);
            mwamAmount = source.getSourceCostAmount();
            if (mwamAmount == null && source.getUnitPrice() != null) {
                mwamAmount = source.getUnitPrice().multiply(fact.getQuantity());
            }
            if (mwamAmount == null) {
                throw new IllegalStateException("COST_EVIDENCE_MISSING:" + evidenceKey(fact));
            }
            fifoAmount = mwamAmount;
            currency = source.getCurrency() == null || source.getCurrency().isBlank()
                    ? DEFAULT_CURRENCY : source.getCurrency();
        }
        fifoAmount = fifoAmount.setScale(SCALE, RoundingMode.HALF_UP);
        mwamAmount = mwamAmount.setScale(SCALE, RoundingMode.HALF_UP);
        BigDecimal quantity = fact.getQuantity();
        MigrationMwamPoolState pool = mwamPools.computeIfAbsent(dimension, key -> new MigrationMwamPoolState());
        pool.setQuantity(pool.getQuantity().add(quantity));
        pool.setAmount(pool.getAmount().add(mwamAmount));
        MigrationCostPairState original = fact.getOriginalFactId() == null
                ? null : completed.get(fact.getOriginalFactId());
        return new MigrationCostPairState(fifoAmount, mwamAmount,
                original == null ? 0L : original.getFifoSettlementId(),
                original == null ? 0L : original.getMwamSettlementId(), currency, quantity, 0L, 0L, slices);
    }

    private void applyFifoLayer(MigrationCostFactDto fact, String dimension,
                                MigrationCostPairState pair, MigrationCostResultDto fifoResult,
                                Map<String, Deque<MigrationFifoLayerState>> fifoPools,
                                Map<Long, MigrationFifoLayerState> layersBySettlement) {
        Deque<MigrationFifoLayerState> queue = fifoPools.computeIfAbsent(dimension,
                key -> new ArrayDeque<>());
        if (fact.getOriginalFactId() != null && !fact.getOriginalFactId().isBlank()) {
            for (MigrationFifoConsumptionSlice slice : pair.getFifoSlices()) {
                MigrationFifoLayerState original = layersBySettlement.get(slice.getLayerSettlementId());
                if (original == null) {
                    // 诊断日志（TX-026）：定位冲销回写时层登记缺失的具体口径差异。
                    log.error("TX-026诊断，factKey={}，sliceLayerSettlementId={}，登记层数={}，登记键样例={}",
                            fact.getCostFactKey(), slice.getLayerSettlementId(), layersBySettlement.size(),
                            layersBySettlement.keySet().stream().limit(8).toList());
                    throw new IllegalStateException("COST_REVERSE_FIFO_LAYER_MISSING:" + fact.getCostFactKey());
                }
                original.setQuantity(original.getQuantity().add(slice.getQuantity()));
                original.setAmount(original.getAmount().add(slice.getAmount()));
                if (!queue.contains(original)) {
                    queue.addFirst(original);
                }
            }
            return;
        }
        MigrationFifoLayerState layer = new MigrationFifoLayerState(fifoResult.getSettlementId(),
                fact.getQuantity(), pair.getFifoAmount());
        queue.addLast(layer);
        layersBySettlement.put(fifoResult.getSettlementId(), layer);
    }

    /**
     * 从原出库最后消费的 FIFO 切片开始选择本次冲销需要恢复的数量。
     */
    private List<MigrationFifoConsumptionSlice> selectReversalSlices(
            List<MigrationFifoConsumptionSlice> originalSlices, BigDecimal alreadyReversed,
            BigDecimal reversalQuantity, String costFactKey) {
        if (originalSlices == null || originalSlices.isEmpty()) {
            throw new IllegalStateException("COST_REVERSE_FIFO_SLICE_MISSING:" + costFactKey);
        }
        BigDecimal skip = alreadyReversed;
        BigDecimal remaining = reversalQuantity;
        List<MigrationFifoConsumptionSlice> selected = new ArrayList<>();
        for (int index = originalSlices.size() - 1; index >= 0 && remaining.signum() > 0; index--) {
            MigrationFifoConsumptionSlice slice = originalSlices.get(index);
            if (skip.compareTo(slice.getQuantity()) >= 0) {
                skip = skip.subtract(slice.getQuantity());
                continue;
            }
            BigDecimal available = slice.getQuantity().subtract(skip);
            BigDecimal restored = available.min(remaining);
            BigDecimal amount = slice.getAmount().multiply(restored).divide(
                    slice.getQuantity(), SCALE, RoundingMode.HALF_UP);
            selected.add(new MigrationFifoConsumptionSlice(slice.getLayerSettlementId(), restored, amount));
            remaining = remaining.subtract(restored);
            skip = BigDecimal.ZERO;
        }
        if (remaining.signum() > 0) {
            throw new IllegalStateException("COST_REVERSE_FIFO_SLICE_INSUFFICIENT:" + costFactKey);
        }
        return List.copyOf(selected);
    }

    /**
     * 将 FIFO 层消费证据合并到既有成本差异载荷，避免覆盖审计原因。
     */
    private String mergeFifoLayerEvidence(String existingPayload,
                                          List<MigrationFifoConsumptionSlice> slices) {
        Map<String, Object> payload = existingPayload == null || existingPayload.isBlank()
                ? new HashMap<>() : JSON.parseObject(existingPayload);
        payload.put("migration", true);
        payload.put("fifoLayers", slices == null ? List.of() : slices);
        return JSON.toJSONString(payload);
    }

    private MigrationCostPairState decrease(MigrationCostFactDto fact, String dimension,
                                            Map<String, MigrationCostPairState> completed,
                                            Map<String, Deque<MigrationFifoLayerState>> fifoPools,
                                            Map<String, MigrationMwamPoolState> mwamPools) {
        MigrationMwamPoolState pool = mwamPools.get(dimension);
        if (pool == null || pool.getQuantity().compareTo(fact.getQuantity()) < 0) {
            throw new IllegalStateException("COST_POOL_INSUFFICIENT:" + dimension);
        }
        BigDecimal mwamAmount = pool.getAmount().multiply(fact.getQuantity()).divide(pool.getQuantity(), SCALE,
                RoundingMode.HALF_UP);
        pool.setQuantity(pool.getQuantity().subtract(fact.getQuantity()));
        pool.setAmount(pool.getAmount().subtract(mwamAmount));
        Deque<MigrationFifoLayerState> layers = fifoPools.get(dimension);
        BigDecimal remaining = fact.getQuantity();
        BigDecimal fifoAmount = BigDecimal.ZERO;
        List<MigrationFifoConsumptionSlice> slices = new ArrayList<>();
        while (remaining.signum() > 0 && layers != null && !layers.isEmpty()) {
            MigrationFifoLayerState layer = layers.peekFirst();
            BigDecimal used = layer.getQuantity().min(remaining);
            BigDecimal usedAmount = layer.consume(used, SCALE);
            fifoAmount = fifoAmount.add(usedAmount);
            slices.add(new MigrationFifoConsumptionSlice(layer.getSettlementId(), used, usedAmount));
            layer.setQuantity(layer.getQuantity().subtract(used));
            remaining = remaining.subtract(used);
            if (layer.getQuantity().signum() == 0) {
                layers.removeFirst();
            }
        }
        if (remaining.signum() > 0) {
            throw new IllegalStateException("FIFO_LAYER_INSUFFICIENT:" + dimension);
        }
        MigrationCostPairState original = fact.getOriginalFactId() == null
                ? null : completed.get(fact.getOriginalFactId());
        return new MigrationCostPairState(fifoAmount, mwamAmount,
                original == null ? 0L : original.getFifoSettlementId(),
                original == null ? 0L : original.getMwamSettlementId(),
                original == null ? DEFAULT_CURRENCY : original.getCurrency(), fact.getQuantity(), 0L, 0L, slices);
    }

    private MigrationCostResultDto buildResult(Long batchId, MigrationCostFactDto fact, int method,
                                               BigDecimal amount, long originalSettlementId, String currency) {
        MigrationCostResultDto result = new MigrationCostResultDto();
        result.setCostFactKey(fact.getCostFactKey());
        result.setCostMethod(method);
        result.setCostResultVersion(1L);
        result.setSettlementId(stableLong(batchId + ":" + fact.getCostFactKey() + ":" + method));
        result.setOriginalSettlementId(originalSettlementId);
        result.setInventoryMovementId(fact.getInventoryMovementId());
        result.setInventoryMovementDetailId(fact.getInventoryMovementDetailId());
        // 成本结果契约规定：入库结果没有实际出库明细时使用 0，避免 WMS 将合法入库成本误判为缺失字段。
        result.setOutboundInventoryDetailId(fact.getOutboundInventoryDetailId() == null
                ? 0L : fact.getOutboundInventoryDetailId());
        result.setQuantity(fact.getQuantity());
        result.setInventoryCostAmount(amount.setScale(SCALE, RoundingMode.HALF_UP));
        result.setCurrency(currency == null || currency.isBlank() ? DEFAULT_CURRENCY : currency);
        result.setSettlementOrderKey(fact.getMigrationSourceTable() + ":"
                + fact.getMigrationSourcePrimaryKey() + ":" + fact.getCostFactKey());
        // 结算类型按流水动作精确映射（与 fms 对账流水 costBearing 口径一致）：
        // 冲销入库(4)→4、冲销出库(10)→5；仅按 change_direction 映射会把冲销入库
        // 并入出库结转（type=1），造成库存对账数量不一致。未知动作沿用方向映射。
        result.setSettlementType(resolveSettlementType(fact));
        result.setPdId(fact.getPdId());
        result.setSkuPdId(fact.getSkuPdId());
        result.setWarehouseType(fact.getWarehouseType());
        result.setInventoryEffectiveAt(fact.getEffectiveAt());
        result.setInventoryRecordedAt(fact.getEffectiveAt());
        result.setAccountingPeriod(YearMonth.from(fact.getEffectiveAt()).toString());
        result.setInventoryFactDigest(digestService.digestRequest(fact, "costFactKey"));
        result.setResultPayload("{\"migration\":true}");
        return result;
    }

    private int resolveSettlementType(MigrationCostFactDto fact) {
        Integer actionType = fact.getActionType();
        if (actionType != null) {
            if (actionType == 4) {
                return 4;
            }
            if (actionType == 10) {
                return 5;
            }
            if (actionType == 9) {
                return 1;
            }
            if (actionType == 3) {
                return 0;
            }
        }
        return "INCREASE".equalsIgnoreCase(fact.getChangeDirection()) ? 0 : 1;
    }

    private MigrationCostEvidence findEvidence(MigrationCostFactDto fact,
                                               Map<String, MigrationCostEvidence> evidence) {
        MigrationCostEvidence value = lookupEvidence(evidence, fact);
        if (value == null) {
            throw new IllegalStateException("COST_EVIDENCE_MISSING:" + evidenceKey(fact));
        }
        return value;
    }

    /**
     * 两级检索成本证据：先按事实来源键（含动作明细子键）精确匹配，未命中时回退纯来源键。
     *
     * <p>WMS 冻结成本事实通过“来源→动作明细”映射回溯，来源键携带 MOVEMENT_DETAIL 等动作子键；
     * ERP 证据索引以来源记录本身登记（子键为空），两级检索兼容两侧口径差异（TX-025）。</p>
     */
    private MigrationCostEvidence lookupEvidence(Map<String, MigrationCostEvidence> evidence,
                                                 MigrationCostFactDto fact) {
        MigrationCostEvidence value = evidence.get(evidenceKey(fact));
        if (value == null && fact.getMigrationSourceSubKey() != null
                && !fact.getMigrationSourceSubKey().isBlank()) {
            value = evidence.get(fact.getMigrationSourceTable() + ":" + fact.getMigrationSourcePrimaryKey() + ":");
        }
        return value;
    }

    private String evidenceKey(MigrationCostFactDto fact) {
        return fact.getMigrationSourceTable() + ":" + fact.getMigrationSourcePrimaryKey() + ":"
                + Objects.toString(fact.getMigrationSourceSubKey(), "");
    }

    private String dimension(MigrationCostFactDto fact, MigrationCostEvidence sourceIdentity) {
        // 池维度对齐在线 InventoryCostDimension（SKU+仓库类型+成本范围，不含仓/位/系统批次）：
        // 组织内调拨转仓不改变池维度，调拨转入后的出库直接扣同一池（该批次原始入库层），
        // 与在线"调拨不进成本编排"自洽；按仓/位/批次细分会导致调拨转入池无供给
        // （COST_POOL_INSUFFICIENT）。
        return sourceIdentity.getTenantId() + ":" + sourceIdentity.getOrgId() + ":" + fact.getSkuPdId()
                + ":" + Objects.toString(fact.getWarehouseType(), Integer.valueOf(0).toString());
    }

    private MigrationCostEvidence requireSourceIdentity(MigrationCostFactDto fact,
                                                        Map<String, MigrationCostEvidence> evidence) {
        MigrationCostEvidence source = lookupEvidence(evidence, fact);
        if (source == null || source.getTenantId() == null || source.getTenantId() <= 0
                || source.getOrgId() == null || source.getOrgId() <= 0) {
            throw new IllegalStateException("COST_SOURCE_SCOPE_MISSING:" + evidenceKey(fact));
        }
        return source;
    }

    private void appendSourceIdentity(MigrationCostResultDto result, MigrationCostEvidence sourceIdentity) {
        Map<String, Object> payload = result.getResultPayload() == null || result.getResultPayload().isBlank()
                ? new HashMap<>() : JSON.parseObject(result.getResultPayload());
        payload.put("tenantId", sourceIdentity.getTenantId());
        payload.put("orgId", sourceIdentity.getOrgId());
        result.setResultPayload(JSON.toJSONString(payload));
    }

    private Map<String, Object> factIdentity(MigrationCostFactDto fact) {
        return Map.of("costFactKey", fact.getCostFactKey(), "quantity", fact.getQuantity(),
                "effectiveAt", fact.getEffectiveAt(), "changeDirection", fact.getChangeDirection());
    }

    private void validateFact(MigrationCostFactDto fact) {
        if (fact == null || fact.getCostFactKey() == null || fact.getEffectiveAt() == null || fact.getQuantity() == null
                || fact.getQuantity().signum() <= 0 || fact.getSkuPdId() == null || fact.getWarehouseId() == null
                || fact.getPositionId() == null || fact.getWarehouseType() == null
                || fact.getSystemBatchId() == null) {
            throw new IllegalStateException("COST_FACT_INCOMPLETE:" + (fact == null ? "null" : fact.getCostFactKey()));
        }
        if (fact.getInventoryMovementDetailId() == null
                || !Objects.equals(fact.getCostFactKey(), "MIG-COST-" + fact.getInventoryMovementDetailId())) {
            throw new IllegalStateException("COST_FACT_KEY_INVALID:" + fact.getCostFactKey());
        }
        if (!"INCREASE".equalsIgnoreCase(fact.getChangeDirection())
                && !"DECREASE".equalsIgnoreCase(fact.getChangeDirection())) {
            throw new IllegalStateException("COST_FACT_DIRECTION_INVALID:" + fact.getCostFactKey());
        }
    }

    private long stableLong(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            long number = ByteBuffer.wrap(digest).getLong() & Long.MAX_VALUE;
            return number == 0L ? 1L : number;
        } catch (Exception exception) {
            throw new IllegalStateException("生成成本结转稳定ID失败", exception);
        }
    }
}
