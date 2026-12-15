package com.huake.erp.wms.migration.service;

import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.migration.MigrationStatusReqDto;
import com.huake.erp.wms.api.dto.migration.MigrationStatusRespDto;
import com.huake.erp.wms.migration.dao.WmsMigrationBatchMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationBatch;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ERP 历史迁移成本自动续跑任务。
 *
 * <p>WMS 正向迁移检查点 18（REPLAY_ALL_HISTORICAL_COST_CNY）完成后批次进入 COST_PENDING(7) 并释放
 * WMS 侧执行租约，WMS 调度器不再推进；成本回放编排（拉取成本事实、ERP 回放成本、结果回写并封账）
 * 位于 ERP 侧，必须由本任务感知到 COST_PENDING 后自动续跑，否则批次将停留在 18|0 等待人工调用
 * replay-and-seal。领取采用乐观锁版本与租约双条件 CAS，多实例部署下不重复回放；回放失败保留租约
 * 做延时退避，到期后由下一轮自动重试，WMS 侧 accept/seal 携带幂等摘要，重放安全。</p>
 *
 * @author kimi0614
 * @since 2026-09-17
 */
@Slf4j
@Component
public class MigrationCostAutoTriggerRunner {

    /**
     * 单轮最多处理的批次数量，避免单轮长时间占用调度线程。
     */
    private static final int CLAIM_LIMIT = 3;

    /**
     * 领取租约时长（分钟）；回放失败按同时长退避，到期后自动重试。
     */
    private static final int LEASE_MINUTES = 10;

    /**
     * WMS MigrationBatchStatusEnum.EXECUTING：检查点仍在后台推进。
     */
    private static final int REMOTE_EXECUTING = 3;

    /**
     * WMS MigrationBatchStatusEnum.COST_PENDING：18 完成，等待 ERP 成本回放，本任务的触发点。
     */
    private static final int REMOTE_COST_PENDING = 7;

    @Resource
    private WmsMigrationBatchMapper batchMapper;

    @Resource
    private MigrationWmsGateway wmsGateway;

    @Resource
    private MigrationCostOrchestrationService costOrchestrationService;

    @Value("${HOSTNAME:local}")
    private String hostname;

    /**
     * 历史迁移成本自动续跑开关，默认关闭；变更配置后重启生效。
     */
    @Value("${wms.migration.cost-trigger.enabled:false}")
    private boolean enabled;

    /**
     * 显式开启后扫描可续跑批次并自动发起成本回放，默认间隔三十秒。
     */
    @Scheduled(fixedDelayString = "${wms.migration.cost-trigger.fixed-delay-ms:30000}")
    public void run() {
        if (!enabled) {
            return;
        }
        List<WmsMigrationBatch> candidates;
        try {
            candidates = batchMapper.selectCostReplayCandidates(LocalDateTime.now());
        } catch (RuntimeException exception) {
            log.error("迁移成本自动续跑候选扫描失败", exception);
            return;
        }
        int processed = 0;
        for (WmsMigrationBatch candidate : candidates) {
            if (processed >= CLAIM_LIMIT) {
                return;
            }
            if (processCandidate(candidate)) {
                processed++;
            }
        }
    }

    /**
     * 处理单个候选批次：CAS 领取、确认远端状态、按状态续跑或对齐快照。
     *
     * <p>领取成功后按批次操作人安装系统上下文再执行全部远程交互：状态查询、成本回放
     * 编排与快照对齐都经过 WMS Feign，调度线程无登录上下文会被认证拦截器以
     * "用户信息为空"拒绝；拦截器对无在线凭证的已登录上下文自动降级内部服务凭证，
     * 并以 SecurityCurrentUser 头携带租户、组织、操作人（WMS 内部凭证分支依赖该头）。</p>
     *
     * @param candidate 候选批次
     * @return 是否实际处理（领取成功）
     */
    private boolean processCandidate(WmsMigrationBatch candidate) {
        String owner = hostname + ":" + ProcessHandle.current().pid();
        LocalDateTime now = LocalDateTime.now();
        if (batchMapper.claimCostReplay(candidate.getId(), owner, now.plusMinutes(LEASE_MINUTES), now,
                candidate.getVersion()) != 1) {
            return false;
        }
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo operator = SecurityUserInfo.build(candidate.getTenantId(),
                candidate.getOrgId(), candidate.getOperatorId());
        try {
            SecurityUtil.setUser(operator);
            return doProcess(candidate, owner);
        } finally {
            SecurityUtil.clearUser();
            if (previousUser != null) {
                SecurityUtil.setUser(previousUser);
            }
        }
    }

