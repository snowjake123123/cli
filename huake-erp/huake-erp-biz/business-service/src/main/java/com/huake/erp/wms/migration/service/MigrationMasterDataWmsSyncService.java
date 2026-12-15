package com.huake.erp.wms.migration.service;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.SkuBatchSyncItemDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncReqDto;
import com.huake.erp.wms.api.dto.SkuBatchSyncRespDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsSkuService;
import com.huake.erp.wms.migration.model.MigrationMasterDataRepairCandidate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 历史迁移 SKU 主数据全局同步服务。
 *
 * @author kimi0614
 * @since 2026-08-27
 */
@Slf4j
@Service
public class MigrationMasterDataWmsSyncService {

    /**
     * 迁移专用 SKU 同步块大小。WMS 会按 skuPdId 构造 IN 查询并经过 SQL 解析器，
     * 500 条在多租户历史数据场景下仍可能触发解析失败，因此收敛为 100 条。
     */
    private static final int SYNC_BATCH_SIZE = 100;
    private static final String GATEWAY_TOKEN_HEADER = "X-Token";
    /**
     * SKU 分组同步的并发 worker 数；每组独立租户上下文和稳定操作号，天然无共享状态。
     */
    private static final int SYNC_CONCURRENCY = 4;
    @Resource
    private RemoteWmsSkuService remoteWmsSkuService;
    @Resource
    private MigrationDigestService migrationDigestService;

