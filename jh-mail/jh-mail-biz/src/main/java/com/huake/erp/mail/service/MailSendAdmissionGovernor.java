package com.huake.erp.mail.service;

import com.huake.erp.mail.config.MailSendAdmissionProperties;
import com.huake.erp.mail.enums.MailSendAdmissionReason;
import com.huake.erp.mail.enums.MailSendTrafficClass;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Pod 本地邮件发送容量保护器。
 * <p>
 * HIGH 永不被容量保护阻塞；LOW 同时受完整链并发、真实 SMTP attempt 滑窗、
 * 令牌桶和系统负载保护；BYPASS 只观测活跃 attempt，不进入业务发送滑窗。
 * 所有状态均为 Pod 本地状态，跨 Pod 的任务互斥与幂等仍由数据库状态机负责。
 *
 * @author Codex
 * @since 2026-07-16
 */
@Component
public class MailSendAdmissionGovernor {

    private static final Path CGROUP_V2_CURRENT = Path.of("/sys/fs/cgroup/memory.current");
    private static final Path CGROUP_V2_MAX = Path.of("/sys/fs/cgroup/memory.max");
    private static final Path CGROUP_V1_USAGE = Path.of("/sys/fs/cgroup/memory/memory.usage_in_bytes");
    private static final Path CGROUP_V1_LIMIT = Path.of("/sys/fs/cgroup/memory/memory.limit_in_bytes");
    private static final double UNAVAILABLE_RATIO = -1.0D;

    private final MailSendAdmissionProperties properties;
    private final LongSupplier nanoTime;
    private final Supplier<LoadSample> loadProbe;
    private final long startupNanos;
    private final Semaphore lowChainSemaphore;
    private final Object rateLock = new Object();
    private final Object healthLock = new Object();
    private final Deque<Long> businessAttemptNanos = new ArrayDeque<>();
    private final AtomicInteger activeTotal = new AtomicInteger();
    private final AtomicInteger activeHigh = new AtomicInteger();
    private final AtomicInteger activeLow = new AtomicInteger();
    private final AtomicInteger activeBypass = new AtomicInteger();
    private final AtomicInteger activeLowChains = new AtomicInteger();
    private final LongAdder totalHighAttempts = new LongAdder();
    private final LongAdder totalLowAttempts = new LongAdder();
    private final LongAdder totalBypassAttempts = new LongAdder();
    private final LongAdder totalLowDeferred = new LongAdder();
    private final Map<MailSendAdmissionReason, LongAdder> deferredByReason =
            new EnumMap<>(MailSendAdmissionReason.class);

    private double availableTokens;
    private long lastRefillNanos;
    private volatile long lastHealthSampleNanos = -1L;
    private volatile long recoveryHealthySinceNanos = -1L;
    private volatile HealthState healthState = HealthState.initial();

    /**
     * Spring 生产构造器。
     *
     * @param properties 容量保护配置
     */
    @Autowired
    public MailSendAdmissionGovernor(MailSendAdmissionProperties properties) {
        this(properties, System::nanoTime, MailSendAdmissionGovernor::readSystemLoad);
    }

    MailSendAdmissionGovernor(MailSendAdmissionProperties properties, LongSupplier nanoTime,
                              Supplier<LoadSample> loadProbe) {
        this.properties = properties;
        this.nanoTime = nanoTime;
        this.loadProbe = loadProbe;
        this.startupNanos = nanoTime.getAsLong();
        this.lastRefillNanos = startupNanos;
        this.lowChainSemaphore = new Semaphore(Math.max(1, properties.getLowMaxConcurrency()), true);
        this.availableTokens = properties.getWarmupSeconds() <= 0L ? tokenCapacity() : 0.0D;
        for (MailSendAdmissionReason reason : MailSendAdmissionReason.values()) {
            deferredByReason.put(reason, new LongAdder());
        }
    }

