package com.huake.erp.mail.event;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Sets;
import com.huake.erp.mail.config.graceful.GracefulShutdownProperties;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.folder.MailFolderHelper;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.procucer.MailSyncProducer;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.sun.mail.imap.IdleManager;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.ehcache.impl.internal.concurrent.ConcurrentHashMap;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.event.MessageCountEvent;
import javax.mail.event.MessageCountListener;
import java.io.IOException;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 邮件监听管理服务
 * 负责管理所有邮箱账户的文件夹监听器，包括启动、停止、健康检查等
 *
 * @author xiaokang
 * @since 2025-08-13
 */
@Slf4j
@Service
public class MailListenerWatchManager implements ApplicationRunner {

    private static final Properties PROPS = System.getProperties();
    private static final Map<String, MailListenerHolder> MAIL_EVENT_MAP = new ConcurrentHashMap<>();
    private static IdleManager idleManager;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean shutdownInitiated = new AtomicBoolean(false);
    private final CountDownLatch shutdownSignal = new CountDownLatch(1);
    private final ExecutorService listenerExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "mail-listener-watch");
        thread.setDaemon(true);
        return thread;
    });
    private volatile Future<?> listenerFuture;

    static {
        PROPS.setProperty("mail.imap.auth", "true");
        PROPS.setProperty("mail.store.protocol", "imap");
        PROPS.setProperty("mail.imap.ssl.enable", "true");
        PROPS.setProperty("mail.imap.auth.login.disable", "true");
        PROPS.setProperty("mail.imap.usesocketchannels", "true");
    }

    // 定时任务执行器，用于健康检查和维护
    private final ScheduledExecutorService scheduledExecutor = Executors.newScheduledThreadPool(1, r -> {
        Thread thread = new Thread(r);
        thread.setName("mail-listener-manager-");
        thread.setDaemon(true);
        return thread;
    });
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private ThreadPoolTaskExecutor mailThreadPoolTaskExecutor;
    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;
    @Resource
    private MailSyncProducer mailSyncProducer;
    @Resource
    private GracefulShutdownProperties gracefulShutdownProperties;

    @Override
    public void run(ApplicationArguments args) {
        if (shutdownInitiated.get() || !running.compareAndSet(false, true)) {
            return;
        }
        log.info("【邮箱监听】服务初始化...");
        // 使用受管线程执行长期监听任务，停机时可以中断并等待锁在原线程释放。
        listenerFuture = listenerExecutor.submit(this::initAllAccountListeners);
        // 启动健康检查定时任务
        startHealthCheckTask();
    }

    /**
     * 循环监听邮箱账户的文件夹
     */
    private void loopWatchMailFolder() {
        Session session = Session.getInstance(PROPS, null);
        try {
            idleManager = new IdleManager(session, mailThreadPoolTaskExecutor);
        } catch (IOException e) {
            log.error("创建IdleManager失败", e);
        }
        // 异步启动所有邮箱账户的监听器
        Set<Long> notSupportWatchAccountIds = new HashSet<>();
        boolean watchLockAcquired = false;
        try {
            while (running.get() && !Thread.currentThread().isInterrupted()) {
                if (!watchLockAcquired && !MailFolderHelper.getWatchLock()) {
                    if (!waitNextCheck(30, TimeUnit.SECONDS)) {
                        break;
                    }
                    continue;
                }
                watchLockAcquired = true;
                Map<String, Set<Long>> accountFolderMap = MailFolderHelper.getWatchAccountFolders();
                for (Map.Entry<String, Set<Long>> entry : accountFolderMap.entrySet()) {
                    if (!running.get() || Thread.currentThread().isInterrupted()) {
                        break;
                    }
                    Long accountId = Long.parseLong(entry.getKey());
                    MailAccountVo accountVo;
                    MailFolderInfo inboxFolderInfo;
                    try {
                        accountVo = mailAccountInfoService.getAccountById(accountId);
                        inboxFolderInfo = accountVo.findInboxFolderThrow();
                    } catch (Exception e) {
                        log.error("【邮箱监听】获取邮箱账户失败或收件箱文件夹不存在 accountId = {}", accountId, e);
                        continue;
                    }
                    String accountNo = accountVo.getAccountNo();
                    log.info("【邮箱监听】巡检监听邮箱账户文件夹... accountId = {} accountNo = {}", accountId, accountNo);
                    if (inboxFolderInfo == null) {
                        log.error("【邮箱监听】收件箱文件夹不存在 accountId = {} accountNo = {}", accountId, accountNo);
                        continue;
                    }
                    String folderName = inboxFolderInfo.getFolderFullName();
                    String key = accountId + "_" + accountNo + "_" + folderName;
                    MailListenerHolder holder = MAIL_EVENT_MAP.get(key);
                    if (holder != null) {
                        Folder oldFolder = holder.getFolder();
                        if (oldFolder != null) {
                            if (oldFolder.isOpen()) {
                                log.info("当前的监听仍然可用，accountId = {} accountNo = {}", accountId, accountNo);
                                continue;
                            } else {
                                log.info("归还邮件连接到连接池：accountId = {} accountNo = {}", accountId, accountNo);
                                mailConnectionPoolManager.returnConnection(holder.getMailFolder(), accountId);
                            }
                        }
                    }
                    try {
                        if (!running.get()) {
                            break;
                        }
                        MailFolder imapFolder = mailConnectionPoolManager.getMailFolder(accountId, folderName);
                        if (imapFolder == null) {
                            log.warn("【邮箱监听】获取邮箱连接失败 accountId = {} accountNo = {} folderName = {}", accountId, accountNo, folderName);
                            continue;
                        }
                        if (!running.get() || Thread.currentThread().isInterrupted()) {
                            mailConnectionPoolManager.returnConnection(imapFolder, accountId);
                            break;
                        }
                        Folder folderFolder = imapFolder.getFolder();
                        // ========= 添加新的监听器 =========
                        NewMailEvent newMailEvent = new NewMailEvent(accountVo, inboxFolderInfo);
                        folderFolder.addMessageCountListener(newMailEvent);
                        if (idleManager != null) {
                            idleManager.watch(folderFolder);
                        }
                        MAIL_EVENT_MAP.put(key, new MailListenerHolder(folderFolder, newMailEvent, imapFolder));
                        log.info("【邮箱监听】添加新监听器 accountNo={} folderName={}", accountNo, folderName);
                    } catch (MessagingException e) {
                        log.warn("【邮箱监听】inboxFolderInfo watch failed accountNo = {} folderName = {}", accountNo, folderName);
                        // 不支持监听的移除掉
                        notSupportWatchAccountIds.add(accountId);
                        MailFolderHelper.removeAccount(accountId);
                    } catch (Exception e) {
                        log.error("【邮箱监听】inboxFolderInfo watch failed accountNo = {} folderName = {}", accountNo, folderName, e);
                    }
                }
                doUpdateAccountWatchStatus(notSupportWatchAccountIds);
                notSupportWatchAccountIds.clear();
                if (!waitNextCheck(2, TimeUnit.MINUTES)) {
                    break;
                }
            }
        } finally {
            log.info("【邮箱监听】巡检监听邮箱账户文件夹完成");
            if (watchLockAcquired) {
                releaseWatchLockPreservingInterruptStatus();
            }
        }
    }

    /**
     * 由持锁线程释放监听锁，并在解锁完成后恢复中断状态
     */
    private void releaseWatchLockPreservingInterruptStatus() {
        // Redisson同步命令会在线程已中断时立即失败，解锁期间需要临时清除中断标记。
        boolean interrupted = Thread.interrupted();
        try {
            MailFolderHelper.unlock();
            log.info("【邮箱监听】监听锁已由持有线程释放");
        } catch (Exception e) {
            log.warn("【邮箱监听】释放监听锁失败，将由锁看门狗超时机制兜底", e);
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 可中断等待下一次监听巡检
     */
    private boolean waitNextCheck(long timeout, TimeUnit timeUnit) {
        try {
            // 使用停机信号立即唤醒等待，避免正常停机通过中断破坏Redisson解锁。
            return !shutdownSignal.await(timeout, timeUnit) && running.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void doUpdateAccountWatchStatus(Set<Long> notSupportWatchAccountIds) {
        if (CollUtil.isEmpty(notSupportWatchAccountIds)) {
            return;
        }
        mailAccountInfoService.updateAccountSupportWatch(notSupportWatchAccountIds);
    }

    /**
     * 初始化所有邮箱账户的监听器
     */
    private void initAllAccountListeners() {
        if (!running.get()) {
            return;
        }
        try {
            // 启动先清空redis连接池缓存
            MailFolderHelper.emptyAccountPool();
            // 获取所有活跃的邮箱账户
            List<MailAccountVo> allAccounts = mailAccountInfoService.getAllEnableAndSyncAccount();
            if (CollUtil.isEmpty(allAccounts)) {
                log.info("【邮箱监听】未找到活跃邮箱账户，跳过监听器初始化");
                return;
            }
            log.info("【邮箱监听】扫描到 {} 个匹配的邮箱账户初始化文件夹监听器", allAccounts.size());
            Set<Long> watchAccountIds = new HashSet<>();
            for (MailAccountVo account : allAccounts) {
                if (!running.get() || Thread.currentThread().isInterrupted()) {
                    break;
                }
                if (account.getSupportWatch() != null && !account.getSupportWatch()) {
                    log.warn("【邮箱监听】邮箱账户 {} 不支持监听，跳过初始化", account.getAccountNo());
                    continue;
                }
                try {
                    MailFolderInfo inboxFolderThrow = account.findInboxFolderThrow();
                    MailFolderHelper.add(account.getAccountId(), Sets.newHashSet(inboxFolderThrow));
                    watchAccountIds.add(account.getAccountId());
                } catch (Exception e) {

                }
            }
            log.info("【邮箱监听】成功初始化 {} 个邮箱账户监听器", watchAccountIds.size());
        } catch (Exception e) {
            log.error("【邮箱监听】初始化所有邮箱账户监听器失败", e);
        }
        if (running.get()) {
            loopWatchMailFolder();
        }
    }

    /**
     * 启动健康检查定时任务
     */
    private void startHealthCheckTask() {
        if (!running.get()) {
            return;
        }
        // 每5分钟执行一次健康检查
        scheduledExecutor.scheduleWithFixedDelay(this::performHealthCheck, 5, 5, TimeUnit.MINUTES);
    }

    /**
     * 执行健康检查
     */
    private void performHealthCheck() {
        if (!running.get()) {
            return;
        }
        try {
            log.info("邮件监听器健康检查 - 活跃监听器数量: {}", MailFolderHelper.getActiveListenerCount());

            // 这里可以添加更多的健康检查逻辑
            // 比如检查监听器是否正常工作、是否需要重启等

        } catch (Exception e) {
            log.error("邮件监听器健康检查失败", e);
        }
    }

    /**
     * 构建用户安全信息
     */
    private SecurityUserInfo buildSecurityUserInfo(MailAccountVo account) {
        SecurityUserInfo securityUserInfo = new SecurityUserInfo();
        securityUserInfo.setUserId(account.getUserId());
        securityUserInfo.setOrgId(account.getOrgId());
        securityUserInfo.setTenantId(account.getTenantId());
        // 设置其他必要的用户信息
        return securityUserInfo;
    }

    /**
     * 获取监听器状态信息
     */
    public String getListenerStatus() {
        long activeCount = MailFolderHelper.getActiveListenerCount();
        return String.format("活跃监听器数量: %d", activeCount);
    }

    /**
     * 移除指定账号的监听器
     *
     * @param accountId 账号ID
     */
    public void removeListener(Long accountId) {
        if (accountId == null) {
            return;
        }
        String prefix = accountId + "_";
        Iterator<Map.Entry<String, MailListenerHolder>> iterator = MAIL_EVENT_MAP.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, MailListenerHolder> entry = iterator.next();
            if (entry.getKey().startsWith(prefix)) {
                MailListenerHolder holder = entry.getValue();
                try {
                    Folder folder = holder.getFolder();
                    if (folder != null && folder.isOpen()) {
                        if (holder.getListener() != null) {
                            folder.removeMessageCountListener(holder.getListener());
                        }
                    }
                    // 归还连接
                    mailConnectionPoolManager.returnConnection(holder.getMailFolder(), accountId);
                    log.info("【邮箱监听】主动移除账号监听器 accountId={}", accountId);
                } catch (Exception e) {
                    log.error("【邮箱监听】主动移除账号监听器失败 accountId={}", accountId, e);
                }
                iterator.remove();
            }
        }
    }

    /**
     * 应用关闭时清理资源
     */
//    @PreDestroy
    public void shutdown() {
        if (!shutdownInitiated.compareAndSet(false, true)) {
            log.info("邮件监听管理服务已进入关闭流程，跳过重复清理");
            return;
        }

        log.info("邮件监听管理服务关闭，开始清理资源");
        running.set(false);
        shutdownSignal.countDown();

        // 先停止健康检查，避免清理过程中再次访问外部资源。
        scheduledExecutor.shutdownNow();

        // 正常停机先通过信号协作退出，只有超时时才中断卡住的监听任务。
        listenerExecutor.shutdown();
        Future<?> currentFuture = listenerFuture;
        try {
            long timeoutMillis = gracefulShutdownProperties.getListenerStopTimeout().toMillis();
            if (!listenerExecutor.awaitTermination(timeoutMillis, TimeUnit.MILLISECONDS)) {
                log.warn("邮件监听线程未在{}内退出，继续清理已登记资源",
                        gracefulShutdownProperties.getListenerStopTimeout());
                if (currentFuture != null) {
                    currentFuture.cancel(true);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("等待邮件监听线程退出时被中断");
        }

        int listenerCount = MAIL_EVENT_MAP.size();
        // 清理所有监听器并归还连接，单个监听器失败不能阻断其他资源。
        for (Map.Entry<String, MailListenerHolder> entry : MAIL_EVENT_MAP.entrySet()) {
            if (Thread.currentThread().isInterrupted()) {
                log.warn("邮件监听器清理被截止时间中断，剩余资源交由进程退出兜底");
                break;
            }
            try {
                MailListenerHolder holder = entry.getValue();
                Folder folder = holder.getFolder();
                if (folder != null && folder.isOpen() && holder.getListener() != null) {
                    folder.removeMessageCountListener(holder.getListener());
                }
                if (holder.getMailFolder() != null && holder.getMailFolder().getMailStoreWrapper() != null) {
                    mailConnectionPoolManager.returnConnection(holder.getMailFolder(),
                            holder.getMailFolder().getMailStoreWrapper().getAccountId());
                }
            } catch (Exception e) {
                log.warn("清理监听器失败: key={}", entry.getKey(), e);
            }
        }
        MAIL_EVENT_MAP.clear();

        if (idleManager != null) {
            try {
                idleManager.stop();
            } catch (Exception e) {
                log.warn("关闭IdleManager失败", e);
            } finally {
                idleManager = null;
            }
        }

        log.info("邮件监听管理服务资源清理完成，已清理 {} 个监听器", listenerCount);
    }

    @Getter
    @AllArgsConstructor
    public static class MailListenerHolder {
        private final Folder folder;
        private final MessageCountListener listener;
        private final MailFolder mailFolder;
    }

    /**
     * 新邮件事件
     */
    private class NewMailEvent implements MessageCountListener {

        private final MailAccountVo accountVo;
        private final MailFolderInfo folderInfo;

        NewMailEvent(MailAccountVo accountVo, MailFolderInfo folderInfo) {
            this.accountVo = accountVo;
            this.folderInfo = folderInfo;
        }

        @Override
        public void messagesAdded(MessageCountEvent event) {
            if (!running.get()) {
                return;
            }
            Message[] messages = event.getMessages();
            log.info("检测到新邮件 accountId = {} accountNo = {} folderName = {} newMailCount = {}", accountVo.getAccountId(), accountVo.getAccountNo(), folderInfo.getFolderName(), messages.length);

            // 发送邮件同步消息 这里为节省连接池资源 只监听收件箱，收件箱有新邮件时会同步所有邮件文件夹
            mailSyncProducer.syncFolderNewMessage(buildSecurityUserInfo(accountVo), accountVo, accountVo.getAllMailFolders());
        }

        @Override
        public void messagesRemoved(MessageCountEvent event) {
            // 邮件被删除，暂不处理
            log.info("检测到邮件删除 accountId = {} folderName = {} removedCount = {}", accountVo.getAccountId(), folderInfo.getFolderName(), event.getMessages().length);
        }
    }

}
