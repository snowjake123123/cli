package com.huake.erp.hr.config.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLog;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/**
 * 仅为考勤日志入口提前进入现有声明式事务，不调整其他模块的事务通知顺序。
 *
 * @author sunxk
 * @since 2026-10-26
 */
@Configuration
public class HrAttOperationLogTransactionConfig {

    /**
     * 复用方法原有@Transactional属性，使日志切面必定位于配置提交之前。
     */
    @Bean
    public Advisor hrAttOperationLogTransactionAdvisor(
            @Qualifier("transactionInterceptor") TransactionInterceptor transactionInterceptor) {
        DefaultPointcutAdvisor advisor = new DefaultPointcutAdvisor(
                new AnnotationMatchingPointcut(null, HrAttLog.class), transactionInterceptor);
        advisor.setOrder(Ordered.LOWEST_PRECEDENCE - 1);
        return advisor;
    }
}
