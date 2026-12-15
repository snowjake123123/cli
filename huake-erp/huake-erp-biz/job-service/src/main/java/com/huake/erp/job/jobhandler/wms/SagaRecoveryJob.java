package com.huake.erp.job.jobhandler.wms;

import com.huake.erp.saga.SagaRecoveryService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * Saga 恢复任务。
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Component
public class SagaRecoveryJob {

    @Resource
    private SagaRecoveryService recoveryService;

    /**
     * 推进本轮到期 Saga。
     */
    @XxlJob("sagaRecoveryJob")
    public void recover() {
        int processedCount = recoveryService.recoverDueSagas();
        log.info("Saga 恢复任务完成，processedCount={}", processedCount);
        XxlJobHelper.handleSuccess("processedCount=" + processedCount);
    }
}
