package com.huake.erp.tenantremove.core;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 在 Worker 事务代理外重试已回滚的数据库死锁，不用于文件、消息等外部删除。
 *
 * @author sunxk
 * @since 2026-11-27
 */
public final class TenantRemoveSqlRetry {
    /**
     * 单次请求最多执行三个独立事务，持续冲突交给原任务人工继续。
     */
    private static final int MAX_ATTEMPTS = 3;
    /**
     * 保留数据库异常用于排查，不向调用方暴露原始英文 SQL 错误。
     */
    private static final Logger LOGGER = Logger.getLogger(TenantRemoveSqlRetry.class.getName());

    /**
     * 仅提供固定的数据库事务重试能力，不允许实例化。
     */
    private TenantRemoveSqlRetry() {
    }

    /**
     * 回调必须调用另一个 Bean 的声明式事务方法；异常返回后事务已回滚，下一次才重新开始。
     */
    public static <T> T execute(Callable<T> action) throws SQLException {
        for (int attempt = 1; ; attempt++) {
            try {
                return action.call();
            } catch (Exception exception) {
                if (!isDeadlock(exception)) {
                    if (exception instanceof SQLException sql) {
                        throw sql;
                    }
                    if (exception instanceof RuntimeException runtime) {
                        throw runtime;
                    }
                    throw new IllegalStateException("租户清理数据库操作失败", exception);
                }
                if (attempt == MAX_ATTEMPTS) {
                    throw new TenantRemoveDiagnosticException(
                            "数据库发生死锁，本批次已回滚；已尝试三次仍失败，请稍后继续原清理任务", exception);
                }
                LOGGER.log(Level.WARNING, "租户清理数据库事务死锁已回滚，准备第 " + (attempt + 1) + " 次尝试", exception);
                try {
                    // 抖动退避放在事务外，不持有数据库锁等待。
                    Thread.sleep(ThreadLocalRandom.current().nextLong(100L, 201L) * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new TenantRemoveDiagnosticException("租户清理数据库重试已中断，请稍后继续原任务", interrupted);
                }
            }
        }
    }

    /**
     * 只识别 MySQL 1213，兼容 Spring 包装和 JDBC 异常链；锁等待超时、网络及业务错误不自动重试。
     */
    private static boolean isDeadlock(Throwable exception) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> pending = new ArrayDeque<>();
        pending.add(exception);
        while (!pending.isEmpty()) {
            Throwable current = pending.removeFirst();
            if (!visited.add(current)) {
                continue;
            }
            if (current instanceof SQLException sql) {
                if (sql.getErrorCode() == 1213) {
                    return true;
                }
                if (sql.getNextException() != null) {
                    pending.add(sql.getNextException());
                }
            }
            if (current.getCause() != null) {
                pending.add(current.getCause());
            }
        }
        return false;
    }
}