    /**
     * 尝试获取 LOW 完整发送链许可。该操作不消费 attempt 令牌。
     *
     * @return 获取成功或携带拒绝原因的许可
     */
    public LowChainPermit tryAcquireLowChain() {
        if (!properties.isEnabled()) {
            activeLowChains.incrementAndGet();
            return LowChainPermit.acquired(this, false);
        }
        if (!lowChainSemaphore.tryAcquire()) {
            return rejectedLowChain(MailSendAdmissionReason.LOW_CONCURRENCY_LIMIT, 1000L);
        }
        Evaluation evaluation = evaluateLow(nanoTime.getAsLong(), false);
        if (!evaluation.isAdmissible()) {
            lowChainSemaphore.release();
            return rejectedLowChain(evaluation.getReason(), evaluation.getRetryAfterMillis());
        }
        activeLowChains.incrementAndGet();
        return LowChainPermit.acquired(this, true);
    }

    /**
     * 开始一次真实 SMTP attempt。
     * <p>
     * HIGH/BYPASS 始终成功；LOW 为非阻塞准入，失败时调用方不得触碰 SMTP。
     *
     * @param trafficClass 流量分类，空值按 HIGH
     * @return attempt 许可
     */
    public PhysicalAttemptPermit tryAcquirePhysicalAttempt(MailSendTrafficClass trafficClass) {
        MailSendTrafficClass normalized = MailSendTrafficClass.defaultHigh(trafficClass);
        long nowNanos = nanoTime.getAsLong();
        if (normalized == MailSendTrafficClass.LOW && properties.isEnabled()) {
            Evaluation healthEvaluation = evaluateHealth(nowNanos);
            if (!healthEvaluation.isAdmissible()) {
                return rejectedPhysicalAttempt(healthEvaluation.getReason(), healthEvaluation.getRetryAfterMillis());
            }
            Evaluation rateEvaluation = acquireLowRateSlot(nowNanos);
            if (!rateEvaluation.isAdmissible()) {
                return rejectedPhysicalAttempt(rateEvaluation.getReason(), rateEvaluation.getRetryAfterMillis());
            }
        } else if (normalized != MailSendTrafficClass.BYPASS) {
            recordBusinessAttempt(nowNanos);
        }
        incrementActive(normalized);
        incrementAttemptTotal(normalized);
        return PhysicalAttemptPermit.acquired(this, normalized);
    }

    /**
     * 当前 LOW 是否可准入。只做预检，不占用并发或 attempt 令牌。
     *
     * @return true 表示当前可尝试发送
     */
    public boolean isLowAdmissible() {
        return reason() == MailSendAdmissionReason.NONE;
    }

    /**
     * 当前 LOW 首要拒绝原因。
     *
     * @return 拒绝原因，可发送时为 NONE
     */
    public MailSendAdmissionReason reason() {
        if (!properties.isEnabled()) {
            return MailSendAdmissionReason.NONE;
        }
        if (lowChainSemaphore.availablePermits() <= 0 || activeLow.get() >= lowConcurrencyLimit()) {
            return MailSendAdmissionReason.LOW_CONCURRENCY_LIMIT;
        }
        return evaluateLow(nanoTime.getAsLong(), false).getReason();
    }

    /**
     * 获取供调度器心跳和监控使用的只读快照。
     *
     * @return Pod 本地容量快照
     */
    public Snapshot snapshot() {
        long nowNanos = nanoTime.getAsLong();
        HealthState currentHealth = sampleHealth(nowNanos);
        int windowAttempts;
        int effectiveWindowLimit;
        double tokens;
        synchronized (rateLock) {
            evictExpiredAttempts(nowNanos);
            refillTokens(nowNanos);
            windowAttempts = businessAttemptNanos.size();
            effectiveWindowLimit = effectiveWindowLimit(nowNanos);
            tokens = availableTokens;
        }
        MailSendAdmissionReason currentReason = reason();
        return new Snapshot(this, currentHealth, currentReason, windowAttempts,
                effectiveWindowLimit, tokens, deferredCounts());
    }

    private Evaluation evaluateLow(long nowNanos, boolean includePhysicalConcurrency) {
        if (includePhysicalConcurrency && activeLow.get() >= lowConcurrencyLimit()) {
            return Evaluation.rejected(MailSendAdmissionReason.LOW_CONCURRENCY_LIMIT, 1000L);
        }
        Evaluation healthEvaluation = evaluateHealth(nowNanos);
        if (!healthEvaluation.isAdmissible()) {
            return healthEvaluation;
        }
        synchronized (rateLock) {
            evictExpiredAttempts(nowNanos);
            refillTokens(nowNanos);
            Evaluation windowEvaluation = evaluateWindowLocked(nowNanos);
            if (!windowEvaluation.isAdmissible()) {
                return windowEvaluation;
            }
            if (availableTokens < 1.0D) {
                return Evaluation.rejected(MailSendAdmissionReason.TOKEN_BUCKET_EMPTY,
                        tokenRetryAfterMillis());
            }
        }
        return Evaluation.admitted();
    }

