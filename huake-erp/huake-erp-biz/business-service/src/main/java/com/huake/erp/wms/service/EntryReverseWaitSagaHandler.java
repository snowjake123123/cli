package com.huake.erp.wms.service;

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
 * 入库冲销前置出运撤销等待处理器。
 *
 * <p>销售订单作废审批放行会在同一事务里同时登记出运撤销 Saga（动作 40，内含取消分配动作 6）
 * 与入库冲销 Saga（动作 18 → 4 → 19），提交后并发派发时动作 18 可能先到 WMS，读到分配量尚未
 * 释放的瞬时事实而被 51015 稳定拒绝，落入修复闸门后动作 4 永不落地。本步骤以登记时
 * 冻结的出运撤销 Saga ID 列表为上下文，等待其全部完成后才放行后续门禁准备与冲销；等待期间
 * 只按本地步骤退避重试轮询 Saga 状态，不向 WMS 发送任何请求，前置撤销完成后由退避自唤醒续推；
 * 进程中断丢失调度或进入修复态时由恢复任务兜底。</p>
 *
 * @author heyangyang
 * @since 2026-10-27
 */
@Slf4j
@Service
public class EntryReverseWaitSagaHandler implements SagaStepHandler {

    /**
     * 入库冲销前置出运撤销等待本地步骤路由键。
     */
    public static final String HANDLER_KEY = "ENTRY_REVERSE_WAIT";

    @Resource
    private SagaCoordinatorService sagaCoordinatorService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 1. 解析登记时冻结的出运撤销 Saga ID 列表；缺失属于登记数据缺陷，抛错进入退避重试等待修复。
        List<Long> waitForSagaIds = JSON.parseArray(step.getHandlerPayload(), Long.class);
        if (waitForSagaIds == null || waitForSagaIds.isEmpty()) {
            log.error("入库冲销等待步骤缺失冻结出运撤销 Saga 列表，sagaId={}，stepNo={}",
                    saga.getId(), step.getStepNo());
            throw new IllegalStateException("Entry reverse wait step missing frozen saga ids");
        }
        // 2. 批量查询出运撤销 Saga 当前状态，任一未完成都不放行动作 18，避免读到未取消分配的 guard 源。
        Map<Long, Integer> statusById = sagaCoordinatorService.listByIds(waitForSagaIds).stream()
                .collect(Collectors.toMap(SagaInstance::getId, SagaInstance::getSagaStatus));
        for (Long waitForSagaId : waitForSagaIds) {
            Integer status = statusById.get(waitForSagaId);
            if (!SagaInstanceStatusEnum.COMPLETED.getValue().equals(status)) {
                // 执行中、待修复等非终态继续等待；查询不到或已终态但未成功同样保持等待，
                // 由退避重试与修复闸门兜底，绝不带着未取消分配的库存事实放行冲销。
                log.debug("入库冲销等待前置出运撤销 Saga，sagaId={}，waitForSagaId={}，status={}",
                        saga.getId(), waitForSagaId, status);
                throw new IllegalStateException("Waiting for invoice revoke saga " + waitForSagaId
                        + " to complete, current status " + status);
            }
        }
        log.info("入库冲销前置出运撤销 Saga 已全部完成，放行门禁准备与冲销，sagaId={}，waitForSagaIds={}",
                saga.getId(), waitForSagaIds);
    }
}
