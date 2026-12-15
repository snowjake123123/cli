package com.huake.erp.business.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 供货计划承诺调整前置冲销 Saga 等待处理器。
 *
 * <p>销售变更或关闭事务会同时登记出运清理 Saga（动作 40）与承诺调整 Saga（动作 38），两者提交后
 * 并发派发时动作 38 可能先到 WMS，读到被删除或减量行仍处"已分配"的瞬时事实而被 51008
 * 拒绝（TX-177）。本步骤以登记时冻结的冲销 Saga ID 列表为上下文，等待其全部完成后才放行
 * 后续承诺调整远程步骤；等待期间只按本地步骤退避重试轮询 Saga 状态，不向 WMS 发送任何
 * 请求，前置清理完成后由退避自唤醒续推；进程中断丢失调度或进入修复态时由恢复任务兜底。</p>
 *
 * @author 杨海生
 * @since 2026-10-14
 */
@Slf4j
@Service
public class SupplyPlanReverseWaitSagaHandler implements SagaStepHandler {

    /**
     * 前置冲销等待本地步骤路由键。
     */
    public static final String HANDLER_KEY = "SUPPLY_PLAN_REVERSE_WAIT";

    @Resource
    private SagaCoordinatorService sagaCoordinatorService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 1. 解析登记时冻结的冲销 Saga ID 列表；缺失属于登记数据缺陷，抛错进入退避重试等待修复。
        List<Long> waitForSagaIds = JSON.parseArray(step.getHandlerPayload(), Long.class);
        if (waitForSagaIds == null || waitForSagaIds.isEmpty()) {
            log.error("承诺调整等待步骤缺失冻结冲销 Saga 列表，sagaId={}，stepNo={}",
                    saga.getId(), step.getStepNo());
            throw new IllegalStateException("Supply plan reverse wait step missing frozen saga ids");
        }
        // 2. 批量查询冲销 Saga 当前状态，任一未完成都不放行动作 38，避免读到"已分配"瞬时事实。
        Map<Long, Integer> statusById = sagaCoordinatorService.listByIds(waitForSagaIds).stream()
                .collect(Collectors.toMap(SagaInstance::getId, SagaInstance::getSagaStatus));
        for (Long waitForSagaId : waitForSagaIds) {
            Integer status = statusById.get(waitForSagaId);
            if (!SagaInstanceStatusEnum.COMPLETED.getValue().equals(status)) {
                // 执行中、待修复等非终态继续等待；查询不到或已终态但未成功同样保持等待，
                // 由退避重试与修复闸门兜底，绝不带着未冲销完成的分配事实放行承诺调整。
                log.debug("承诺调整等待前置冲销 Saga，sagaId={}，waitForSagaId={}，status={}",
                        saga.getId(), waitForSagaId, status);
                throw new IllegalStateException("Waiting for reverse saga " + waitForSagaId
                        + " to complete, current status " + status);
            }
        }
        log.info("承诺调整前置冲销 Saga 已全部完成，放行远程动作 38，sagaId={}，waitForSagaIds={}",
                saga.getId(), waitForSagaIds);
    }
}