    private Evaluation evaluateHealth(long nowNanos) {
        HealthState current = sampleHealth(nowNanos);
        if (current.isCpuOverloaded()) {
            return Evaluation.rejected(MailSendAdmissionReason.CPU_OVERLOADED, healthRetryAfterMillis());
        }
        if (current.isHeapOverloaded()) {
            return Evaluation.rejected(MailSendAdmissionReason.HEAP_OVERLOADED, healthRetryAfterMillis());
        }
        if (current.isContainerMemoryOverloaded()) {
            return Evaluation.rejected(MailSendAdmissionReason.CONTAINER_MEMORY_OVERLOADED,
                    healthRetryAfterMillis());
        }
        return Evaluation.admitted();
    }

    private Evaluation acquireLowRateSlot(long nowNanos) {
        synchronized (rateLock) {
            if (activeLow.get() >= lowConcurrencyLimit()) {
                return Evaluation.rejected(MailSendAdmissionReason.LOW_CONCURRENCY_LIMIT, 1000L);
            }
            evictExpiredAttempts(nowNanos);
            refillTokens(nowNanos);
            Evaluation windowEvaluation = evaluateWindowLocked(nowNanos);
            if (!windowEvaluation.isAdmissible()) {
                return windowEvaluation;
            }
            if (availableTokens < 1.0D) {
                return Evaluation.rejected(MailSendAdmissionReason.TOKEN_BUCKET_EMPTY,
                        tokenRetryAfterMillis());
            }
            availableTokens -= 1.0D;
            businessAttemptNanos.addLast(nowNanos);
            return Evaluation.admitted();
        }
    }

    private Evaluation evaluateWindowLocked(long nowNanos) {
        int limit = effectiveWindowLimit(nowNanos);
        if (limit <= 0 || businessAttemptNanos.size() >= limit) {
            if (isWarmingUp(nowNanos)) {
                return Evaluation.rejected(MailSendAdmissionReason.WARMING_UP,
                        warmupRetryAfterMillis(nowNanos));
            }
            return Evaluation.rejected(MailSendAdmissionReason.ATTEMPT_WINDOW_LIMIT,
                    windowRetryAfterMillis(nowNanos));
        }
        return Evaluation.admitted();
    }

    private void recordBusinessAttempt(long nowNanos) {
        synchronized (rateLock) {
            evictExpiredAttempts(nowNanos);
            businessAttemptNanos.addLast(nowNanos);
        }
    }

    private void evictExpiredAttempts(long nowNanos) {
        long windowNanos = TimeUnit.SECONDS.toNanos(Math.max(1L, properties.getAttemptWindowSeconds()));
        long threshold = nowNanos - windowNanos;
        while (!businessAttemptNanos.isEmpty() && businessAttemptNanos.peekFirst() <= threshold) {
            businessAttemptNanos.removeFirst();
        }
    }

    private void refillTokens(long nowNanos) {
        if (nowNanos <= lastRefillNanos) {
            return;
        }
        double elapsedSeconds = (nowNanos - lastRefillNanos) / 1_000_000_000.0D;
        double refillRate = Math.max(0.0D, properties.getTokenRefillPerSecond());
        availableTokens = Math.min(tokenCapacity(), availableTokens + elapsedSeconds * refillRate);
        lastRefillNanos = nowNanos;
    }

    private int effectiveWindowLimit(long nowNanos) {
        int configuredLimit = Math.max(1, properties.getAttemptWindowLimit());
        long warmupNanos = warmupNanos();
        if (warmupNanos <= 0L) {
            return configuredLimit;
        }
        long elapsed = Math.max(0L, nowNanos - startupNanos);
        if (elapsed >= warmupNanos) {
            return configuredLimit;
        }
        return (int) Math.floor((double) configuredLimit * elapsed / warmupNanos);
    }

