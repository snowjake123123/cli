package com.huake.erp.fms.service.customs;

import com.huake.erp.business.service.imports.BizImportBatchService;
import com.huake.erp.common.ImportProcess;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.service.ImportProgressService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.customs.enums.CustomsImportResultStatusEnum;
import com.huake.erp.fms.customs.vo.req.CustomsDeclarationImportReqVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 电子报关单 XML 导入编排服务：文件只解析一次，Dec 逐张委托独立事务处理。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Slf4j
@Service
public class FmsTaxRefundCustomsImportService {
    private static final long MAX_FILE_BYTES = 50L * 1024 * 1024;
    private static final int MAX_DECLARATIONS = 200;
    private static final String REQUEST_KEY_PREFIX = "fms:taxRefund:customs:import:";
    private static final String SAVE_LOCK_PREFIX = "fms:taxRefund:customs:save:";
    private static final int SAVE_LOCK_WAIT_SECONDS = 30;

    @Resource
    private SysFileService sysFileService;
    @Resource
    private com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialTriggerService materialTriggerService;
    @Resource
    private com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService operationLogService;
    @Resource
    private ImportProgressService importProgressService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor executor;
    @Resource
    private FmsTaxRefundCustomsRecordService recordService;
    @Resource
    private FmsTaxRefundCustomsImportDetailService importDetailService;
    @Resource
    private FmsTaxRefundCustomsDeclarationMapper declarationMapper;
    @Resource
    private BizImportBatchService importBatchService;
    @Resource
    private RedissonClient redissonClient;

