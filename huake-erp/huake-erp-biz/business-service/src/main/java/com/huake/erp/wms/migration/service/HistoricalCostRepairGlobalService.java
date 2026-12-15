package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.vo.req.InventoryRepairCostHandoffReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairCostSubmitReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairItemsPageReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairItemRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 独立成本全局入口；复用原队列及核对协议，成本错误不会重新提交库存步骤。
 *
 * @author kimi0614
 * @since 2026-10-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalCostRepairGlobalService {
    private final HistoricalInventoryRepairGlobalService globalService;
    private final HistoricalInventoryRepairCostFlowService flowService;
    private final HistoricalInventoryRepairTaskService taskService;
    private final HistoricalInventoryRepairReconcilePersistService reconcilePersistService;
    /**
     * 原有跨库成本意图与回执能力已安装后才允许执行独立成本链。
     */
    @Value("${wms.migration.repair.algorithm-cost.enabled:false}")
    private boolean algorithmCostEnabled;

    /**
     * 显式移交尚未生成过任务的成本尾阶段，不停止已领取库存页、不改根状态或原范围。
     *
     * @param request 原库存根及原因
     * @return 原库存根当前状态
     */
    public InventoryRepairTaskRespVo handoff(InventoryRepairCostHandoffReqVo request) {
        SimpleUserInfo user = requireUser();
        return locked(() -> globalService.response(flowService.handoff(request.getSourceRootId(), request.getReason(), user)));
    }

    /**
     * 指定库存根完成后创建或复用当前成本轮；完整结束且核账通过后可提交下一轮。
     *
     * @param request 原库存根ID
     * @return 独立成本根当前状态
     */
    public InventoryRepairTaskRespVo run(InventoryRepairCostSubmitReqVo request) {
        SimpleUserInfo user = requireUser();
        log.info("开始核验独立成本补修提交条件，sourceRootId={}", request.getSourceRootId());
        if (!algorithmCostEnabled) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return locked(() -> {
            // 原终态标记还必须有完整任务账、页审计和主计数闭合，不能仅信SQL覆盖的status。
            InventoryRepairReconcileReqVo inspect = new InventoryRepairReconcileReqVo();
            inspect.setTaskId(request.getSourceRootId());
            var report = reconcilePersistService.reconcile(inspect, user);
            if (report.getIssues().stream().anyMatch(issue -> !"REPAIR_RECONCILE_ALREADY_TERMINAL".equals(issue.getCode()))) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            return globalService.response(flowService.submitCost(request.getSourceRootId(), user));
        });
    }

    /**
     * 查询最近独立成本根，库存根不会覆盖此结果。
     *
     * @return 成本根及完整分类状态
     */
    public InventoryRepairTaskRespVo latest() {
        return globalService.latest(true);
    }

    /**
     * 轻量查询独立成本根当前已提交组织进度。
     *
     * @return 成本根及当前阶段子任务
     */
    public InventoryRepairTaskRespVo progress() {
        return globalService.progress(true);
    }

    /**
     * 查询最近成本根的首批明细；数据分页仍由既有任务服务执行。
     *
     * @return 前一百条对象审计
     */
    public Page<InventoryRepairItemRespVo> latestItems() {
        InventoryRepairTaskRespVo root = latest();
        InventoryRepairItemsPageReqVo request = new InventoryRepairItemsPageReqVo();
        request.setTaskId(root.getId());
        request.setPageNum(1);
        request.setPageSize(100);
        return taskService.itemsForMaster(root.getId(), request);
    }

    private InventoryRepairTaskRespVo locked(Supplier<InventoryRepairTaskRespVo> operation) {
        // 1. 固定锁序与全库编排相同，只阻止新派发，不等待长页或跨库调用。
        if (!RedissonUtil.tryLock(HistoricalInventoryRepairGlobalService.GLOBAL_LOCK, 2, TimeUnit.SECONDS)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        try {
            if (!RedissonUtil.tryLock(HistoricalInventoryRepairReconcileService.ADMISSION_LOCK, 2, TimeUnit.SECONDS)) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            try {
                // 2. 持久化Bean返回时本地事务已提交，之后才能释放调度锁。
                return operation.get();
            } finally {
                RedissonUtil.unlock(HistoricalInventoryRepairReconcileService.ADMISSION_LOCK);
            }
        } finally {
            RedissonUtil.unlock(HistoricalInventoryRepairGlobalService.GLOBAL_LOCK);
        }
    }

    private SimpleUserInfo requireUser() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user == null || !JHLongUtil.isNotNullOrZero(user.getTenantId()) || !JHLongUtil.isNotNullOrZero(user.getOrgId())
                || !JHLongUtil.isNotNullOrZero(user.getUserId())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return user;
    }
}
