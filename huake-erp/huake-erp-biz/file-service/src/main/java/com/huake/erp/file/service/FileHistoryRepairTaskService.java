package com.huake.erp.file.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.file.vo.req.FileHistoryRepairReqVo;
import com.huake.erp.file.vo.resp.FileHistoryRepairRespVo;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

/**
 * 提交历史附件后台任务，显式传递用户上下文并在应用日志中汇总执行结果。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
@Slf4j
@Service
public class FileHistoryRepairTaskService {

    @Resource
    private FileHistoryRepairService repairService;

    @Resource(name = "fileHistoryRepairExecutor")
    private ThreadPoolTaskExecutor executor;

    /**
     * 立即提交后台任务，不等待 OSS 或数据库修复完成。
     *
     * @param request 全库批量修复的预览开关
     * @return 用于检索应用日志的任务 ID，不表示文件已经修复成功
     * @throws ServiceException 后台队列已满
     */
    public Long submit(FileHistoryRepairReqVo request) {
        // 1. 传递当前用户和预览开关。
        SecurityUserInfo user = SecurityUtil.getUser();
        FileHistoryRepairReqVo snapshot = new FileHistoryRepairReqVo();
        snapshot.setDryRun(!Boolean.FALSE.equals(request.getDryRun()));
        // 任务不落库，用雪花 ID 串联提交、明细和汇总日志。
        Long taskId = IdWorker.getId();
        // 2. 专用线程池使用拒绝策略，队列满时明确失败，不在请求线程执行。
        try {
            executor.execute(() -> execute(taskId, snapshot, user));
        } catch (RejectedExecutionException exception) {
            log.warn("历史附件后台任务提交失败，taskId={}", taskId, exception);
            throw new ServiceException(FileErrorCode.FILE_REPAIR_FAILED);
        }
        log.info("历史附件后台任务已提交，taskId={}，dryRun={}", taskId, snapshot.getDryRun());
        return taskId;
    }

    private void execute(Long taskId, FileHistoryRepairReqVo request, SecurityUserInfo user) {
        long started = System.currentTimeMillis();
        // 下标沿用明细状态：0 无需修复、1 预览、2 成功、3 失败。
        int[] counts = new int[4];
        int total = 0;
        boolean completed = false;
        try {
            // 1. 每个后台任务独立设置用户上下文，任务结束后清理上下文。
            RequestContextHolder.resetRequestAttributes();
            HuakeSecurityContextHolder.clearRequestContext();
            SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext());
            SecurityUtil.setUser(user);
            SimpleUserContextHolder.setContext(SimpleUserInfo.from(user));
            MDC.put("traceId", String.valueOf(taskId));
            log.info("开始执行历史附件后台任务，taskId={}，dryRun={}", taskId, request.getDryRun());
            List<Long> fileIds = repairService.findCandidates();
            total = fileIds.size();
            // 2. 复用每个文件独立的读取、校验和短事务，单条失败不影响后续文件。
            for (Long fileId : fileIds) {
                counts[repairFile(taskId, fileId, request.getDryRun())]++;
            }
            completed = true;
        } catch (Exception exception) {
            log.error("历史附件后台任务中断，taskId={}", taskId, exception);
        } finally {
            try {
                logSummary(taskId, request, total, counts, completed, System.currentTimeMillis() - started);
            } finally {
                SecurityUtil.clearUser();
                SimpleUserContextHolder.clearContext();
                HuakeSecurityContextHolder.clearRequestContext();
                RequestContextHolder.resetRequestAttributes();
                MDC.clear();
            }
        }
    }

    private int repairFile(Long taskId, Long fileId, boolean dryRun) {
        try {
            FileHistoryRepairRespVo result = repairService.repair(fileId, dryRun);
            log.info("历史附件后台任务明细，taskId={}，result={}", taskId, JSON.toJSONString(result));
            return result.getStatus();
        } catch (Exception exception) {
            log.error("历史附件后台单文件处理失败，保留原数据并继续，taskId={}，fileId={}", taskId, fileId, exception);
            return 3;
        }
    }

    private void logSummary(Long taskId, FileHistoryRepairReqVo request, int total, int[] counts, boolean completed, long costMs) {
        log.info("历史附件后台任务汇总，taskId={}，dryRun={}，completed={}，total={}，success={}，failed={}，skipped={}，preview={}，costMs={}",
                taskId, request.getDryRun(), completed, total, counts[2], counts[3], counts[0], counts[1], costMs);
    }
}
