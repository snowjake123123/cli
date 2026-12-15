package com.huake.erp.saga;

import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.saga.entity.SagaInstance;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;

/**
 * Saga 操作人上下文解析服务。
 *
 * <p>后台推进（恢复任务、退避自唤醒）不在用户请求线程上执行，远程步骤调用前必须按
 * 单据登记人重建业务身份，并统一使用内部服务凭证。登录凭证可能在 Saga 退避期间过期，
 * 不应作为后台恢复调用的认证凭证。</p>
 *
 * @author 杨海生
 * @since 2026-10-15
 */
@Slf4j
@Service
public class SagaOperatorContextService {

    private Counter internalCredentialCounter;

    @Resource
    private MeterRegistry meterRegistry;

    /**
     * 注册凭证降级计数指标。
     */
    @PostConstruct
    public void registerMetrics() {
        internalCredentialCounter = Counter.builder("wms_saga_recovery_credential_fallback")
                .description("Saga后台调用使用内部服务凭证的次数")
                .register(meterRegistry);
    }

    /**
     * 按 Saga 持久化的租户、组织和登记人构造后台操作人上下文。
     *
     * <p>不复用 Redis 中可过期的登录凭证；Feign 调用统一使用内部服务凭证，
     * 业务身份仍按本单据登记人随请求头传递。</p>
     *
     * @param saga 待推进的 Saga 实例
     * @return 基于 Saga 持久化信息的后台操作人上下文
     */
    public SecurityUserInfo resolveOperatorUser(SagaInstance saga) {
        SecurityUserInfo user = SecurityUserInfo.build(saga.getTenantId(), saga.getOrgId(), saga.getCreateBy());
        user.setOriginalUser(SecurityUserInfo.build(saga.getTenantId(), saga.getOrgId(), saga.getCreateBy()));
        internalCredentialCounter.increment();
        log.debug("Saga后台调用使用内部服务凭证，sagaId={}，createBy={}", saga.getId(), saga.getCreateBy());
        return user;
    }
}