    private boolean isWarmingUp(long nowNanos) {
        return warmupNanos() > 0L && nowNanos - startupNanos < warmupNanos();
    }

    private long warmupRetryAfterMillis(long nowNanos) {
        int limit = Math.max(1, properties.getAttemptWindowLimit());
        long nanosPerStep = Math.max(1L, warmupNanos() / limit);
        long elapsed = Math.max(0L, nowNanos - startupNanos);
        long nextStep = (elapsed / nanosPerStep + 1L) * nanosPerStep;
        return Math.max(1L, TimeUnit.NANOSECONDS.toMillis(nextStep - elapsed));
    }

    private long windowRetryAfterMillis(long nowNanos) {
        if (businessAttemptNanos.isEmpty()) {
            return 1000L;
        }
        long windowNanos = TimeUnit.SECONDS.toNanos(Math.max(1L, properties.getAttemptWindowSeconds()));
        long remaining = businessAttemptNanos.peekFirst() + windowNanos - nowNanos;
        return Math.max(1L, TimeUnit.NANOSECONDS.toMillis(Math.max(1L, remaining)));
    }

    private long tokenRetryAfterMillis() {
        double refillRate = properties.getTokenRefillPerSecond();
        if (refillRate <= 0.0D) {
            return TimeUnit.SECONDS.toMillis(Math.max(1L, properties.getAttemptWindowSeconds()));
        }
        return Math.max(1L, (long) Math.ceil((1.0D - availableTokens) / refillRate * 1000.0D));
    }

    private HealthState sampleHealth(long nowNanos) {
        long sampleIntervalNanos = TimeUnit.MILLISECONDS.toNanos(
                Math.max(1L, properties.getHealthSampleIntervalMillis()));
        long sampledAt = lastHealthSampleNanos;
        if (sampledAt >= 0L && nowNanos - sampledAt < sampleIntervalNanos) {
            return healthState;
        }
        synchronized (healthLock) {
            sampledAt = lastHealthSampleNanos;
            if (sampledAt >= 0L && nowNanos - sampledAt < sampleIntervalNanos) {
                return healthState;
            }
            LoadSample sample = safeLoadSample();
            HealthState previous = healthState;
            boolean cpuOverloaded = updateHysteresis(previous.isCpuOverloaded(), sample.getCpuRatio(),
                    properties.getCpuHighWatermark(), properties.getCpuLowWatermark());
            boolean heapOverloaded = updateHysteresis(previous.isHeapOverloaded(), sample.getHeapRatio(),
                    properties.getHeapHighWatermark(), properties.getHeapLowWatermark());
            boolean memoryOverloaded = updateHysteresis(previous.isContainerMemoryOverloaded(),
                    sample.getContainerMemoryRatio(), properties.getContainerMemoryHighWatermark(),
                    properties.getContainerMemoryLowWatermark());
            boolean previouslyOverloaded = isOverloaded(previous);
            boolean currentlyOverloaded = cpuOverloaded || heapOverloaded || memoryOverloaded;
            long recoveryNanos = TimeUnit.SECONDS.toNanos(
                    Math.max(0L, properties.getRecoveryHealthySeconds()));
            if (currentlyOverloaded) {
                recoveryHealthySinceNanos = -1L;
            } else if (previouslyOverloaded && recoveryNanos > 0L) {
                if (recoveryHealthySinceNanos < 0L) {
                    recoveryHealthySinceNanos = nowNanos;
                }
                if (nowNanos - recoveryHealthySinceNanos < recoveryNanos) {
                    cpuOverloaded = previous.isCpuOverloaded();
                    heapOverloaded = previous.isHeapOverloaded();
                    memoryOverloaded = previous.isContainerMemoryOverloaded();
                } else {
                    recoveryHealthySinceNanos = -1L;
                }
            }
            healthState = new HealthState(sample.getCpuRatio(), sample.getHeapRatio(),
                    sample.getContainerMemoryRatio(), cpuOverloaded, heapOverloaded, memoryOverloaded);
            lastHealthSampleNanos = nowNanos;
            return healthState;
        }
    }

