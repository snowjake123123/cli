package com.huake.erp.mail.service;

import com.huake.erp.mail.config.MailSendAdmissionProperties;
import com.huake.erp.mail.enums.MailSendAdmissionReason;
import com.huake.erp.mail.enums.MailSendTrafficClass;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MailSendAdmissionGovernorTest {

    @Test
    void lowChainPermitLimitsTheWholeChainToOne() {
        TestContext context = context(defaultProperties());

        MailSendAdmissionGovernor.LowChainPermit first = context.governor.tryAcquireLowChain();
        MailSendAdmissionGovernor.LowChainPermit second = context.governor.tryAcquireLowChain();

        assertTrue(first.isAcquired());
        assertFalse(second.isAcquired());
        assertEquals(MailSendAdmissionReason.LOW_CONCURRENCY_LIMIT, second.getReason());

        first.close();
        first.close();
        try (MailSendAdmissionGovernor.LowChainPermit third = context.governor.tryAcquireLowChain()) {
            assertTrue(third.isAcquired());
        }
        assertEquals(0, context.governor.snapshot().getActiveLowChains());
    }

    @Test
    void highIsNeverBlockedButContributesToTheBusinessAttemptWindow() {
        MailSendAdmissionProperties properties = defaultProperties();
        properties.setAttemptWindowLimit(2);
        TestContext context = context(properties);

        try (MailSendAdmissionGovernor.PhysicalAttemptPermit high = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.HIGH)) {
            assertTrue(high.isAcquired());
        }
        try (MailSendAdmissionGovernor.PhysicalAttemptPermit low = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW)) {
            assertTrue(low.isAcquired());
        }

        MailSendAdmissionGovernor.PhysicalAttemptPermit rejected = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW);
        assertFalse(rejected.isAcquired());
        assertEquals(MailSendAdmissionReason.ATTEMPT_WINDOW_LIMIT, rejected.getReason());

        try (MailSendAdmissionGovernor.PhysicalAttemptPermit high = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.HIGH)) {
            assertTrue(high.isAcquired());
        }
        assertEquals(3, context.governor.snapshot().getAttemptsInWindow());

        context.ticker.advance(Duration.ofSeconds(61));
        try (MailSendAdmissionGovernor.PhysicalAttemptPermit low = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW)) {
            assertTrue(low.isAcquired());
        }
    }

    @Test
    void lowAttemptUsesBurstFiveStyleTokenBucketWithoutBlockingHigh() {
        MailSendAdmissionProperties properties = defaultProperties();
        properties.setAttemptWindowLimit(100);
        properties.setTokenBucketCapacity(2);
        properties.setTokenRefillPerSecond(1.0D);
        TestContext context = context(properties);

        assertLowAttemptAcquired(context.governor);
        assertLowAttemptAcquired(context.governor);

        MailSendAdmissionGovernor.PhysicalAttemptPermit rejected = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW);
        assertFalse(rejected.isAcquired());
        assertEquals(MailSendAdmissionReason.TOKEN_BUCKET_EMPTY, rejected.getReason());

        try (MailSendAdmissionGovernor.PhysicalAttemptPermit high = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.HIGH)) {
            assertTrue(high.isAcquired());
        }
        context.ticker.advance(Duration.ofSeconds(1));
        assertLowAttemptAcquired(context.governor);
    }

    @Test
    void lowPhysicalAttemptAlsoHasAConcurrencySafetyNet() {
        TestContext context = context(defaultProperties());

        MailSendAdmissionGovernor.PhysicalAttemptPermit first = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW);
        MailSendAdmissionGovernor.PhysicalAttemptPermit second = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW);

        assertTrue(first.isAcquired());
        assertFalse(second.isAcquired());
        assertEquals(MailSendAdmissionReason.LOW_CONCURRENCY_LIMIT, second.getReason());
        first.close();
        assertLowAttemptAcquired(context.governor);
    }

    @Test
    void warmupRaisesTheAttemptLimitLinearlyForSixtySeconds() {
        MailSendAdmissionProperties properties = defaultProperties();
        properties.setWarmupSeconds(60L);
        properties.setAttemptWindowLimit(60);
        properties.setTokenBucketCapacity(5);
        TestContext context = context(properties);

        MailSendAdmissionGovernor.PhysicalAttemptPermit initial = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW);
        assertFalse(initial.isAcquired());
        assertEquals(MailSendAdmissionReason.WARMING_UP, initial.getReason());

        context.ticker.advance(Duration.ofSeconds(1));
        assertLowAttemptAcquired(context.governor);
        assertEquals(1, context.governor.snapshot().getEffectiveWindowLimit());

        MailSendAdmissionGovernor.PhysicalAttemptPermit sameSecond = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW);
        assertFalse(sameSecond.isAcquired());
        assertEquals(MailSendAdmissionReason.WARMING_UP, sameSecond.getReason());

        context.ticker.advance(Duration.ofSeconds(59));
        assertEquals(60, context.governor.snapshot().getEffectiveWindowLimit());
    }

    @Test
    void cpuHeapAndContainerMemoryUseHighAndLowWatermarkHysteresis() {
        MailSendAdmissionProperties properties = defaultProperties();
        properties.setHealthSampleIntervalMillis(1000L);
        TestContext context = context(properties);

        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.80D, 0.10D, 0.10D));
        assertChainRejected(context.governor, MailSendAdmissionReason.CPU_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.60D, 0.10D, 0.10D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainRejected(context.governor, MailSendAdmissionReason.CPU_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.50D, 0.10D, 0.10D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainAcquired(context.governor);

        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.10D, 0.85D, 0.10D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainRejected(context.governor, MailSendAdmissionReason.HEAP_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.10D, 0.70D, 0.10D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainRejected(context.governor, MailSendAdmissionReason.HEAP_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.10D, 0.60D, 0.10D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainAcquired(context.governor);

        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.10D, 0.10D, 0.90D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainRejected(context.governor, MailSendAdmissionReason.CONTAINER_MEMORY_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.10D, 0.10D, 0.75D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainRejected(context.governor, MailSendAdmissionReason.CONTAINER_MEMORY_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.10D, 0.10D, 0.65D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainAcquired(context.governor);
    }

    @Test
    void bypassOnlyObservesActiveAttemptAndDoesNotConsumeTheBusinessWindow() {
        TestContext context = context(defaultProperties());

        try (MailSendAdmissionGovernor.PhysicalAttemptPermit bypass = context.governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.BYPASS)) {
            MailSendAdmissionGovernor.Snapshot snapshot = context.governor.snapshot();
            assertTrue(bypass.isAcquired());
            assertEquals(1, snapshot.getActiveTotal());
            assertEquals(1, snapshot.getActiveBypass());
            assertEquals(0, snapshot.getAttemptsInWindow());
        }
        MailSendAdmissionGovernor.Snapshot completed = context.governor.snapshot();
        assertEquals(0, completed.getActiveTotal());
        assertEquals(1L, completed.getTotalBypassAttempts());
    }

    @Test
    void recoveryRequiresThirtyContinuousHealthySeconds() {
        MailSendAdmissionProperties properties = defaultProperties();
        properties.setRecoveryHealthySeconds(30L);
        TestContext context = context(properties);

        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.80D, 0.10D, 0.10D));
        assertChainRejected(context.governor, MailSendAdmissionReason.CPU_OVERLOADED);
        context.load.set(new MailSendAdmissionGovernor.LoadSample(0.50D, 0.10D, 0.10D));
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainRejected(context.governor, MailSendAdmissionReason.CPU_OVERLOADED);
        context.ticker.advance(Duration.ofSeconds(29));
        assertChainRejected(context.governor, MailSendAdmissionReason.CPU_OVERLOADED);
        context.ticker.advance(Duration.ofSeconds(1));
        assertChainAcquired(context.governor);
    }

    @Test
    void disabledGovernorKeepsObservationButDoesNotLimitLow() {
        MailSendAdmissionProperties properties = defaultProperties();
        properties.setEnabled(false);
        TestContext context = context(properties);

        try (MailSendAdmissionGovernor.LowChainPermit first = context.governor.tryAcquireLowChain();
             MailSendAdmissionGovernor.LowChainPermit second = context.governor.tryAcquireLowChain();
             MailSendAdmissionGovernor.PhysicalAttemptPermit attempt = context.governor
                     .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW)) {
            assertTrue(first.isAcquired());
            assertTrue(second.isAcquired());
            assertTrue(attempt.isAcquired());
            assertTrue(context.governor.isLowAdmissible());
        }
    }

    private static void assertLowAttemptAcquired(MailSendAdmissionGovernor governor) {
        try (MailSendAdmissionGovernor.PhysicalAttemptPermit permit = governor
                .tryAcquirePhysicalAttempt(MailSendTrafficClass.LOW)) {
            assertTrue(permit.isAcquired());
        }
    }

    private static void assertChainRejected(MailSendAdmissionGovernor governor,
                                            MailSendAdmissionReason expectedReason) {
        MailSendAdmissionGovernor.LowChainPermit permit = governor.tryAcquireLowChain();
        assertFalse(permit.isAcquired());
        assertEquals(expectedReason, permit.getReason());
    }

    private static void assertChainAcquired(MailSendAdmissionGovernor governor) {
        try (MailSendAdmissionGovernor.LowChainPermit permit = governor.tryAcquireLowChain()) {
            assertTrue(permit.isAcquired());
        }
    }

    private static TestContext context(MailSendAdmissionProperties properties) {
        FakeTicker ticker = new FakeTicker();
        AtomicReference<MailSendAdmissionGovernor.LoadSample> load =
                new AtomicReference<>(MailSendAdmissionGovernor.LoadSample.unavailable());
        MailSendAdmissionGovernor governor = new MailSendAdmissionGovernor(properties, ticker, load::get);
        return new TestContext(governor, ticker, load);
    }

    private static MailSendAdmissionProperties defaultProperties() {
        MailSendAdmissionProperties properties = new MailSendAdmissionProperties();
        properties.setWarmupSeconds(0L);
        properties.setRecoveryHealthySeconds(0L);
        properties.setHealthSampleIntervalMillis(1L);
        return properties;
    }

    private record TestContext(MailSendAdmissionGovernor governor, FakeTicker ticker,
                               AtomicReference<MailSendAdmissionGovernor.LoadSample> load) {
    }

    private static final class FakeTicker implements LongSupplier {

        private final AtomicLong nanos = new AtomicLong();

        @Override
        public long getAsLong() {
            return nanos.get();
        }

        private void advance(Duration duration) {
            nanos.addAndGet(duration.toNanos());
        }
    }
}
