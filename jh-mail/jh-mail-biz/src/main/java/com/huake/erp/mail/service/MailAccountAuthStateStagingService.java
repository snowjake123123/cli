package com.huake.erp.mail.service;

import cn.hutool.json.JSONUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 邮箱账号认证状态暂存服务。
 *
 * <p>同步过程只记录认证事件，数据库状态在同步完成后短事务刷入。</p>
 *
 * <p>可靠性设计（可靠队列模式）：
 * <ul>
 *     <li>暂存无锁：RPUSH 本身原子，事件直接写入 pending 列表，不会因抢锁超时被丢弃；</li>
 *     <li>刷库时通过 RPOPLPUSH 将 pending 中原子逐条搬入 processing 列表，
 *     刷库期间新暂存的事件只会进入新的 pending，不会被误删；</li>
 *     <li>刷库失败或进程崩溃时事件保留在 processing 中，下次刷库先回补到 pending 头部再统一处理，
 *     保证事件不丢且按原始顺序回放（同日回放幂等）。</li>
 * </ul>
 */
@Slf4j
@Service
public class MailAccountAuthStateStagingService {

    private static final String PENDING_KEY_PREFIX = "mail:account:auth:pending:";
    private static final String PROCESSING_KEY_PREFIX = "mail:account:auth:processing:";
    private static final String LOCK_KEY_PREFIX = "mail:account:auth:lock:";
    private static final long DEFAULT_STAGE_TTL_SECONDS = 600L;
    private static final long LOCK_TTL_SECONDS = 120L;
    private static final int LOCK_ATTEMPTS = 20;
    private static final long LOCK_RETRY_MILLIS = 50L;

    @Value("${mail.auth-state.stage-ttl-seconds:600}")
    private long stageTtlSeconds;

    @Resource
    private MailAccountAuthStateService mailAccountAuthStateService;

    /**
     * 暂存认证成功事件。
     *
     * @param accountId 账号ID
     */
    public void stageSuccess(Long accountId) {
        appendEvent(accountId, MailAccountAuthStateService.AuthenticationEventType.SUCCESS, null);
    }

    /**
     * 暂存认证失败事件。
     *
     * @param accountId 账号ID
     * @param reason    失败原因
     */
    public void stageFailure(Long accountId, String reason) {
        appendEvent(accountId, MailAccountAuthStateService.AuthenticationEventType.FAILURE, reason);
    }

    /**
     * 将账号暂存认证事件刷入数据库。
     *
     * @param accountId 账号ID
     * @return 账号是否已关闭服务器同步
     */
    public boolean flush(Long accountId) {
        if (accountId == null) {
            return false;
        }
        String lockKey = buildLockKey(accountId);
        String lockValue = UUID.randomUUID().toString();
        if (!tryLock(lockKey, lockValue)) {
            log.warn("获取认证状态暂存锁失败，跳过本次刷库（事件保留在Redis，下次刷库时处理）: accountId={}", accountId);
            return false;
        }
        try {
            String pendingKey = buildPendingKey(accountId);
            String processingKey = buildProcessingKey(accountId);
            // 先回补当前 processing，再回补旧键，使旧版残留事件优先于新事件回放
            restoreProcessingEvents(pendingKey, processingKey);
            restoreProcessingEvents(pendingKey, PROCESSING_KEY_PREFIX + accountId);
            // 原子排空 pending -> processing，搬移期间新暂存的事件进入新的 pending，留待下次处理
            List<String> payloads = drainPendingToProcessing(pendingKey, processingKey);
            List<MailAccountAuthStateService.AuthenticationEvent> events = decodeEvents(payloads);
            if (events.isEmpty()) {
                return false;
            }
            boolean syncDisabled = mailAccountAuthStateService.flushAuthenticationEvents(accountId, events);
            RedisUtil.delete(processingKey);
            return syncDisabled;
        } catch (Exception e) {
            // 已搬入 processing 的事件保留待下次回补；仍在 pending 的事件不受影响
            log.warn("刷入邮箱账号认证状态失败，保留Redis暂存事件: accountId={},message={}", accountId, e.getMessage());
            return false;
        } finally {
            RedisUtil.unlock(lockKey, lockValue);
        }
    }

