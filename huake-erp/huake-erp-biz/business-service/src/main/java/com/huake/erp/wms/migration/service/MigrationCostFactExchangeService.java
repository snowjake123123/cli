package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactFragmentRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactScopeQueryReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationCostFactScopeRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationCostFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationCostFragment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ERP 历史成本事实交换服务。
 *
 * <p>服务按固定分片号读取 WMS 已冻结事实，并在每次远程调用完成后单独固化原始响应。响应未知时，
 * 后续只能按同一批次和分片号继续查询，不能重新读取旧 ERP 业务表推导另一套事实。</p>
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationCostFactExchangeService {

    private static final int FRAGMENT_TYPE_FACT = 0;
    private static final int MAX_FRAGMENT_COUNT = 1_000_000;

    /**
     * scope 级并行拉取线程数：只读 WMS 冻结分片 + 写 ERP 本地固化行，
     * 无热点行竞争；4 线程在秒级/片的 Feign 往返下已接近连接池与对端承受上限。
     */
    private static final int FETCH_PARALLELISM = 4;

    /**
     * 并行拉取线程命名序号。
     */
    private static final AtomicInteger THREAD_INDEX = new AtomicInteger();

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    @Resource
    private WmsMigrationCostFragmentMapper fragmentMapper;

    @Resource
    private MigrationCostFactPersistenceService persistenceService;

    @Resource
    private MigrationWmsGateway wmsGateway;

    @Resource
    private MigrationDigestService digestService;

    /**
     * 拉取并固化一个迁移批次的全部 WMS 成本事实分片。
     *
     * <p>scope 级并行拉取：不同 scope 的分片号相互独立且落库行互不相交，天然可并行；
     * 单 scope 内保持分片号顺序串行。并行线程安装与调用方相同的系统上下文——
     * Feign 内部服务凭证降级依赖已登录上下文，子线程不安装会被认证拦截器拒绝。
     * fetchOne 对已固化分片幂等跳过，中断重跑只补拉剩余分片。</p>
     *
     * @param batchId ERP 迁移批次 ID
     * @return 固化的成本事实分片
     */
    public List<WmsMigrationCostFragment> fetchAll(Long batchId) {
        if (!JHLongUtil.isNotNullOrZero(batchId)) {
            throw new ServiceException(com.huake.erp.model.base.msg.CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null || !JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())
                || batch.getSourceManifestDigest() == null) {
            throw new ServiceException(com.huake.erp.model.base.msg.CommonErrorCode.OPERATION_ERROR);
        }
        // 成本事实按业务租户/组织 scope 冻结存储（TX-024），批次管控身份（0/0）无法定位业务分片，
        // 必须先取 scope 清单再逐 scope 拉取分片直至末分片。
        MigrationCostFactScopeQueryReqDto scopeRequest = new MigrationCostFactScopeQueryReqDto();
        scopeRequest.setMigrationBatchId(batch.getWmsMigrationBatchId());
        scopeRequest.setOrgId(batch.getOrgId());
        scopeRequest.setSourceManifestDigest(batch.getSourceManifestDigest());
        List<MigrationCostFactScopeRespDto> scopes = wmsGateway.queryCostFactScopes(scopeRequest);
        if (scopes.isEmpty()) {
            throw new IllegalStateException("WMS成本事实scope清单为空: " + batchId);
        }
        SecurityUserInfo caller = HuakeSecurityContextHolder.getContext();
        long parallelStart = System.currentTimeMillis();
        ExecutorService fetchPool = Executors.newFixedThreadPool(
                Math.min(FETCH_PARALLELISM, Math.max(1, scopes.size())),
                runnable -> {
                    Thread thread = new Thread(runnable, "cost-fact-fetch-" + THREAD_INDEX.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
        List<Future<List<WmsMigrationCostFragment>>> futures = new ArrayList<>();
        try {
            for (MigrationCostFactScopeRespDto scope : scopes) {
                futures.add(CompletableFuture.supplyAsync(
                        () -> fetchScope(batch, scope, caller), fetchPool));
            }
            List<WmsMigrationCostFragment> fragments = new ArrayList<>();
            for (Future<List<WmsMigrationCostFragment>> future : futures) {
                try {
                    fragments.addAll(future.get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("WMS成本事实并行拉取被中断: " + batchId, exception);
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                    throw cause instanceof RuntimeException runtimeException
                            ? runtimeException : new IllegalStateException(cause);
                }
                if (fragments.size() > MAX_FRAGMENT_COUNT) {
                    throw new IllegalStateException("WMS成本事实分片超过保护上限: " + batchId);
                }
            }
            String digest = aggregateDigest(fragments);
            persistenceService.updateFactSummary(batch, fragments.size(), digest);
            log.info("ERP成本事实分片固化完成，batchId={}，scopeCount={}，fragmentCount={}，recordCount={}，"
                            + "parallelism={}，elapsedMs={}",
                    batchId, scopes.size(), fragments.size(), fragments.stream()
                            .mapToInt(value -> value.getRecordCount() == null ? 0 : value.getRecordCount()).sum(),
                    Math.min(FETCH_PARALLELISM, scopes.size()),
                    System.currentTimeMillis() - parallelStart);
            return fragments;
        } finally {
            fetchPool.shutdownNow();
        }
    }

    /**
     * 在并行线程内拉取单个 scope 的全部分片（保持分片号顺序）。
     *
     * @param batch  迁移批次
     * @param scope  scope 清单项
     * @param caller 调用方系统上下文（Feign 内部凭证降级依赖）
     * @return 该 scope 已固化分片（按分片号升序）
     */
    private List<WmsMigrationCostFragment> fetchScope(WmsMigrationBatch batch,
                                                      MigrationCostFactScopeRespDto scope,
                                                      SecurityUserInfo caller) {
        if (caller != null) {
            SecurityUtil.setUser(caller);
        }
        try {
            List<WmsMigrationCostFragment> fragments = new ArrayList<>();
            for (long fragmentNo = 1; fragmentNo <= scope.getFinalFragmentNo(); fragmentNo++) {
                fragments.add(fetchOne(batch, scope, fragmentNo));
            }
            return fragments;
        } finally {
            SecurityUtil.clearUser();
        }
    }

    /**
     * 读取本地已固化成本事实记录，供后续 FIFO/MWAM 回放使用。
     *
     * @param batchId ERP 迁移批次 ID
     * @return 成本事实记录
     */
    public List<MigrationCostFactDto> loadFacts(Long batchId) {
        WmsMigrationBatch batch = batchMapper.selectMigrationBatchById(batchId);
        if (batch == null) {
            throw new ServiceException(com.huake.erp.model.base.msg.CommonErrorCode.OPERATION_ERROR);
        }
        List<WmsMigrationCostFragment> fragments = fragmentMapper.selectByBatchType(batchId, FRAGMENT_TYPE_FACT);
        if (fragments.isEmpty()) {
            return List.of();
        }
        return fragments.stream().sorted(Comparator.comparing(WmsMigrationCostFragment::getScopeTenantId)
                        .thenComparing(WmsMigrationCostFragment::getScopeOrgId)
                        .thenComparing(WmsMigrationCostFragment::getFragmentNo)
                        .thenComparing(WmsMigrationCostFragment::getId))
                .flatMap(fragment -> parseRecords(fragment).stream()).toList();
    }

    private WmsMigrationCostFragment fetchOne(WmsMigrationBatch batch, MigrationCostFactScopeRespDto scope,
                                              long fragmentNo) {
        WmsMigrationCostFragment existing = fragmentMapper.selectByBatchTypeNoAndScope(
                batch.getId(), FRAGMENT_TYPE_FACT, scope.getScopeTenantId(), scope.getScopeOrgId(), fragmentNo);
        if (existing != null) {
            return existing;
        }
        MigrationCostFactFragmentQueryReqDto request = new MigrationCostFactFragmentQueryReqDto();
        request.setMigrationBatchId(batch.getWmsMigrationBatchId());
        request.setSourceManifestDigest(batch.getSourceManifestDigest());
        // 分片归属 scope 业务租户/组织，拉取时必须携带（TX-024）。
        request.setScopeTenantId(scope.getScopeTenantId());
        request.setScopeOrgId(scope.getScopeOrgId());
        // 成本交换与执行受理同用批次全局管控身份（0/0），缺失会被 WMS @NotNull 校验拒绝。
        request.setOrgId(batch.getOrgId());
        request.setFragmentNo(fragmentNo);
        MigrationCostFactFragmentRespDto response = wmsGateway.queryCostFactFragment(request);
        validateResponse(batch, fragmentNo, response);
        WmsMigrationCostFragment fragment = new WmsMigrationCostFragment();
        fragment.setMigrationBatchId(batch.getId());
        fragment.setFragmentType(FRAGMENT_TYPE_FACT);
        fragment.setFragmentNo(fragmentNo);
        fragment.setScopeTenantId(scope.getScopeTenantId());
        fragment.setScopeOrgId(scope.getScopeOrgId());
        fragment.setFinalFragmentFlag(Boolean.TRUE.equals(response.getFinalFragmentFlag()) ? 1 : 0);
        fragment.setRecordCount(response.getRecordCount());
        // 操作号携带 scope 维度：各 scope 分片号独立编号，纯分片号会跨 scope 冲突（TX-024）。
        // 使用稳定摘要操作号，避免拼接原始 ID 超出操作号列宽。
        fragment.setOperationId(digestService.stableOperationId("MIGCFACT", java.util.Map.of(
                "batchId", batch.getId(), "scopeTenantId", scope.getScopeTenantId(),
                "scopeOrgId", scope.getScopeOrgId(), "fragmentNo", fragmentNo)));
        fragment.setRequestDigest(digestService.digest(request));
        fragment.setRequestPayload(digestService.canonicalize(request));
        fragment.setPayloadDigest(response.getPayloadDigest().toLowerCase());
        fragment.setPayload(response.getPayload());
        fragment.setFragmentStatus(2);
        fragment.setRemoteFragmentId(0L);
        fragment.setRetryCount(0);
        fragment.setAcceptedAt(java.time.LocalDateTime.now());
        fragment.setVersion(0L);
        fragment.setDeleteFlag(0);
        fragment.setCreateTime(java.time.LocalDateTime.now());
        fragment.setCreateBy(batch.getOperatorId());
        fragment.setUpdateBy(batch.getOperatorId());
        fragment.setUpdateTime(fragment.getCreateTime());
        // 迁移控制数据固定归属全局租户，显式携带批次归属，避免动态插入省略列后被拦截器补写当前登录租户。
        fragment.setOrgId(batch.getOrgId());
        fragment.setTenantId(batch.getTenantId());
        return persistenceService.saveFactFragment(fragment);
    }

    private void validateResponse(WmsMigrationBatch batch, long fragmentNo,
                                  MigrationCostFactFragmentRespDto response) {
        if (response == null || !batch.getWmsMigrationBatchId().equals(response.getMigrationBatchId())
                || !Long.valueOf(fragmentNo).equals(response.getFragmentNo())
                || response.getRecordCount() == null || response.getRecordCount() < 0
                || response.getPayload() == null || response.getPayloadDigest() == null
                || !response.getPayloadDigest().equalsIgnoreCase(digestService.digestPayload(response.getPayload()))) {
            throw new IllegalStateException("WMS成本事实分片响应不完整: " + fragmentNo);
        }
        parseRecords(response.getPayload(), response.getRecordCount());
    }

    private List<MigrationCostFactDto> parseRecords(WmsMigrationCostFragment fragment) {
        return parseRecords(fragment.getPayload(), fragment.getRecordCount());
    }

    private List<MigrationCostFactDto> parseRecords(String payload, Integer recordCount) {
        JSONObject root = JSON.parseObject(payload);
        JSONArray records = root == null ? null : root.getJSONArray("records");
        if (records == null || records.size() != recordCount) {
            throw new IllegalStateException("WMS成本事实分片记录数不一致");
        }
        List<MigrationCostFactDto> result = new ArrayList<>();
        for (int index = 0; index < records.size(); index++) {
            MigrationCostFactDto value = records.getJSONObject(index).to(MigrationCostFactDto.class);
            if (value.getMigrationSourceTable() == null || value.getMigrationSourcePrimaryKey() == null
                    || value.getCostFactKey() == null || value.getEffectiveAt() == null
                    || value.getQuantity() == null || value.getQuantity().signum() <= 0
                    || value.getWarehouseType() == null) {
                throw new IllegalStateException("WMS成本事实缺少来源或数量证据");
            }
            result.add(value);
        }
        return result;
    }

    private String aggregateDigest(List<WmsMigrationCostFragment> fragments) {
        // 分片号按 scope 独立编号，摘要输入必须携带 scope 维度并稳定排序（TX-024）。
        List<Map<String, Object>> values = fragments.stream()
                .sorted(Comparator.comparing(WmsMigrationCostFragment::getScopeTenantId)
                        .thenComparing(WmsMigrationCostFragment::getScopeOrgId)
                        .thenComparing(WmsMigrationCostFragment::getFragmentNo))
                .map(value -> Map.<String, Object>of("scopeTenantId", value.getScopeTenantId(),
                        "scopeOrgId", value.getScopeOrgId(), "fragmentNo", value.getFragmentNo(),
                        "payloadDigest", value.getPayloadDigest(), "recordCount", value.getRecordCount()))
                .toList();
        return digestService.digest(values);
    }
}
