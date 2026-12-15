package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.SysDingTalkErrorCode;
import com.huake.erp.user.dao.SysDingTalkOrgMapper;
import com.huake.erp.user.entity.SysDingTalkOrg;
import com.huake.erp.user.enums.SysDingTalkOrgStatusEnum;
import com.huake.erp.user.enums.SysDingTalkSyncStatusEnum;
import com.huake.erp.user.enums.SysDingTalkSyncTriggerEnum;
import com.huake.erp.user.service.SysDingTalkDirectorySyncService;
import com.huake.erp.user.vo.resp.SysDingTalkSyncResultDto;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * 钉钉通讯录每日定时同步任务
 *
 * @author lwk
 * @since 2026-08-03
 */
@Slf4j
@Component
public class SysDingTalkDirectorySyncHandler {

    @Resource
    private SysDingTalkOrgMapper orgMapper;

    @Resource
    private SysDingTalkDirectorySyncService syncService;

    /**
     * 遍历所有活跃钉钉组织，异步执行后按组织汇总结果。
     */
    @XxlJob("sysDingTalkDirectorySyncHandler")
    public void sysDingTalkDirectorySyncHandler() {
        String startTime = DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN);
        XxlJobHelper.log("定时任务【钉钉通讯录同步】{}", startTime);
        log.info("=========== 定时任务start 【钉钉通讯录同步】{}", startTime);

        try {
            List<SysDingTalkOrg> orgs = orgMapper.selectActiveOrgsForJob(
                    SysDingTalkOrgStatusEnum.ACTIVE.getValue());
            XxlJobHelper.log("查询到{}个活跃钉钉组织", orgs.size());
            log.info("SysDingTalk sync job found {} active orgs", orgs.size());

            List<CompletableFuture<SysDingTalkSyncResultDto>> futures = new ArrayList<>();
            List<SysDingTalkSyncResultDto> submitFailures = new ArrayList<>();
            for (SysDingTalkOrg org : orgs) {
                try {
                    CompletableFuture<SysDingTalkSyncResultDto> future = syncService.submitAsync(
                            org, org.getCreateBy(), SysDingTalkSyncTriggerEnum.SCHEDULED);
                    futures.add(future.handle((result, error) -> error == null
                            ? result : buildAsyncFailureResult(org, error)));
                } catch (ServiceException e) {
                    submitFailures.add(buildSubmitResult(org, e));
                } catch (Exception e) {
                    submitFailures.add(buildSubmitResult(org, e));
                }
            }

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            List<SysDingTalkSyncResultDto> results = new ArrayList<>(submitFailures);
            for (CompletableFuture<SysDingTalkSyncResultDto> future : futures) {
                results.add(future.join());
            }

            int successCount = 0;
            int failCount = 0;
            int cancelledCount = 0;
            for (SysDingTalkSyncResultDto result : results) {
                if (Objects.equals(result.getStatus(), SysDingTalkSyncStatusEnum.SUCCESS.getValue())) {
                    successCount++;
                    continue;
                }
                if (Objects.equals(result.getStatus(), SysDingTalkSyncStatusEnum.CANCELLED.getValue())) {
                    cancelledCount++;
                    continue;
                }
                failCount++;
                XxlJobHelper.log("组织同步失败, tenantId={}, orgId={}, error={}",
                        result.getTenantId(), result.getOrgId(), result.getErrorMessage());
            }

            String summary = String.format("钉钉通讯录同步完成，总数%d个，成功%d个，失败%d个，取消%d个",
                    orgs.size(), successCount, failCount, cancelledCount);
            if (failCount > 0) {
                XxlJobHelper.handleFail(summary);
            } else {
                XxlJobHelper.handleSuccess(summary);
            }
        } catch (Exception e) {
            String message = "钉钉通讯录同步任务异常: " + e.getMessage();
            XxlJobHelper.log(message);
            log.error("SysDingTalk sync job error", e);
            XxlJobHelper.handleFail(message);
        }
    }

    private SysDingTalkSyncResultDto buildSubmitResult(SysDingTalkOrg org, Exception e) {
        SysDingTalkSyncResultDto result = new SysDingTalkSyncResultDto();
        result.setTenantId(org.getTenantId());
        result.setOrgId(org.getOrgId());
        result.setDingOrgId(org.getId());
        boolean syncRunning = e instanceof ServiceException serviceException
                && serviceException.getResultCode() != null
                && serviceException.getResultCode().getCode() == SysDingTalkErrorCode.DINGTALK_SYNC_RUNNING.getCode();
        result.setStatus(syncRunning
                ? SysDingTalkSyncStatusEnum.CANCELLED.getValue() : SysDingTalkSyncStatusEnum.FAILED.getValue());
        result.setErrorMessage(e.getMessage());
        if (syncRunning) {
            XxlJobHelper.log("组织已有同步任务运行，本次跳过, tenantId={}, orgId={}",
                    org.getTenantId(), org.getOrgId());
        } else {
            log.error("Submit SysDingTalk sync failed, tenantId={}, orgId={}",
                    org.getTenantId(), org.getOrgId(), e);
        }
        return result;
    }

    private SysDingTalkSyncResultDto buildAsyncFailureResult(SysDingTalkOrg org, Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null
                ? error.getCause() : error;
        SysDingTalkSyncResultDto result = new SysDingTalkSyncResultDto();
        result.setTenantId(org.getTenantId());
        result.setOrgId(org.getOrgId());
        result.setDingOrgId(org.getId());
        result.setStatus(SysDingTalkSyncStatusEnum.FAILED.getValue());
        result.setErrorMessage(cause.getMessage());
        log.error("Async SysDingTalk sync failed, tenantId={}, orgId={}",
                org.getTenantId(), org.getOrgId(), cause);
        return result;
    }
}
