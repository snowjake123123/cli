package com.huake.erp.wms.migration.service;

import com.huake.erp.wms.migration.dao.MigrationDryRunMapper;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 历史库存动作三层单据批量查询服务。
 *
 * <p>候选查询是来源扫描的单页耗时大头（单次 IN 大 JOIN）。批量主键集合超过阈值时
 * 拆分为等长子集并行查询后合并——同一 SQL 的 IN 子集结果并集与原集合结果一致，
 * 分组语义不变，仅缩短墙钟时间。</p>
 *
 * @author kimi0614
 * @since 2026-09-17
 */
@Service
@Slf4j
public class MigrationActionTraceQueryService {

    /**
     * 并行子查询线程数；与分片发送并发（6）同为 RDS 可承受量级。
     */
    private static final int CANDIDATE_QUERY_CONCURRENCY = 6;

    /**
     * 单批主键数不超过该值时直接单次查询（拆分调度的固定开销不划算）。
     */
    private static final int PARALLEL_THRESHOLD = 60;

    private static final int SUBSET_SIZE = 50;

    private final ExecutorService candidateQueryExecutor = Executors.newFixedThreadPool(
            CANDIDATE_QUERY_CONCURRENCY, runnable -> {
                Thread thread = new Thread(runnable, "migration-candidate-query");
                thread.setDaemon(true);
                return thread;
            });

    @Resource
    private MigrationDryRunMapper mapper;

    @PreDestroy
    public void shutdown() {
        candidateQueryExecutor.shutdownNow();
    }

    /**
     * 按冻结来源主键批量查询三层单据候选并分组。
     *
     * @param sourceIds 冻结来源主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> freeze(List<Long> sourceIds) {
        return group(sourceIds, mapper::selectFreezeActionTraceCandidates);
    }

    /**
     * 按绑定来源主键批量查询三层单据候选并分组。
     *
     * @param sourceIds 绑定来源主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> bind(List<Long> sourceIds) {
        return group(sourceIds, mapper::selectBindActionTraceCandidates);
    }

    /**
     * 按出库来源主键批量查询三层单据候选并分组。
     *
     * @param sourceIds 出库来源主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> outbound(List<Long> sourceIds) {
        return group(sourceIds, mapper::selectOutboundActionTraceCandidates);
    }

    /**
     * 按拣货 OBD 来源主键组合业务单与拣配执行单候选。
     *
     * @param sourceIds OBD 来源主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> picking(List<Long> sourceIds) {
        Map<Long, List<MigrationActionTraceSourceRecord>> bases = outbound(sourceIds);
        Map<Long, List<MigrationActionTraceSourceRecord>> executions = group(
                sourceIds, mapper::selectPickingActionTraceCandidates);
        return sourceIds.stream().distinct().collect(Collectors.toMap(Function.identity(), sourceId ->
                mergeExecution(bases.getOrDefault(sourceId, List.of()),
                        executions.getOrDefault(sourceId, List.of()))));
    }

    /**
     * 按已拣未发销售拣配 SKU 行批量查询三层单据候选。
     *
     * @param sourceIds 拣配 SKU 行主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> unshippedPicking(List<Long> sourceIds) {
        return group(sourceIds, mapper::selectUnshippedPickingActionTraceCandidates);
    }

    /**
     * 按委外已拣未发材料行批量查询三层单据候选。
     *
     * @param sourceIds 委外材料行主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> outsourcingUnshippedPicking(List<Long> sourceIds) {
        return group(sourceIds, mapper::selectOutsourcingUnshippedPickingActionTraceCandidates);
    }

    /**
     * 按入库 IBD 来源主键批量查询三层单据候选。
     *
     * @param sourceIds IBD 来源主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> inbound(List<Long> sourceIds) {
        return group(sourceIds, mapper::selectInboundActionTraceCandidates);
    }

    /**
     * 按在途来源类型和来源主键批量查询三层单据候选。
     *
     * @param sourceType 在途来源类型
     * @param sourceIds  来源产品行主键
     * @return 按来源主键分组的候选
     */
    public Map<Long, List<MigrationActionTraceSourceRecord>> inTransit(Integer sourceType, List<Long> sourceIds) {
        if (sourceIds == null || sourceIds.isEmpty()) {
            return Map.of();
        }
        return mapper.selectInTransitActionTraceCandidates(sourceType, sourceIds).stream()
                .collect(Collectors.groupingBy(MigrationActionTraceSourceRecord::getSourceId));
    }

