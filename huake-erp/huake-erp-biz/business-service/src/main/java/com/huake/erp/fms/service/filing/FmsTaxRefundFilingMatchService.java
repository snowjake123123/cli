package com.huake.erp.fms.service.filing;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMapper;
import com.huake.erp.fms.filing.vo.req.FilingMatchReqVo;
import com.huake.erp.fms.filing.vo.resp.FilingMatchProgressRespVo;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 退税备案库资料匹配服务（用户主动触发的批量重匹配,R-32）。
 *
 * <p>语义（产品确认 2026-11-13）:对勾选的票<b>批量执行单票重建</b>
 * （{@link FmsTaxRefundFilingMaterialSyncService#rebuild}）——按来源关联链重新抓取各模块附件
 * 同步到备案库，按来源对齐关联行和来源文件引用（file_source=2）。
 * 用户手动上传(1)与既有匹配(2)的附件<b>保留不动</b>。
 * 异步执行,进度条实时显示获取进度百分比(逐票推进),对齐导入链路的 ImportProcess 体系。</p>
 *
 * <p>与惰性重建的关系:rebuild 是单票、打开资料弹框时自动触发;本服务是用户按钮触发的批量版
 * (勾选多票一次重匹配),对齐逻辑完全复用同一实现,不写第二套同步代码。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
public class FmsTaxRefundFilingMatchService {

    /** 组织级并发防重锁 TTL(分钟):匹配超时兜底防死锁 */
    private static final long LOCK_MINUTES = 30L;

    @Resource
    private FmsTaxRefundFilingMapper filingMapper;
    @Resource
    private FmsTaxRefundFilingMaterialSyncService materialSyncService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 启动资料匹配任务(异步):
     * <ol>
     *   <li>组织级并发防重(Redis 锁,对齐导入链路口径):同组织匹配进行中时拒绝重复发起;</li>
     *   <li>ImportProcess.start() 返回 taskId,前端轮询 /match/progress;</li>
     *   <li>异步线程逐票 rebuild:每票推进进度百分比(100×完成票数/总票数);</li>
     *   <li>单票失败吞异常仅记日志,不阻断其余票(失败票下次重匹配或打开弹框时再对齐)。</li>
     * </ol>
     *
     * @param req 勾选报关单号集合(@NotEmpty 校验)
     * @return taskId(前端轮询 /match/progress)
     */
    public String match(FilingMatchReqVo req) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<String> customsNos = req.getCustomsNos().stream()
                .filter(StrUtil::isNotBlank).map(String::trim).distinct()
                .collect(Collectors.toList());
        if (customsNos.isEmpty() || customsNos.stream().anyMatch(no ->
                filingMapper.selectFilingByCustomsNo(no, user.getOrgId()) == null)) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        // 组织级并发防重:同一组织同时只允许一个匹配任务(锁冲突提示对齐导入链路)
        String lockKey = String.format(CommonCachePrefix.IMPORT_LOCK,
                user.getTenantId(), "filingMatch", user.getOrgId());
        String token = String.valueOf(IdWorker.getId());
        Boolean locked = RedisUtil.tryLock(lockKey, token, LOCK_MINUTES, TimeUnit.MINUTES);
        if (!Boolean.TRUE.equals(locked)) {
            throw new ServiceException(CommonErrorCode.IMPORT_UN_FINISHED);
        }
        try {
            ImportProcess process = new ImportProcess(IdWorker.getId());
            JSONObject metadata = new JSONObject();
            metadata.put("filingMatchOwner", owner(user));
            metadata.put("status", "RUNNING");
            metadata.put("addedFileCount", 0);
            metadata.put("removedFileCount", 0);
            metadata.put("failedBillCount", 0);
            process.setParsedData(metadata);
            importProgressService.setProgress(process);
            Locale locale = UserLocaleContextHolder.getLocale();
            threadPoolTaskExecutor.execute(() -> {
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    UserLocaleContextHolder.setLocale(locale);
                    doMatch(customsNos, user, process);
                } catch (Exception e) {
                    log.error("资料匹配任务执行失败, orgId={}, ticketCount={}", user.getOrgId(), customsNos.size(), e);
                    int done = metadata.getIntValue("processedBillCount");
                    int knownFailures = metadata.getIntValue("failedBillCount");
                    int failures = knownFailures + customsNos.size() - done;
                    metadata.put("failedBillCount", failures);
                    metadata.put("status", done > knownFailures ? "PARTIAL_FAILED" : "FAILED");
                    metadata.put("message", "资料匹配异常，失败 " + failures + " 票");
                    process.setImportStatus(false);
                } finally {
                    try {
                        importProgressService.endProgress(process);
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                        UserLocaleContextHolder.clear();
                        RedisUtil.unlock(lockKey, token);
                    }
                }
            });
            return String.valueOf(process.getTaskId());
        } catch (RuntimeException e) {
            RedisUtil.unlock(lockKey, token);
            throw e;
        }
    }

    public FilingMatchProgressRespVo matchProgress(String taskId) {
        ImportProcess process;
        try {
            process = importProgressService.getProgress(Long.valueOf(taskId));
        } catch (NumberFormatException e) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        if (process == null || process.getParsedData() == null
                || !owner(SecurityUtil.getUser()).equals(process.getParsedData().getString("filingMatchOwner"))) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        FilingMatchProgressRespVo vo = new FilingMatchProgressRespVo();
        vo.setTaskId(taskId);
        vo.setProgress(process.getProgress() == null ? 0 : process.getProgress().intValue());
        vo.setFinished(Boolean.TRUE.equals(process.getIsEnd()));
        JSONObject metadata = process.getParsedData();
        vo.setStatus(metadata.getString("status"));
        vo.setAddedFileCount(metadata.getIntValue("addedFileCount"));
        vo.setRemovedFileCount(metadata.getIntValue("removedFileCount"));
        vo.setFailedBillCount(metadata.getIntValue("failedBillCount"));
        vo.setResultMsg(vo.getFinished() ? process.getParsedData().getString("message") : "同步中");
        return vo;
    }

    private String owner(SecurityUserInfo user) {
        return user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId();
    }

    // ==================== 私有方法 ====================

    /**
     * 批量匹配执行:逐票 rebuild(对齐逻辑完全复用单票实现)+ 进度逐票推进。
     */
    private void doMatch(List<String> customsNos, SecurityUserInfo user, ImportProcess process) {
        int total = customsNos.size();
        int done = 0;
        int addedFiles = 0;
        int deletedFiles = 0;
        int failed = 0;
        log.info("资料匹配任务start, orgId={}, 票数={}", user.getOrgId(), total);
        for (String customsNo : customsNos) {
            try {
                FmsTaxRefundFilingMaterialSyncService.RebuildResult result = materialSyncService.rebuild(customsNo, user.getOrgId());
                if (result != null) {
                    addedFiles += result.getInsertedFiles();
                    deletedFiles += result.getDeletedFiles();
                }
            } catch (Exception e) {
                failed++;
                log.error("资料匹配单票重建失败, orgId={}, customsNo={}", user.getOrgId(), customsNo, e);
            }
            done++;
            process.getParsedData().put("processedBillCount", done);
            process.getParsedData().put("addedFileCount", addedFiles);
            process.getParsedData().put("removedFileCount", deletedFiles);
            process.getParsedData().put("failedBillCount", failed);
            process.setProgress(100.0 * done / total);
            importProgressService.setProgress(process);
        }
        process.setImportStatus(failed == 0);
        String status = failed == 0 ? "SUCCESS" : failed == total ? "FAILED" : "PARTIAL_FAILED";
        process.getParsedData().put("status", status);
        process.getParsedData().put("message", String.format(
                "%s，新增附件 %d 份，移除 %d 份，失败 %d 票",
                failed == total ? "匹配失败" : failed > 0 ? "部分匹配失败" : "匹配完成", addedFiles, deletedFiles, failed));
        log.info("资料匹配任务end, orgId={}, 票数={}, 新增附件={}, 删除附件={}, 失败票={}",
                user.getOrgId(), total, addedFiles, deletedFiles, failed);
    }
}
