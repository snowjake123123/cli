package com.huake.erp.saga;

import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.support.TransactionSynchronization;

/**
 * 事务提交后投递 Saga 的同步器，异常不冒泡到已提交的业务调用。
 *
 * <p>提交后回调执行时原事务的连接仍绑定在当前线程且尚未恢复 autocommit，同线程执行会把
 * 派发器的状态推进留在未提交的隐式事务中并持有行锁，阻塞完成事务直至锁等待超时；
 * 故提交后投递独立线程池执行，执行器与恢复任务同构，任一线程失败由恢复任务兜底。</p>
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Slf4j
class SagaAfterCommitSynchronization implements TransactionSynchronization {

    private final Runnable action;

    private final ThreadPoolTaskExecutor sagaExecutor;

    SagaAfterCommitSynchronization(Runnable action, ThreadPoolTaskExecutor sagaExecutor) {
        this.action = action;
        this.sagaExecutor = sagaExecutor;
    }

    @Override
    public void afterCommit() {
        // 请求线程的 TTL 上下文在审批链路中为空，改用 SecurityUtil 解析当前登录用户：
        // 提交后回调仍在请求存活期内，可通过 request attribute 兜底取到完整用户信息
        SecurityUserInfo requestUser;
        try {
            requestUser = SecurityUtil.getUser();
        } catch (RuntimeException exception) {
            log.warn("Saga 提交后回调捕获登录用户失败，将以无上下文执行或由恢复任务兜底", exception);
            requestUser = null;
        }
        SecurityUserInfo capturedUser = requestUser;
        try {
            sagaExecutor.execute(() -> runWithContext(capturedUser));
        } catch (RuntimeException exception) {
            // Saga 已随业务事务提交，线程池暂不可用时由原恢复任务继续推进。
            log.error("Saga 提交后异步任务投递失败，等待恢复任务兜底", exception);
        }
    }

    /**
     * 在干净的工作线程中还原登录上下文后执行派发，执行结束清理上下文。
     */
    private void runWithContext(SecurityUserInfo requestUser) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            if (requestUser != null) {
                HuakeSecurityContextHolder.setContext(requestUser);
            }
            action.run();
        } catch (RuntimeException exception) {
            // 事务已提交，派发失败只记录并交由恢复任务兜底，禁止向业务调用冒泡
            log.error("Saga 事务提交后异步执行失败，等待恢复任务兜底", exception);
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }
}
