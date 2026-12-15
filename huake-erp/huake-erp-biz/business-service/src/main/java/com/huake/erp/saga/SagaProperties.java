package com.huake.erp.saga;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Saga 配置项。
 *
 * <p>对应 Nacos 配置 huake.wms.saga.*，未配置时使用默认值；
 * 所有重试由 Saga 执行器控制，Feign 保持不自动重试。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
@Component
public class SagaProperties {

    /**
     * 恢复任务单批处理的 Saga 数量上限。
     */
    @Value("${huake.wms.saga.batch-size:100}")
    private int batchSize;

    /**
     * Saga 处理租约秒数，实例崩溃后由租约过期自动恢复。
     */
    @Value("${huake.wms.saga.lease-seconds:60}")
    private int leaseSeconds;

    /**
     * 同一步骤最大普通重试次数，超过后进入待修复状态。
     */
    @Value("${huake.wms.saga.max-retries:20}")
    private int maxRetries;

    /**
     * 执行中 Saga 超过该分钟数仍到期且无有效租约时触发滞留告警。
     */
    @Value("${huake.wms.saga.stuck-alert-minutes:10}")
    private int stuckAlertMinutes;

    /**
     * 首次退避秒数，此后按 2 的幂指数增长。
     */
    @Value("${huake.wms.saga.initial-backoff-seconds:5}")
    private int initialBackoffSeconds;

    /**
     * 退避上限秒数。
     */
    @Value("${huake.wms.saga.max-backoff-seconds:1800}")
    private int maxBackoffSeconds;

    /**
     * 计算指数退避下次重试时间
     *
     * @param retryCount 已重试次数
     * @return 下次重试间隔秒数，不超过退避上限
     */
    public long backoffSeconds(int retryCount) {
        long backoff = (long) initialBackoffSeconds << Math.min(retryCount, 30);
        return Math.min(backoff, maxBackoffSeconds);
    }
}
