package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.migration.dao.InventoryRepairReconcileMapper;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairItem;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 原页核对超过阈值后升级取证，仅永久取消证明允许单子任务收尾，不将超时当作失败。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairRecoveryService {
    private final InventoryRepairTaskMapper taskMapper;
    private final InventoryRepairReconcileMapper reconcileMapper;
    private final HistoricalInventoryRepairReconcilePlanner planner;
    private final HistoricalInventoryRepairPageClosureService pageClosureService;
    private final HistoricalInventoryRepairRecoveryPersistService persistService;

    /**
     * 调用方必须仍持原页的全局槽位及组织锁；不持ERP事务跨网络封页。
     *
     * @param original 原核对页快照
     */
    public void escalate(InventoryRepairTask original) {
        try {
            // 1. 时钟与审计跨重启保存，不修改业务计数或重新派发原process请求。
            InventoryRepairItem audit = persistService.observe(original, false);
            if (!persistService.expired(audit, LocalDateTime.now())) {
                return;
            }
            InventoryRepairTask task = taskMapper.selectById(original.getId());
            if (!eligible(task) || !Objects.equals(original.getCurrentStep(), task.getCurrentStep())
                    || !Objects.equals(original.getCursorId(), task.getCursorId())) {
                return;
            }
            var report = planner.inspect(task, List.of(task), reconcileMapper.selectAuditStats(List.of(task.getId())));
            if (taskMapper.selectCount(new LambdaQueryWrapper<InventoryRepairTask>()
                    .eq(InventoryRepairTask::getDeleteFlag, 0).eq(InventoryRepairTask::getPrecheckTaskId, task.getId())
                    .in(InventoryRepairTask::getStatus, 0, 1, 5)) > 0) {
                return;
            }
            // 2. 复用严格封页能力；正常提交、响应未知、审计损坏均不能转确定失败。
            InventoryRepairReconcileReqVo request = new InventoryRepairReconcileReqVo();
            request.setTaskId(task.getId());
            request.setAction(1);
            request.setReason("REPAIR_RECONCILIATION_TIMEOUT");
            SimpleUserInfo user = new SimpleUserInfo();
            user.setTenantId(task.getTenantId());
            user.setOrgId(task.getOrgId());
            user.setUserId(task.getCreateBy());
            var seals = pageClosureService.seal(request, report, user);
            if (seals.size() == 1 && Objects.equals(seals.get(0).taskId(), task.getId())) {
                persistService.closeSealed(task, seals.get(0));
            }
        } catch (RuntimeException exception) {
            log.warn("库存补修超时升级未获完整证明，继续保留原页待核对，taskId={}，cursor={}",
                    original.getId(), original.getCursorId(), exception);
        }
    }

    private boolean eligible(InventoryRepairTask task) {
        return task != null && Objects.equals(task.getStatus(), 5) && task.getFinishedAt() == null
                && Objects.equals(task.getMode(), 1) && List.of(3, 4, 5, 8).contains(task.getRepairType())
                // 类型8允许步骤1/2/3，其余类型仅步骤1，与封页控制面校验保持一致。
                && (Objects.equals(task.getRepairType(), 8)
                ? List.of(1, 2, 3).contains(JSON.parseObject(task.getScopePayload()).getJSONArray("steps").getInteger(task.getCurrentStep()))
                : Objects.equals(JSON.parseObject(task.getScopePayload()).getJSONArray("steps").getInteger(task.getCurrentStep()), 1));
    }
}
