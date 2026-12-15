package com.huake.erp.mail.pool.impl;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.config.MailPoolConfig;
import com.huake.erp.mail.error.AdminErrorCode;
import com.huake.erp.mail.folder.ImapStoreIdMap;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.pool.GlobalPermitManager;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.pool.MailPoolStats;
import com.huake.erp.mail.pool.MailStoreWrapper;
import com.huake.erp.mail.service.IMailClientService;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.util.MailSessionUtil;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.sun.mail.imap.IMAPStore;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.mail.AuthenticationFailedException;
import javax.mail.Folder;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

/**
 * 邮件连接池管理器实现类
 * 基于Apache Commons Pool2实现多账户连接池管理
 *
 * @author 杨海生
 * @since 2025-8-19
 */
@Slf4j
@Component
public class MailConnectionPoolImpl implements MailConnectionPoolManager {

    /**
     * 多账户连接池映射
     * Key: 账户标识, Value: 连接池
     */
    @Getter
    private final ConcurrentHashMap<Long, GenericObjectPool<MailStoreWrapper>> poolMap = new ConcurrentHashMap<>();
    /**
     * 连接池统计信息
     */
    private final ConcurrentHashMap<Long, MailPoolStats> statsMap = new ConcurrentHashMap<>();
    /**
     * 账户认证信息缓存
     * Key: 账户ID, Value: 邮箱认证信息
     */
    private final ConcurrentHashMap<Long, MailAuthInfo> authInfoCache = new ConcurrentHashMap<>();
    /**
     * 统计计数器
     */
    private final AtomicLong totalBorrowCount = new AtomicLong(0);
    private final AtomicLong totalReturnCount = new AtomicLong(0);
    private final AtomicLong totalCreateCount = new AtomicLong(0);
    private final AtomicLong totalDestroyCount = new AtomicLong(0);
    private final AtomicBoolean shutdownInitiated = new AtomicBoolean(false);
    private final AtomicBoolean preloadStarted = new AtomicBoolean(false);
    /**
     * 追踪已创建连接及其许可，用于续约与释放
     */
    private final ConcurrentHashMap<String, PermitRef> permitMap = new ConcurrentHashMap<>();
    @Resource
    private MailPoolConfig poolConfig;
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private IMailClientService mailClientService;
    /**
     * 定时任务执行器
     */
    private ScheduledExecutorService scheduler;
    private volatile Future<?> preloadFuture;
    @Resource
    private GlobalPermitManager globalPermitManager;

