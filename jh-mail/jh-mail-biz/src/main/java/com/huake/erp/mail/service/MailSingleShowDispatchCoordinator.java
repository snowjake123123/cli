package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.enums.MailSendAdmissionReason;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.exception.MailSendDeferredException;
import com.huake.erp.mail.service.MailSingleShowDispatchStateService.DispatchClaim;
import com.huake.erp.mail.vo.send.MailSendResult;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
public class MailSingleShowDispatchCoordinator {
    private static final String HEARTBEAT_PREFIX = "mail:mass-single:load:";
    private static final String BUSY_SAMPLE_PREFIX = "mail:mass-single:busy:";

    @Resource
    private MailSingleShowTaskService taskService;
    @Resource
    private MailSingleShowDispatchStateService stateService;
    @Resource
    private MailSingleShowDetailMapper detailMapper;
    @Resource
    private MailSendAdmissionGovernor admissionGovernor;
    @Resource
    private IMailSendService mailSendService;

    @Value("${mail.mass-single-show.dispatch-enabled:true}")
    private boolean dispatchEnabled;
    @Value("${mail.mass-single-show.dispatch-batch-size:20}")
    private int batchSize;
    @Value("${mail.mass-single-show.lease-seconds:2100}")
    private int leaseSeconds;
    @Value("${mail.mass-single-show.heartbeat-ttl-seconds:10}")
    private long heartbeatTtlSeconds;
    @Value("${mail.mass-single-show.lease-renew-interval-seconds:30}")
    private int leaseRenewIntervalSeconds;

