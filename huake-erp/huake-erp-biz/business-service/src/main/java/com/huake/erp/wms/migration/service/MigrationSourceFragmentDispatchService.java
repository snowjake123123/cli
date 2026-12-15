package com.huake.erp.wms.migration.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.migration.MigrationSourceFragmentAcceptRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationSourceSealRespDto;
import com.huake.erp.wms.api.dto.migration.MigrationStageManifestDto;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.dao.WmsMigrationSourceFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * ERP 来源分片发送和封存服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Slf4j
@Service
public class MigrationSourceFragmentDispatchService {

    /**
     * 发送租约时长，覆盖常规 HTTP 超时并允许异常进程被后续请求回收。
     */
    private static final long SEND_LEASE_MINUTES = 15L;

    /**
     * 远程调用失败后的最短重试间隔，避免连续触发时立即重复发送大报文。
     */
    private static final long SEND_RETRY_DELAY_SECONDS = 30L;

    /**
     * 单轮派发的最大并发发送线程数；WMS 唯一键幂等 + 租约 CAS 已保证并发安全。
     */
    private static final int SEND_CONCURRENCY = 8;

    @Resource
    private WmsMigrationBatchMapper migrationBatchMapper;

    @Resource
    private WmsMigrationSourceFragmentMapper migrationSourceFragmentMapper;

    @Resource
    private MigrationWmsGateway migrationWmsGateway;

    @Resource
    private MigrationDigestService migrationDigestService;

