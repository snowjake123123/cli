package com.huake.erp.wms.migration.service;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReconcileRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 指定旧补修任务的管理入口，复用调度锁隔离执行，事务提交后才释放锁。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairReconcileService {
    /**
     * 仅串行化停止请求、新页领取和本地编排，禁止持有此锁跨远程调用。
     */
    static final String ADMISSION_LOCK = "wms:inventory-repair:admission";
    private final HistoricalInventoryRepairReconcilePersistService persistService;
    private final HistoricalInventoryRepairReconcilePlanner planner;
    private final HistoricalInventoryRepairTaskService taskService;
    private final HistoricalInventoryRepairPageClosureService pageClosureService;

    /**
     * 默认只核对；收尾按锁内最新证据判断，原只读拣货预检页恢复仍校验申请摘要。
     *
     * @param request 指定任务及操作
     * @return 核对报告；执行繁忙或证据不足时返回阻塞原因
     */
    public InventoryRepairReconcileRespVo reconcile(InventoryRepairReconcileReqVo request) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        validate(request, simpleUser);
        log.info("开始核对库存补修旧任务，taskId={}，action={}，operatorId={}",
                request.getTaskId(), request.getAction(), simpleUser.getUserId());
        // 停止请求不争长页锁；授权失败也不能泄露另一根的执行状态。
        var root = persistService.authorizedRoot(request.getTaskId(), simpleUser);
        if (request.getAction() == 3) {
            if (!RedissonUtil.tryLock(ADMISSION_LOCK, 2, TimeUnit.SECONDS)) {
                return busy(request, root, false);
            }
            try {
                return persistService.requestStop(request, simpleUser);
            } finally {
                RedissonUtil.unlock(ADMISSION_LOCK);
            }
        }
        List<String> heldLocks = new ArrayList<>();
        try {
            // 1. 与主编排、旧串行worker及全部新槽位互斥；不以过期心跳代替执行隔离。
            for (String key : lockKeys()) {
                if (!RedissonUtil.tryLock(key, 0, TimeUnit.SECONDS)) {
                    log.info("库存补修仍有编排或页执行，暂不核对收尾，taskId={}", request.getTaskId());
                    return busy(request, root, true);
                }
                heldLocks.add(key);
            }
            // 2. 调用独立事务Bean，返回时事务已提交或回滚，之后才能释放调度锁。
            // 核对事务先结束，再执行显式申请的原预检页远程查询或重放，禁止跨网络持有数据库事务。
            if (request.getAction() == 1) {
                // 停止屏障下接管原在途页；仅查询和归集已提交回执，不调用process。
                for (var page : persistService.stoppedPages(request, simpleUser)) {
                    taskService.drainStoppedPage(page);
                }
            }
            InventoryRepairReconcileRespVo result = persistService.reconcile(request, simpleUser);
            if (request.getAction() == 2) {
                return resumePrecheck(request, result, simpleUser);
            }
            if (request.getAction() == 1 && !Boolean.TRUE.equals(result.getClosed())) {
                // 封页跨网络但不跨ERP数据库事务；最终收尾重新认证并匹配全部原页快照。
                var seals = pageClosureService.seal(request, result, simpleUser);
                if (!seals.isEmpty()) {
                    result = persistService.closeSealedPages(request, simpleUser, seals);
                }
            }
            log.info("库存补修任务核对完成，taskId={}，rootTaskId={}，canClose={}，closed={}，issues={}",
                    request.getTaskId(), result.getRootTaskId(), result.getCanClose(), result.getClosed(), result.getIssues().size());
            return result;
        } finally {
            for (int index = heldLocks.size() - 1; index >= 0; index--) {
                RedissonUtil.unlock(heldLocks.get(index));
            }
        }
    }

    private InventoryRepairReconcileRespVo busy(InventoryRepairReconcileReqVo request,
                                                InventoryRepairTask root, boolean draining) {
        InventoryRepairReconcileRespVo report = new InventoryRepairReconcileRespVo();
        report.setTaskId(request.getTaskId());
        report.setRootTaskId(root.getId());
        report.setIssues(new ArrayList<>());
        report.setCanClose(false);
        report.setClosed(false);
        report.setCanResumePrecheck(false);
        report.setResumedPrecheck(false);
        persistService.decorateStop(report, root, draining);
        planner.issue(report, request.getTaskId(), "REPAIR_RECONCILE_WORKER_BUSY");
        return report;
    }

    private InventoryRepairReconcileRespVo resumePrecheck(InventoryRepairReconcileReqVo request,
                                                          InventoryRepairReconcileRespVo report, SimpleUserInfo user) {
        if (!Boolean.TRUE.equals(report.getCanResumePrecheck())) {
            return report;
        }
        if (!Objects.equals(request.getExpectedDigest(), report.getEvidenceDigest())) {
            planner.issue(report, request.getTaskId(), "REPAIR_RECONCILE_EVIDENCE_CHANGED");
            report.setCanResumePrecheck(false);
            return report;
        }
        boolean resumed = taskService.resumePrecheckPage(request);
        InventoryRepairReconcileReqVo inspect = new InventoryRepairReconcileReqVo();
        inspect.setTaskId(request.getTaskId());
        InventoryRepairReconcileRespVo after = persistService.reconcile(inspect, user);
        after.setResumedPrecheck(resumed);
        log.info("库存补修原拣货预检页恢复完成，taskId={}，operatorId={}，resumed={}",
                request.getTaskId(), user.getUserId(), resumed);
        return after;
    }

    private List<String> lockKeys() {
        List<String> keys = new ArrayList<>();
        keys.add(HistoricalInventoryRepairGlobalService.GLOBAL_LOCK);
        keys.add(HistoricalInventoryRepairTaskService.WORKER_LOCK);
        for (int slot = 0; slot < HistoricalInventoryRepairTaskService.PARALLEL_ORGANIZATIONS; slot++) {
            keys.add(HistoricalInventoryRepairTaskService.WORKER_LOCK + ":slot:" + slot);
        }
        return keys;
    }

    private void validate(InventoryRepairReconcileReqVo request, SimpleUserInfo user) {
        if (user == null || !JHLongUtil.isNotNullOrZero(user.getTenantId()) || !JHLongUtil.isNotNullOrZero(user.getOrgId())
                || !JHLongUtil.isNotNullOrZero(user.getUserId()) || request == null
                || !JHLongUtil.isNotNullOrZero(request.getTaskId()) || request.getTaskId() < 0
                || request.getAction() == null || !List.of(0, 1, 2, 3).contains(request.getAction())
                || request.getAction() == 2 && (request.getExpectedDigest() == null
                || !request.getExpectedDigest().matches("[a-f0-9]{64}"))
                || request.getAction() != 0 && (request.getReason() == null
                || request.getReason().isBlank() || request.getReason().length() > 500)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }
}