    private LoadSample safeLoadSample() {
        try {
            LoadSample sample = loadProbe.get();
            return sample == null ? LoadSample.unavailable() : sample;
        } catch (RuntimeException ignored) {
            return LoadSample.unavailable();
        }
    }

    private boolean updateHysteresis(boolean overloaded, double ratio, double high, double low) {
        if (ratio < 0.0D) {
            return overloaded;
        }
        double normalizedHigh = Math.max(0.0D, high);
        double normalizedLow = Math.min(normalizedHigh, Math.max(0.0D, low));
        return overloaded ? ratio > normalizedLow : ratio >= normalizedHigh;
    }

    private boolean isOverloaded(HealthState state) {
        return state.isCpuOverloaded() || state.isHeapOverloaded()
                || state.isContainerMemoryOverloaded();
    }

    private LowChainPermit rejectedLowChain(MailSendAdmissionReason reason, long retryAfterMillis) {
        recordDeferred(reason);
        return LowChainPermit.rejected(reason, retryAfterMillis);
    }

    private PhysicalAttemptPermit rejectedPhysicalAttempt(MailSendAdmissionReason reason,
                                                           long retryAfterMillis) {
        recordDeferred(reason);
        return PhysicalAttemptPermit.rejected(reason, retryAfterMillis);
    }

    private void recordDeferred(MailSendAdmissionReason reason) {
        totalLowDeferred.increment();
        LongAdder counter = deferredByReason.get(reason);
        if (counter != null) {
            counter.increment();
        }
    }

    private Map<MailSendAdmissionReason, Long> deferredCounts() {
        Map<MailSendAdmissionReason, Long> result = new EnumMap<>(MailSendAdmissionReason.class);
        deferredByReason.forEach((reason, counter) -> result.put(reason, counter.sum()));
        return result;
    }

    private void incrementActive(MailSendTrafficClass trafficClass) {
        activeTotal.incrementAndGet();
        activeCounter(trafficClass).incrementAndGet();
    }

    private void decrementActive(MailSendTrafficClass trafficClass) {
        activeCounter(trafficClass).decrementAndGet();
        activeTotal.decrementAndGet();
    }

    private AtomicInteger activeCounter(MailSendTrafficClass trafficClass) {
        if (trafficClass == MailSendTrafficClass.LOW) {
            return activeLow;
        }
        if (trafficClass == MailSendTrafficClass.BYPASS) {
            return activeBypass;
        }
        return activeHigh;
    }

    private void incrementAttemptTotal(MailSendTrafficClass trafficClass) {
        if (trafficClass == MailSendTrafficClass.LOW) {
            totalLowAttempts.increment();
        } else if (trafficClass == MailSendTrafficClass.BYPASS) {
            totalBypassAttempts.increment();
        } else {
            totalHighAttempts.increment();
        }
    }

    private void releaseLowChain(boolean releaseSemaphore) {
        activeLowChains.decrementAndGet();
        if (releaseSemaphore) {
            lowChainSemaphore.release();
        }
    }

    private int lowConcurrencyLimit() {
        return Math.max(1, properties.getLowMaxConcurrency());
    }

    private double tokenCapacity() {
        return Math.max(1, properties.getTokenBucketCapacity());
    }

    private long warmupNanos() {
        return TimeUnit.SECONDS.toNanos(Math.max(0L, properties.getWarmupSeconds()));
    }

    private long healthRetryAfterMillis() {
        return Math.max(1000L, properties.getHealthSampleIntervalMillis());
    }

    private static LoadSample readSystemLoad() {
        return new LoadSample(readProcessCpuRatio(), readHeapRatio(), readContainerMemoryRatio());
    }

    private static double readProcessCpuRatio() {
        java.lang.management.OperatingSystemMXBean bean = ManagementFactory.getOperatingSystemMXBean();
        if (bean instanceof com.sun.management.OperatingSystemMXBean extendedBean) {
            double cpuLoad = extendedBean.getProcessCpuLoad();
            return Double.isFinite(cpuLoad) && cpuLoad >= 0.0D ? cpuLoad : UNAVAILABLE_RATIO;
        }
        return UNAVAILABLE_RATIO;
    }

