package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.hr.dao.attendance.HrAttImportBatchMapper;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportFileMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportMappingMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttImportFile;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.enums.attendance.HrAttImportBatchStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportResultTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportRowStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttDingTalkImportColumns;
import com.huake.erp.hr.util.attendance.HrAttByteArrayMultipartFile;
import com.huake.erp.hr.vo.dto.attendance.HrAttEmployeeMatchDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportConflictTarget;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.context.MessageSource;
import org.springframework.dao.DuplicateKeyException;

import javax.annotation.Resource;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 考勤导入后台落库与结果汇总服务。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Slf4j
@Service
public class HrAttImportWriteService {

    /**
     * 新格式报告名称同时用于区分旧版英文报告，不修改原始导入附件。
     */
    private static final String REPORT_SUFFIX = "-异常数据报告.xlsx";

    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private MessageSource messageSource;

    @Resource
    private HrAttImportBatchMapper hrAttImportBatchMapper;
    @Resource
    private HrAttImportRowMapper hrAttImportRowMapper;
    @Resource
    private HrAttImportFileMapper hrAttImportFileMapper;
    @Resource
    private HrAttImportMappingMapper hrAttImportMappingMapper;
    @Resource
    private HrAttImportRowWriteService hrAttImportRowWriteService;
    @Resource
    private IFileService fileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;