    /**
     * 在本地修复事务提交后，按租户和组织同步 SKU。
     *
     * <p>分组间使用有界并发发送：每组独立切换系统租户上下文、独立操作号摘要，WMS 端按请求租户落库；
     * 任一分组失败后不再领取新分组，首个失败根因由主线程统一抛出，与原串行语义一致。</p>
     *
     * @param prepareOperationId prepare 稳定操作号
     * @param operatorId         迁移操作人
     * @param effectiveAt        固定的迁移来源生效时间
     * @param candidates         主数据修复后的全量候选
     * @throws ServiceException 候选身份无效或 WMS 同步失败时抛出
     */
    public void sync(String prepareOperationId, Long operatorId, LocalDateTime effectiveAt,
                     List<MigrationMasterDataRepairCandidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return;
        }
        if (candidates.stream().anyMatch(candidate -> !JHLongUtil.isNotNullOrZero(candidate.getTenantId())
                || !JHLongUtil.isNotNullOrZero(candidate.getOrgId()))) {
            throw new ServiceException(new ErrorCodeModel(400, "迁移 SKU 候选缺少租户或组织身份"));
        }
        Map<String, List<MigrationMasterDataRepairCandidate>> groups = candidates.stream()
                .collect(Collectors.groupingBy(candidate -> candidate.getTenantId() + ":" + candidate.getOrgId(),
                        LinkedHashMap::new, Collectors.toList()));
        log.info("开始同步迁移 SKU 主数据到 WMS，prepareOperationId={}，candidateCount={}，groupCount={}",
                prepareOperationId, candidates.size(), groups.size());
        // 并发 worker 无 HTTP 请求上下文，凭证必须在调用线程解析并显式下发。
        String accessToken = resolveAccessToken(HuakeSecurityContextHolder.getContext());
        if (StrUtil.isBlank(accessToken)) {
            throw new ServiceException(new ErrorCodeModel(401, "迁移 SKU 同步缺少有效认证凭证，禁止调用 WMS"));
        }
        List<List<MigrationMasterDataRepairCandidate>> groupList = new ArrayList<>(groups.values());
        AtomicReference<RuntimeException> firstFailure = new AtomicReference<>();
        AtomicInteger cursor = new AtomicInteger(0);
        int workerCount = Math.min(SYNC_CONCURRENCY, groupList.size());
        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int index = 0; index < workerCount; index++) {
                futures.add(executor.submit(() -> {
                    try {
                        while (firstFailure.get() == null) {
                            int next = cursor.getAndIncrement();
                            if (next >= groupList.size()) {
                                return;
                            }
                            try {
                                syncGroup(prepareOperationId, operatorId, effectiveAt,
                                        groupList.get(next), accessToken);
                            } catch (RuntimeException exception) {
                                // 记录首个失败根因；当前 worker 结束，其余 worker 完成手头分组后停止领取新分组。
                                firstFailure.compareAndSet(null, exception);
                                return;
                            }
                        }
                    } finally {
                        // 清理线程级登录上下文，避免线程复用泄漏迁移系统用户。
                        SecurityContextHolder.clearContext();
                        HuakeSecurityContextHolder.clearContext();
                    }
                }));
            }
            for (Future<?> future : futures) {
                future.get();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ServiceException(new ErrorCodeModel(500, "迁移 SKU 并发同步被中断"));
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new ServiceException(new ErrorCodeModel(500, "迁移 SKU 并发同步失败"));
        } finally {
            executor.shutdownNow();
        }
        RuntimeException failure = firstFailure.get();
        if (failure != null) {
            throw failure;
        }
        log.info("迁移 SKU 主数据同步 WMS 完成，prepareOperationId={}，candidateCount={}，groupCount={}",
                prepareOperationId, candidates.size(), groups.size());
    }

    private void syncGroup(String prepareOperationId, Long operatorId,
                           LocalDateTime effectiveAt,
                           List<MigrationMasterDataRepairCandidate> candidates,
                           String accessToken) {
        MigrationMasterDataRepairCandidate first = candidates.get(0);
        Long tenantId = first.getTenantId();
        Long orgId = first.getOrgId();
        try {
            SecurityUserInfo systemUser = SecurityUserInfo.build(tenantId, orgId, operatorId);
            systemUser.setAuthorities(Set.of());
            systemUser.setRoleList(List.of());
            // 系统用户只负责切换目标租户和组织，远程认证复用调用线程下发的有效凭证。
            systemUser.setAccessToken(accessToken);
            log.info("开始同步迁移 SKU 分组，tenantId={}，orgId={}，candidateCount={}，accessTokenPresent=true",
                    tenantId, orgId, candidates.size());
            SecurityUtil.setUser(systemUser);
            List<MigrationMasterDataRepairCandidate> orderedCandidates = candidates.stream()
                    .sorted(Comparator.comparing(MigrationMasterDataRepairCandidate::getSkuPdId))
                    .toList();
            for (int from = 0; from < orderedCandidates.size(); from += SYNC_BATCH_SIZE) {
                int to = Math.min(from + SYNC_BATCH_SIZE, orderedCandidates.size());
                syncChunk(prepareOperationId, effectiveAt, tenantId, orgId,
                        orderedCandidates.subList(from, to), from / SYNC_BATCH_SIZE + 1);
            }
        } catch (RuntimeException exception) {
            log.error("迁移 SKU 分组同步 WMS 失败，tenantId={}，orgId={}，candidateCount={}",
                    tenantId, orgId, candidates.size(), exception);
            throw exception;
        }
    }

    private void syncChunk(String prepareOperationId, LocalDateTime effectiveAt,
                           Long tenantId, Long orgId,
                           List<MigrationMasterDataRepairCandidate> candidates, int chunkNo) {
        List<SkuBatchSyncItemDto> items = candidates.stream().map(this::toSyncItem).toList();
        Map<String, Object> identity = new LinkedHashMap<>();
        identity.put("prepareOperationId", prepareOperationId);
        identity.put("tenantId", tenantId);
        identity.put("orgId", orgId);
        identity.put("chunkNo", chunkNo);
        identity.put("effectiveAt", effectiveAt);
        identity.put("items", items);
        String operationId = migrationDigestService.stableOperationId("MIG-SKU", identity);
        WarehouseOperationReqDto<SkuBatchSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setTenantId(tenantId);
        request.setEffectiveAt(effectiveAt);
        SkuBatchSyncReqDto data = new SkuBatchSyncReqDto();
        data.setSkuItems(items);
        request.setData(data);
        log.info("开始调用 WMS 临时 SKU 同步，tenantId={}，orgId={}，chunkNo={}，count={}，operationId={}",
                tenantId, orgId, chunkNo, items.size(), operationId);

        BaseResult<SkuBatchSyncRespDto> result = remoteWmsSkuService.temporaryInventoryBatchSync(request);
        assertSuccess(result, operationId, items.size());
        log.info("迁移 SKU 主数据同步 WMS 完成，tenantId={}, orgId={}, count={}, operationId={}",
                tenantId, orgId, items.size(), operationId);
    }

    /**
     * 获取远程调用使用的有效访问令牌。
     *
     * <p>迁移分组会替换当前业务用户的租户和组织，但不能因此丢失原始 HTTP 请求凭证。
     * 优先读取请求头，避免请求用户对象因切换用户或 Feign 入站转换而没有 accessToken。</p>
     *
     * @param previousUser 切换前的用户上下文
     * @return 不带 Bearer 前缀的访问令牌；无法取得时返回 null
     */
    private String resolveAccessToken(SecurityUserInfo previousUser) {
        String authorization = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            authorization = request.getHeader(SecurityCons.AUTHORIZATION);
            if (StrUtil.isBlank(authorization)) {
                authorization = request.getHeader(GATEWAY_TOKEN_HEADER);
            }
        }
        if (StrUtil.isNotBlank(authorization)) {
            String token = authorization.trim();
            if (token.regionMatches(true, 0, SecurityCons.TOKEN_PREFIX, 0,
                    SecurityCons.TOKEN_PREFIX.length())) {
                return token.substring(SecurityCons.TOKEN_PREFIX.length()).trim();
            }
            return token;
        }
        return previousUser == null ? null : previousUser.getAccessToken();
    }

    private SkuBatchSyncItemDto toSyncItem(MigrationMasterDataRepairCandidate candidate) {
        SkuBatchSyncItemDto item = new SkuBatchSyncItemDto();
        item.setLineKey(String.valueOf(candidate.getSkuPdId()));
        item.setSkuPdId(candidate.getSkuPdId());
        item.setPdId(candidate.getPdId());
        item.setSkuCode(candidate.getSkuCode());
        item.setProductCode(candidate.getPdCode());
        item.setProductName(candidate.getProductName());
        item.setProductModel(candidate.getProductModel());
        item.setProductSpecification(candidate.getSpecification());
        item.setSkuName(candidate.getSkuName());
        item.setSpecification(candidate.getSpecification());
        item.setReplenishSpecs(candidate.getReplenishSpecs());
        item.setMeterUnitId(candidate.getMeterUnitId());
        // 历史产品未维护计量单位时保留空值语义；WMS 表的非 NULL 约束由 WMS 侧统一落为空字符串。
        item.setMeterUnitNameCn(Objects.requireNonNullElse(candidate.getMeterUnitNameCn(), ""));
        item.setMeterUnitNameEn(candidate.getMeterUnitNameEn());
        item.setMeterUnitSymbol(candidate.getMeterUnitSymbol());
        item.setDefaultWarehouseId(candidate.getDefaultWarehouseId());
        item.setInboundInspectionType(Objects.requireNonNullElse(candidate.getInboundInspectionType(), 2));
        item.setInboundInspectionRatio(Objects.requireNonNullElse(candidate.getInboundInspectionRatio(),
                java.math.BigDecimal.valueOf(100)));
        item.setOutboundInspectionType(Objects.requireNonNullElse(candidate.getOutboundInspectionType(), 2));
        item.setOutboundInspectionRatio(Objects.requireNonNullElse(candidate.getOutboundInspectionRatio(),
                java.math.BigDecimal.valueOf(100)));
        item.setOutboundInspectionDays(candidate.getOutboundInspectionDays());
        item.setExpiryEnabled(Objects.requireNonNullElse(candidate.getExpiryEnabled(), 0));
        item.setShelfLifeDays(candidate.getShelfLifeDays());
        item.setStatus(Objects.requireNonNullElse(candidate.getSkuStatus(), 0));
        return item;
    }

    private void assertSuccess(BaseResult<SkuBatchSyncRespDto> result,
                               String operationId,
                               int expectedCount) {
        if (result == null) {
            throw new ServiceException(new ErrorCodeModel(500, "同步 WMS SKU 失败，WMS 返回为空"));
        }
        if (!result.isSuccess() || result.getData() == null) {
            String remoteMessage = StrUtil.blankToDefault(result.getMsg(), "WMS 未返回具体错误信息");
            throw new ServiceException(new ErrorCodeModel(result.getCode(),
                    "同步 WMS SKU 失败：" + remoteMessage + "，operationId=" + operationId));
        }
        SkuBatchSyncRespDto data = result.getData();
        if (!Objects.equals(data.getOperationId(), operationId)
                || !Objects.equals(data.getStatus(), 2)
                || data.getAppliedCount() == null
                || data.getIgnoredCount() == null
                || data.getAppliedCount() != expectedCount
                || data.getIgnoredCount() != 0) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(),
                    "同步 WMS SKU 未完成，operationId=" + operationId + "，actualOperationId="
                            + data.getOperationId() + "，status=" + data.getStatus() + "，expectedCount="
                            + expectedCount + "，appliedCount=" + data.getAppliedCount() + "，ignoredCount="
                            + data.getIgnoredCount()));
        }
    }

}