    private static double readHeapRatio() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        return ratio(heap.getUsed(), heap.getMax());
    }

    private static double readContainerMemoryRatio() {
        double v2Ratio = readCgroupMemoryRatio(CGROUP_V2_CURRENT, CGROUP_V2_MAX);
        if (v2Ratio >= 0.0D) {
            return v2Ratio;
        }
        return readCgroupMemoryRatio(CGROUP_V1_USAGE, CGROUP_V1_LIMIT);
    }

    private static double readCgroupMemoryRatio(Path usagePath, Path limitPath) {
        if (!Files.isRegularFile(usagePath) || !Files.isRegularFile(limitPath)) {
            return UNAVAILABLE_RATIO;
        }
        try {
            String usageText = Files.readString(usagePath).trim();
            String limitText = Files.readString(limitPath).trim();
            if ("max".equalsIgnoreCase(limitText)) {
                return UNAVAILABLE_RATIO;
            }
            return ratio(Long.parseLong(usageText), Long.parseLong(limitText));
        } catch (IOException | NumberFormatException ignored) {
            return UNAVAILABLE_RATIO;
        }
    }

    private static double ratio(long used, long max) {
        if (used < 0L || max <= 0L || max >= Long.MAX_VALUE / 2L) {
            return UNAVAILABLE_RATIO;
        }
        return (double) used / max;
    }

    @Getter
    public static final class LoadSample {

        private final double cpuRatio;
        private final double heapRatio;
        private final double containerMemoryRatio;

        public LoadSample(double cpuRatio, double heapRatio, double containerMemoryRatio) {
            this.cpuRatio = cpuRatio;
            this.heapRatio = heapRatio;
            this.containerMemoryRatio = containerMemoryRatio;
        }

        public static LoadSample unavailable() {
            return new LoadSample(UNAVAILABLE_RATIO, UNAVAILABLE_RATIO, UNAVAILABLE_RATIO);
        }
    }

    @Getter
    public static final class Snapshot {

        private final boolean enabled;
        private final boolean lowAdmissible;
        private final MailSendAdmissionReason reason;
        private final int activeTotal;
        private final int activeHigh;
        private final int activeLow;
        private final int activeBypass;
        private final int activeLowChains;
        private final int attemptsInWindow;
        private final int effectiveWindowLimit;
        private final double availableTokens;
        private final double cpuRatio;
        private final double heapRatio;
        private final double containerMemoryRatio;
        private final long totalHighAttempts;
        private final long totalLowAttempts;
        private final long totalBypassAttempts;
        private final long totalLowDeferred;
        private final Map<MailSendAdmissionReason, Long> deferredByReason;

        private Snapshot(MailSendAdmissionGovernor governor, HealthState health,
                         MailSendAdmissionReason reason, int attemptsInWindow,
                         int effectiveWindowLimit, double availableTokens,
                         Map<MailSendAdmissionReason, Long> deferredByReason) {
            this.enabled = governor.properties.isEnabled();
            this.lowAdmissible = reason == MailSendAdmissionReason.NONE;
            this.reason = reason;
            this.activeTotal = governor.activeTotal.get();
            this.activeHigh = governor.activeHigh.get();
            this.activeLow = governor.activeLow.get();
            this.activeBypass = governor.activeBypass.get();
            this.activeLowChains = governor.activeLowChains.get();
            this.attemptsInWindow = attemptsInWindow;
            this.effectiveWindowLimit = effectiveWindowLimit;
            this.availableTokens = availableTokens;
            this.cpuRatio = health.getCpuRatio();
            this.heapRatio = health.getHeapRatio();
            this.containerMemoryRatio = health.getContainerMemoryRatio();
            this.totalHighAttempts = governor.totalHighAttempts.sum();
            this.totalLowAttempts = governor.totalLowAttempts.sum();
            this.totalBypassAttempts = governor.totalBypassAttempts.sum();
            this.totalLowDeferred = governor.totalLowDeferred.sum();
            this.deferredByReason = Map.copyOf(deferredByReason);
        }
    }

    @Getter
    public static final class LowChainPermit implements AutoCloseable {

        private final MailSendAdmissionGovernor governor;
        private final boolean acquired;
        private final boolean releaseSemaphore;
        private final MailSendAdmissionReason reason;
        private final long retryAfterMillis;
        private final AtomicBoolean closed = new AtomicBoolean();

        private LowChainPermit(MailSendAdmissionGovernor governor, boolean acquired,
                               boolean releaseSemaphore, MailSendAdmissionReason reason,
                               long retryAfterMillis) {
            this.governor = governor;
            this.acquired = acquired;
            this.releaseSemaphore = releaseSemaphore;
            this.reason = reason;
            this.retryAfterMillis = retryAfterMillis;
        }

        private static LowChainPermit acquired(MailSendAdmissionGovernor governor,
                                               boolean releaseSemaphore) {
            return new LowChainPermit(governor, true, releaseSemaphore,
                    MailSendAdmissionReason.NONE, 0L);
        }

        private static LowChainPermit rejected(MailSendAdmissionReason reason, long retryAfterMillis) {
            return new LowChainPermit(null, false, false, reason, retryAfterMillis);
        }

        @Override
        public void close() {
            if (acquired && closed.compareAndSet(false, true)) {
                governor.releaseLowChain(releaseSemaphore);
            }
        }
    }

    @Getter
    public static final class PhysicalAttemptPermit implements AutoCloseable {

        private final MailSendAdmissionGovernor governor;
        private final MailSendTrafficClass trafficClass;
        private final boolean acquired;
        private final MailSendAdmissionReason reason;
        private final long retryAfterMillis;
        private final AtomicBoolean closed = new AtomicBoolean();

        private PhysicalAttemptPermit(MailSendAdmissionGovernor governor,
                                      MailSendTrafficClass trafficClass, boolean acquired,
                                      MailSendAdmissionReason reason, long retryAfterMillis) {
            this.governor = governor;
            this.trafficClass = trafficClass;
            this.acquired = acquired;
            this.reason = reason;
            this.retryAfterMillis = retryAfterMillis;
        }

        private static PhysicalAttemptPermit acquired(MailSendAdmissionGovernor governor,
                                                       MailSendTrafficClass trafficClass) {
            return new PhysicalAttemptPermit(governor, trafficClass, true,
                    MailSendAdmissionReason.NONE, 0L);
        }

        private static PhysicalAttemptPermit rejected(MailSendAdmissionReason reason,
                                                       long retryAfterMillis) {
            return new PhysicalAttemptPermit(null, MailSendTrafficClass.LOW, false,
                    reason, retryAfterMillis);
        }

        @Override
        public void close() {
            if (acquired && closed.compareAndSet(false, true)) {
                governor.decrementActive(trafficClass);
            }
        }
    }

    @Getter
    private static final class Evaluation {

        private final boolean admissible;
        private final MailSendAdmissionReason reason;
        private final long retryAfterMillis;

        private Evaluation(boolean admissible, MailSendAdmissionReason reason,
                           long retryAfterMillis) {
            this.admissible = admissible;
            this.reason = reason;
            this.retryAfterMillis = retryAfterMillis;
        }

        private static Evaluation admitted() {
            return new Evaluation(true, MailSendAdmissionReason.NONE, 0L);
        }

        private static Evaluation rejected(MailSendAdmissionReason reason, long retryAfterMillis) {
            return new Evaluation(false, reason, retryAfterMillis);
        }
    }

    @Getter
    private static final class HealthState {

        private final double cpuRatio;
        private final double heapRatio;
        private final double containerMemoryRatio;
        private final boolean cpuOverloaded;
        private final boolean heapOverloaded;
        private final boolean containerMemoryOverloaded;

        private HealthState(double cpuRatio, double heapRatio, double containerMemoryRatio,
                            boolean cpuOverloaded, boolean heapOverloaded,
                            boolean containerMemoryOverloaded) {
            this.cpuRatio = cpuRatio;
            this.heapRatio = heapRatio;
            this.containerMemoryRatio = containerMemoryRatio;
            this.cpuOverloaded = cpuOverloaded;
            this.heapOverloaded = heapOverloaded;
            this.containerMemoryOverloaded = containerMemoryOverloaded;
        }

        private static HealthState initial() {
            return new HealthState(UNAVAILABLE_RATIO, UNAVAILABLE_RATIO, UNAVAILABLE_RATIO,
                    false, false, false);
        }
    }
}