    @PostConstruct
    public void init() {
        log.info("=== 开始初始化邮件连接池 ===");
        log.info("连接池配置详情: {}", poolConfig);

        // 输出关键配置信息
        log.info("=== 连接池关键配置 ===");
        log.info("最大连接数: {}", poolConfig.getMaxTotal());
        log.info("最大空闲连接数: {}", poolConfig.getMaxIdle());
        log.info("最小空闲连接数: {}", poolConfig.getMinIdle());
        log.info("获取连接最大等待时间: {} 毫秒", poolConfig.getMaxWaitMillis());
        log.info("连接池满时是否阻塞: {}", poolConfig.isBlockWhenExhausted());
        log.info("是否启用LIFO模式: {}", poolConfig.isLifo());
        log.info("最大重试次数: {}", poolConfig.getMaxRetryCount());
        log.info("重试间隔: {} 毫秒", poolConfig.getRetryIntervalMillis());

        // 输出监控配置信息
        log.info("=== 监控配置 ===");
        log.info("监控输出间隔: {} 分钟", poolConfig.getMonitorIntervalMinutes());

        // 启动定时任务
        scheduler = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r, "MailPool-Monitor-" + System.currentTimeMillis());
            t.setDaemon(true);
            return t;
        });
        log.info("创建定时任务调度器，线程池大小: 2");
        // 定时清理过期连接
        scheduler.scheduleWithFixedDelay(this::cleanupExpiredConnections, poolConfig.getTimeBetweenEvictionRunsMillis(), poolConfig.getTimeBetweenEvictionRunsMillis(), TimeUnit.MILLISECONDS);

        log.info("启动连接清理任务，执行间隔: {} 毫秒", poolConfig.getTimeBetweenEvictionRunsMillis());

        // 定时输出监控信息（默认10分钟）
        scheduler.scheduleWithFixedDelay(this::outputMonitoringInfo, poolConfig.getMonitorIntervalMinutes() * 60L, poolConfig.getMonitorIntervalMinutes() * 60L, TimeUnit.SECONDS);
        log.info("启动连接池监控任务，输出间隔: {} 分钟", poolConfig.getMonitorIntervalMinutes());

        // 启动全局许可续约任务
        long renewSec = Math.max(10, poolConfig.getPermitRenewIntervalSeconds());
        scheduler.scheduleWithFixedDelay(this::renewPermits, renewSec, renewSec, TimeUnit.SECONDS);
        log.info("启动全局许可续约任务，间隔: {} 秒", renewSec);
        log.info("=== 邮件连接池初始化完成 ===");
        log.info("连接池管理器已就绪，等待邮件操作触发连接池创建");
    }

    /**
     * 应用完全启动后再执行连接池预热，避免循环依赖早期引用尚未完成字段注入
     */
    @EventListener(ApplicationReadyEvent.class)
    public void startPreloadAfterApplicationReady() {
        if (shutdownInitiated.get() || scheduler == null || scheduler.isShutdown()
                || !preloadStarted.compareAndSet(false, true)) {
            return;
        }
        preloadFuture = scheduler.submit(() -> {
            preloadAuthInfoCache();
            if (!shutdownInitiated.get()) {
                collectStats();
            }
        });
        log.info("应用已启动完成，开始提交邮件连接池预热任务");
    }

    @javax.annotation.PreDestroy
    public void destroy() {
        log.info("Shutting down MailConnectionPool");
        shutdown();
    }

    @Override
    public MailStoreWrapper borrowConnection(MailAuthInfo mailAuthInfo) throws MessagingException {
        ensureRunning();
        long accountId = mailAuthInfo.getAccountId();
        String user = mailAuthInfo.getUser();

        // 缓存认证信息
        authInfoCache.putIfAbsent(mailAuthInfo.getAccountId(), mailAuthInfo);

        try {
            GenericObjectPool<MailStoreWrapper> pool = getOrCreatePool(accountId, mailAuthInfo);

            long startTime = System.currentTimeMillis();
            MailStoreWrapper wrapper = pool.borrowObject();
            long borrowTime = System.currentTimeMillis() - startTime;

            wrapper.markInUse();
            totalBorrowCount.incrementAndGet();

            // 更新统计信息
            updateBorrowStats(accountId, borrowTime);

            log.debug("Borrowed connection {} for account {} user {} in {}ms", wrapper.getConnectionId(), accountId, user, borrowTime);

            return wrapper;
        } catch (Exception e) {
            log.warn("Failed to borrow connection for account {} user {}: {}", accountId, user, e.getMessage());
            return null;
        }
    }

    @Override
    public MailStoreWrapper borrowConnection(long accountId) throws MessagingException {
        ensureRunning();
        // 获取或从数据库加载认证信息
        MailAuthInfo mailAuthInfo = getOrLoadAuthInfo(accountId);

        if (mailAuthInfo == null) {
            throw new ServiceException(AdminErrorCode.E16705, accountId);
        }
        return borrowConnection(mailAuthInfo);

    }

    @Override
    public void returnConnection(MailStoreWrapper storeWrapper, MailAuthInfo mailAuthInfo) {
        if (storeWrapper == null) {
            return;
        }
        if (shutdownInitiated.get()) {
            destroyConnection(storeWrapper);
            return;
        }

        long accountId = mailAuthInfo.getAccountId();
        GenericObjectPool<MailStoreWrapper> pool = poolMap.get(accountId);

        if (pool != null) {
            try {
                storeWrapper.markNotInUse();
                // 如果连接已无效，直接作废，触发销毁与许可释放
                if (!storeWrapper.isValid()) {
                    pool.invalidateObject(storeWrapper);
                } else {
                    pool.returnObject(storeWrapper);
                }
                totalReturnCount.incrementAndGet();

                log.debug("Returned connection {} for account {}", storeWrapper.getConnectionId(), accountId);
            } catch (Exception e) {
                log.error("Failed to return connection {} for account {}: {}", storeWrapper.getConnectionId(), accountId, e.getMessage());
                // 如果归还失败，尝试销毁连接
                destroyConnection(storeWrapper);
            }
        } else {
            log.warn("Pool not found for account {}, destroying connection {}", accountId, storeWrapper.getConnectionId());
            destroyConnection(storeWrapper);
        }
    }

    @Override
    public void returnConnection(MailFolder mailFolder, Long accountId) {
        if (mailFolder != null && mailFolder.getMailStoreWrapper() != null && accountId != null) {
            returnConnection(mailFolder.getMailStoreWrapper(), accountId);
        }
    }


    @Override
    public void returnConnection(MailStoreWrapper storeWrapper, long accountId) {
        if (storeWrapper == null) {
            return;
        }
        if (shutdownInitiated.get()) {
            destroyConnection(storeWrapper);
            return;
        }

        // 从缓存中获取认证信息
        MailAuthInfo mailAuthInfo = authInfoCache.get(accountId);
        if (mailAuthInfo == null) {
            log.warn("No authentication info found for account {}, destroying connection {}", accountId, storeWrapper.getConnectionId());
            destroyConnection(storeWrapper);
            return;
        }

        returnConnection(storeWrapper, mailAuthInfo);
    }

    @Override
    public boolean validateConnection(MailStoreWrapper storeWrapper) {
        if (storeWrapper == null) {
            return false;
        }
        return storeWrapper.isValid();
    }

    @Override
    public void destroyConnection(MailStoreWrapper storeWrapper) {
        if (storeWrapper != null) {
            PermitRef ref = permitMap.remove(storeWrapper.getConnectionId());
            try {
                // 释放分布式许可
                if (ref != null) {
                    globalPermitManager.release(ref.accountId, ref.permitId);
                } else if (!shutdownInitiated.get() && storeWrapper.getPermitId() != null) {
                    // 兜底释放
                    globalPermitManager.release(storeWrapper.getAccountId(), storeWrapper.getPermitId());
                }
            } catch (Exception e) {
                log.warn("释放连接许可失败 connectionId={}: {}", storeWrapper.getConnectionId(), e.getMessage());
            }
            try {
                storeWrapper.close();
                totalDestroyCount.incrementAndGet();
                log.debug("Destroyed connection {}", storeWrapper.getConnectionId());
            } catch (Exception e) {
                log.error("Error closing connection {}: {}", storeWrapper.getConnectionId(), e.getMessage());
            }
        }
    }

    @Override
    public void shutdown() {
        if (!shutdownInitiated.compareAndSet(false, true)) {
            log.info("邮件连接池已进入关闭流程，跳过重复清理");
            return;
        }

        log.info("=== 开始执行邮件连接池优雅停机 ===");
        long startTime = System.currentTimeMillis();
        long timeoutMillis = Math.max(0, poolConfig.getShutdownTimeoutSeconds()) * 1000L;
        long deadline = startTime + timeoutMillis;

        Future<?> currentPreloadFuture = preloadFuture;
        if (currentPreloadFuture != null) {
            currentPreloadFuture.cancel(true);
        }

        // 1. 先关闭定时任务，防止在清理过程中产生新的续约或检查
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdownNow();
            try {
                long remainingMillis = Math.min(500, remainingMillis(deadline));
                if (remainingMillis > 0) {
                    scheduler.awaitTermination(remainingMillis, TimeUnit.MILLISECONDS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // 2. 在总截止时间内等待已借用连接归还。
        waitForActiveConnections(deadline);

        // 3. 连接池关闭与剩余许可释放也受同一个全局截止时间约束。
        closePoolsAndPermits(deadline);

        // 5. 清理其他资源
        poolMap.clear();
        statsMap.clear();
        authInfoCache.clear();

        log.info("=== 邮件连接池优雅停机完成，耗时={}ms ===", System.currentTimeMillis() - startTime);
    }

    /**
     * 等待连接池中的活跃连接归还
     */
    private void waitForActiveConnections(long deadline) {
        int activeConnections = getActiveConnectionCount();
        while (activeConnections > 0 && remainingMillis(deadline) > 0) {
            try {
                Thread.sleep(Math.min(100, remainingMillis(deadline)));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("等待邮件连接归还时被中断，剩余活跃连接数={}", activeConnections);
                return;
            }
            activeConnections = getActiveConnectionCount();
        }
        if (activeConnections > 0) {
            log.warn("邮件连接池等待超时，仍有{}个活跃连接，将继续执行强制清理", activeConnections);
        }
    }

    /**
     * 在全局截止时间内并行关闭连接池并释放剩余许可
     */
    private void closePoolsAndPermits(long deadline) {
        List<Callable<Void>> closeTasks = new ArrayList<>(poolMap.size() + permitMap.size());
        poolMap.forEach((accountId, pool) -> closeTasks.add(() -> {
            try {
                if (!pool.isClosed()) {
                    pool.close();
                }
            } catch (Exception e) {
                log.error("关闭连接池失败 accountId {}: {}", accountId, e.getMessage());
            }
            return null;
        }));
        permitMap.forEach((connectionId, ref) -> closeTasks.add(() -> {
            if (!permitMap.remove(connectionId, ref)) {
                return null;
            }
            try {
                globalPermitManager.release(ref.accountId, ref.permitId);
                log.info("优雅停机：强制释放许可 [账户: {}, PermitId: {}, ConnId: {}]",
                        ref.accountId, ref.permitId, connectionId);
            } catch (Exception e) {
                log.warn("优雅停机：释放许可失败 [账户: {}, PermitId: {}]: {}",
                        ref.accountId, ref.permitId, e.getMessage());
            }
            return null;
        }));
        if (closeTasks.isEmpty()) {
            return;
        }

        long remainingMillis = remainingMillis(deadline);
        if (remainingMillis <= 0) {
            log.warn("邮件连接池已耗尽关闭时间预算，跳过等待物理连接和许可释放");
            return;
        }

        AtomicLong threadIndex = new AtomicLong(0);
        int threadCount = Math.min(closeTasks.size(), 16);
        ExecutorService closeExecutor = Executors.newFixedThreadPool(threadCount, runnable -> {
            Thread thread = new Thread(runnable, "mail-pool-shutdown-" + threadIndex.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
        try {
            List<Future<Void>> futures = closeExecutor.invokeAll(closeTasks, remainingMillis, TimeUnit.MILLISECONDS);
            long timeoutCount = futures.stream().filter(Future::isCancelled).count();
            if (timeoutCount > 0) {
                log.warn("邮件连接池关闭达到截止时间，仍有{}个清理任务未完成", timeoutCount);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("等待邮件连接池清理任务时被中断");
        } finally {
            closeExecutor.shutdownNow();
        }
    }

    /**
     * 统计所有连接池的活跃连接数
     */
    private int getActiveConnectionCount() {
        return poolMap.values().stream().mapToInt(GenericObjectPool::getNumActive).sum();
    }

    /**
     * 获取全局关闭截止时间的剩余毫秒数
     */
    private long remainingMillis(long deadline) {
        return Math.max(0, deadline - System.currentTimeMillis());
    }

    /**
     * 校验连接池是否仍可提供连接
     */
    private void ensureRunning() throws MessagingException {
        if (shutdownInitiated.get()) {
            throw new MessagingException("邮件连接池正在关闭，禁止借用或创建连接");
        }
    }

    @Override
    public void clearPool(Long accountId) {
        GenericObjectPool<MailStoreWrapper> pool = poolMap.remove(accountId);
        if (pool != null) {
            try {
                pool.clear();
                pool.close();
                statsMap.remove(accountId);
                // 清理认证信息缓存
                authInfoCache.remove(accountId);
                log.info("Cleared connection pool for account: {}", accountId);
            } catch (Exception e) {
                log.error("Error clearing pool for account {}: {}", accountId, e.getMessage());
            }
        } else {
            // 即使连接池不存在（可能从未初始化），也应该清理可能存在的认证缓存
            authInfoCache.remove(accountId);
        }
    }

    @Override
    public void invalidateConnection(String accountId, MailStoreWrapper storeWrapper) {
        if (storeWrapper == null) {
            return;
        }

        GenericObjectPool<MailStoreWrapper> pool = poolMap.get(accountId);
        if (pool != null) {
            try {
                pool.invalidateObject(storeWrapper);
                log.debug("Invalidated connection {} for account {}", storeWrapper.getConnectionId(), accountId);
            } catch (Exception e) {
                log.error("Failed to invalidate connection {} for account {}: {}", storeWrapper.getConnectionId(), accountId, e.getMessage());
                // 如果无法通过连接池失效，直接销毁连接
                destroyConnection(storeWrapper);
            }
        } else {
            log.warn("Pool not found for account {}, destroying connection {}", accountId, storeWrapper.getConnectionId());
            destroyConnection(storeWrapper);
        }
    }

    @Override
    public MailFolder getMailFolder(long accountId, String folderFullName) throws MessagingException {
        // 获取或从数据库加载认证信息
        MailAuthInfo mailAuthInfo = getOrLoadAuthInfo(accountId);

        if (mailAuthInfo == null) {
            throw new ServiceException(AdminErrorCode.E16705, accountId);
        }

        // 获取Store连接
        MailStoreWrapper storeWrapper = borrowConnection(accountId);

        if (storeWrapper == null) {
            log.info("No connection found for account {}", accountId);
            return null;
        }

        Store store = storeWrapper.getStore();
        if (store == null || !store.isConnected()) {
            log.warn("Store connection is not available for account: " + accountId);
            return null;
        }
        if (store instanceof IMAPStore imapStore) {
            // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
            imapStore.id(ImapStoreIdMap.STORE_MAP);
        }
        // 获取指定的文件夹
        Folder folder = store.getFolder(folderFullName);
        if (folder == null) {
            throw new MessagingException("Folder not found: " + folderFullName + " for account: " + accountId);
        }

        // 打开文件夹（只读模式）
        if (!folder.isOpen()) {
            folder.open(Folder.READ_ONLY);
        }

        // 创建MailFolder实例并设置当前文件夹
        MailFolder mailFolder = new MailFolder();
        mailFolder.setCurrentFolder(folder);
        mailFolder.setMailStoreWrapper(storeWrapper);
        log.debug("Retrieved folder {} for account {}", folderFullName, accountId);
        return mailFolder;
    }

    @Override
    public <T> T executeWithMailFolder(long accountId, String folderFullName, Function<MailFolder, T> operation) throws MessagingException {
        // 获取或从数据库加载认证信息
        MailAuthInfo mailAuthInfo = getOrLoadAuthInfo(accountId);

        if (mailAuthInfo == null) {
            throw new ServiceException(AdminErrorCode.E16705, accountId);
        }

        // 获取Store连接，如果连接失败直接抛出异常
        MailStoreWrapper storeWrapper = borrowConnection(accountId);

        if (storeWrapper == null) {
            return null;
        }

        try {
            Store store = storeWrapper.getStore();
            if (store == null || !store.isConnected()) {
                throw new MessagingException("Store connection is not available for account: " + accountId);
            }
            if (store instanceof IMAPStore imapStore) {
                // 客户端在登录 IMAP 服务器后，主动向服务器发送一些身份信息（客户端类型、版本、厂商等），帮助服务器识别客户端来源。 如果没有发送，服务器可能会拒绝连接或者限制功能。
                imapStore.id(ImapStoreIdMap.STORE_MAP);
            }
            // 获取指定的文件夹
            Folder folder = store.getFolder(folderFullName);
            if (folder == null) {
                throw new MessagingException("Folder not found: " + folderFullName + " for account: " + accountId);
            }

            // 打开文件夹（只读模式）
            if (!folder.isOpen()) {
                folder.open(Folder.READ_ONLY);
            }

            // 创建MailFolder实例并设置当前文件夹
            MailFolder mailFolder = new MailFolder();
            mailFolder.setCurrentFolder(folder);

            log.debug("Retrieved folder {} for account {}", folderFullName, accountId);

            // 执行操作并返回结果
            return operation.apply(mailFolder);
        } finally {
            // 归还连接到池中（只有在成功获取连接的情况下才归还）
            if (storeWrapper != null) {
                returnConnection(storeWrapper, accountId);
            }
        }
    }

    @Override
    public void setPoolConfig(MailPoolConfig poolConfig) {
        if (poolConfig != null) {
            this.poolConfig = poolConfig;
            log.info("Updated pool configuration: {}", poolConfig);
        }
    }

    /**
     * 获取或从数据库加载认证信息
     *
     * @param accountId 邮箱账号ID
     * @return 邮箱认证信息，如果未找到则返回null
     */
    private MailAuthInfo getOrLoadAuthInfo(long accountId) {
        if (shutdownInitiated.get()) {
            return null;
        }
        // 从缓存中获取认证信息
        MailAuthInfo mailAuthInfo = authInfoCache.get(accountId);

        // 当缓存中没有认证信息时，尝试从数据库获取
        if (mailAuthInfo == null) {
            log.debug("Authentication info not found in cache for account: {}, trying to load from database", accountId);
            try {
                // 从数据库查询同步账号信息
                MailAccountVo accountVo = mailAccountInfoService.getSyncAccountById(accountId);
                if (accountVo != null) {
                    // 转换为MailAuthInfo并缓存
                    mailAuthInfo = mailClientService.convertAndCheckMail(accountVo);
                    authInfoCache.put(accountId, mailAuthInfo);
                    log.info("Successfully loaded authentication info from database for account: {}", accountId);
                } else {
                    log.warn("Account not found or not enabled for sync in database: {}", accountId);
                }
            } catch (Exception e) {
                log.error("Failed to load authentication info from database for account: {}", accountId, e);
            }
        }

        return mailAuthInfo;
    }

    private boolean isAuthenticationFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof AuthenticationFailedException) {
                return true;
            }
            if (current instanceof MessagingException messagingException
                    && messagingException.getNextException() instanceof AuthenticationFailedException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 获取或创建连接池
     */
    private GenericObjectPool<MailStoreWrapper> getOrCreatePool(long accountId, MailAuthInfo mailAuthInfo) {
        if (shutdownInitiated.get()) {
            throw new IllegalStateException("邮件连接池正在关闭，禁止创建新连接池");
        }
        return poolMap.computeIfAbsent(accountId, key -> {
            if (shutdownInitiated.get()) {
                throw new IllegalStateException("邮件连接池正在关闭，禁止创建新连接池");
            }
            log.info("Creating new connection pool for account: {}", key);

            // 创建连接池配置
            GenericObjectPoolConfig<MailStoreWrapper> config = new GenericObjectPoolConfig<>();
            config.setMaxTotal(poolConfig.getMaxTotal(mailAuthInfo.getHost()));
            config.setMaxIdle(poolConfig.getMaxIdle(mailAuthInfo.getHost()));
            config.setMinIdle(poolConfig.getMinIdle(mailAuthInfo.getHost()));
            config.setMaxWaitMillis(poolConfig.getMaxWaitMillis());
            config.setBlockWhenExhausted(poolConfig.isBlockWhenExhausted());
            config.setLifo(poolConfig.isLifo());
            config.setTestOnBorrow(poolConfig.isTestOnBorrow());
            config.setTestOnReturn(poolConfig.isTestOnReturn());
            config.setTestWhileIdle(poolConfig.isTestWhileIdle());
            config.setTimeBetweenEvictionRunsMillis(poolConfig.getTimeBetweenEvictionRunsMillis());
            config.setNumTestsPerEvictionRun(poolConfig.getNumTestsPerEvictionRun());
            config.setMinEvictableIdleTimeMillis(poolConfig.getMinEvictableIdleTimeMillis());

            // 创建连接工厂
            MailStoreFactory factory = new MailStoreFactory(mailAuthInfo, accountId);

            // 创建连接池
            GenericObjectPool<MailStoreWrapper> pool = new GenericObjectPool<>(factory, config);

            // 初始化统计信息
            statsMap.computeIfAbsent(key, id -> {
                MailPoolStats stats = new MailPoolStats();
                stats.setAccountId(id);
                stats.setPoolCreatedTime(LocalDateTime.now());
                stats.setMaxConnections(config.getMaxTotal());
                stats.setMinIdleConnections(config.getMinIdle());
                stats.setHealthy(true);
                stats.setHealthMessage("Pool is healthy");
                log.debug("Initialized stats for new pool: {}", id);
                return stats;
            });


            return pool;
        });
    }


    /**
     * 预热连接池
     */
    private void preloadPool(GenericObjectPool<MailStoreWrapper> pool, long accountId) {
        try {
            int preloadSize = Math.min(poolConfig.getPreloadSize(), poolConfig.getMinIdle());
            for (int i = 0; i < preloadSize; i++) {
                pool.addObject();
            }
            log.info("Preloaded {} connections for account: {}", preloadSize, accountId);
        } catch (Exception e) {
            log.warn("Failed to preload connections for account {}: {}", accountId, e.getMessage());
        }
    }

    /**
     * 更新借用统计信息
     */
    private void updateBorrowStats(long accountId, long borrowTime) {
        MailPoolStats stats = statsMap.get(accountId);
        if (stats != null) {
            stats.setLastActivityTime(LocalDateTime.now());
            stats.setTotalBorrowedConnections(stats.getTotalBorrowedConnections() + 1);

            // 更新平均借用时间
            double currentAvg = stats.getAvgBorrowTime();
            long totalBorrows = stats.getTotalBorrowedConnections();
            stats.setAvgBorrowTime((currentAvg * (totalBorrows - 1) + borrowTime) / totalBorrows);

            // 更新最大借用时间
            if (borrowTime > stats.getMaxBorrowTime()) {
                stats.setMaxBorrowTime(borrowTime);
            }
        }
    }

    /**
     * 清理过期连接
     */
    private void cleanupExpiredConnections() {
        try {
            poolMap.forEach((accountId, pool) -> {
                try {
                    // 记录清理前的统计信息
                    long beforeDestroyedCount = pool.getDestroyedCount();

                    // 触发连接池的清理机制
                    pool.evict();

                    // 更新统计信息
                    updateStatsAfterEviction(accountId, pool, beforeDestroyedCount);

                } catch (Exception e) {
                    log.warn("Error during connection cleanup for account {}: {}", accountId, e.getMessage());
                }
            });
        } catch (Exception e) {
            log.error("Error during scheduled connection cleanup: {}", e.getMessage());
        }
    }

    /**
     * 在连接池清理后更新统计信息
     */
    private void updateStatsAfterEviction(long accountId, GenericObjectPool<MailStoreWrapper> pool, long beforeDestroyedCount) {
        try {
            // 确保统计信息对象存在
            MailPoolStats stats = statsMap.computeIfAbsent(accountId, key -> {
                MailPoolStats newStats = new MailPoolStats();
                newStats.setAccountId(key);
                newStats.setPoolCreatedTime(LocalDateTime.now());
                newStats.setMaxConnections(pool.getMaxTotal());
                newStats.setMinIdleConnections(pool.getMinIdle());
                newStats.setHealthy(true);
                newStats.setHealthMessage("Pool is healthy");
                log.info("Created new stats object for account: {}", key);
                return newStats;
            });

            // 更新统计数据
            stats.setActiveConnections(pool.getNumActive());
            stats.setIdleConnections(pool.getNumIdle());
            stats.setTotalCreatedConnections(pool.getCreatedCount());
            stats.setTotalDestroyedConnections(pool.getDestroyedCount());
            stats.setTotalReturnedConnections(pool.getReturnedCount());

            // 计算本次清理销毁的连接数
            long destroyedInThisEviction = pool.getDestroyedCount() - beforeDestroyedCount;

            // 健康检查
            boolean healthy = pool.getNumActive() < pool.getMaxTotal() * 0.9;
            stats.setHealthy(healthy);
            stats.setHealthMessage(healthy ? "Pool is healthy" : "Pool usage is high");

            if (destroyedInThisEviction > 0) {
                log.debug("连接池清理完成 [{}] - 本次销毁: {}, 活跃: {}/{}, 空闲: {}, 总销毁: {}, 健康状态: {}", accountId, destroyedInThisEviction, stats.getActiveConnections(),
                        stats.getMaxConnections(), stats.getIdleConnections(), stats.getTotalDestroyedConnections(), stats.isHealthy() ? "正常" : "异常");
            }
        } catch (Exception e) {
            log.error("更新连接池清理后统计信息失败 [{}]: {}", accountId, e.getMessage(), e);
        }
    }

    /**
     * 收集统计信息
     */
    private void collectStats() {
        try {
            log.debug("开始执行连接池统计信息收集任务");

            if (poolMap.isEmpty()) {
                log.debug("当前没有活跃的连接池");
                return;
            }

            log.debug("收集连接池统计信息，当前连接池数量: {}", poolMap.size());

            poolMap.forEach((accountId, pool) -> {
                MailPoolStats stats = statsMap.get(accountId);
                if (stats != null) {
                    // 更新统计数据
                    stats.setActiveConnections(pool.getNumActive());
                    stats.setIdleConnections(pool.getNumIdle());
                    stats.setMaxConnections(pool.getMaxTotal());
                    stats.setMinIdleConnections(pool.getMinIdle());
                    stats.setTotalCreatedConnections(pool.getCreatedCount());
                    stats.setTotalDestroyedConnections(pool.getDestroyedCount());
                    stats.setTotalReturnedConnections(pool.getReturnedCount());

                    // 健康检查
                    boolean healthy = pool.getNumActive() < pool.getMaxTotal() * 0.9;
                    stats.setHealthy(healthy);
                    stats.setHealthMessage(healthy ? "Pool is healthy" : "Pool usage is high");

                    log.debug("连接池统计 [{}] - 活跃: {}/{}, 空闲: {}, 总创建: {}, 总销毁: {}, 健康状态: {}", accountId, stats.getActiveConnections(), stats.getMaxConnections(),
                            stats.getIdleConnections(), stats.getTotalCreatedConnections(), stats.getTotalDestroyedConnections(), stats.isHealthy() ? "正常" : "异常");
                } else {
                    log.warn("连接池 [{}] 的统计信息对象为空，尝试重新初始化", accountId);
                }
            });

            log.debug("连接池统计信息收集任务完成");
        } catch (Exception e) {
            log.error("连接池统计信息收集过程中发生错误: {}", e.getMessage(), e);
        }
    }

    /**
     * 输出监控信息
     */
    private void outputMonitoringInfo() {
        try {
            // 先刷新采集数据，避免输出滞后
            collectStats();
            if (poolMap.isEmpty()) {
                log.info("=== 邮件连接池监控报告 ===");
                log.info("报告时间: {}", LocalDateTime.now());
                log.info("当前没有活跃的连接池");
                log.info("认证信息缓存: {} 个账户", authInfoCache.size());
                log.info("全局统计 - 总借用: {}, 总归还: {}, 总创建: {}, 总销毁: {}", totalBorrowCount.get(), totalReturnCount.get(), totalCreateCount.get(), totalDestroyCount.get());

                if (!authInfoCache.isEmpty()) {
                    log.info("缓存的邮件账户ID: {}", authInfoCache.keySet());
                }
                log.info("=== 监控报告结束 ===");
                return;
            }

            StringBuilder report = new StringBuilder();
            report.append("\n=== 邮件连接池监控报告 ===\n");
            report.append("报告时间: ").append(LocalDateTime.now()).append("\n");
            report.append("连接池总数: ").append(poolMap.size()).append("\n");
            report.append("认证信息缓存: ").append(authInfoCache.size()).append(" 个账户\n");

            // 全局统计
            report.append("\n全局统计:\n");
            report.append("  总借用: ").append(totalBorrowCount.get()).append("\n");
            report.append("  总归还: ").append(totalReturnCount.get()).append("\n");
            report.append("  总创建: ").append(totalCreateCount.get()).append("\n");
            report.append("  总销毁: ").append(totalDestroyCount.get()).append("\n");

            // 各连接池信息
            report.append("\n连接池状态:\n");
            poolMap.forEach((accountId, pool) -> {
                MailPoolStats stats = statsMap.get(accountId);
                if (stats != null) {
                    report.append("  ").append(accountId).append(": ");
                    report.append("活跃 ").append(stats.getActiveConnections()).append("/").append(stats.getMaxConnections());
                    report.append(", 空闲 ").append(stats.getIdleConnections());
                    report.append(", 创建 ").append(stats.getTotalCreatedConnections());
                    report.append(", 健康状态: ").append(stats.isHealthy() ? "正常" : "异常");
                    report.append("\n");
                }
            });

            report.append("=== 监控报告结束 ===");
            log.info(report.toString());

        } catch (Exception e) {
            log.error("输出详细监控信息失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 异步预加载authInfoCache和连接池
     * 在项目启动后异步初始化所有账户的认证信息缓存并创建连接池
     */
    private void preloadAuthInfoCache() {
        if (shutdownInitiated.get()) {
            return;
        }
        long startTime = System.currentTimeMillis();
        log.info("开始异步预加载authInfoCache和连接池...");

        try {
            // 1. 查询数据库阶段
            long dbQueryStartTime = System.currentTimeMillis();
            List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllSyncAccount();
            long dbQueryTime = System.currentTimeMillis() - dbQueryStartTime;
            log.info("数据库查询完成，耗时: {}ms，查询到{}个同步账户", dbQueryTime, mailAccountVos.size());

            if (mailAccountVos.isEmpty()) {
                log.info("没有找到需要同步的邮箱账户，预加载完成");
                return;
            }

            int loadedCount = 0;
            int poolCreatedCount = 0;
            long totalConvertTime = 0;
            long totalPoolCreateTime = 0;
            long maxSingleAccountTime = 0;
            String slowestAccount = "";

            // 用于记录每个账户的详细信息
            List<String> accountDetails = new ArrayList<>();

            // 2. 处理每个账户
            for (MailAccountVo accountVo : mailAccountVos) {
                if (shutdownInitiated.get() || Thread.currentThread().isInterrupted()) {
                    log.info("邮件连接池预加载因停机而提前结束");
                    break;
                }
                long accountStartTime = System.currentTimeMillis();
                try {
                    // 2.1 转换和检查邮件账户信息
                    long convertStartTime = System.currentTimeMillis();
                    MailAuthInfo mailAuthInfo = mailClientService.convertAndCheckMail(accountVo);
                    long convertTime = System.currentTimeMillis() - convertStartTime;
                    totalConvertTime += convertTime;

                    // 2.2 缓存认证信息
                    authInfoCache.put(accountVo.getAccountId(), mailAuthInfo);
                    loadedCount++;

                    // 2.3 创建连接池并预热
                    long poolCreateStartTime = System.currentTimeMillis();
                    long accountId = mailAuthInfo.getAccountId();
                    GenericObjectPool<MailStoreWrapper> pool = getOrCreatePool(accountId, mailAuthInfo);

                    // 预热连接池
                    if (poolConfig.isPreloadEnabled()) {
                        preloadPool(pool, accountId);
                    }

                    long poolCreateTime = System.currentTimeMillis() - poolCreateStartTime;
                    totalPoolCreateTime += poolCreateTime;

                    if (pool != null) {
                        poolCreatedCount++;
                        log.debug("已创建连接池: accountId={}, accountNo={}, accountId={}, 耗时: {}ms", accountVo.getAccountId(), accountVo.getAccountNo(), accountId, poolCreateTime);
                    }

                    long accountTotalTime = System.currentTimeMillis() - accountStartTime;
                    if (accountTotalTime > maxSingleAccountTime) {
                        maxSingleAccountTime = accountTotalTime;
                        slowestAccount = accountVo.getAccountNo();
                    }

                    // 记录账户详细信息
                    String accountDetail =
                            String.format("账户[ID:%d, 邮箱:%s] - 总耗时:%dms (转换:%dms, 连接池:%dms)", accountVo.getAccountId(), accountVo.getAccountNo(), accountTotalTime, convertTime,
                                    poolCreateTime);
                    accountDetails.add(accountDetail);

                    log.debug("已缓存账户认证信息: accountId={}, accountNo={}, 转换耗时: {}ms, 连接池创建耗时: {}ms, 总耗时: {}ms", accountVo.getAccountId(), accountVo.getAccountNo(), convertTime,
                            poolCreateTime, accountTotalTime);

                } catch (Exception e) {
                    long accountTotalTime = System.currentTimeMillis() - accountStartTime;

                    // 记录失败账户的详细信息
                    String failedAccountDetail = String.format("账户[ID:%d, 邮箱:%s] - 失败耗时:%dms (错误:%s)", accountVo.getAccountId(), accountVo.getAccountNo(), accountTotalTime, e.getMessage());
                    accountDetails.add(failedAccountDetail);

                    log.error("预加载账户认证信息和连接池失败: accountId={}, accountNo={}, 耗时: {}ms, error={}", accountVo.getAccountId(), accountVo.getAccountNo(), accountTotalTime, e.getMessage());
                }
            }

            long totalTime = System.currentTimeMillis() - startTime;
            double avgTimePerAccount = (double) totalTime / mailAccountVos.size();

            log.info("authInfoCache和连接池异步预加载完成！");
            log.info("=== 预加载性能统计 ===");
            log.info("总耗时: {}ms", totalTime);
            log.info("数据库查询耗时: {}ms (占比: {}%)", dbQueryTime, String.format("%.1f", totalTime > 0 ? (double) dbQueryTime / totalTime * 100 : 0));
            log.info("账户转换总耗时: {}ms (占比: {}%)", totalConvertTime, String.format("%.1f", totalTime > 0 ? (double) totalConvertTime / totalTime * 100 : 0));
            log.info("连接池创建总耗时: {}ms (占比: {}%)", totalPoolCreateTime, String.format("%.1f", totalTime > 0 ? (double) totalPoolCreateTime / totalTime * 100 : 0));
            log.info("平均每个账户处理耗时: {}ms", String.format("%.1f", avgTimePerAccount));
            log.info("最慢的账户: {} (耗时: {}ms)", slowestAccount, maxSingleAccountTime);
            log.info("成功加载: {}个账户, 创建: {}个连接池, 总共: {}个账户", loadedCount, poolCreatedCount, mailAccountVos.size());

            // 输出每个账户的详细信息
            log.info("=== 各账户详细耗时统计 ===");
            for (String detail : accountDetails) {
                log.info(detail);
            }

        } catch (Exception e) {
            long totalTime = System.currentTimeMillis() - startTime;
            log.error("预加载authInfoCache和连接池失败，耗时: {}ms, error: {}", totalTime, e.getMessage(), e);
        }
    }

    public ConcurrentHashMap<Long, MailPoolStats> getStatsMap() {
        collectStats();
        return statsMap;
    }

    @Override
    public Map<Long, MailPoolStats> getStats() {
        return getStatsMap();
    }

    private void renewPermits() {
        long lease = poolConfig.getPermitLeaseMinutes();
        permitMap.forEach((connId, ref) -> {
            try {
                globalPermitManager.renew(ref.accountId, ref.permitId, lease, TimeUnit.MINUTES);
            } catch (Exception e) {
                log.debug("Permit renew failed connId={} brand={} err={}", connId, ref.accountId, e.getMessage());
            }
        });
    }

    private static class PermitRef {
        final Long accountId;
        final String permitId;

        PermitRef(Long accountId, String permitId) {
            this.accountId = accountId;
            this.permitId = permitId;
        }
    }

    /**
     * 连接工厂类
     */
    private class MailStoreFactory extends BasePooledObjectFactory<MailStoreWrapper> {
        private final MailAuthInfo mailAuthInfo;
        private final long accountId;

        MailStoreFactory(MailAuthInfo mailAuthInfo, long accountId) {
            this.mailAuthInfo = mailAuthInfo;
            this.accountId = accountId;
        }

        @Override
        public MailStoreWrapper create() throws Exception {
            ensureRunning();
            log.debug("Creating new Store connection for account: {}", accountId);
            Long id = mailAuthInfo.getAccountId();
            String brand = mailAuthInfo.getHost();
            String permitId = null;
            // 在创建真实连接前尝试获取全局许可
            int globalLimit = poolConfig.getMaxTotal(brand);
            globalPermitManager.ensureCapacity(id, globalLimit);
            try {
                permitId = globalPermitManager.acquire(id, poolConfig.getMaxWaitMillis(), TimeUnit.MILLISECONDS, poolConfig.getPermitLeaseMinutes(), TimeUnit.MINUTES);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new MessagingException("Interrupted while acquiring global permit for id " + id, ie);
            }
            if (permitId == null) {
                throw new MessagingException("Global max connections reached for id: " + id);
            }

            if (shutdownInitiated.get()) {
                globalPermitManager.release(id, permitId);
                throw new MessagingException("邮件连接池正在关闭，取消创建邮件连接");
            }

            Properties props = MailSessionUtil.getProps(mailAuthInfo);
            Session session = Session.getInstance(props);
            Store store = session.getStore(mailAuthInfo.getProtocol());

            // 连接邮箱服务器
            try {
                store.connect(mailAuthInfo.getUser(), mailAuthInfo.getAuthCode());
            } catch (Exception e) {
                // 连接失败时释放许可
                globalPermitManager.release(id, permitId);
                throw e;
            }

            MailStoreWrapper wrapper = new MailStoreWrapper(store, id);
            wrapper.setBrand(brand);
            wrapper.setPermitId(permitId);
            permitMap.put(wrapper.getConnectionId(), new PermitRef(id, permitId));
            totalCreateCount.incrementAndGet();

            log.debug("Created new connection {} for account {}", wrapper.getConnectionId(), id);

            return wrapper;
        }

        @Override
        public PooledObject<MailStoreWrapper> wrap(MailStoreWrapper wrapper) {
            return new DefaultPooledObject<>(wrapper);
        }

        @Override
        public boolean validateObject(PooledObject<MailStoreWrapper> p) {
            MailStoreWrapper wrapper = p.getObject();
            return wrapper != null && wrapper.isValid();
        }

        @Override
        public void destroyObject(PooledObject<MailStoreWrapper> p) {
            MailStoreWrapper wrapper = p.getObject();
            if (wrapper != null) {
                // 1. 尝试从本地 Map 中移除
                // 如果移除成功，说明该许可还未被 shutdown 逻辑处理，需要我们来释放
                // 如果移除失败（返回null），说明可能已经被 shutdown 逻辑清理过了
                PermitRef ref = permitMap.remove(wrapper.getConnectionId());

                if (ref != null) {
                    try {
                        globalPermitManager.release(ref.accountId, ref.permitId);
                    } catch (Exception e) {
                        log.warn("销毁对象时释放许可失败: {}", e.getMessage());
                    }
                } else if (!shutdownInitiated.get()) {
                    // 双重检查：如果 wrapper 里有 permitId 但 map 里没有，说明可能状态不一致，
                    // 保险起见尝试根据 wrapper 里的信息释放一下，或者忽略
                    String pid = wrapper.getPermitId();
                    if (pid != null) {
                        try {
                            globalPermitManager.release(accountId, pid);
                        } catch (Exception e) {
                            // 忽略，可能是重复释放
                        }
                    }
                }

                // 关闭物理连接
                try {
                    wrapper.close();
                } catch (Exception e) {
                    log.warn("关闭Store物理连接失败: {}", e.getMessage());
                }

                totalDestroyCount.incrementAndGet();
                log.debug("Destroyed connection {} for account {}", wrapper.getConnectionId(), accountId);
            }
        }
    }
}
