package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.edm.client.douyin.DouyinLaikeClueQueryResult;
import com.huake.erp.edm.client.douyin.DouyinLaikeLeadClient;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationAcceptResultDto;
import com.huake.erp.marketing.lead.aggregation.dto.MarketingLeadAggregationPullResultDto;
import com.huake.erp.marketing.lead.aggregation.entity.MarketingLeadAggregationSource;
import com.huake.erp.marketing.lead.aggregation.enums.MarketingLeadAggregationReceiveFailReasonEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 线索聚合拉取服务
 *
 * @author 杨海生
 * @since 2026-06-22
 */
@Slf4j
@Service
public class MarketingLeadAggregationPullService {

    private static final int SAFE_DELAY_MINUTES = 10;
    private static final int FIRST_PULL_WINDOW_MINUTES = 10;
    private static final int PAGE_SIZE = 100;
    private static final int MAX_PAGE_TOTAL = 100;
    private static final int MAX_API_RETRY = 3;
    private static final int LOCK_WAIT_SECONDS = 1;
    private static final int LOCK_LEASE_SECONDS = 600;
    private static final long MIN_SPLIT_WINDOW_MILLIS = 60_000L;
    private static final String PULL_LOCK_PREFIX = "marketing:lead:aggregation:pull:";

    @Resource
    private MarketingLeadAggregationSourceService sourceService;

    @Resource
    private MarketingLeadAggregationSyncHistoryService syncHistoryService;

    @Resource
    private MarketingLeadAggregationReceiveService receiveService;

    @Resource
    private DouyinLaikeLeadClient douyinLaikeLeadClient;

