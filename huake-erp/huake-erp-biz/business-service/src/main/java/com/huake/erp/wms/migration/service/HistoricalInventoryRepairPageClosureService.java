package com.huake.erp.wms.migration.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchRespDto;
import com.huake.erp.wms.migration.client.MigrationWmsClient;
import com.huake.erp.wms.migration.dao.InventoryRepairTaskMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.InventoryRepairPageClosure;
import com.huake.erp.wms.vo.req.InventoryRepairReconcileReqVo;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import com.huake.erp.wms.vo.resp.InventoryRepairReconcileRespVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 在ERP全部补修调度锁内请求WMS永久封住原未知执行页，不持有ERP数据库事务。
 *
 * @author kimi0614
 * @since 2026-10-16
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HistoricalInventoryRepairPageClosureService {
    private final InventoryRepairTaskMapper taskMapper;
    private final MigrationWmsClient wmsClient;
    private final MigrationDigestService digestService;

    /**
     * 仅收尾申请且全部问题都是远程未知时尝试封页；已提交或任何未知响应继续阻止关闭。
     *
     * @param request 原任务及明确收尾原因
     * @param report  已完成权限、范围、审计及主子关系核对的报告
     * @param user    原根任务创建人
     * @return 已取得永久取消证明的原任务快照，不代表主任务已关闭
     */
    public List<InventoryRepairPageClosure> seal(InventoryRepairReconcileReqVo request,
                                                 InventoryRepairReconcileRespVo report, SimpleUserInfo user) {
        if (!Objects.equals(request.getAction(), 1) || Boolean.TRUE.equals(report.getClosed())
                || report.getIssues().isEmpty() || report.getIssues().stream()
                .anyMatch(issue -> !"REPAIR_RECONCILE_REMOTE_RESULT_UNPROVEN".equals(issue.getCode()))) {
            return List.of();
        }
        // 1. 任务ID只能来自已授权根任务的核对结果；一次读取后纯计算校验，不能跨范围封页。
        List<Long> ids = report.getIssues().stream().map(issue -> issue.getSourceId()).distinct().toList();
        List<InventoryRepairTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<InventoryRepairTask>()
                .eq(InventoryRepairTask::getDeleteFlag, 0).eq(InventoryRepairTask::getCreateBy, user.getUserId())
                .in(InventoryRepairTask::getId, ids).orderByAsc(InventoryRepairTask::getId));
        if (tasks.size() != ids.size() || tasks.stream().anyMatch(task -> !eligible(task, report))) {
            return List.of();
        }
        log.info("开始封存库存补修未知执行页，rootTaskId={}，pages={}", report.getRootTaskId(), tasks.size());
        // 2. 只请求永久取消，绝不调用process；每页独立提交，部分成功保留证明供再次收尾使用。
        List<InventoryRepairPageClosure> seals = new ArrayList<>();
        for (InventoryRepairTask task : tasks) {
            InventoryRepairPageClosure seal = sealPage(task, request.getReason());
            if (seal != null) {
                seals.add(seal);
            }
        }
        log.info("库存补修未知执行页封存结果，rootTaskId={}，confirmed={}，total={}",
                report.getRootTaskId(), seals.size(), tasks.size());
        return seals;
    }

    private boolean eligible(InventoryRepairTask task, InventoryRepairReconcileRespVo report) {
        if (!List.of(3, 4, 5, 8).contains(task.getRepairType())
                || !Objects.equals(task.getMode(), 1)
                || !Objects.equals(task.getStatus(), 5) || task.getFinishedAt() != null
                || !Objects.equals(task.getRequestDigest(), digestService.digest(JSON.parse(task.getScopePayload())))) {
            return false;
        }
        InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
        return scope.getSteps() != null && task.getCurrentStep() != null && task.getCurrentStep() >= 0
                && task.getCurrentStep() < scope.getSteps().size()
                && (Objects.equals(task.getRepairType(), 8)
                ? List.of(1, 2, 3).contains(scope.getSteps().get(task.getCurrentStep()))
                : Objects.equals(scope.getSteps().get(task.getCurrentStep()), 1))
                && report.getTasks().stream().anyMatch(row -> Objects.equals(row.getId(), task.getId())
                && Objects.equals(row.getTenantId(), task.getTenantId()) && Objects.equals(row.getOrgId(), task.getOrgId())
                && Objects.equals(row.getStatus(), task.getStatus()) && Objects.equals(row.getCursorId(), task.getCursorId())
                && Objects.equals(row.getCurrentStep(), task.getCurrentStep()));
    }

    /**
     * 保留原租户组织与创建人身份；取消响应丢失时不推断成功，重复请求从WMS原回执确认。
     */
    private InventoryRepairPageClosure sealPage(InventoryRepairTask task, String reason) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            SecurityUserInfo context = SecurityUserInfo.build(task.getTenantId(), task.getOrgId(), task.getCreateBy());
            SecurityUtil.setUser(context);
            HuakeSecurityContextHolder.setContext(context);
            // 类型3/4/5沿事实控制面、类型8沿补链控制面封存，绝不重发process。
            InventoryRepairBatchReqDto cancellation = request(task, reason);
            BaseResult<InventoryRepairBatchRespDto> response = Objects.equals(task.getRepairType(), 8)
                    ? wmsClient.cancelReceiptBatchRepair(cancellation) : wmsClient.cancelInventoryFactRepair(cancellation);
            InventoryRepairBatchRespDto page = response != null && response.isSuccess() ? response.getData() : null;
            if (!confirmedCancellation(task, page)) {
                log.warn("原执行页未取得永久取消证明，保留待核对，taskId={}", task.getId());
                return null;
            }
            return new InventoryRepairPageClosure(task.getId(), digestService.digest(task), page.getCancellationDigest());
        } catch (RuntimeException exception) {
            log.warn("封存原执行页结果未确认，保留待核对，taskId={}", task.getId(), exception);
            return null;
        } finally {
            SecurityUtil.clearUser();
            if (previous != null) {
                HuakeSecurityContextHolder.setContext(previous);
                SecurityUtil.setUser(previous);
            }
        }
    }

    /**
     * 只认可明确永久取消的原页；正常已提交页、响应缺字段和伪空末页均不能用于关闭。
     */
    private boolean confirmedCancellation(InventoryRepairTask task, InventoryRepairBatchRespDto page) {
        if (page != null) {
            InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
            HistoricalInventoryRepairReceiptSupport.validateCancellation(task, page, scope.getSteps().get(task.getCurrentStep()));
        }
        return page != null && Boolean.TRUE.equals(page.getCancelled()) && Boolean.FALSE.equals(page.getFinished())
                && Objects.equals(page.getNextCursorId(), task.getCursorId()) && page.getItems() != null
                && page.getItems().isEmpty() && page.getCancellationDigest() != null
                && page.getCancellationDigest().matches("[a-f0-9]{64}");
    }

    private InventoryRepairBatchReqDto request(InventoryRepairTask task, String reason) {
        InventoryRepairSubmitReqVo scope = JSON.parseObject(task.getScopePayload(), InventoryRepairSubmitReqVo.class);
        InventoryRepairBatchReqDto request = new InventoryRepairBatchReqDto();
        request.setResponseVersion(2);
        request.setRepairType(task.getRepairType());
        request.setTaskId(task.getId());
        request.setPrecheckTaskId(task.getPrecheckTaskId());
        request.setTenantId(task.getTenantId());
        request.setOrgId(task.getOrgId());
        request.setOperatorId(task.getCreateBy());
        request.setMode(task.getMode());
        request.setStep(scope.getSteps().get(task.getCurrentStep()));
        request.setCursorId(task.getCursorId());
        request.setAllOrg(scope.getAllOrg());
        request.setSkuPdIds(scope.getSkuPdIds());
        request.setBillIds(scope.getBillIds());
        request.setClosureReason(reason);
        return request;
    }
}
