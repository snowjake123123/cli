package com.huake.erp.business.util;

import org.springframework.transaction.support.TransactionSynchronization;

/**
 * 事务完成后执行动作
 *
 * @author 杨海生
 * @since 2026-04-23
 */
class AfterCompletionActionTransactionSynchronization implements TransactionSynchronization {

    private final Runnable action;

    AfterCompletionActionTransactionSynchronization(Runnable action) {
        this.action = action;
    }

    @Override
    public void afterCompletion(int status) {
        action.run();
    }
}