    /**
     * 发送批次中所有待发送来源分片。每个请求均使用数据库已保存的不可变 payload。
     *
     * @param batchId ERP 批次 ID
     * @return 已接收分片数量
     */
    public int dispatch(Long batchId) {
        WmsMigrationBatch batch = requireBatch(batchId);
        if (!JHLongUtil.isNotNullOrZero(batch.getWmsMigrationBatchId())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        LocalDateTime now = LocalDateTime.now();
        int recoveredCount = migrationSourceFragmentMapper.recoverExpiredSending(batchId, now);
        if (recoveredCount > 0) {
            log.warn("回收过期来源分片发送租约，batchId={}，count={}", batchId, recoveredCount);
        }
        // 只保留本页固化请求，避免累计分片的全部报文同时驻留堆内存；租约和逐片原号发送不变。
        SecurityUserInfo dispatchUser = resolveDispatchUser(batch);
        long lastId = 0L;
        int acceptedCount = 0;
        while (true) {
            List<WmsMigrationSourceFragment> fragments = migrationSourceFragmentMapper.selectList(
                    Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                            .eq(WmsMigrationSourceFragment::getMigrationBatchId, batchId)
                            .eq(WmsMigrationSourceFragment::getDeleteFlag, 0)
                            .gt(WmsMigrationSourceFragment::getId, lastId)
                            .in(WmsMigrationSourceFragment::getSendStatus, 0, 4)
                            .and(wrapper -> wrapper.isNull(WmsMigrationSourceFragment::getNextRetryAt)
                                    .or().le(WmsMigrationSourceFragment::getNextRetryAt, now))
                            .select(WmsMigrationSourceFragment::getId, WmsMigrationSourceFragment::getOperationId,
                                    WmsMigrationSourceFragment::getStageCode, WmsMigrationSourceFragment::getFragmentNo,
                                    WmsMigrationSourceFragment::getRequestPayload)
                            .orderByAsc(WmsMigrationSourceFragment::getId)
                            .last("LIMIT 32"));
            if (fragments.isEmpty()) {
                return acceptedCount;
            }
            acceptedCount += dispatchPage(batch, fragments, dispatchUser);
            lastId = fragments.get(fragments.size() - 1).getId();
        }
    }

    /**
     * 在一页固化请求内复用原并发发送、租约回写和失败阻断语义。
     *
     * @param batch        批次
     * @param fragments    当前数据库游标页
     * @param dispatchUser 本次发送凭证
     * @return 本页已接收分片数
     */
    private int dispatchPage(WmsMigrationBatch batch, List<WmsMigrationSourceFragment> fragments,
                             SecurityUserInfo dispatchUser) {
        Long batchId = batch.getId();
        String owner = UUID.randomUUID().toString();
        AtomicInteger cursor = new AtomicInteger(0);
        AtomicInteger acceptedCount = new AtomicInteger(0);
        List<WmsMigrationSourceFragment> changed = Collections.synchronizedList(new ArrayList<>());
        AtomicReference<RuntimeException> firstFailure = new AtomicReference<>();
        int workerCount = Math.min(SEND_CONCURRENCY, fragments.size());
        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int index = 0; index < workerCount; index++) {
                futures.add(executor.submit(() -> {
                    // 发送链路（认证头解析与用户读取）只依赖 HuakeSecurityContextHolder，
                    // 直接设置该 holder，避免 Spring Security 上下文在池化线程上的空指针。
                    HuakeSecurityContextHolder.setContext(dispatchUser);
                    try {
                        sendClaimedFragments(batchId, owner, batch, fragments, cursor,
                                acceptedCount, changed, firstFailure);
                    } finally {
                        // 清理线程级登录上下文，避免线程复用把凭证泄漏到后续任务。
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
            markDispatchFailed(batch, fragments.size());
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        } catch (java.util.concurrent.ExecutionException exception) {
            Throwable cause = exception.getCause();
            markDispatchFailed(batch, fragments.size());
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        } finally {
            executor.shutdownNow();
        }
        RuntimeException failure = firstFailure.get();
        if (failure != null) {
            // 分片失败必须保留原始异常并立即阻断，不能继续封存后再用通用异常覆盖根因。
            markDispatchFailed(batch, fragments.size());
            throw failure;
        }
        if (!changed.isEmpty()) {
            batch.setSourceStatus(2);
            batch.setUpdateTime(LocalDateTime.now());
            migrationBatchMapper.updateById(batch);
        }
        return acceptedCount.get();
    }

    /**
     * 工作线程循环：按租约逐片领取并发送，直到分片发完或本轮出现失败。
     *
     * <p>每个分片先以数据库 CAS 领取租约再远程发送，发送成功或失败都按租约回写；
     * 任一分片失败后停止领取新分片，失败根因记录到 {@code firstFailure} 由调度线程统一抛出。</p>
     */
    private void sendClaimedFragments(Long batchId, String owner, WmsMigrationBatch batch,
                                      List<WmsMigrationSourceFragment> fragments, AtomicInteger cursor,
                                      AtomicInteger acceptedCount,
                                      List<WmsMigrationSourceFragment> changed,
                                      AtomicReference<RuntimeException> firstFailure) {
        while (firstFailure.get() == null) {
            int index = cursor.getAndIncrement();
            if (index >= fragments.size()) {
                return;
            }
            WmsMigrationSourceFragment fragment = fragments.get(index);
            LocalDateTime claimTime = LocalDateTime.now();
            LocalDateTime leaseUntil = claimTime.plusMinutes(SEND_LEASE_MINUTES);
            if (migrationSourceFragmentMapper.claimForSending(fragment.getId(), owner, leaseUntil, claimTime) != 1) {
                log.info("来源分片已被其他发送实例领取，跳过本次发送，batchId={}，fragmentId={}",
                        batchId, fragment.getId());
                continue;
            }
            fragment.setSendStatus(1);
            fragment.setSendOwner(owner);
            fragment.setSendLeaseUntil(leaseUntil);
            try {
                MigrationSourceFragmentAcceptRespDto response =
                        migrationWmsGateway.acceptSourceFragment(fragment, batch);
                if (migrationSourceFragmentMapper.markAccepted(fragment.getId(), owner, response.getFragmentId(),
                        response.getAcceptedAt(), LocalDateTime.now()) != 1) {
                    throw new IllegalStateException("来源分片租约已失效，无法确认 WMS 接收结果");
                }
                fragment.setSendStatus(2);
                fragment.setWmsFragmentId(response.getFragmentId());
                fragment.setAcceptedAt(response.getAcceptedAt());
                fragment.setSendOwner(null);
                fragment.setSendLeaseUntil(null);
                fragment.setNextRetryAt(null);
                fragment.setLastErrorCode(null);
                fragment.setLastErrorMessage(null);
                acceptedCount.incrementAndGet();
            } catch (RuntimeException exception) {
                fragment.setSendStatus(4);
                fragment.setLastErrorCode("WMS_SOURCE_FRAGMENT_ACCEPT_FAILED");
                fragment.setLastErrorMessage(trimMessage(exception));
                fragment.setSendOwner(null);
                fragment.setSendLeaseUntil(null);
                fragment.setNextRetryAt(LocalDateTime.now().plusSeconds(SEND_RETRY_DELAY_SECONDS));
                log.error("WMS来源分片接收失败，batchId={}，stageCode={}，fragmentNo={}", batchId,
                        fragment.getStageCode(), fragment.getFragmentNo(), exception);
                changed.add(fragment);
                migrationSourceFragmentMapper.markFailed(fragment.getId(), owner, fragment.getNextRetryAt(),
                        fragment.getLastErrorMessage(), LocalDateTime.now());
                firstFailure.compareAndSet(null, exception);
                return;
            }
            changed.add(fragment);
        }
    }

    /**
     * 解析本次发送使用的认证凭证；worker 线程无 HTTP 上下文，必须显式携带用户。
     *
     * <p>优先使用当前请求头中的令牌，其次复用线程上下文用户；均不存在时直接失败。</p>
     *
     * @param batch ERP 迁移批次
     * @return 携带访问令牌的发送用户
     */
    private SecurityUserInfo resolveDispatchUser(WmsMigrationBatch batch) {
        String accessToken = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String authorization = request.getHeader(SecurityCons.AUTHORIZATION);
            if (StrUtil.isBlank(authorization)) {
                authorization = request.getHeader("X-Token");
            }
            if (StrUtil.isNotBlank(authorization)) {
                accessToken = authorization.trim();
                if (accessToken.regionMatches(true, 0, SecurityCons.TOKEN_PREFIX, 0,
                        SecurityCons.TOKEN_PREFIX.length())) {
                    accessToken = accessToken.substring(SecurityCons.TOKEN_PREFIX.length()).trim();
                }
            }
        }
        SecurityUserInfo user = HuakeSecurityContextHolder.getContext();
        if (StrUtil.isBlank(accessToken) && user != null) {
            accessToken = user.getAccessToken();
        }
        if (StrUtil.isBlank(accessToken)) {
            throw new ServiceException(new ErrorCodeModel(401, "来源分片发送缺少有效认证凭证，禁止调用 WMS"));
        }
        if (user != null) {
            user.setAccessToken(accessToken);
            return user;
        }
        SecurityUserInfo dispatchUser = SecurityUserInfo.build(batch.getTenantId(), batch.getOrgId(),
                batch.getOperatorId());
        dispatchUser.setAuthorities(Set.of());
        dispatchUser.setRoleList(List.of());
        dispatchUser.setAccessToken(accessToken);
        return dispatchUser;
    }

    private void markDispatchFailed(WmsMigrationBatch batch, int fragmentCount) {
        batch.setSourceStatus(5);
        // 分页发送保留全批清单计数，仅兼容尚未固化计数的旧记录。
        if (batch.getSourceFragmentCount() == null) {
            batch.setSourceFragmentCount((long) fragmentCount);
        }
        batch.setUpdateTime(LocalDateTime.now());
        migrationBatchMapper.updateById(batch);
    }

    /**
     * 根据批次中已经固化的阶段清单和表水位请求 WMS 封存来源。
     *
     * @param batchId ERP 批次 ID
     * @return WMS 封存结果
     */
    public MigrationSourceSealRespDto seal(Long batchId) {
        WmsMigrationBatch batch = requireBatch(batchId);
        List<WmsMigrationSourceFragment> fragments = migrationSourceFragmentMapper.selectList(
                Wrappers.<WmsMigrationSourceFragment>lambdaQuery()
                        .eq(WmsMigrationSourceFragment::getMigrationBatchId, batchId)
                        .eq(WmsMigrationSourceFragment::getDeleteFlag, 0)
                        // 封存只核验元数据，原载荷和请求报文均不参与本地连续性校验。
                        .select(WmsMigrationSourceFragment::getId, WmsMigrationSourceFragment::getStageCode,
                                WmsMigrationSourceFragment::getTenantId, WmsMigrationSourceFragment::getOrgId,
                                WmsMigrationSourceFragment::getFragmentNo, WmsMigrationSourceFragment::getSendStatus,
                                WmsMigrationSourceFragment::getFinalFragmentFlag,
                                WmsMigrationSourceFragment::getSourceCursorStart,
                                WmsMigrationSourceFragment::getSourceCursorEnd)
                        .orderByAsc(WmsMigrationSourceFragment::getStageCode)
                        .orderByAsc(WmsMigrationSourceFragment::getFragmentNo));
        if (fragments.isEmpty() || fragments.stream().anyMatch(item -> item.getSendStatus() != 2)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        JSONObject manifest = JSON.parseObject(batch.getSourceManifest());
        List<MigrationTableWatermarkDto> tableWatermarks = parseList(manifest, "tableWatermarks",
                MigrationTableWatermarkDto.class);
        List<MigrationStageManifestDto> stageManifests = parseList(manifest, "stageManifests",
                MigrationStageManifestDto.class);
        if (tableWatermarks.isEmpty() || stageManifests.isEmpty()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        validateLocalSeal(fragments, stageManifests);
        String operationId = batch.getSourceSealOperationId();
        if (operationId == null || operationId.isBlank()) {
            Map<String, Object> identity = new LinkedHashMap<>();
            identity.put("batchId", batch.getId());
            identity.put("wmsBatchId", batch.getWmsMigrationBatchId());
            identity.put("sourceManifestDigest", batch.getSourceManifestDigest());
            operationId = migrationDigestService.stableOperationId("MIG-SEAL", identity);
            batch.setSourceSealOperationId(operationId);
        }
        batch.setSourceSealRequestDigest(null);
        batch.setSourceSealRequestPayload(null);
        MigrationSourceSealRespDto response = migrationWmsGateway.sealSources(batch, fragments.size(),
                batch.getSourceManifestDigest(), tableWatermarks, stageManifests);
        batch.setSourceStatus(3);
        batch.setSealedAt(response.getSourceSealedAt());
        batch.setSourceFragmentCount((long) fragments.size());
        batch.setUpdateTime(LocalDateTime.now());
        migrationBatchMapper.updateById(batch);
        return response;
    }

    /**
     * 在远程 seal 前进行本地结构校验，避免明显错误先发送到 WMS 才暴露。
     *
     * @param fragments ERP 已固化来源分片
     * @param manifests ERP 已固化阶段清单
     */
    private void validateLocalSeal(List<WmsMigrationSourceFragment> fragments,
                                   List<MigrationStageManifestDto> manifests) {
        Map<String, MigrationStageManifestDto> expected = manifests.stream()
                .collect(java.util.stream.Collectors.toMap(MigrationStageManifestDto::getStageCode,
                        item -> item));
        Map<String, List<WmsMigrationSourceFragment>> actual = fragments.stream()
                .collect(java.util.stream.Collectors.groupingBy(WmsMigrationSourceFragment::getStageCode));
        for (MigrationStageManifestDto manifest : manifests) {
            List<WmsMigrationSourceFragment> stage = actual.get(manifest.getStageCode());
            if (stage == null || stage.size() != manifest.getFragmentCount()) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            stage.stream().collect(java.util.stream.Collectors.groupingBy(item -> item.getTenantId() + ":"
                            + item.getOrgId())).values()
                    .forEach(this::validateScopeClosure);
        }
        if (actual.size() != expected.size()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    private void validateScopeClosure(List<WmsMigrationSourceFragment> scopeFragments) {
        scopeFragments.sort(java.util.Comparator.comparing(WmsMigrationSourceFragment::getFragmentNo));
        WmsMigrationSourceFragment first = scopeFragments.get(0);
        String scope = first.getStageCode() + ":" + first.getTenantId() + ":" + first.getOrgId();
        if (scopeFragments.stream().filter(item -> item.getFinalFragmentFlag() == 1).count() != 1
                || scopeFragments.get(scopeFragments.size() - 1).getFinalFragmentFlag() != 1) {
            throw new IllegalStateException("MIGRATION_SCOPE_FINAL_INVALID:" + scope);
        }
        for (int index = 0; index < scopeFragments.size(); index++) {
            WmsMigrationSourceFragment fragment = scopeFragments.get(index);
            if (!java.util.Objects.equals(fragment.getFragmentNo(), (long) index + 1L)) {
                throw new IllegalStateException("MIGRATION_SCOPE_FRAGMENT_NO_INVALID:" + scope
                        + ":expected=" + (index + 1L) + ":actual=" + fragment.getFragmentNo());
            }
            if (compareCursor(fragment.getSourceCursorStart(), fragment.getSourceCursorEnd()) > 0) {
                throw new IllegalStateException("MIGRATION_SCOPE_CURSOR_REVERSED:" + scope
                        + ":fragmentNo=" + fragment.getFragmentNo() + ":start="
                        + fragment.getSourceCursorStart() + ":end=" + fragment.getSourceCursorEnd());
            }
            // 全局来源分页再按 scope 拆分后，中间可能穿插其他 scope，允许游标有空档但禁止倒退或重叠。
            if (index > 0 && compareCursor(scopeFragments.get(index - 1).getSourceCursorEnd(),
                    fragment.getSourceCursorStart()) > 0) {
                throw new IllegalStateException("MIGRATION_SCOPE_CURSOR_OVERLAP:" + scope
                        + ":previousEnd=" + scopeFragments.get(index - 1).getSourceCursorEnd()
                        + ":currentStart=" + fragment.getSourceCursorStart());
            }
        }
    }

    private int compareCursor(String left, String right) {
        if (left == null || right == null) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        String[] leftParts = left.split(":", -1);
        String[] rightParts = right.split(":", -1);
        int length = Math.min(leftParts.length, rightParts.length);
        for (int index = 0; index < length; index++) {
            int compared = compareCursorPart(leftParts[index], rightParts[index]);
            if (compared != 0) {
                return compared;
            }
        }
        return Integer.compare(leftParts.length, rightParts.length);
    }

    private int compareCursorPart(String left, String right) {
        try {
            return new BigInteger(left).compareTo(new BigInteger(right));
        } catch (NumberFormatException exception) {
            return left.compareTo(right);
        }
    }

    private WmsMigrationBatch requireBatch(Long batchId) {
        if (!JHLongUtil.isNotNullOrZero(batchId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        WmsMigrationBatch batch = migrationBatchMapper.selectOne(Wrappers.<WmsMigrationBatch>lambdaQuery()
                .eq(WmsMigrationBatch::getId, batchId)
                .eq(WmsMigrationBatch::getDeleteFlag, 0));
        if (batch == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return batch;
    }

    private <T> List<T> parseList(JSONObject manifest, String key, Class<T> type) {
        if (manifest == null || manifest.get(key) == null) {
            return List.of();
        }
        return JSON.parseArray(JSON.toJSONString(manifest.get(key)), type);
    }

    private String trimMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null) {
            return exception.getClass().getSimpleName();
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}

