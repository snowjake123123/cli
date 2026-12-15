package com.huake.erp.saga;

import com.huake.erp.saga.dao.SagaInstanceMapper;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaStepPhaseEnum;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * Saga 本地步骤事务执行器。
 *
 * <p>业务本地写入、步骤成功状态和实例当前位置在同一独立事务提交。本地步骤失败时三者一起
 * 回滚，由 Saga 执行器按步骤策略安排恢复。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class SagaLocalStepRunner {

    @Resource
    private SagaInstanceMapper instanceMapper;

    @Resource
    private SagaStepMapper stepMapper;

    /**
     * 在独立事务中执行本地步骤并落成功状态。
     *
     * @param saga 已领取的 Saga 实例
     * @param step 已领取的本地步骤
     * @param handler 本地处理器
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void run(SagaInstance saga, SagaStep step, SagaStepHandler handler) {
        handler.execute(saga, step);
        LocalDateTime now = LocalDateTime.now();
        int targetStatus = SagaStepPhaseEnum.COMPENSATION.getValue().equals(step.getStepPhase())
                ? SagaStepStatusEnum.COMPENSATED.getValue() : SagaStepStatusEnum.SUCCEEDED.getValue();
        // 本地登记步骤可返回子 Saga 身份；与业务登记及步骤成功原子提交，供后继步骤精确等待。
        int stepRows = stepMapper.markSucceeded(step.getId(), step.getVersion(), targetStatus, step.getResultPayload(), now);
        int sagaRows = instanceMapper.advanceAfterStepSuccess(saga.getId(), saga.getVersion(), step.getId(),
                isCritical(step) ? step.getStepNo() : null, now);
        if (stepRows != 1 || sagaRows != 1) {
            throw new IllegalStateException("Saga 本地步骤状态已变化，sagaId=" + saga.getId()
                    + "，stepId=" + step.getId());
        }
        log.info("Saga 本地步骤已完成，sagaId={}，stepNo={}，handler={}",
                saga.getId(), step.getStepNo(), handler.handlerKey());
    }

    /**
     * 判断步骤是否为关键节点。
     *
     * @param step 当前步骤
     * @return 是否关键步骤
     */
    private boolean isCritical(SagaStep step) {
        return Integer.valueOf(1).equals(step.getCriticalFlag());
    }
}