    @Resource
    private DouyinLaikeLeadDecryptService decryptService;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    public MarketingLeadAggregationPullResultDto pull(String executorParam) {
        Long sourceId = parseSourceId(executorParam);
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            List<MarketingLeadAggregationSource> sources = queryDouyinSources(sourceId);
            MarketingLeadAggregationPullResultDto resultDto = new MarketingLeadAggregationPullResultDto();
            resultDto.setTotalSources(sources.size());
            if (sources.isEmpty()) {
                return resultDto;
            }
            Date triggerTime = new Date();
            List<CompletableFuture<MarketingLeadAggregationPullResultDto>> futures = sources.stream()
                    .map(source -> CompletableFuture.supplyAsync(
                            () -> pullSourceWithTenantContext(source, triggerTime), threadPoolTaskExecutor)
                            .exceptionally(ex -> buildUnexpectedFailedResult(source, ex)))
                    .toList();
            for (CompletableFuture<MarketingLeadAggregationPullResultDto> future : futures) {
                mergeResult(resultDto, future.join());
            }
            return resultDto;
        } finally {
            restoreTenantIgnore(previousTenantIgnore);
        }
    }

    private MarketingLeadAggregationPullResultDto pullSourceWithTenantContext(MarketingLeadAggregationSource source,
                                                                              Date triggerTime) {
        boolean previousTenantIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            return pullSource(source, triggerTime);
        } finally {
            restoreTenantIgnore(previousTenantIgnore);
        }
    }

    private MarketingLeadAggregationPullResultDto pullSource(MarketingLeadAggregationSource source, Date triggerTime) {
        MarketingLeadAggregationPullResultDto resultDto = new MarketingLeadAggregationPullResultDto();
        String lockKey = PULL_LOCK_PREFIX + source.getSourceId();
        boolean locked = RedissonUtil.tryLock(lockKey, LOCK_WAIT_SECONDS, LOCK_LEASE_SECONDS, TimeUnit.SECONDS);
        if (!locked) {
            resultDto.setSkippedSources(1);
            log.info("抖音来客线索拉取跳过，来源正在执行, sourceId={}", source.getSourceId());
            return resultDto;
        }
        try {
            if (!validatePullConfig(source)) {
                recordFailure(source, MarketingLeadAggregationReceiveFailReasonEnum.PULL_CONFIG_ERROR.getCode(), "抖音来客拉取配置缺失");
                resultDto.setFailedSources(1);
                return resultDto;
            }
            Date endTime = DateUtil.offsetMinute(triggerTime, -SAFE_DELAY_MINUTES);
            Date startTime = resolveStartTime(source, endTime);
            if (!startTime.before(endTime)) {
                log.info("抖音来客线索拉取无可执行窗口, sourceId={}, startTime={}, endTime={}",
                        source.getSourceId(), startTime, endTime);
                resultDto.setSuccessSources(1);
                return resultDto;
            }

            String clientSecret = decodeClientSecret(source);
            AtomicReference<String> accessTokenRef = new AtomicReference<>(getAccessToken(source, clientSecret));
            pullWindow(source, clientSecret, accessTokenRef, startTime, endTime, resultDto);
            saveSyncHistory(source, endTime);
            resultDto.setSuccessSources(1);
            log.info("抖音来客线索拉取完成, sourceId={}, startTime={}, endTime={}", source.getSourceId(), startTime, endTime);
            return resultDto;
        } catch (Exception ex) {
            String errorMessage = sanitizeErrorMessage(ex.getMessage());
            log.error("抖音来客线索拉取失败, sourceId={}, error={}", source.getSourceId(), errorMessage, ex);
            recordFailure(source, resolvePullFailReason(ex), StrUtil.blankToDefault(errorMessage, "抖音来客线索拉取失败"));
            resultDto.setFailedSources(1);
            if (resultDto.getFailedCount() <= 0) {
                resultDto.setFailedCount(1);
            }
            return resultDto;
        } finally {
            RedissonUtil.unlock(lockKey);
        }
    }

    private void pullWindow(MarketingLeadAggregationSource source,
                            String clientSecret,
                            AtomicReference<String> accessTokenRef,
                            Date startTime,
                            Date endTime,
                            MarketingLeadAggregationPullResultDto resultDto) {
        DouyinLaikeClueQueryResult firstPageResult = queryPage(source, clientSecret, accessTokenRef, startTime, endTime, 1);
        if (firstPageResult.getPageTotal() > MAX_PAGE_TOTAL) {
            splitAndPullWindow(source, clientSecret, accessTokenRef, startTime, endTime, resultDto);
            return;
        }
        processPage(source, clientSecret, accessTokenRef, startTime, endTime, firstPageResult, resultDto);
        int pageTotal = Math.max(firstPageResult.getPageTotal(), 1);
        for (int page = 2; page <= pageTotal; page++) {
            DouyinLaikeClueQueryResult pageResult = queryPage(source, clientSecret, accessTokenRef, startTime, endTime, page);
            processPage(source, clientSecret, accessTokenRef, startTime, endTime, pageResult, resultDto);
        }
    }

    private void splitAndPullWindow(MarketingLeadAggregationSource source,
                                    String clientSecret,
                                    AtomicReference<String> accessTokenRef,
                                    Date startTime,
                                    Date endTime,
                                    MarketingLeadAggregationPullResultDto resultDto) {
        long windowMillis = endTime.getTime() - startTime.getTime();
        if (windowMillis <= MIN_SPLIT_WINDOW_MILLIS) {
            throw new IllegalStateException("抖音来客单分钟线索超过分页上限");
        }
        Date middleTime = new Date(startTime.getTime() + windowMillis / 2);
        pullWindow(source, clientSecret, accessTokenRef, startTime, middleTime, resultDto);
        pullWindow(source, clientSecret, accessTokenRef, middleTime, endTime, resultDto);
    }

    private DouyinLaikeClueQueryResult queryPage(MarketingLeadAggregationSource source,
                                                 String clientSecret,
                                                 AtomicReference<String> accessTokenRef,
                                                 Date startTime,
                                                 Date endTime,
                                                 int page) {
        boolean tokenRefreshed = false;
        for (int attempt = 1; attempt <= MAX_API_RETRY; attempt++) {
            DouyinLaikeClueQueryResult queryResult = douyinLaikeLeadClient.queryClues(
                    source, accessTokenRef.get(), startTime, endTime, page, PAGE_SIZE);
            if (Boolean.TRUE.equals(queryResult.getSuccess())) {
                return queryResult;
            }
            if (Boolean.TRUE.equals(queryResult.getTokenInvalid()) && !tokenRefreshed) {
                douyinLaikeLeadClient.evictAccessToken(source);
                accessTokenRef.set(getAccessToken(source, clientSecret));
                tokenRefreshed = true;
                continue;
            }
            if (Boolean.TRUE.equals(queryResult.getRetryable()) && attempt < MAX_API_RETRY) {
                sleepBeforeRetry(attempt);
                continue;
            }
            throw new IllegalStateException(queryResult.getErrorMessage());
        }
        throw new IllegalStateException("抖音来客线索查询失败");
    }

    private void processPage(MarketingLeadAggregationSource source,
                             String clientSecret,
                             AtomicReference<String> accessTokenRef,
                             Date startTime,
                             Date endTime,
                             DouyinLaikeClueQueryResult pageResult,
                             MarketingLeadAggregationPullResultDto resultDto) {
        List<JSONObject> clueData = pageResult.getClueData();
        if (clueData == null) {
            clueData = new ArrayList<>();
        }
        for (JSONObject originalPayload : clueData) {
            resultDto.setPulledCount(resultDto.getPulledCount() + 1);
            if (StrUtil.isBlank(resolvePlatformLeadId(originalPayload))) {
                resultDto.setFailedCount(resultDto.getFailedCount() + 1);
                throw new IllegalStateException("抖音来客线索ID为空");
            }
        }
        Map<String, JSONObject> decryptedPayloadMap = decryptPage(source, clientSecret, accessTokenRef, clueData);
        for (JSONObject originalPayload : clueData) {
            String platformLeadId = resolvePlatformLeadId(originalPayload);
            JSONObject decryptedPayload = decryptedPayloadMap.get(platformLeadId);
            String rawPayload = buildRawPayload(originalPayload, decryptedPayload, source, startTime, endTime, pageResult);
            MarketingLeadAggregationAcceptResultDto acceptResult;
            try {
                acceptResult = receiveService.acceptPulledLead(source, platformLeadId, rawPayload, new Date());
            } catch (Exception ex) {
                resultDto.setFailedCount(resultDto.getFailedCount() + 1);
                throw ex;
            }
            if (Boolean.TRUE.equals(acceptResult.getDuplicate())) {
                resultDto.setDuplicateCount(resultDto.getDuplicateCount() + 1);
                continue;
            }
            resultDto.setAcceptedCount(resultDto.getAcceptedCount() + 1);
        }
    }

    private Map<String, JSONObject> decryptPage(MarketingLeadAggregationSource source,
                                                String clientSecret,
                                                AtomicReference<String> accessTokenRef,
                                                List<JSONObject> clueData) {
        boolean tokenRefreshed = false;
        for (int attempt = 1; attempt <= MAX_API_RETRY; attempt++) {
            try {
                return decryptService.decryptLeads(source, clueData, clientSecret, accessTokenRef.get());
            } catch (IllegalStateException ex) {
                String errorMessage = StrUtil.blankToDefault(ex.getMessage(), "抖音来客字段解密失败");
                if (StrUtil.startWith(errorMessage, DouyinLaikeLeadDecryptService.TOKEN_INVALID_PREFIX) && !tokenRefreshed) {
                    douyinLaikeLeadClient.evictAccessToken(source);
                    accessTokenRef.set(getAccessToken(source, clientSecret));
                    tokenRefreshed = true;
                    continue;
                }
                if (StrUtil.startWith(errorMessage, DouyinLaikeLeadDecryptService.RETRYABLE_PREFIX) && attempt < MAX_API_RETRY) {
                    sleepBeforeRetry(attempt);
                    continue;
                }
                throw new IllegalStateException(sanitizeErrorMessage(errorMessage), ex);
            }
        }
        throw new IllegalStateException("抖音来客字段解密失败");
    }

    private String buildRawPayload(JSONObject originalPayload,
                                   JSONObject decryptedPayload,
                                   MarketingLeadAggregationSource source,
                                   Date startTime,
                                   Date endTime,
                                   DouyinLaikeClueQueryResult pageResult) {
        JSONObject pullMeta = new JSONObject();
        pullMeta.set("sourceId", source.getSourceId());
        pullMeta.set("accountId", source.getLaikeAccountId());
        pullMeta.set("startTime", DateUtil.formatDateTime(startTime));
        pullMeta.set("endTime", DateUtil.formatDateTime(endTime));
        pullMeta.set("page", pageResult.getPageNumber());
        pullMeta.set("pageTotal", pageResult.getPageTotal());
        pullMeta.set("total", pageResult.getTotal());
        pullMeta.set("logId", pageResult.getLogId());

        JSONObject rawPayload = new JSONObject();
        rawPayload.set("original", originalPayload);
        rawPayload.set("decrypted", Objects.isNull(decryptedPayload) ? new JSONObject() : decryptedPayload);
        rawPayload.set("pullMeta", pullMeta);
        return JSONUtil.toJsonStr(rawPayload);
    }

    private List<MarketingLeadAggregationSource> queryDouyinSources(Long sourceId) {
        return sourceService.listPullableDouyinSources(sourceId);
    }

    private Date resolveStartTime(MarketingLeadAggregationSource source, Date endTime) {
        Date syncSuccessTime = syncHistoryService.getCurrentSyncSuccessTime(source.getSourceId());
        if (Objects.nonNull(syncSuccessTime)) {
            return syncSuccessTime;
        }
        return DateUtil.offsetMinute(endTime, -FIRST_PULL_WINDOW_MINUTES);
    }

    private void saveSyncHistory(MarketingLeadAggregationSource source, Date endTime) {
        // 同步成功后只更新当前来源的同步历史记录，不再追加多条历史记录。
        syncHistoryService.saveCurrentSyncSuccessTime(source.getSourceId(), source.getTenantId(), endTime);
    }

    private boolean validatePullConfig(MarketingLeadAggregationSource source) {
        return Objects.nonNull(source)
                && StrUtil.isNotBlank(source.getClientKey())
                && StrUtil.isNotBlank(source.getClientSecret())
                && StrUtil.isNotBlank(source.getLaikeAccountId());
    }

    private String decodeClientSecret(MarketingLeadAggregationSource source) {
        try {
            String clientSecret = passwordEncoder.decode(source.getClientSecret());
            if (StrUtil.isBlank(clientSecret)) {
                throw new IllegalStateException("抖音来客AppSecret为空");
            }
            return clientSecret;
        } catch (Exception ex) {
            throw new IllegalStateException("抖音来客AppSecret解密失败", ex);
        }
    }

    private String getAccessToken(MarketingLeadAggregationSource source, String clientSecret) {
        return douyinLaikeLeadClient.getAccessToken(source, clientSecret);
    }

    private Integer resolvePullFailReason(Exception ex) {
        String message = StrUtil.blankToDefault(ex.getMessage(), "");
        if (StrUtil.containsIgnoreCase(message, "token")) {
            return MarketingLeadAggregationReceiveFailReasonEnum.DOUYIN_TOKEN_ERROR.getCode();
        }
        if (StrUtil.contains(message, "解密")) {
            return MarketingLeadAggregationReceiveFailReasonEnum.DECRYPT_ERROR.getCode();
        }
        return MarketingLeadAggregationReceiveFailReasonEnum.DOUYIN_API_ERROR.getCode();
    }

    private void recordFailure(MarketingLeadAggregationSource source, Integer failReason, String errorMessage) {
        try {
            receiveService.recordPullFailure(source, failReason, errorMessage, new Date());
        } catch (Exception ex) {
            log.error("抖音来客拉取失败日志记录异常, sourceId={}, reason={}", source.getSourceId(), errorMessage, ex);
        }
    }

    private Long parseSourceId(String executorParam) {
        if (StrUtil.isBlank(executorParam)) {
            return null;
        }
        String trimParam = StrUtil.trim(executorParam);
        if (StrUtil.startWith(trimParam, "{") && JSONUtil.isTypeJSON(trimParam)) {
            return JSONUtil.parseObj(trimParam).getLong("sourceId");
        }
        if (StrUtil.startWith(trimParam, "sourceId=")) {
            return Long.valueOf(StrUtil.removePrefix(trimParam, "sourceId="));
        }
        return Long.valueOf(trimParam);
    }

    private void sleepBeforeRetry(int attempt) {
        try {
            TimeUnit.SECONDS.sleep(attempt);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("抖音来客线索查询重试中断", ex);
        }
    }

    private void restoreTenantIgnore(boolean previousTenantIgnore) {
        if (previousTenantIgnore) {
            TenantIgnoreContext.setIgnore(true);
            return;
        }
        TenantIgnoreContext.clear();
    }

    private void mergeResult(MarketingLeadAggregationPullResultDto target,
                             MarketingLeadAggregationPullResultDto current) {
        if (target == null || current == null) {
            return;
        }
        target.setSuccessSources(target.getSuccessSources() + current.getSuccessSources());
        target.setFailedSources(target.getFailedSources() + current.getFailedSources());
        target.setSkippedSources(target.getSkippedSources() + current.getSkippedSources());
        target.setPulledCount(target.getPulledCount() + current.getPulledCount());
        target.setAcceptedCount(target.getAcceptedCount() + current.getAcceptedCount());
        target.setDuplicateCount(target.getDuplicateCount() + current.getDuplicateCount());
        target.setFailedCount(target.getFailedCount() + current.getFailedCount());
    }

    private MarketingLeadAggregationPullResultDto buildUnexpectedFailedResult(MarketingLeadAggregationSource source, Throwable ex) {
        MarketingLeadAggregationPullResultDto resultDto = new MarketingLeadAggregationPullResultDto();
        String errorMessage = sanitizeErrorMessage(Objects.nonNull(ex) && Objects.nonNull(ex.getCause())
                ? ex.getCause().getMessage() : null);
        log.error("抖音来客线索拉取并发任务异常, sourceId={}, error={}", source.getSourceId(), errorMessage, ex);
        recordFailure(source, MarketingLeadAggregationReceiveFailReasonEnum.SYSTEM_ERROR.getCode(),
                StrUtil.blankToDefault(errorMessage, "抖音来客线索拉取任务异常"));
        resultDto.setFailedSources(1);
        resultDto.setFailedCount(1);
        return resultDto;
    }

    private String resolvePlatformLeadId(JSONObject originalPayload) {
        return Objects.isNull(originalPayload) ? null : StrUtil.trim(originalPayload.getStr("clue_id"));
    }

    private String sanitizeErrorMessage(String errorMessage) {
        String trimMessage = StrUtil.trim(errorMessage);
        trimMessage = StrUtil.removePrefix(trimMessage, DouyinLaikeLeadDecryptService.TOKEN_INVALID_PREFIX);
        trimMessage = StrUtil.removePrefix(trimMessage, DouyinLaikeLeadDecryptService.RETRYABLE_PREFIX);
        trimMessage = StrUtil.removePrefix(trimMessage, DouyinLaikeLeadDecryptService.DECRYPT_FAILED_PREFIX);
        return trimMessage;
    }
}