    /**
     * 在已安装的系统上下文中执行候选批次的远程交互。
     *
     * @param candidate 已领取的候选批次
     * @param owner     本实例租约标识
     * @return 是否实际处理
     */
    private boolean doProcess(WmsMigrationBatch candidate, String owner) {
        try {
            MigrationStatusRespDto remote = queryRemoteStatus(candidate);
            Integer remoteStatus = remote == null ? null : remote.getStatus();
            if (remoteStatus != null && remoteStatus == REMOTE_EXECUTING) {
                // WMS 检查点仍在推进：不写快照（避免覆盖 execute 受理时的本地状态），直接释放租约下轮再看。
                batchMapper.releaseCostReplayLease(candidate.getId(), owner);
                return true;
            }
            if (remoteStatus != null && remoteStatus == REMOTE_COST_PENDING) {
                log.info("迁移批次进入成本待处理，自动发起成本回放与封账，erpBatchId={}，wmsBatchId={}",
                        candidate.getId(), candidate.getWmsMigrationBatchId());
                costOrchestrationService.replayAndExchange(candidate.getId());
                // 封账完成后重查远端真实终态（VERIFYING/SUCCEEDED 等），快照按真实状态对齐。
                remote = queryRemoteStatus(candidate);
            }
            syncRemoteSnapshot(candidate, remote);
            batchMapper.releaseCostReplayLease(candidate.getId(), owner);
            return true;
        } catch (RuntimeException exception) {
            String message = exception.getMessage() == null
                    ? exception.getClass().getSimpleName() : exception.getMessage();
            LocalDateTime failedAt = LocalDateTime.now();
            WmsMigrationBatch retry = new WmsMigrationBatch();
            retry.setId(candidate.getId());
            retry.setLastErrorCode("COST_AUTO_REPLAY_FAILED");
            retry.setLastErrorMessage(message.substring(0, Math.min(message.length(), 500)));
            retry.setExecutionOwner(owner);
            retry.setExecutionLeaseUntil(failedAt.plusMinutes(LEASE_MINUTES));
            retry.setUpdateBy(candidate.getOperatorId());
            batchMapper.updateById(retry);
            log.error("迁移成本自动续跑失败，保留租约延时重试，erpBatchId={}，wmsBatchId={}，owner={}",
                    candidate.getId(), candidate.getWmsMigrationBatchId(), owner, exception);
            return true;
        }
    }

    /**
     * 查询 WMS 侧批次真实状态。
     *
     * @param candidate 已领取的候选批次
     * @return WMS 状态响应
     */
    private MigrationStatusRespDto queryRemoteStatus(WmsMigrationBatch candidate) {
        MigrationStatusReqDto request = new MigrationStatusReqDto();
        request.setMigrationBatchId(candidate.getWmsMigrationBatchId());
        request.setOrgId(candidate.getOrgId());
        return wmsGateway.status(request);
    }

    /**
     * 将 WMS 远端状态对齐到本地编排快照（状态、阶段、检查点、最后错误）。
     *
     * <p>回放成功、批次终态（VERIFYING/SUCCEEDED/FAILED/DISCARDING 等）变化时统一走此方法，
     * 保持 ERP 快照与 WMS 真实状态一致，供状态查询与人工续跑使用。</p>
     *
     * @param candidate 已领取的候选批次
     * @param remote    WMS 状态响应
     */
    private void syncRemoteSnapshot(WmsMigrationBatch candidate, MigrationStatusRespDto remote) {
        if (remote == null) {
            return;
        }
        WmsMigrationBatch update = new WmsMigrationBatch();
        update.setId(candidate.getId());
        update.setOrchestrationStatus(remote.getStatus());
        update.setCurrentStageCode(remote.getCheckpointStageCode());
        update.setCheckpoint(String.valueOf(remote.getCheckpoint()));
        update.setLastErrorCode(remote.getLastErrorCode());
        update.setLastErrorMessage(remote.getLastErrorMessage());
        update.setUpdateBy(resolveUpdateBy(candidate));
        batchMapper.updateById(update);
    }

    /**
     * 解析快照回写操作人；调度线程没有登录上下文时回退批次操作人。
     *
     * @param batch ERP 迁移批次
     * @return 回写操作人 ID
     */
    private Long resolveUpdateBy(WmsMigrationBatch batch) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return user == null || user.getUserId() == null ? batch.getOperatorId() : user.getUserId();
    }
}
