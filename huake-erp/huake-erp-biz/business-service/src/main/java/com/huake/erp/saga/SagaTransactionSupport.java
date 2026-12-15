package com.huake.erp.saga;

import cn.hutool.extra.spring.SpringUtil;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Saga 事务同步辅助。
 *
 * <p>准备事务提交后再执行：事务内只登记 Saga，事务回滚时 Saga 数据一并消失，
 * 不会产生无主 WMS 调用；提交后投递独立线程执行，异常只记录并交由恢复任务兜底，
 * 不向已提交事务冒泡。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
public final class SagaTransactionSupport {

    private SagaTransactionSupport() {
    }

    /**
     * 注册事务提交后执行的动作；无活动事务时直接执行（无事务资源绑定，线程干净）。
     *
     * @param action 提交后动作
     */
    public static void afterCommit(Runnable action) {
        ThreadPoolTaskExecutor sagaExecutor = SpringUtil.getBean(
                "virThreadPoolExecutor", ThreadPoolTaskExecutor.class);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            new SagaAfterCommitSynchronization(action, sagaExecutor).afterCommit();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new SagaAfterCommitSynchronization(action, sagaExecutor));
    }
}
