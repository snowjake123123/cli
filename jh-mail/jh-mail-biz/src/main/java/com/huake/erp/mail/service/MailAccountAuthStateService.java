package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.dao.MailAccountInfoMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.event.MailListenerWatchManager;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import javax.mail.AuthenticationFailedException;
import javax.mail.MessagingException;
import java.time.LocalDate;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 邮箱账号认证状态维护。
 */
@Slf4j
@Service
public class MailAccountAuthStateService {

    public enum AuthenticationEventType {
        SUCCESS,
        FAILURE
    }

    public record AuthenticationEvent(AuthenticationEventType type, String reason, LocalDate eventDate) {
    }

    @Value("${mail.max.consecutive.failure.days:3}")
    private int maxConsecutiveFailureDays;

    @Resource
    private MailAccountInfoMapper mailAccountInfoMapper;

    @Resource
    private MailAccountCacheService mailAccountCacheService;

    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;
    @Resource
    @Lazy
    private MailListenerWatchManager mailListenerWatchManager;

    /**
     * 记录当天认证失败。同一天重复失败不会重复增加天数。
     *
     * @return true 表示账号同步已关闭，应停止当前账号的剩余同步
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean recordAuthenticationFailure(Long accountId, String reason) {
        MailAccountInfo account = mailAccountInfoMapper.selectByIdForUpdateIgnoreTenant(accountId);
        if (account == null) {
            return false;
        }
        if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), account.getAccountStatus())
                || !Boolean.TRUE.equals(account.getServerSyncSwitch())) {
            return true;
        }
        LocalDate currentDate = LocalDate.now();
        LocalDate lastFailureDate = account.getLastAuthFailDate();
        int currentFailureDays = Objects.requireNonNullElse(account.getAuthFailDays(), 0);
        int nextFailureDays = 0;
        if (lastFailureDate != null) {
            if (currentDate.equals(lastFailureDate)) {
                nextFailureDays = Math.max(currentFailureDays, 1);
            } else if (currentDate.minusDays(1).equals(lastFailureDate)) {
                nextFailureDays = currentFailureDays + 1;
            }
        } else {
            nextFailureDays = 1;
        }

        boolean disableSync = nextFailureDays >= maxConsecutiveFailureDays;
        mailAccountInfoMapper.updateAuthFailureState(
                accountId,
                nextFailureDays,
                currentDate,
                abbreviateReason(reason),
                disableSync
        );
        log.info("邮箱账号认证失败，已累计{}天: accountId={}, accountNo={}",
                nextFailureDays, accountId, account.getAccountNo());
        clearAccountCacheAfterCommit(account);

        if (disableSync) {
            log.warn("邮箱账号连续{}天认证失败，自动关闭服务器同步: accountId={}, accountNo={}",
                    nextFailureDays, accountId, account.getAccountNo());
            clearRuntimeStateAfterCommit(account);
        }
        return disableSync;
    }

    /**
     * 任意一次认证成功后重置连续失败状态。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void recordAuthenticationSuccess(Long accountId) {
        LocalDate currentDate = LocalDate.now();
        MailAccountInfo account = mailAccountInfoMapper.selectByIdForUpdateIgnoreTenant(accountId);
        if (account == null || (isFailureStateEmpty(account) && currentDate.equals(account.getLastAuthSuccessDate()))) {
            return;
        }
        int updated = mailAccountInfoMapper.recordAuthenticationSuccess(accountId, currentDate);
        if (updated > 0) {
            clearAccountCacheAfterCommit(account);
            log.info("邮箱账号认证成功，已重置连续认证失败状态: accountId={}", accountId);
        }
    }

    /**
     * 在短事务中按顺序应用暂存的认证事件。
     *
     * @param accountId 账号ID
     * @param events    认证事件
     * @return 账号是否已关闭服务器同步
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean flushAuthenticationEvents(Long accountId, List<AuthenticationEvent> events) {
        if (events == null || events.isEmpty()) {
            return false;
        }
        MailAccountInfo account = mailAccountInfoMapper.selectByIdForUpdateIgnoreTenant(accountId);
        if (account == null) {
            return false;
        }

        int authFailDays = Objects.requireNonNullElse(account.getAuthFailDays(), 0);
        LocalDate lastAuthFailDate = account.getLastAuthFailDate();
        String lastAuthFailReason = account.getLastAuthFailReason();
        LocalDate lastAuthSuccessDate = account.getLastAuthSuccessDate();
        boolean serverSyncSwitch = Boolean.TRUE.equals(account.getServerSyncSwitch());
        boolean stateChanged = false;
        boolean syncDisabledNow = false;

        for (AuthenticationEvent event : events) {
            if (event == null || event.type() == null) {
                continue;
            }
            LocalDate eventDate = event.eventDate() == null ? LocalDate.now() : event.eventDate();
            if (AuthenticationEventType.SUCCESS.equals(event.type())) {
                if (!isFailureStateEmpty(authFailDays, lastAuthFailDate, lastAuthFailReason)
                        || !eventDate.equals(lastAuthSuccessDate)) {
                    stateChanged = true;
                }
                authFailDays = 0;
                lastAuthFailDate = null;
                lastAuthFailReason = null;
                lastAuthSuccessDate = eventDate;
                continue;
            }

            if (!Objects.equals(EnableDisableEnum.ENABLE.getValue(), account.getAccountStatus())
                    || !serverSyncSwitch) {
                continue;
            }
            int nextFailureDays = calculateNextFailureDays(authFailDays, lastAuthFailDate, eventDate);
            boolean disableSync = nextFailureDays >= maxConsecutiveFailureDays;
            stateChanged = true;
            authFailDays = nextFailureDays;
            lastAuthFailDate = eventDate;
            lastAuthFailReason = abbreviateReason(event.reason());
            lastAuthSuccessDate = null;
            if (disableSync) {
                serverSyncSwitch = false;
                syncDisabledNow = true;
            }
        }

        if (!stateChanged) {
            return !serverSyncSwitch;
        }
        mailAccountInfoMapper.updateAuthenticationState(
                accountId,
                authFailDays,
                lastAuthFailDate,
                lastAuthFailReason,
                lastAuthSuccessDate,
                syncDisabledNow
        );
        clearAccountCacheAfterCommit(account);
        if (syncDisabledNow) {
            clearRuntimeStateAfterCommit(account);
            log.warn("邮箱账号连续认证失败，自动关闭服务器同步: accountId={}, accountNo={}",
                    accountId, account.getAccountNo());
        }
        return !serverSyncSwitch;
    }

    public boolean isAuthenticationFailure(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable current = throwable;
        while (current != null && visited.add(current)) {
            if (current instanceof AuthenticationFailedException) {
                return true;
            }
            if (current instanceof ServiceException serviceException
                    && MailErrorCode.MAIL_AUTH_ERROR.equals(serviceException.getResultCode())) {
                return true;
            }
            if (current instanceof MessagingException messagingException
                    && messagingException.getNextException() != null
                    && isAuthenticationFailure(messagingException.getNextException())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private boolean isFailureStateEmpty(MailAccountInfo account) {
        return isFailureStateEmpty(
                Objects.requireNonNullElse(account.getAuthFailDays(), 0),
                account.getLastAuthFailDate(),
                account.getLastAuthFailReason());
    }

    private boolean isFailureStateEmpty(int authFailDays, LocalDate lastAuthFailDate, String lastAuthFailReason) {
        return authFailDays == 0 && lastAuthFailDate == null && lastAuthFailReason == null;
    }

    private int calculateNextFailureDays(int currentFailureDays, LocalDate lastFailureDate, LocalDate currentDate) {
        if (lastFailureDate != null) {
            if (currentDate.equals(lastFailureDate)) {
                return Math.max(currentFailureDays, 1);
            }
            if (currentDate.minusDays(1).equals(lastFailureDate)) {
                return currentFailureDays + 1;
            }
        }
        return 1;
    }

    private String abbreviateReason(String reason) {
        if (reason == null || reason.length() <= 500) {
            return reason;
        }
        return reason.substring(0, 500);
    }

    private void clearRuntimeStateAfterCommit(MailAccountInfo account) {
        Runnable cleanup = () -> {
            mailConnectionPoolManager.clearPool(account.getAccountId());
            mailListenerWatchManager.removeListener(account.getAccountId());
        };
        runAfterCommit(cleanup);
    }

    private void clearAccountCacheAfterCommit(MailAccountInfo account) {
        runAfterCommit(() -> mailAccountCacheService.deleteUserAccountCache(
                account.getTenantId(), account.getOrgId(), account.getUserId()));
    }

    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