    private Map<Long, List<MigrationActionTraceSourceRecord>> group(
            List<Long> sourceIds,
            Function<List<Long>, List<MigrationActionTraceSourceRecord>> query) {
        if (sourceIds == null || sourceIds.isEmpty()) {
            return Map.of();
        }
        List<MigrationActionTraceSourceRecord> records = queryInParallel(sourceIds, query);
        log.debug("历史动作单据候选批量查询完成，sourceCount={}，candidateCount={}", sourceIds.size(), records.size());
        return records.stream()
                .collect(Collectors.groupingBy(MigrationActionTraceSourceRecord::getSourceId));
    }

    /**
     * 并行执行候选查询：主键集合超过阈值时按固定子集大小拆分提交线程池，结果按原顺序合并。
     *
     * <p>同一 SQL 的 IN 子集查询结果并集与全集合查询一致（纯读无顺序依赖），
     * 合并后与单次全量查询语义相同。</p>
     *
     * @param sourceIds 来源主键集合
     * @param query     单次批量查询函数
     * @return 候选记录全集
     */
    private List<MigrationActionTraceSourceRecord> queryInParallel(
            List<Long> sourceIds, Function<List<Long>, List<MigrationActionTraceSourceRecord>> query) {
        if (sourceIds.size() <= PARALLEL_THRESHOLD) {
            return query.apply(sourceIds);
        }
        List<List<Long>> subsets = new ArrayList<>();
        for (int from = 0; from < sourceIds.size(); from += SUBSET_SIZE) {
            subsets.add(sourceIds.subList(from, Math.min(from + SUBSET_SIZE, sourceIds.size())));
        }
        List<Future<List<MigrationActionTraceSourceRecord>>> futures = new ArrayList<>(subsets.size());
        for (List<Long> subset : subsets) {
            futures.add(candidateQueryExecutor.submit(
                    (Callable<List<MigrationActionTraceSourceRecord>>) () -> query.apply(subset)));
        }
        List<MigrationActionTraceSourceRecord> merged = new ArrayList<>();
        try {
            for (Future<List<MigrationActionTraceSourceRecord>> future : futures) {
                merged.addAll(future.get());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("MIGRATION_CANDIDATE_QUERY_INTERRUPTED", exception);
        } catch (java.util.concurrent.ExecutionException exception) {
            // 保留原始业务异常类型（如 ACTION_BILL 系列由调用方按语义处理）。
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("MIGRATION_CANDIDATE_QUERY_FAILED", cause);
        }
        return merged;
    }

    private List<MigrationActionTraceSourceRecord> mergeExecution(
            List<MigrationActionTraceSourceRecord> bases,
            List<MigrationActionTraceSourceRecord> executions) {
        return bases.stream().flatMap(base -> executions.stream().map(execution -> {
            MigrationActionTraceSourceRecord result = copy(base);
            result.setExecutionBillType(execution.getExecutionBillType());
            result.setExecutionBillId(execution.getExecutionBillId());
            result.setExecutionBillCode(execution.getExecutionBillCode());
            result.setExecutionBillCreatorId(execution.getExecutionBillCreatorId());
            result.setExecutionLineId(execution.getExecutionLineId());
            return result;
        })).toList();
    }

    private MigrationActionTraceSourceRecord copy(MigrationActionTraceSourceRecord source) {
        MigrationActionTraceSourceRecord target = new MigrationActionTraceSourceRecord();
        target.setSourceId(source.getSourceId());
        target.setSceneCode(source.getSceneCode());
        target.setOriginBillType(source.getOriginBillType());
        target.setOriginBillId(source.getOriginBillId());
        target.setOriginBillCode(source.getOriginBillCode());
        target.setOriginBillCreatorId(source.getOriginBillCreatorId());
        target.setOriginLineId(source.getOriginLineId());
        target.setBusinessBillType(source.getBusinessBillType());
        target.setBusinessBillId(source.getBusinessBillId());
        target.setBusinessBillCode(source.getBusinessBillCode());
        target.setBusinessBillCreatorId(source.getBusinessBillCreatorId());
        target.setBusinessLineId(source.getBusinessLineId());
        target.setSupplyPlanBillId(source.getSupplyPlanBillId());
        target.setSupplyPlanBillCode(source.getSupplyPlanBillCode());
        target.setSupplyPlanBillCreatorId(source.getSupplyPlanBillCreatorId());
        target.setSupplyPlanLineId(source.getSupplyPlanLineId());
        target.setRelatedOrderBillType(source.getRelatedOrderBillType());
        target.setRelatedOrderBillId(source.getRelatedOrderBillId());
        target.setRelatedOrderBillCode(source.getRelatedOrderBillCode());
        target.setRelatedOrderBillCreatorId(source.getRelatedOrderBillCreatorId());
        target.setRelatedOrderLineId(source.getRelatedOrderLineId());
        return target;
    }
}
