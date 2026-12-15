package com.huake.erp.wms.migration.model;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.Serial;

/**
 * 本地补修计算或验后失败的事务结果证据，仅在事务管理器明确确认回滚时标记失败。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
public final class DocumentRepairExecutionException extends RuntimeException implements TransactionSynchronization {
    /**
     * 异常序列化版本。
     */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 由事务完成回调设置；连接中断或提交结果未知时保持 false。
     */
    private boolean rolledBack;

    /**
     * 保留原始异常，由声明事务代理完成回滚后再分类。
     */
    private DocumentRepairExecutionException(RuntimeException cause) {
        super("REPAIR_LOCAL_PAGE_EXECUTION_FAILED", cause);
    }

    /**
     * 注册回滚观察，不主动提交、回滚或重新发起业务。
     *
     * @param cause 事务内原始失败
     * @return 仍携带原始异常的失败证据
     */
    public static DocumentRepairExecutionException observeRollback(RuntimeException cause) {
        DocumentRepairExecutionException failure = new DocumentRepairExecutionException(cause);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(failure);
        }
        return failure;
    }

    /**
     * 由声明事务管理器报告最终状态，不依据异常类型猜测回滚。
     *
     * @param status 实际事务完成状态
     */
    @Override
    public void afterCompletion(int status) {
        rolledBack = status == STATUS_ROLLED_BACK;
    }

    /**
     * 获取已完成的明确回滚证据。
     *
     * @return 事务管理器是否已确认整页回滚
     */
    public boolean isRolledBack() {
        return rolledBack;
    }
}