    /**
     * 创建异步导入任务。同一组织对同一预上传文件的并发提交复用首个任务，
     * 不要求前端构造 requestNo；任务号会作为服务端审计请求号。
     */
    public BaseResult<ImportProcess> importXml(CustomsDeclarationImportReqVo req) {
        long startedAt = System.nanoTime();
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("电子报关单导入请求，tenantId={}, orgId={}, userId={}, fileId={}",
                user.getTenantId(), user.getOrgId(), user.getUserId(), req.getFileId());
        String key = buildRequestKey(user, req.getFileId());
        ImportProcess previousProcess = getExistingProcess(key);
        if (previousProcess != null) {
            log.info("电子报关单导入复用任务，fileId={}, taskId={}, requestKey={}",
                    req.getFileId(), previousProcess.getTaskId(), key);
            return BaseResult.ofSuccessWithErrorCodeI18nKey(FmsErrorCode.E70825, previousProcess);
        }
        SysFile file = resolveFile(req);
        validateFile(file);
        byte[] bytes = sysFileService.getFileInputStream(file.getFileStoragePath());
        if (bytes == null || bytes.length == 0) {
            throw new ServiceException(FmsErrorCode.E70820);
        }
        if (bytes.length > MAX_FILE_BYTES) {
            throw new ServiceException(FmsErrorCode.E70822);
        }
        List<CustomsXmlDocument> documents = CustomsXmlParser.parse(bytes);
        CustomsXmlValidator.validate(documents);
        if (documents.size() > MAX_DECLARATIONS) {
            throw new ServiceException(FmsErrorCode.E70823);
        }
        log.info("电子报关单文件解析完成，tenantId={}, orgId={}, fileId={}, fileName={}, fileHash={}, bytes={}, documents={}, elapsedMs={}",
                user.getTenantId(), user.getOrgId(), file.getFileId(), file.getFileRealName(), file.getMd5Code(),
                bytes.length, documents.size(), elapsedMillis(startedAt));
        ImportProcess process = importProgressService.start();
        process.setTotalRows((long) documents.size());
        importProgressService.setProgress(process);
        if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(key, String.valueOf(process.getTaskId()), 600L))) {
            // 并发请求以最先创建的任务为准，避免同一文件重复导入。
            previousProcess = getExistingProcess(key);
            if (previousProcess != null) {
                log.info("电子报关单并发提交复用任务，fileId={}, taskId={}, requestKey={}",
                        file.getFileId(), previousProcess.getTaskId(), key);
                return BaseResult.ofSuccessWithErrorCodeI18nKey(FmsErrorCode.E70825, previousProcess);
            }
            // 幂等键在竞争窗口中过期时，以本次任务重新尝试占位，避免返回空任务。
            if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(key, String.valueOf(process.getTaskId()), 600L))) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(FmsErrorCode.E70825, getExistingProcess(key));
            }
        }
        String requestNo = "CUSTOMS_IMPORT_" + process.getTaskId();
        try {
            log.info("电子报关单导入任务提交，taskId={}, requestNo={}, tenantId={}, orgId={}, fileId={}, documents={}",
                    process.getTaskId(), requestNo, user.getTenantId(), user.getOrgId(), file.getFileId(), documents.size());
            executor.execute(() -> runImport(documents, file, requestNo, process, user, key));
        } catch (RuntimeException e) {
            log.error("电子报关单导入任务提交失败，taskId={}, fileId={}, requestKey={}",
                    process.getTaskId(), file.getFileId(), key, e);
            clearRequestKey(key, process.getTaskId());
            process.getImportResultList().add(ImportValidatorResult.error("CUSTOMS_IMPORT_TASK_FAILED"));
            importProgressService.endProgress(process);
            throw e;
        }
        return BaseResult.ofSuccess(process);
    }

    private String buildRequestKey(SecurityUserInfo user, Long fileId) {
        return REQUEST_KEY_PREFIX + user.getTenantId() + ":" + user.getOrgId() + ":file:" + fileId;
    }

    /**
     * 进度键可能先于模块幂等键失效。发现陈旧任务号时先删除它，避免返回空任务。
     */
    private ImportProcess getExistingProcess(String key) {
        String taskId = RedisUtil.strGet(key);
        if (taskId == null || taskId.isBlank()) {
            return null;
        }
        try {
            ImportProcess process = importProgressService.getProgress(Long.valueOf(taskId));
            if (process != null) {
                return process;
            }
        } catch (NumberFormatException e) {
            log.warn("电子报关单导入幂等键任务号非法，key={}", key);
        }
        // 原子比较后删除，防止陈旧任务误删竞争窗口中新建任务的幂等键。
        RedisUtil.unlock(key, taskId);
        return null;
    }

    private SysFile resolveFile(CustomsDeclarationImportReqVo req) {
        return sysFileService.getFileByFileId(req.getFileId());
    }

    private void validateFile(SysFile file) {
        if (file == null || file.getFileId() == null || file.getFileStoragePath() == null) {
            throw new ServiceException(FmsErrorCode.E70820);
        }
        String name = file.getFileRealName() == null ? "" : file.getFileRealName().toLowerCase();
        if (!name.endsWith(".xml")) {
            throw new ServiceException(FmsErrorCode.E70821);
        }
        if (file.getFileBytes() != null && file.getFileBytes() > MAX_FILE_BYTES) {
            throw new ServiceException(FmsErrorCode.E70822);
        }
    }

    /**
     * 逐单处理业务结果，统一收尾登记已提交单据并清理任务上下文。
     */
    private void runImport(List<CustomsXmlDocument> documents, SysFile file, String requestNo,
                           ImportProcess process, SecurityUserInfo user, String requestKey) {
        long startedAt = System.nanoTime();
        Set<String> inFileNos = new HashSet<>();
        int success = 0;
        int skipped = 0;
        int failed = 0;
        int matchException = 0;
        List<Long> successDeclarationIds = new ArrayList<>();
        // 成功导入的 18 位报关单号（备案库资料同步触发点用）
        Set<String> successCustomsNos = new LinkedHashSet<>();
        boolean completed = false;
        boolean bookkeepingFailed = false;
        try {
            HuakeSecurityContextHolder.setContext(user);
            log.info("电子报关单导入任务开始，taskId={}, tenantId={}, orgId={}, fileId={}, documents={}",
                    process.getTaskId(), user.getTenantId(), user.getOrgId(), file.getFileId(), documents.size());
            for (int i = 0; i < documents.size(); i++) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("电子报关单导入线程已中断");
                }
                CustomsXmlDocument document = documents.get(i);
                String customsNo = document.getCustomsNo();
                long rowStartedAt = System.nanoTime();
                log.info("电子报关单开始处理，taskId={}, index={}, customsNo={}, itemCount={}, fileId={}",
                        process.getTaskId(), i + 1, customsNo, document.getItems().size(), file.getFileId());
                try {
                    CustomsImportResultStatusEnum result;
                    String code;
                    String message;
                    if (document.getParseError() != null) {
                        result = CustomsImportResultStatusEnum.FAILED;
                        code = "XML_DEC_PARSE_FAILED";
                        message = document.getParseError();
                    } else if (!inFileNos.add(customsNo)) {
                        log.info("电子报关单文件内重复跳过，taskId={}, index={}, customsNo={}",
                                process.getTaskId(), i + 1, customsNo);
                        result = CustomsImportResultStatusEnum.SKIPPED;
                        code = "DUPLICATE_IN_FILE_SKIPPED";
                        message = code;
                    } else {
                        try {
                            FmsTaxRefundCustomsSaveResult saveResult = saveOneWithLock(
                                    document, file, process.getTaskId(), user, requestNo);
                            if (saveResult == null) {
                                log.info("电子报关单已存在跳过，taskId={}, index={}, customsNo={}",
                                        process.getTaskId(), i + 1, customsNo);
                                result = CustomsImportResultStatusEnum.SKIPPED;
                                code = "CUSTOMS_NO_EXISTS_SKIPPED";
                                message = code;
                            } else {
                                successDeclarationIds.add(saveResult.getDeclarationId());
                                if (document.getCustomsNo() != null) {
                                    successCustomsNos.add(document.getCustomsNo());
                                }
                                result = saveResult.isMatchException()
                                        ? CustomsImportResultStatusEnum.MATCH_EXCEPTION : CustomsImportResultStatusEnum.SUCCESS;
                                code = result == CustomsImportResultStatusEnum.SUCCESS ? "SUCCESS" : "MATCH_RESULT_EXCEPTION";
                                message = result == CustomsImportResultStatusEnum.SUCCESS ? "CUSTOMS_IMPORT_SUCCESS" : code;
                            }
                        } catch (Exception e) {
                            if (e instanceof InterruptedException || Thread.currentThread().isInterrupted()) {
                                Thread.currentThread().interrupt();
                                throw e;
                            }
                            result = CustomsImportResultStatusEnum.FAILED;
                            Throwable cause = NestedExceptionUtils.getMostSpecificCause(e);
                            SQLException sqlException = cause instanceof SQLException ? (SQLException) cause : null;
                            code = "IMPORT_DEC_FAILED";
                            message = code;
                            if (sqlException != null && sqlException.getErrorCode() == 1205) {
                                code = "IMPORT_DEC_LOCK_WAIT_TIMEOUT";
                                message = String.valueOf(FmsErrorCode.E70837.getCode());
                            } else if (e instanceof ServiceException
                                    && ((ServiceException) e).getResultCode().getCode() == FmsErrorCode.E70836.getCode()) {
                                code = "IMPORT_DEC_BUSY";
                                message = String.valueOf(FmsErrorCode.E70836.getCode());
                            }
                            log.warn("电子报关单导入失败，taskId={}, index={}, customsNo={}, tenantId={}, orgId={}, fileId={}, resultCode={}, elapsedMs={}, sqlState={}, sqlErrorCode={}, causeMessage={}",
                                    process.getTaskId(), i + 1, customsNo, user.getTenantId(), user.getOrgId(), file.getFileId(),
                                    code, elapsedMillis(rowStartedAt), sqlException == null ? null : sqlException.getSQLState(),
                                    sqlException == null ? null : sqlException.getErrorCode(), cause.getMessage(), e);
                        }
                    }
                    // 统计只反映业务结果，明细或审计异常不能把已提交单据重复计为失败。
                    if (result == CustomsImportResultStatusEnum.FAILED) {
                        failed++;
                    } else if (result == CustomsImportResultStatusEnum.SKIPPED) {
                        skipped++;
                    } else {
                        success++;
                        if (result == CustomsImportResultStatusEnum.MATCH_EXCEPTION) {
                            matchException++;
                        }
                    }
                    try {
                        importDetailService.record(process.getTaskId(), file, i + 1, customsNo, result, code, message, user);
                    } catch (Exception e) {
                        bookkeepingFailed = true;
                        log.error("电子报关单导入结果明细记录失败，taskId={}, index={}, customsNo={}, tenantId={}, orgId={}, fileId={}, businessStatus={}, resultCode={}",
                                process.getTaskId(), i + 1, customsNo, user.getTenantId(), user.getOrgId(), file.getFileId(), result, code, e);
                    }
                    if (result == CustomsImportResultStatusEnum.SKIPPED) {
                        try {
                            recordService.writeSkipLog(customsNo, "SKIP", process.getTaskId(), requestNo, code, user);
                        } catch (Exception e) {
                            bookkeepingFailed = true;
                            log.error("电子报关单导入跳过审计记录失败，taskId={}, index={}, customsNo={}, tenantId={}, orgId={}, fileId={}, resultCode={}",
                                    process.getTaskId(), i + 1, customsNo, user.getTenantId(), user.getOrgId(), file.getFileId(), code, e);
                        }
                    }
                } finally {
                    log.info("电子报关单本条处理结束，taskId={}, index={}, customsNo={}, elapsedMs={}",
                            process.getTaskId(), i + 1, customsNo, elapsedMillis(rowStartedAt));
                }
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("电子报关单导入线程已中断");
                }
                // 百分比四舍五入保留一位小数，避免轮询返回长小数。
                process.setProgress(Math.round((i + 1) * 1000D / Math.max(documents.size(), 1)) / 10D);
                importProgressService.setProgress(process);
            }
            completed = true;
        } catch (Exception e) {
            log.error("电子报关单导入任务异常，taskId={}, tenantId={}, orgId={}, fileId={}, interrupted={}",
                    process.getTaskId(), user.getTenantId(), user.getOrgId(), file.getFileId(),
                    Thread.currentThread().isInterrupted(), e);
        } finally {
            // 暂时清除中断标志，允许已提交单据完成批次登记与 Redis 收尾，最后恢复。
            boolean interrupted = Thread.interrupted();
            try {
                if (!successDeclarationIds.isEmpty()) {
                    try {
                        log.info("电子报关单开始保存导入批次，taskId={}, declarationCount={}",
                                process.getTaskId(), successDeclarationIds.size());
                        importBatchService.saveImportBatch(BizSourceBillTypeEnum.CUSTOMS_DECLARATION.getValue(),
                                successDeclarationIds, user);
                        log.info("电子报关单导入批次保存完成，taskId={}, declarationCount={}",
                                process.getTaskId(), successDeclarationIds.size());
                    } catch (Exception e) {
                        bookkeepingFailed = true;
                        log.error("电子报关单导入批次保存失败，taskId={}, tenantId={}, orgId={}, fileId={}, committedDeclarationIds={}",
                                process.getTaskId(), user.getTenantId(), user.getOrgId(), file.getFileId(), successDeclarationIds, e);
                    }
                    // ── 触发点 2（8 类资料同步）：电子报关单导入关联上单据后，若该报关单号已在备案库
                    // 则逐票重建同步关联附件（未登记票 rebuild 天然 no-op；失败不阻断导入，弹框兜底修正）
                    materialTriggerService.syncOnCustomsDeclarationMatched(successCustomsNos);
                }
                try {
                    process.setProgress(100.0);
                    if (completed && !bookkeepingFailed && !interrupted && !Thread.currentThread().isInterrupted()) {
                        process.setImportStatus(true);
                        // 操作记录埋点（R-27 类型 1：电子报关单XML文件导入，数量=成功票数）
                        operationLogService.record(com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum.ELECTRONIC_XML_IMPORT,
                                successDeclarationIds.size());
                    }
                } catch (Exception e) {
                    log.error("电子报关单导入最终状态更新失败，taskId={}, fileId={}", process.getTaskId(), file.getFileId(), e);
                }
                process.getImportResultList().add(Boolean.TRUE.equals(process.getImportStatus())
                        ? ImportValidatorResult.normal("CUSTOMS_IMPORT_SUMMARY")
                        : ImportValidatorResult.error("CUSTOMS_IMPORT_TASK_FAILED"));
                // 即使取消检查失败也标记结束；进度结果仍按公共约定保留 600 秒。
                process.end();
                log.info("电子报关单导入任务汇总，taskId={}, tenantId={}, orgId={}, fileId={}, total={}, success={}, skipped={}, " +
                                "failed={}, matchException={}, completed={}, bookkeepingFailed={}, interrupted={}, elapsedMs={}",
                        process.getTaskId(), user.getTenantId(), user.getOrgId(), file.getFileId(), documents.size(),
                        success, skipped, failed, matchException, process.getImportStatus(), bookkeepingFailed,
                        interrupted || Thread.currentThread().isInterrupted(), elapsedMillis(startedAt));
                try {
                    importProgressService.setProgress(process);
                } catch (Exception e) {
                    log.error("电子报关单导入最终进度保存失败，taskId={}, fileId={}", process.getTaskId(), file.getFileId(), e);
                }
                try {
                    // 任务已结束后立即解除本模块的文件提交幂等锁。
                    clearRequestKey(requestKey, process.getTaskId());
                } catch (Exception e) {
                    log.error("电子报关单导入文件幂等键释放失败，taskId={}, requestKey={}", process.getTaskId(), requestKey, e);
                }
            } finally {
                HuakeSecurityContextHolder.clearContext();
                if (interrupted) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    /**
     * 同一业务编号先互斥再开启单张事务，代理返回后事务已提交或回滚，才能释放锁。
     */
    private FmsTaxRefundCustomsSaveResult saveOneWithLock(CustomsXmlDocument document, SysFile file, Long taskId,
                                                        SecurityUserInfo user, String requestNo) throws InterruptedException {
        String lockKey = SAVE_LOCK_PREFIX + user.getTenantId() + ":" + user.getOrgId() + ":" + document.getCustomsNo();
        long lockStartedAt = System.nanoTime();
        RLock lock = redissonClient.getLock(lockKey);
        log.info("电子报关单等待保存锁，taskId={}, customsNo={}, lockKey={}, waitSeconds={}",
                taskId, document.getCustomsNo(), lockKey, SAVE_LOCK_WAIT_SECONDS);
        // 不设置固定租期，沿用 Redisson watchdog 续期，避免长事务尚未提交锁就失效。
        if (!lock.tryLock(SAVE_LOCK_WAIT_SECONDS, TimeUnit.SECONDS)) {
            log.warn("电子报关单保存锁等待超时，taskId={}, customsNo={}, lockKey={}, elapsedMs={}",
                    taskId, document.getCustomsNo(), lockKey, elapsedMillis(lockStartedAt));
            throw new ServiceException(FmsErrorCode.E70836);
        }
        long transactionStartedAt = System.nanoTime();
        try {
            log.info("电子报关单获取保存锁，taskId={}, customsNo={}, lockKey={}, elapsedMs={}",
                    taskId, document.getCustomsNo(), lockKey, elapsedMillis(lockStartedAt));
            FmsTaxRefundCustomsSaveResult result;
            try {
                result = recordService.saveOne(document, file, taskId, user, requestNo);
            } catch (DuplicateKeyException e) {
                // 事务已回滚后重新查重，兼容未使用本锁的写入入口；其它唯一键冲突仍按失败处理。
                if (declarationMapper.selectByCustomsNo(user.getOrgId(), document.getCustomsNo()) == null) {
                    throw e;
                }
                log.info("电子报关单唯一键竞争后确认已存在，taskId={}, customsNo={}, elapsedMs={}",
                        taskId, document.getCustomsNo(), elapsedMillis(transactionStartedAt));
                return null;
            }
            log.info("电子报关单保存事务提交完成，taskId={}, customsNo={}, declarationId={}, skipped={}, matchStatus={}, matchException={}, elapsedMs={}",
                    taskId, document.getCustomsNo(), result == null ? null : result.getDeclarationId(),
                    result == null, result == null ? null : result.getMatchStatus(),
                    result == null ? null : result.isMatchException(), elapsedMillis(transactionStartedAt));
            return result;
        } catch (RuntimeException e) {
            log.warn("电子报关单保存事务调用失败，taskId={}, customsNo={}, elapsedMs={}, exceptionType={}",
                    taskId, document.getCustomsNo(), elapsedMillis(transactionStartedAt), e.getClass().getSimpleName());
            throw e;
        } finally {
            try {
                // 直接解锁，由 Redisson 校验持有者并取消 watchdog，避免前置 Redis 查询失败而遗漏释放。
                lock.unlock();
                log.info("电子报关单保存锁释放，taskId={}, customsNo={}, lockKey={}, heldMs={}",
                        taskId, document.getCustomsNo(), lockKey, elapsedMillis(transactionStartedAt));
            } catch (RuntimeException e) {
                // 解锁失败只记录告警，不能覆盖原始异常或把已提交单据误记为保存失败。
                log.error("电子报关单保存锁释放异常，taskId={}, customsNo={}, lockKey={}",
                        taskId, document.getCustomsNo(), lockKey, e);
            }
        }
    }

    /**
     * 原子校验任务归属后解除文件幂等键。
     */
    private void clearRequestKey(String key, Long taskId) {
        RedisUtil.unlock(key, String.valueOf(taskId));
    }

    /**
     * 使用单调时钟统计耗时，避免系统时间校准影响诊断。
     */
    private long elapsedMillis(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }
}