    private void appendEvent(Long accountId,
                             MailAccountAuthStateService.AuthenticationEventType eventType,
                             String reason) {
        if (accountId == null) {
            return;
        }
        try {
            String pendingKey = buildPendingKey(accountId);
            String event = JSONUtil.createObj()
                    .set("type", eventType.name())
                    .set("reason", reason)
                    .set("eventTime", System.currentTimeMillis())
                    .toString();
            // RPUSH 原子追加，无需加锁；刷库排空基于 RPOPLPUSH 原子搬移，二者不会互相丢事件
            RedisUtil.listRightPush(pendingKey, event);
            RedisUtil.setExpireByKey(pendingKey, stageTtl());
        } catch (Exception e) {
            log.error("暂存邮箱账号认证事件失败: accountId={}, eventType={}", accountId, eventType, e);
        }
    }

    /**
     * 将 processing 中残留的事件按原顺序回补到 pending 头部。
     */
    private void restoreProcessingEvents(String pendingKey, String processingKey) {
        List<String> leftover = RedisUtil.listRange(processingKey, 0, -1);
        if (leftover == null || leftover.isEmpty()) {
            return;
        }
        // leftover 头部是最早的事件；倒序 LPUSH 后整体位于 pending 头部且保持原有先后顺序
        for (int i = leftover.size() - 1; i >= 0; i--) {
            RedisUtil.listLeftPush(pendingKey, leftover.get(i));
        }
        RedisUtil.delete(processingKey);
        log.warn("检测到残留的认证状态暂存事件，已回补待重新刷库: size={}", leftover.size());
    }

    /**
     * 通过 RPOPLPUSH 将 pending 原子逐条搬入 processing，返回按原始顺序排列的事件内容。
     */
    private List<String> drainPendingToProcessing(String pendingKey, String processingKey) {
        List<String> drained = new ArrayList<>();
        String payload;
        // RPOPLPUSH 从 pending 尾部（最新）弹出并压入 processing 头部，弹出结果为倒序，最后反转还原
        while ((payload = RedisUtil.listRightPopAndLeftPush(pendingKey, processingKey)) != null) {
            drained.add(payload);
        }
        if (!drained.isEmpty()) {
            RedisUtil.setExpireByKey(processingKey, stageTtl());
            Collections.reverse(drained);
        }
        return drained;
    }

    private long stageTtl() {
        return stageTtlSeconds > 0 ? stageTtlSeconds : DEFAULT_STAGE_TTL_SECONDS;
    }

    private List<MailAccountAuthStateService.AuthenticationEvent> decodeEvents(List<String> payloads) {
        List<MailAccountAuthStateService.AuthenticationEvent> events = new ArrayList<>();
        if (payloads == null) {
            return events;
        }
        for (String payload : payloads) {
            try {
                var json = JSONUtil.parseObj(payload);
                MailAccountAuthStateService.AuthenticationEventType eventType =
                        MailAccountAuthStateService.AuthenticationEventType.valueOf(json.getStr("type"));
                long eventTime = json.getLong("eventTime", System.currentTimeMillis());
                LocalDate eventDate = Instant.ofEpochMilli(eventTime)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate();
                events.add(new MailAccountAuthStateService.AuthenticationEvent(
                        eventType,
                        json.getStr("reason"),
                        eventDate
                ));
            } catch (Exception e) {
                log.warn("忽略格式错误的认证状态暂存事件: payload={}", payload, e);
            }
        }
        return events;
    }

    private boolean tryLock(String lockKey, String lockValue) {
        for (int i = 0; i < LOCK_ATTEMPTS; i++) {
            if (Boolean.TRUE.equals(RedisUtil.tryLock(lockKey, lockValue, LOCK_TTL_SECONDS, TimeUnit.SECONDS))) {
                return true;
            }
            try {
                Thread.sleep(LOCK_RETRY_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    private String buildPendingKey(Long accountId) {
        return PENDING_KEY_PREFIX + accountId;
    }

    /**
     * 用完整 pending 键作为 hash tag，保留既有暂存数据并保证 RPOPLPUSH 两端同槽。
     */
    private String buildProcessingKey(Long accountId) {
        return PROCESSING_KEY_PREFIX + "{" + buildPendingKey(accountId) + "}";
    }

    private String buildLockKey(Long accountId) {
        return LOCK_KEY_PREFIX + accountId;
    }
}