    /**
     * 逐行执行导入，单行失败不会回滚其他来源行。
     *
     * @param batchId  导入批次ID
     * @param operator 操作人快照
     * @return 是否已完成并可以在组织锁外生成问题报告
     */
    public boolean execute(Long batchId, SimpleUserInfo operator) {
        long started = System.nanoTime();
        HrAttImportBatch batch = hrAttImportBatchMapper.selectById(batchId);
        if (batch == null) {
            log.info("考勤导入批次已不存在，结束重复消费，orgId={}，batchId={}", operator.getOrgId(), batchId);
            return false;
        }
        if (!Objects.equals(batch.getOrgId(), operator.getOrgId())
                || !Objects.equals(batch.getTenantId(), operator.getTenantId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_NOT_FOUND);
        }
        if (!Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.IMPORTING.getCode())) {
            return Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.SUCCESS.getCode())
                    || Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.PART_SUCCESS.getCode())
                    || Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.FAILED.getCode());
        }
        // 1. 每片一次加载员工快照；普通类型逐行写入，钉钉出差按组键补齐全批行程后整组写入。
        HrAttImportRow cursor = null;
        long handled = 0;
        boolean dingTalkTravel = Integer.valueOf(1).equals(batch.getSourceType())
                && HrAttImportTypeEnum.TRAVEL.getCode().equals(batch.getAttendanceType());
        while (true) {
            List<HrAttImportRow> rows = hrAttImportRowMapper.selectPendingCursor(batchId, batch.getOrgId(), cursor,
                    NumberConstants.FIVE_HUNDRED);
            if (rows.isEmpty()) {
                break;
            }
            Map<Long, HrAttEmployeeMatchDto> employees = loadEmployees(rows, batch.getOrgId());
            Map<Long, List<HrAttImportConflictTarget>> billOwners = dingTalkTravel
                    || Integer.valueOf(1).equals(batch.getAttendanceType())
                    ? Map.of() : hrAttImportRowMapper.selectBillCodeOwners(batch.getOrgId(),
                    rows.stream().map(HrAttImportRow::getId).toList()).stream()
                    .collect(Collectors.groupingBy(HrAttImportConflictTarget::getRowId));
            for (HrAttImportRow row : rows) {
                if (dingTalkTravel && row.getEmployeeId() != null) {
                    writeTravelSource(batch, row, employees.get(row.getEmployeeId()), operator.getUserId());
                } else {
                    writeSource(batch, row, employees.get(row.getEmployeeId()), operator.getUserId(),
                            billOwners.getOrDefault(row.getId(), List.of()));
                }
            }
            handled += rows.size();
            cursor = rows.get(rows.size() - 1);
            log.debug("导入消费分片完成，batchId={}，handled={}，lastRowId={}", batchId, handled, cursor.getId());
            if (rows.size() < NumberConstants.FIVE_HUNDRED) {
                break;
            }
        }
        // 2. SQL聚合收尾；报告由调用方在释放组织锁后生成。
        long written = System.nanoTime();
        completeBatch(batch, operator);
        log.info("考勤导入业务处理完成，batchId={}，handled={}，writeMs={}，finishMs={}，totalMs={}", batchId, handled,
                TimeUnit.NANOSECONDS.toMillis(written - started), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - written),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        return true;
    }

    /**
     * 保留单行事务和原异常分类，并发/CAS冲突交给原消息重投。
     *
     * @param batch 已授权批次
     * @param row 游标批量加载的完整来源行
     * @param employee 当前员工快照
     * @param operatorId 操作人
     * @param billOwners 当前来源编号的批量占用结果
     */
    private void writeSource(HrAttImportBatch batch, HrAttImportRow row, HrAttEmployeeMatchDto employee,
                             Long operatorId, List<HrAttImportConflictTarget> billOwners) {
        try {
            hrAttImportRowWriteService.writeRow(row, batch, employee, operatorId, billOwners);
        } catch (DuplicateKeyException exception) {
            // 事务代理已先回滚本行；分片内先写入或并发占号由唯一索引兜底，不能留下旧单取消。
            if (String.valueOf(exception.getMostSpecificCause().getMessage()).contains("uk_ten_org_bill_code")) {
                log.warn("考勤导入单号唯一键冲突，batchId={}，rowId={}", batch.getId(), row.getId(), exception);
                String billCode = JSON.parseObject(row.getNormalizedDataJson()).getString("businessCode");
                HrAttApply owner = applyMapper.selectBillCodeOwner(batch.getOrgId(), billCode);
                boolean sameBatch = owner != null && Objects.equals(owner.getSourceBatchId(), batch.getId());
                ServiceException problem = new ServiceException(sameBatch ? HrErrorCode.HR_ATT_IMPORT_BILL_CODE_DUPLICATED
                        : HrErrorCode.HR_ATT_IMPORT_BILL_CODE_OCCUPIED, billCode);
                markBillCodeProblem(batch, row.getId(), problem, operatorId);
            } else {
                log.error("考勤导入非单号唯一键冲突，batchId={}，rowId={}", batch.getId(), row.getId(), exception);
                markRowProblem(batch, row.getId(), HrAttImportResultTypeEnum.FAILED,
                        reportMessage("failure.F08"), operatorId, "F08");
            }
        } catch (ServiceException exception) {
            if (exception.getResultCode() == HrErrorCode.HR_ATT_IMPORT_CONCURRENT
                    || exception.getResultCode() == HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT) {
                throw exception;
            }
            if (exception.getResultCode() == HrErrorCode.HR_ATT_IMPORT_BILL_CODE_OCCUPIED
                    || exception.getResultCode() == HrErrorCode.HR_ATT_IMPORT_BILL_CODE_DUPLICATED) {
                markBillCodeProblem(batch, row.getId(), exception, operatorId);
            } else {
                log.warn("考勤导入行业务校验失败，batchId={}，rowId={}，code={}",
                        batch.getId(), row.getId(), exception.getResultCode().getCode(), exception);
                String reason = messageSource.getMessage(String.valueOf(exception.getResultCode().getCode()),
                        exception.getArgs(), reportMessage("failure.F08"), Locale.SIMPLIFIED_CHINESE);
                markRowProblem(batch, row.getId(), HrAttImportResultTypeEnum.EXCEPTION, reason, operatorId, "F05");
            }
        } catch (Exception exception) {
            log.error("考勤导入行失败，batchId={}, rowId={}", batch.getId(), row.getId(), exception);
            markRowProblem(batch, row.getId(), HrAttImportResultTypeEnum.FAILED,
                    reportMessage("failure.F08"), operatorId, "F08");
        }
    }

    /**
     * 按员工和审批编号补齐全批出差行程；单行程沿用原单行路径，多行程使用整组事务。
     *
     * @param batch 已授权的钉钉出差批次
     * @param row 当前分片发现的组内来源行
     * @param employee 当前员工快照
     * @param operatorId 操作人ID
     */
    private void writeTravelSource(HrAttImportBatch batch, HrAttImportRow row, HrAttEmployeeMatchDto employee,
                                   Long operatorId) {
        String billCode = JSON.parseObject(row.getNormalizedDataJson()).getString("businessCode");
        List<HrAttImportRow> groupRows = hrAttImportRowMapper.selectPendingTravelGroup(
                batch.getId(), batch.getOrgId(), row.getEmployeeId(), billCode);
        if (groupRows.isEmpty()) {
            return;
        }
        List<Long> rowIds = groupRows.stream().map(HrAttImportRow::getId).toList();
        List<HrAttImportConflictTarget> billOwners = new ArrayList<>(hrAttImportRowMapper.selectBillCodeOwners(
                batch.getOrgId(), rowIds).stream().collect(Collectors.toMap(HrAttImportConflictTarget::getTargetId,
                target -> target, (first, ignored) -> first)).values());
        if (groupRows.size() == 1) {
            writeSource(batch, groupRows.get(0), employee, operatorId, billOwners);
            return;
        }
        try {
            hrAttImportRowWriteService.writeTravelGroup(groupRows, batch, employee, operatorId, billOwners);
        } catch (DuplicateKeyException exception) {
            if (String.valueOf(exception.getMostSpecificCause().getMessage()).contains("uk_ten_org_bill_code")) {
                log.warn("多程出差单号唯一键冲突，batchId={}，billCode={}", batch.getId(), billCode, exception);
                HrAttApply owner = applyMapper.selectBillCodeOwner(batch.getOrgId(), billCode);
                boolean sameBatch = owner != null && Objects.equals(owner.getSourceBatchId(), batch.getId());
                ServiceException problem = new ServiceException(sameBatch ? HrErrorCode.HR_ATT_IMPORT_BILL_CODE_DUPLICATED
                        : HrErrorCode.HR_ATT_IMPORT_BILL_CODE_OCCUPIED, billCode);
                for (HrAttImportRow groupRow : groupRows) {
                    markBillCodeProblem(batch, groupRow.getId(), problem, operatorId);
                }
            } else {
                log.error("多程出差非单号唯一键冲突，batchId={}，billCode={}", batch.getId(), billCode, exception);
                markTravelGroupProblem(batch, groupRows, HrAttImportResultTypeEnum.FAILED,
                        reportMessage("failure.F08"), operatorId, "F08");
            }
        } catch (ServiceException exception) {
            if (exception.getResultCode() == HrErrorCode.HR_ATT_IMPORT_CONCURRENT
                    || exception.getResultCode() == HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT) {
                throw exception;
            }
            if (exception.getResultCode() == HrErrorCode.HR_ATT_IMPORT_BILL_CODE_OCCUPIED
                    || exception.getResultCode() == HrErrorCode.HR_ATT_IMPORT_BILL_CODE_DUPLICATED) {
                for (HrAttImportRow groupRow : groupRows) {
                    markBillCodeProblem(batch, groupRow.getId(), exception, operatorId);
                }
            } else {
                log.warn("多程出差组校验失败，batchId={}，billCode={}，code={}",
                        batch.getId(), billCode, exception.getResultCode().getCode(), exception);
                String reason = messageSource.getMessage(String.valueOf(exception.getResultCode().getCode()),
                        exception.getArgs(), reportMessage("failure.F08"), Locale.SIMPLIFIED_CHINESE);
                markTravelGroupProblem(batch, groupRows, HrAttImportResultTypeEnum.EXCEPTION,
                        reason, operatorId, "F05");
            }
        } catch (Exception exception) {
            log.error("多程出差组写入失败，batchId={}，billCode={}", batch.getId(), billCode, exception);
            markTravelGroupProblem(batch, groupRows, HrAttImportResultTypeEnum.FAILED,
                    reportMessage("failure.F08"), operatorId, "F08");
        }
    }

    /**
     * 将多程出差组内全部来源行写入同一问题结果，避免仅首行进入报告。
     */
    private void markTravelGroupProblem(HrAttImportBatch batch, List<HrAttImportRow> groupRows,
                                        HrAttImportResultTypeEnum type, String reason, Long operatorId,
                                        String resultCode) {
        for (HrAttImportRow groupRow : groupRows) {
            markRowProblem(batch, groupRow.getId(), type, reason, operatorId, resultCode);
        }
    }

    private void markBillCodeProblem(HrAttImportBatch batch, Long rowId, ServiceException problem, Long operatorId) {
        String reason = messageSource.getMessage(String.valueOf(problem.getResultCode().getCode()), problem.getArgs(),
                reportMessage("failure.F08"), Locale.SIMPLIFIED_CHINESE);
        markRowProblem(batch, rowId, HrAttImportResultTypeEnum.EXCEPTION, reason, operatorId, "BILL_CODE_OCCUPIED");
        log.warn("考勤导入编号异常，batchId={}，rowId={}，reason={}", batch.getId(), rowId, reason);
    }

    /**
     * 一次读取当前分片涉及的员工，避免相同员工跨日期重复执行多表关联查询。
     *
     * @param rows 当前待处理分片
     * @param orgId 当前组织ID
     * @return 按员工档案ID索引的当前员工快照
     */
    private Map<Long, HrAttEmployeeMatchDto> loadEmployees(List<HrAttImportRow> rows, Long orgId) {
        List<Long> employeeIds = rows.stream().map(HrAttImportRow::getEmployeeId).filter(Objects::nonNull)
                .distinct().toList();
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        return hrAttImportMappingMapper.selectEmployeesByIds(employeeIds, orgId).stream()
                .collect(Collectors.toMap(HrAttEmployeeMatchDto::getEmployeeId, employee -> employee,
                        (first, ignored) -> first));
    }

    /**
     * 在批次报告锁内补生成缺失或旧版报告，消费和下载复用；不占组织导入锁、不重跑业务落账。
     *
     * @param batchId  批次ID
     * @param operator 当前组织操作人
     * @return 当前格式的报告关联ID，无失败行或生成失败时为空
     */
    public List<Long> regenerateReport(Long batchId, SimpleUserInfo operator) {
        String key = "hr:att:import:report:" + operator.getTenantId() + ":" + operator.getOrgId() + ":" + batchId;
        if (!RedissonUtil.tryLock(key, 5, TimeUnit.SECONDS)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_CONCURRENT);
        }
        try {
            // 1. 报告锁内重新验证批次归属和已完成状态。
            log.debug("考勤导入报告检查开始，batchId={}，orgId={}", batchId, operator.getOrgId());
            HrAttImportBatch batch = hrAttImportBatchMapper.selectById(batchId);
            if (batch == null) {
                log.info("考勤导入批次已删除，跳过报告生成，orgId={}，batchId={}", operator.getOrgId(), batchId);
                return List.of();
            }
            if (!Objects.equals(batch.getOrgId(), operator.getOrgId())
                    || !Objects.equals(batch.getTenantId(), operator.getTenantId()) || batch.getStatus() < 5) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_REPORT_NOT_FOUND);
            }
            // 2. 新版报告可复用；旧版英文附件只在新报告上传成功后移除关联。
            List<SysFileRelated> existing = reportFiles(batch);
            List<Long> currentIds = currentReportIds(batch, existing);
            if (!currentIds.isEmpty()) {
                log.debug("考勤导入报告已存在，复用附件，batchId={}", batchId);
                return currentIds;
            }
            long started = System.nanoTime();
            List<HrAttImportRow> rows = hrAttImportRowMapper.selectReportCursor(batch.getId(), batch.getOrgId(), null,
                    NumberConstants.FIVE_HUNDRED);
            if (rows.isEmpty()) {
                // 旧报告仅包含重复或冲突行时，移除旧关联，不生成空报告。
                sysFileRelatedService.deleteRelatedByRelateIds(existing.stream().map(SysFileRelated::getRelatedId).toList());
                return List.of();
            }
            boolean generated = writeProblemReport(batch, operator, rows);
            currentIds = currentReportIds(batch, reportFiles(batch));
            // 必须确认新附件关联实际落库；上传或关联失败时不能移除旧报告证据。
            if (generated && !currentIds.isEmpty() && !existing.isEmpty()) {
                sysFileRelatedService.deleteRelatedByRelateIds(existing.stream().map(SysFileRelated::getRelatedId).toList());
            }
            log.info("考勤导入报告处理完成，batchId={}，reportMs={}", batchId,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
            return currentIds;
        } finally {
            RedissonUtil.unlock(key);
        }
    }

    /**
     * 查询结果页报告关联，旧版报告按新格式补生成，已生成的新报告直接复用。
     *
     * @param batch 已授权且已完成的批次
     * @param operator 当前组织操作人
     * @return 新格式报告关联ID
     */
    public List<Long> reportIds(HrAttImportBatch batch, SimpleUserInfo operator) {
        List<SysFileRelated> existing = reportFiles(batch);
        List<Long> currentIds = currentReportIds(batch, existing);
        return currentIds.isEmpty() && !existing.isEmpty() ? regenerateReport(batch.getId(), operator) : currentIds;
    }

    /**
     * 按批次、组织和租户一次读取报告关联，避免跨组织复用或清理附件。
     *
     * @param batch 已校验归属的批次
     * @return 本批报告的关联元数据
     */
    private List<SysFileRelated> reportFiles(HrAttImportBatch batch) {
        return sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                .select(SysFileRelated::getRelatedId, SysFileRelated::getFileName)
                .eq(SysFileRelated::getObjId, batch.getId())
                .eq(SysFileRelated::getObjType, FileObjTypeEnum.HR_ATT_IMPORT_REPORT.getObjType())
                .eq(SysFileRelated::getOrgId, batch.getOrgId()).eq(SysFileRelated::getTenantId, batch.getTenantId()));
    }

    private List<Long> currentReportIds(HrAttImportBatch batch, List<SysFileRelated> files) {
        return files.stream().filter(file -> (batch.getBatchNo() + REPORT_SUFFIX).equals(file.getFileName()))
                .map(SysFileRelated::getRelatedId).toList();
    }

    /**
     * 单次定向更新未完成来源的失败或异常结果，不读取大JSON，也不覆盖成功行。
     *
     * @param batch 已授权批次
     * @param rowId 来源行ID
     * @param type 失败或异常类型
     * @param message 标准化业务提示，不接受底层异常原文
     * @param operatorId 操作人ID
     * @param resultCode 稳定失败或业务编码，编号占用保留BILL_CODE_OCCUPIED
     */
    private void markRowProblem(HrAttImportBatch batch, Long rowId, HrAttImportResultTypeEnum type,
                                String message, Long operatorId, String resultCode) {
        HrAttImportRow row = new HrAttImportRow();
        row.setId(rowId);
        row.setBatchId(batch.getId());
        row.setOrgId(batch.getOrgId());
        row.setRowStatus(HrAttImportRowStatusEnum.COMPLETED.getCode());
        row.setResultType(type.getCode());
        row.setResultReason(StrUtil.sub(message, 0, 1000));
        row.setResultCode(resultCode);
        row.setProcessedTime(new Date());
        row.setUpdateBy(operatorId);
        row.setUpdateTime(new Date());
        int changed = hrAttImportRowMapper.markPendingResult(row);
        log.debug("考勤导入问题行标记完成，batchId={}，rowId={}，type={}，changed={}", batch.getId(), rowId, type.getCode(), changed);
    }

    /**
     * 聚合最终计数后标记完成，报告失败仍由原下载入口补生成。
     *
     * @param batch 当前消费批次
     * @param operator 操作人
     */
    private void completeBatch(HrAttImportBatch batch, SimpleUserInfo operator) {
        long started = System.nanoTime();
        HrAttImportBatch counts = hrAttImportRowMapper.selectResultCounts(batch.getId(), batch.getOrgId());
        if (counts.getSuccessRows() + counts.getFailedRows() + counts.getExceptionRows() + counts.getIgnoredRows()
                != counts.getTotalRows()) {
            // 不允许尚未处理的来源被误标为批次完成，交由MQ从未处理行续跑。
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_TASK_FAILED);
        }
        batch.setSuccessRows(counts.getSuccessRows());
        batch.setFailedRows(counts.getFailedRows());
        batch.setExceptionRows(counts.getExceptionRows());
        batch.setIgnoredRows(counts.getIgnoredRows());
        batch.setCompleteTime(new Date());
        batch.setUpdateBy(operator.getUserId());
        batch.setUpdateTime(new Date());
        batch.setStatus(resolveFinalStatus(batch));
        if (hrAttImportBatchMapper.finishImport(batch) != NumberConstants.ONE) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        log.info("考勤导入收尾完成，batchId={}，countMs={}", batch.getId(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
    }

    private int resolveFinalStatus(HrAttImportBatch batch) {
        if (batch.getFailedRows() == NumberConstants.ZERO && batch.getExceptionRows() == NumberConstants.ZERO) {
            return HrAttImportBatchStatusEnum.SUCCESS.getCode();
        }
        if (batch.getSuccessRows() > NumberConstants.ZERO || batch.getIgnoredRows() > NumberConstants.ZERO) {
            return HrAttImportBatchStatusEnum.PART_SUCCESS.getCode();
        }
        return HrAttImportBatchStatusEnum.FAILED.getCode();
    }

    /**
     * 保留一个报告Sheet，每次只读取并写入500条问题行，复用原文件上传及缺失补生成入口。
     *
     * @param batch 已完成批次
     * @param operator 操作人
     * @param rows 已加载的第一片失败行，后续沿原游标读取
     * @return 报告上传成功为true，生成失败为false
     */
    private boolean writeProblemReport(HrAttImportBatch batch, SimpleUserInfo operator, List<HrAttImportRow> rows) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Map<Long, HrAttImportFile> files = hrAttImportFileMapper.selectList(new LambdaQueryWrapper<HrAttImportFile>()
                            .select(HrAttImportFile::getId, HrAttImportFile::getFileName, HrAttImportFile::getFileSeq)
                            .eq(HrAttImportFile::getBatchId, batch.getId()).eq(HrAttImportFile::getOrgId, batch.getOrgId()))
                    .stream().collect(Collectors.toMap(HrAttImportFile::getId, file -> file));
            String typeLabel = reportMessage("type." + batch.getAttendanceType());
            Map<String, String> columns = HrAttDingTalkImportColumns.columns(HrAttImportTypeEnum.getByCode(batch.getAttendanceType()));
            // ExcelWriter关闭并完成工作簿后，才读取最终文件内容用于上传。
            try (ExcelWriter writer = EasyExcelFactory.write(outputStream).head(reportHead()).build()) {
                WriteSheet sheet = EasyExcelFactory.writerSheet(reportMessage("report.sheet")).build();
                while (!rows.isEmpty()) {
                    writer.write(reportData(batch, rows, files, typeLabel, columns), sheet);
                    if (rows.size() < NumberConstants.FIVE_HUNDRED) {
                        break;
                    }
                    HrAttImportRow cursor = rows.get(rows.size() - 1);
                    rows = hrAttImportRowMapper.selectReportCursor(batch.getId(), batch.getOrgId(), cursor,
                            NumberConstants.FIVE_HUNDRED);
                }
            }
            String fileName = batch.getBatchNo() + REPORT_SUFFIX;
            HrAttByteArrayMultipartFile report = new HrAttByteArrayMultipartFile(outputStream.toByteArray(), fileName,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            var uploaded = fileService.batchUploadFile(new HrAttByteArrayMultipartFile[]{report},
                    FileObjTypeEnum.HR_ATT_IMPORT_REPORT.getObjType(), batch.getId(), true, batch.getTenantId(),
                    batch.getOrgId(), operator.getUserId(), operator.getRealName());
            if (uploaded == null || uploaded.isEmpty()) {
                log.warn("考勤导入报告上传未返回文件，保留旧报告关联，batchId={}", batch.getId());
                return false;
            }
            return true;
        } catch (Exception exception) {
            log.error("生成考勤导入问题报告失败，batchId={}", batch.getId(), exception);
            return false;
        }
    }

    private List<List<String>> reportHead() {
        return List.of("batchNo", "fileName", "type", "row", "name", "job", "failureCode", "reason", "original").stream()
                .map(key -> List.of(reportMessage("report." + key))).toList();
    }

    /**
     * 钉钉中文报告显式指定语言，避免消费线程默认Locale生成英文缓存。
     *
     * @param key 导入资源后缀
     * @return 中文资源文案
     */
    private String reportMessage(String key) {
        return messageSource.getMessage("hr.att.import." + key, null, Locale.SIMPLIFIED_CHINESE);
    }

    /**
     * 单片纯内存组装，原始值按既有中文列定义展示，不逐行读取文件或国际化文案。
     *
     * @param batch 批次
     * @param rows 当前片来源行
     * @param files 本批一次加载的文件名称
     * @param typeLabel 已解析的类型文案
     * @param columns 本类型中文列名与原始字段名
     * @return 当前片报告数据
     */
    private List<List<Object>> reportData(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                         Map<Long, HrAttImportFile> files, String typeLabel, Map<String, String> columns) {
        List<List<Object>> result = new ArrayList<>();
        for (HrAttImportRow row : rows) {
            HrAttImportFile file = files.get(row.getImportFileId());
            List<Object> values = new ArrayList<>();
            values.add(batch.getBatchNo());
            values.add(file == null ? "" : StrUtil.blankToDefault(file.getFileName(), String.valueOf(file.getFileSeq())));
            values.add(typeLabel);
            values.add(row.getSourceRowNo());
            values.add(StrUtil.blankToDefault(row.getExternalEmployeeName(), ""));
            values.add(StrUtil.blankToDefault(row.getExternalJobNumber(), ""));
            // 旧版本未记录编码时只给出历史处理失败兜底，不根据本地化原因猜测字段类型。
            values.add(StrUtil.blankToDefault(row.getResultCode(), "F08"));
            values.add(StrUtil.blankToDefault(row.getResultReason(), ""));
            JSONObject original = JSON.parseObject(row.getOriginalDataJson());
            JSONObject display = new JSONObject();
            columns.forEach((label, field) -> {
                if (original.containsKey(field)) {
                    display.put(label, original.get(field));
                }
            });
            // 非钉钉来源仍保留未定义的原始业务字段，不能因本次中文展示调整丢失证据。
            original.forEach((field, value) -> {
                if (!"rowIndex".equals(field) && !columns.containsValue(field)) {
                    display.put(field, value);
                }
            });
            values.add(display.toJSONString());
            result.add(values);
        }
        return result;
    }

}