    private final String podId = podId();
    private final AtomicBoolean running = new AtomicBoolean();
    private final ConcurrentHashMap<Long, Integer> allBusySamples = new ConcurrentHashMap<>();
    private final ScheduledExecutorService leaseRenewExecutor = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "mail-mass-single-lease-renew");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    public void shutdownLeaseRenewExecutor() {
        leaseRenewExecutor.shutdownNow();
    }

    @Scheduled(fixedDelayString = "${mail.mass-single-show.scan-interval-ms:1000}")
    public void scheduledDispatch() {
        dispatchNow();
    }

    public void dispatchNow() {
        publishHeartbeat();
        if (!dispatchEnabled || !running.compareAndSet(false, true)) {
            return;
        }
        try {
            activateDueTasks();
            recoverExpiredLeases();
            repairTerminalProjections();
            List<Long> detailIds = detailMapper.selectDueDetailIds(Math.max(1, batchSize));
            for (Long detailId : detailIds) {
                dispatchOne(detailId);
            }
        } catch (Exception e) {
            log.error("mass single show dispatch tick failed", e);
        } finally {
            running.set(false);
        }
    }

    private void activateDueTasks() {
        for (MailSingleShowTask task : taskService.findDueActivation(Math.max(1, batchSize))) {
            try {
                taskService.activate(task.getTaskId(), task.getVersion());
            } catch (Exception e) {
                log.error("activate mass single show task failed taskId={}", task.getTaskId(), e);
            }
        }
    }

    private void recoverExpiredLeases() {
        detailMapper.recoverStaleClaimed();
        List<MailSingleShowDetail> staleSending = detailMapper.selectStaleSending();
        for (MailSingleShowDetail detail : staleSending) {
            MailSingleShowTask task = taskService.getById(detail.getTaskId());
            if (task == null || !task.getCurrentRevision().equals(detail.getRevisionNo())) {
                continue;
            }
            int delay = normalDelay(task);
            stateService.recoverUnknown(task, detail, delay);
            mailSendService.refreshMassSingleShowMain(task.getTaskId());
        }
    }

    private void repairTerminalProjections() {
        for (Long taskId : taskService.findProjectionRepairTaskIds(Math.max(1, batchSize))) {
            try {
                mailSendService.refreshMassSingleShowMain(taskId);
            } catch (Exception e) {
                log.warn("repair mass single show projection failed taskId={} error={}",
                        taskId, e.getMessage());
            }
        }
    }

    /**
     * 抢占单条明细后再进入发送链路。
     */
    private void dispatchOne(Long detailId) {
        String token = UUID.randomUUID().toString();
        DispatchClaim claim;
        try {
            claim = stateService.tryClaim(detailId, podId, token, leaseSeconds);
        } catch (DeadlockLoserDataAccessException e) {
            // 到达调度层时抢占事务已回滚，待下轮扫描重新竞争。
            log.warn("mass single show claim deadlocked, retry on next scan detailId={}", detailId, e);
            return;
        }
        if (claim == null) {
            return;
        }
        MailSendAdmissionGovernor.LowChainPermit chainPermit = admissionGovernor.tryAcquireLowChain();
        if (!chainPermit.isAcquired()) {
            handleCapacityRejected(claim, chainPermit.getReason(), chainPermit.getRetryAfterMillis());
            return;
        }
        try (chainPermit) {
            clearBusySamples(detailId);
            stateService.markSending(claim);
            MailSendResult result;
            try (LeaseRenewal ignored = startLeaseRenewal(claim)) {
                result = mailSendService.sendMassSingleShowRecipient(claim.getTask(), claim.getDetail());
            }
            String state = MailSendStatusEnum.SUCCESS.getKey().equals(result.getSendStatus())
                    ? MassSingleShowConstants.DETAIL_SUCCESS : MassSingleShowConstants.DETAIL_FAILED;
            stateService.complete(claim, result, state, normalDelay(claim.getTask()));
            mailSendService.refreshMassSingleShowMain(claim.getTask().getTaskId());
        } catch (MailSendDeferredException e) {
            handleCapacityRejected(claim, e.getReason(), e.getRetryAfterMillis());
        } catch (Exception e) {
            log.error("send mass single show recipient failed taskId={} detailId={}",
                    claim.getTask().getTaskId(), detailId, e);
            MailSendResult failed = new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(),
                    e.getMessage() == null ? "SMTP结果未知，系统未自动重发" : e.getMessage());
            try {
                // 已进入 SENDING 外部副作用区，无法证明 SMTP 未受理时必须记 UNKNOWN，禁止自动重发。
                stateService.complete(claim, failed, MassSingleShowConstants.DETAIL_UNKNOWN,
                        normalDelay(claim.getTask()));
                mailSendService.refreshMassSingleShowMain(claim.getTask().getTaskId());
            } catch (Exception stateError) {
                log.error("persist mass single show failure failed detailId={}", detailId, stateError);
            }
        }
    }

    private LeaseRenewal startLeaseRenewal(DispatchClaim claim) {
        int interval = Math.max(1, Math.min(leaseRenewIntervalSeconds, Math.max(1, leaseSeconds / 3)));
        ScheduledFuture<?> future = leaseRenewExecutor.scheduleAtFixedRate(() -> {
            try {
                stateService.renewLease(claim, leaseSeconds);
            } catch (Exception e) {
                log.error("renew mass single show lease failed taskId={} detailId={} error={}",
                        claim.getTask().getTaskId(), claim.getDetail().getId(), e.getMessage());
            }
        }, interval, interval, TimeUnit.SECONDS);
        return new LeaseRenewal(future);
    }

    private void handleCapacityRejected(DispatchClaim claim, MailSendAdmissionReason reason,
                                        long retryAfterMillis) {
        if (hasOtherHealthyPod()) {
            clearBusySamples(claim.getDetail().getId());
            stateService.releaseWithoutDelay(claim);
            return;
        }
        if (!confirmedAllPodsBusy(claim.getDetail().getId())) {
            stateService.releaseWithoutDelay(claim);
            return;
        }
        clearBusySamples(claim.getDetail().getId());
        int delay = adaptiveDelay(claim.getTask(), claim.getDetail().getOverloadDeferCount() + 1);
        stateService.defer(claim, delay, reason == null ? "UNKNOWN" : reason.name());
        log.info("mass single show deferred taskId={} detailId={} reason={} delay={} retryHintMs={}",
                claim.getTask().getTaskId(), claim.getDetail().getId(), reason, delay, retryAfterMillis);
    }

    private boolean confirmedAllPodsBusy(Long detailId) {
        String key = BUSY_SAMPLE_PREFIX + detailId;
        try {
            Object value = RedisUtil.strGet(key);
            int samples = value == null ? 0 : Integer.parseInt(String.valueOf(value));
            if (samples < 1) {
                RedisUtil.strSet(key, 1, Math.max(heartbeatTtlSeconds * 2L, 10L));
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warn("record shared mail busy sample failed detailId={}, use local debounce: {}",
                    detailId, e.getMessage());
            return allBusySamples.merge(detailId, 1, Integer::sum) >= 2;
        }
    }

    private void clearBusySamples(Long detailId) {
        allBusySamples.remove(detailId);
        try {
            RedisUtil.delete(BUSY_SAMPLE_PREFIX + detailId);
        } catch (Exception e) {
            log.debug("clear shared mail busy sample failed detailId={}: {}", detailId, e.getMessage());
        }
    }

    int normalDelay(MailSingleShowTask task) {
        int min = valueOrDefault(task.getMinIntervalSeconds(), MassSingleShowConstants.DEFAULT_MIN_INTERVAL_SECONDS);
        int max = valueOrDefault(task.getMaxIntervalSeconds(), MassSingleShowConstants.DEFAULT_MAX_INTERVAL_SECONDS);
        return random(min, max);
    }

    private int adaptiveDelay(MailSingleShowTask task, int overloadCount) {
        int min = valueOrDefault(task.getMinIntervalSeconds(), MassSingleShowConstants.DEFAULT_MIN_INTERVAL_SECONDS);
        int max = valueOrDefault(task.getMaxIntervalSeconds(), MassSingleShowConstants.DEFAULT_MAX_INTERVAL_SECONDS);
        double factor = 1.0D - Math.pow(0.5D, Math.max(1, overloadCount));
        int adaptiveMin = (int) Math.ceil(Math.min(max, min + (max - min) * factor));
        return random(adaptiveMin, max);
    }

    private int random(int min, int max) {
        if (max <= min) {
            return min;
        }
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    private int valueOrDefault(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private void publishHeartbeat() {
        try {
            MailSendAdmissionGovernor.Snapshot snapshot = admissionGovernor.snapshot();
            LoadHeartbeat heartbeat = new LoadHeartbeat();
            heartbeat.setPodId(podId);
            heartbeat.setLowAdmissible(dispatchEnabled && snapshot.isLowAdmissible());
            heartbeat.setReason(dispatchEnabled ? snapshot.getReason().name() : "DISPATCH_DISABLED");
            heartbeat.setAttemptsInWindow(snapshot.getAttemptsInWindow());
            heartbeat.setActiveTotal(snapshot.getActiveTotal());
            heartbeat.setPublishedAt(System.currentTimeMillis());
            RedisUtil.strSet(HEARTBEAT_PREFIX + podId, JSONUtil.toJsonStr(heartbeat), heartbeatTtlSeconds);
        } catch (Exception e) {
            log.warn("publish mail load heartbeat failed: {}", e.getMessage());
        }
    }

    private boolean hasOtherHealthyPod() {
        try {
            Set<String> keys = RedisUtil.getScanKeys(HEARTBEAT_PREFIX, RedisUtil.LikeType.AFTER, 100L);
            if (CollUtil.isEmpty(keys)) {
                return false;
            }
            for (String key : keys) {
                if (key.endsWith(podId)) {
                    continue;
                }
                Object value = RedisUtil.strGet(key);
                if (value == null) {
                    continue;
                }
                LoadHeartbeat heartbeat = JSONUtil.toBean(String.valueOf(value), LoadHeartbeat.class);
                if (heartbeat.isLowAdmissible()
                        && System.currentTimeMillis() - heartbeat.getPublishedAt() <= heartbeatTtlSeconds * 1000L) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.warn("read mail load heartbeat failed, defer LOW safely: {}", e.getMessage());
        }
        return false;
    }

    private static String podId() {
        String hostname = System.getenv("HOSTNAME");
        return hostname == null || hostname.isBlank() ? "mail-" + UUID.randomUUID() : hostname;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class LoadHeartbeat {
        private String podId;
        private boolean lowAdmissible;
        private String reason;
        private int attemptsInWindow;
        private int activeTotal;
        private long publishedAt;
    }

    private static class LeaseRenewal implements AutoCloseable {
        private final ScheduledFuture<?> future;

        LeaseRenewal(ScheduledFuture<?> future) {
            this.future = future;
        }

        @Override
        public void close() {
            future.cancel(false);
        }
    }
}
