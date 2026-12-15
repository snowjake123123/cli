package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.api.message.BusinessMessage;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.message.OutboxMessageResult;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.hr.dao.attendance.HrAttImportBatchMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportFileMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportMappingMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttImportFile;
import com.huake.erp.hr.entity.attendance.HrAttImportMapping;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportBatchStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportConflictActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportMappingMethodEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportMappingStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportParseStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportPersonnelActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportResultTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportRowStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportSourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttEmployeeMatchDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportParseResultDto;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchIdReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportBatchPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportEmployeePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportMappingItemReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttImportMappingSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportBatchRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportDateConflictRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportEmployeePageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportFileRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportMappingRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportPreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportResultRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttImportUploadRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 考勤导入四步流程及批次查询服务。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.HR_ATT_IMPORT_SOURCE, FileObjTypeEnum.HR_ATT_IMPORT_REPORT})
public class HrAttImportService extends ServiceImpl<HrAttImportBatchMapper, HrAttImportBatch>
        implements IFileObjService {

    @Resource
    private HrAttImportFileMapper hrAttImportFileMapper;
    @Resource
    private HrAttImportMappingMapper hrAttImportMappingMapper;
    @Resource
    private HrAttImportRowMapper hrAttImportRowMapper;
    @Resource
    private HrAttImportParseService hrAttImportParseService;
    @Resource
    private OutboxService outboxService;
    @Resource
    private HrAttImportWriteService importWriteService;
    @Resource
    private HrAttImportRowService hrAttImportRowService;
    @Resource
    private IFileService fileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private HrAttImportService selfService;
    @Resource
    private HrAttImportRuleService importRuleService;
    @Resource
    private HrAttImportDateSummaryService dateSummaryService;
    @Resource
    private SysUserService sysUserService;

    /**
     * 创建单来源、单类型导入批次并同步完成文件解析。
     *
     * @param sourceType     导入来源
     * @param attendanceType 考勤数据类型
     * @param files          Excel文件
     * @return 第一步解析和人员识别结果
     */
    public BaseResult<HrAttImportUploadRespVo> upload(Integer sourceType, Integer attendanceType,
                                                      MultipartFile[] files) {
        long started = System.nanoTime();
        Map<String, Long> stages = new LinkedHashMap<>();
        HrAttImportSourceEnum source = HrAttImportSourceEnum.getByCode(sourceType);
        HrAttImportTypeEnum type = HrAttImportTypeEnum.getByCode(attendanceType);
        validateUpload(source, type, files);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("开始考勤导入上传，orgId={}，attendanceType={}，files={}", simpleUser.getOrgId(), attendanceType, files.length);
        // 结构全部通过前不创建批次；大JSON先落临时文件，内存只保留单文件解析结果。
        List<Path> stagedFiles = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                stagedFiles.add(stageParsedFile(file, source, type, simpleUser));
            }
            long parsedAt = System.nanoTime();
            stages.put("parse", TimeUnit.NANOSECONDS.toMillis(parsedAt - started));
            HrAttImportBatch batch = createBatch(source, type, files.length, simpleUser);
            long stageStarted = System.nanoTime();
            stages.put("batch", TimeUnit.NANOSECONDS.toMillis(stageStarted - parsedAt));
            List<HrAttImportFile> importFiles = new ArrayList<>();
            List<HrAttImportRow> allRows = new ArrayList<>();
            HrAttImportUploadRespVo summary;
            String draftKey = draftLockKey(batch);
            if (!RedissonUtil.tryLock(draftKey, 0, TimeUnit.SECONDS)) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_CONCURRENT);
            }
            try {
                // 2. 结构全部合格后持久化身份和附件，复用解析数据，不重复读取Excel。
                for (int index = 0; index < files.length; index++) {
                    importFiles.add(buildImportFile(batch, files[index], index + 1, simpleUser));
                }
                hrAttImportFileMapper.insertFiles(importFiles);
                stages.put("files", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - stageStarted));
                stageStarted = System.nanoTime();
                try {
                    for (int index = 0; index < files.length; index++) {
                        saveParsedFile(batch, files[index], importFiles.get(index), stagedFiles.get(index), allRows, simpleUser);
                    }
                } finally {
                    hrAttImportFileMapper.updateParsedFiles(importFiles);
                }
                stages.put("uploadAndPrepare", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - stageStarted));
                stageStarted = System.nanoTime();
                // 3. 日期过滤、去重、人员映射与来源行统一在声明式事务内完成。
                summary = selfService.saveParsedBatch(batch, allRows, stagedFiles, simpleUser);
                stages.put("save", TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - stageStarted));
            } catch (RuntimeException exception) {
                batch.setStatus(HrAttImportBatchStatusEnum.FAILED.getCode());
                batch.setTotalRows(allRows.size());
                baseMapper.updateById(batch);
                throw exception;
            } finally {
                RedissonUtil.unlock(draftKey);
            }
            log.info("考勤导入上传完成，batchId={}，files={}，rows={}，totalMs={}，stages={}",
                    batch.getId(), files.length, allRows.size(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started), stages);
            return BaseResult.ofSuccess(summary);
        } finally {
            for (Path staged : stagedFiles) {
                deleteStagedFile(staged);
            }
        }
    }

    /**
     * 以声明式事务保存解析行、人员映射和冲突快照。
     *
     * @param batch      导入批次
     * @param allRows    全部轻量来源行，保留跨文件去重和人员映射所需信息
     * @param stagedFiles 服务端临时文件，按来源文件及原行顺序保存完整JSON
     * @param simpleUser 操作人
     * @return 日期过滤后的完整第二步数据
     */
    @Transactional(rollbackFor = Exception.class)
    public HrAttImportUploadRespVo saveParsedBatch(HrAttImportBatch batch, List<HrAttImportRow> allRows,
                                                   List<Path> stagedFiles, SimpleUserInfo simpleUser) {
        HrAttImportBatch savedBatch = requireBatch(batch.getId(), simpleUser.getOrgId());
        if (!Objects.equals(savedBatch.getStatus(), HrAttImportBatchStatusEnum.PARSING.getCode())
                || savedBatch.getImportTime() != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_STATUS_INVALID);
        }
        log.debug("开始保存考勤导入解析结果，batchId={}，rows={}", batch.getId(), allRows.size());
        long started = System.nanoTime();
        Map<LocalDate, Long> nativeDays = importRuleService.filter(batch, allRows);
        markBatchDuplicates(allRows, HrAttImportTypeEnum.getByCode(batch.getAttendanceType()));
        Map<Long, HrAttImportMapping> mappings = createMappings(batch, allRows, simpleUser);
        long mapped = System.nanoTime();
        saveStagedRows(allRows, stagedFiles);
        long inserted = System.nanoTime();
        finishPreparation(batch, allRows, mappings, rowStates(allRows));
        HrAttImportUploadRespVo summary = buildUploadResponse(batch, allRows, mappings, nativeDays);
        log.info("考勤导入解析保存完成，batchId={}，rows={}，mappingMs={}，insertMs={}，conflictAndCountMs={}",
                batch.getId(), allRows.size(), TimeUnit.NANOSECONDS.toMillis(mapped - started),
                TimeUnit.NANOSECONDS.toMillis(inserted - mapped), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - inserted));
        return summary;
    }

    /**
     * 接收第二步全部人员选择，只保存实际变化；漏项或未完成映射时回滚并拒绝进入第三步。
     *
     * @param reqVo 本批页面全量人员选择，没有需要处理的人员时items才可为空集合
     * @return 第三步导入计划及来源附件
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttImportPreviewRespVo> saveMappings(HrAttImportMappingSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttImportBatch batch = requireBatch(reqVo.getBatchId(), simpleUser.getOrgId());
        assertEditable(batch);
        log.debug("考勤导入人员处理开始，batchId={}，submittedMappings={}", batch.getId(), reqVo.getItems().size());
        List<HrAttImportRow> rows = loadRows(batch);
        Map<Long, List<Object>> persisted = rowStates(rows);
        Map<Long, List<Object>> admissions = rows.stream().collect(Collectors.toMap(HrAttImportRow::getId, this::admissionState));
        Map<LocalDate, Long> nativeDays = importRuleService.filter(batch, rows);
        Map<Long, HrAttImportMapping> allMappings = createMappings(batch, rows, simpleUser);
        // 1. 校验完整身份集合；日期已自动忽略的旧页面项只校验归属，不参与人员处理。
        List<HrAttImportMappingItemReqVo> activeItems = requireFullMappingSelection(reqVo.getItems(), rows, allMappings);
        List<Long> employeeIds = activeItems.stream()
                .filter(item -> HrAttImportMappingStatusEnum.MATCHED.getCode().equals(item.getMappingStatus()))
                .map(HrAttImportMappingItemReqVo::getEmployeeId).distinct().toList();
        Map<Long, HrAttEmployeeMatchDto> employees = employeeIds.isEmpty() ? Map.of()
                : hrAttImportMappingMapper.selectEmployeesByIds(employeeIds, batch.getOrgId()).stream()
                .collect(Collectors.toMap(HrAttEmployeeMatchDto::getEmployeeId, Function.identity()));
        Map<Long, HrAttImportMapping> changedMappings = new LinkedHashMap<>();
        for (HrAttImportMappingItemReqVo item : activeItems) {
            HrAttImportMapping mapping = allMappings.get(item.getMappingId());
            if (applyMappingChoice(mapping, item, employees, simpleUser)) {
                changedMappings.put(mapping.getId(), mapping);
            }
        }
        if (!changedMappings.isEmpty()) {
            hrAttImportMappingMapper.updateMappings(new ArrayList<>(changedMappings.values()));
        }
        // 2. 只修改日期过滤后仍可参与人员处理的行，日期忽略不因人员选择而恢复。
        for (HrAttImportRow row : rows) {
            HrAttImportMapping mapping = changedMappings.get(row.getMappingId());
            if (mapping != null && importRuleService.isMappingRow(row)) {
                applyRowMapping(row, mapping);
            }
        }
        publishAdmissionChanges(rows, persisted, admissions);
        finishPreparation(batch, rows, allMappings, persisted);
        if (!Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.CONFIRMING.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_MAPPING_INVALID);
        }
        log.info("考勤导入人员处理完成，batchId={}，submittedMappings={}，activeMappings={}，updatedMappings={}，plannedRows={}",
                batch.getId(), reqVo.getItems().size(), activeItems.size(), changedMappings.size(), batch.getPlannedRows());
        return BaseResult.ofSuccess(buildPreviewResponse(batch, rows, nativeDays));
    }

    /**
     * 校验页面全量选择的归属、重复、完整性和取值，并剔除保存时已被日期规则忽略的旧页面项。
     *
     * @param items    页面全部选择，允许空集合但不得遗漏当前有效映射
     * @param rows     日期过滤后的当前来源行
     * @param mappings 本组织本批次全部映射，包含日期忽略后保留的身份
     * @return 仍需参与人员处理的选择
     */
    private List<HrAttImportMappingItemReqVo> requireFullMappingSelection(List<HrAttImportMappingItemReqVo> items,
                                                                          List<HrAttImportRow> rows,
                                                                          Map<Long, HrAttImportMapping> mappings) {
        Set<Long> activeIds = rows.stream().filter(importRuleService::isMappingRow).map(HrAttImportRow::getMappingId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Set<Long> dateIgnoredIds = rows.stream().filter(importRuleService::isDateIgnored).map(HrAttImportRow::getMappingId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Set<Long> submittedIds = new HashSet<>();
        List<HrAttImportMappingItemReqVo> activeItems = new ArrayList<>();
        for (HrAttImportMappingItemReqVo item : items) {
            if (item == null || !JHLongUtil.isNotNullOrZero(item.getMappingId())
                    || !mappings.containsKey(item.getMappingId()) || !submittedIds.add(item.getMappingId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_MAPPING_INVALID);
            }
            if (!activeIds.contains(item.getMappingId()) && dateIgnoredIds.contains(item.getMappingId())) {
                continue;
            }
            boolean matched = HrAttImportMappingStatusEnum.MATCHED.getCode().equals(item.getMappingStatus());
            if (!activeIds.contains(item.getMappingId())
                    || (!matched && !HrAttImportMappingStatusEnum.IGNORED.getCode().equals(item.getMappingStatus()))
                    || (matched && !JHLongUtil.isNotNullOrZero(item.getEmployeeId()))) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_MAPPING_INVALID);
            }
            activeItems.add(item);
        }
        if (!submittedIds.containsAll(activeIds)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_MAPPING_INVALID);
        }
        return activeItems;
    }

    /**
     * 按页面要求全量返回当前组织手动匹配员工候选，包含在职和离职员工。
     *
     * @param reqVo 批次及关键字查询条件
     * @return 员工候选列表
     */
    public BaseResult<List<HrAttImportEmployeePageRespVo>> employeePage(HrAttImportEmployeePageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        requireBatch(reqVo.getBatchId(), simpleUser.getOrgId());
        reqVo.setOrgId(simpleUser.getOrgId());
        List<HrAttImportEmployeePageRespVo> result = hrAttImportMappingMapper.selectEmployees(reqVo);
        result.forEach(employee -> employee.setResigned(isResigned(employee.getEmployeeStatus())));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 校验确认条件并异步启动真实导入。
     *
     * @param reqVo 批次ID
     * @return 当前批次状态
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttImportBatchRespVo> confirm(HrAttImportBatchIdReqVo reqVo) {
        // 1. 锁内复核最新人员、日期与目标，页面计划不作为实际落账授权。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttImportBatch batch = requireBatch(reqVo.getBatchId(), simpleUser.getOrgId());
        assertEditable(batch);
        log.debug("考勤导入确认开始，batchId={}", batch.getId());
        refreshBeforeConfirm(batch, simpleUser);
        if (!Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.CONFIRMING.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_MAPPING_INVALID);
        }
        if (!Integer.valueOf(1).equals(batch.getSourceType())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_SOURCE_INVALID);
        }
        // 2. CAS进入导入中并同事务登记可靠消息，不组装页面数据。
        batch.setStatus(HrAttImportBatchStatusEnum.IMPORTING.getCode());
        batch.setImportBy(simpleUser.getUserId());
        batch.setImportTime(new Date());
        batch.setUpdateBy(simpleUser.getUserId());
        batch.setUpdateTime(new Date());
        if (baseMapper.startImport(batch, HrAttImportBatchStatusEnum.CONFIRMING.getCode()) != NumberConstants.ONE) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_STATUS_INVALID);
        }
        OutboxMessage message = OutboxMessageUtil.create(reqVo, BusinessMessage.attendanceImport());
        message.setBusinessKey("att-import:" + batch.getId());
        message.setUserInfo(JSON.toJSONString(simpleUser));
        OutboxMessageResult sent = outboxService.sendMessage(message);
        if (Objects.isNull(sent) || !sent.isSuccess()) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_TASK_FAILED);
        }
        log.info("考勤导入确认完成，batchId={}，plannedRows={}", batch.getId(), batch.getPlannedRows());
        HrAttImportBatchRespVo response = toBatchResp(batch);
        response.setImportByName(simpleUser.getRealName());
        return BaseResult.ofSuccess(response);
    }

    /**
     * 查询批次当前状态，不返回百分比进度。
     *
     * @param reqVo 批次ID
     * @return 批次状态
     */
    public BaseResult<HrAttImportBatchRespVo> status(HrAttImportBatchIdReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return BaseResult.ofSuccess(toBatchResp(requireBatch(reqVo.getBatchId(), simpleUser.getOrgId())));
    }

    /**
     * 查询第四步导入结果及问题摘要。
     *
     * @param reqVo 批次ID
     * @return 导入结果
     */
    public BaseResult<HrAttImportResultRespVo> result(HrAttImportBatchIdReqVo reqVo) {
        // 1. 按当前组织校验批次，复用原结果及问题行查询。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttImportBatch batch = requireBatch(reqVo.getBatchId(), simpleUser.getOrgId());
        HrAttImportResultRespVo summary = new HrAttImportResultRespVo();
        fillBatchResult(batch, summary, simpleUser);
        // 2. 一次加载来源附件，内存补充问题行定位信息，不增加状态轮询的查询。
        fillResultDisplay(batch, summary);
        log.debug("考勤导入结果查询完成，batchId={}，files={}，problemRows={}",
                batch.getId(), summary.getFiles().size(), summary.getProblemRows().size());
        return BaseResult.ofSuccess(summary);
    }

    /**
     * 补充第四步操作人及来源文件定位，附件只查询一次，问题行在内存中关联。
     *
     * @param batch   已完成当前组织归属校验的批次
     * @param summary 原结果汇总
     */
    private void fillResultDisplay(HrAttImportBatch batch, HrAttImportResultRespVo summary) {
        List<HrAttImportFileRespVo> files = loadSourceFiles(batch);
        summary.setFiles(files);
        Map<Long, HrAttImportFileRespVo> filesById = files.stream()
                .collect(Collectors.toMap(HrAttImportFileRespVo::getId, Function.identity()));
        summary.getProblemRows().forEach(row -> {
            HrAttImportFileRespVo file = filesById.get(row.getImportFileId());
            row.setFileName(file == null ? null : file.getFileName());
        });
        if (JHLongUtil.isNotNullOrZero(batch.getImportBy())) {
            SysUser operator = sysUserService.getOne(new LambdaQueryWrapper<SysUser>()
                    .select(SysUser::getRealName).eq(SysUser::getUserId, batch.getImportBy()).eq(SysUser::getOrgId, batch.getOrgId()));
            summary.getBatch().setImportByName(operator == null ? null : operator.getRealName());
        }
    }

    /**
     * 一次读取当前批次来源附件，供第三步计划和第四步结果共用。
     *
     * @param batch 已授权批次
     * @return 按上传顺序排列的来源附件
     */
    private List<HrAttImportFileRespVo> loadSourceFiles(HrAttImportBatch batch) {
        return hrAttImportFileMapper.selectList(new LambdaQueryWrapper<HrAttImportFile>()
                        .select(HrAttImportFile::getId, HrAttImportFile::getFileSeq, HrAttImportFile::getFileName)
                        .eq(HrAttImportFile::getBatchId, batch.getId()).eq(HrAttImportFile::getOrgId, batch.getOrgId())
                        .orderByAsc(HrAttImportFile::getFileSeq, HrAttImportFile::getId))
                .stream().map(file -> BeanUtil.copyProperties(file, HrAttImportFileRespVo.class)).toList();
    }

    /**
     * 分页查询导入历史。
     *
     * @param reqVo 查询条件
     * @return 批次分页
     */
    public BaseResult<Page<HrAttImportBatchRespVo>> batchPage(HrAttImportBatchPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        Page<HrAttImportBatchRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectBatchPage(page, reqVo));
    }

    /**
     * 下载导入完成后保存到统一文件服务的问题报告。
     *
     * @param reqVo    批次ID
     * @param request  HTTP请求
     * @param response HTTP响应
     */
    public void downloadReport(HrAttImportBatchIdReqVo reqVo, HttpServletRequest request,
                               HttpServletResponse response) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        requireBatch(reqVo.getBatchId(), simpleUser.getOrgId());
        // 报告锁内复用中文新格式，历史英文报告按原来源结果重新生成，不重跑业务导入。
        List<Long> relatedIds = importWriteService.regenerateReport(reqVo.getBatchId(), simpleUser);
        if (CollUtil.isEmpty(relatedIds)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_REPORT_NOT_FOUND);
        }
        fileService.downloadFile(request, response, relatedIds.get(0));
    }

    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> result = new HashSet<>();
        List<HrAttImportBatch> batches = baseMapper.selectList(new LambdaQueryWrapper<HrAttImportBatch>()
                .in(HrAttImportBatch::getId, ids));
        batches.forEach(batch -> result.add(fileModel(batch.getId(), batch.getBatchNo())));
        List<HrAttImportFile> files = hrAttImportFileMapper.selectList(new LambdaQueryWrapper<HrAttImportFile>()
                .in(HrAttImportFile::getId, ids));
        if (CollUtil.isNotEmpty(files)) {
            Map<Long, HrAttImportBatch> batchMap = baseMapper.selectList(new LambdaQueryWrapper<HrAttImportBatch>()
                            .in(HrAttImportBatch::getId, files.stream().map(HrAttImportFile::getBatchId)
                                    .collect(Collectors.toSet()))).stream()
                    .collect(Collectors.toMap(HrAttImportBatch::getId, Function.identity()));
            files.forEach(file -> {
                HrAttImportBatch batch = batchMap.get(file.getBatchId());
                String code = batch == null ? String.valueOf(file.getId())
                        : batch.getBatchNo() + "-" + file.getFileSeq();
                result.add(fileModel(file.getId(), code));
            });
        }
        return result;
    }

    private void validateUpload(HrAttImportSourceEnum source, HrAttImportTypeEnum type, MultipartFile[] files) {
        if (source != HrAttImportSourceEnum.DING_TALK) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_SOURCE_INVALID);
        }
        if (type == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_TYPE_INVALID);
        }
        if (files == null || files.length == NumberConstants.ZERO || files.length > NumberConstants.THREE) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_COUNT_INVALID);
        }
        for (MultipartFile file : files) {
            String extension = FileUtil.extName(file.getOriginalFilename());
            if (file.isEmpty() || !("xls".equalsIgnoreCase(extension) || "xlsx".equalsIgnoreCase(extension))) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_TYPE_INVALID);
            }
        }
    }

    private HrAttImportBatch createBatch(HrAttImportSourceEnum source, HrAttImportTypeEnum type, int fileCount,
                                         SimpleUserInfo simpleUser) {
        // 来源文件上传前需要稳定批次身份，预生成批次主键。
        long id = IdWorker.getId();
        HrAttImportBatch batch = new HrAttImportBatch();
        batch.setId(id);
        batch.setBatchNo("ATTIMP" + DateUtil.format(new Date(), "yyyyMMddHHmmss")
                + String.valueOf(id).substring(String.valueOf(id).length() - NumberConstants.SIX));
        batch.setSourceType(source.getCode());
        batch.setAttendanceType(type.getCode());
        batch.setStatus(HrAttImportBatchStatusEnum.PARSING.getCode());
        batch.setFileCount(fileCount);
        batch.setTotalRows(NumberConstants.ZERO);
        batch.setPlannedRows(NumberConstants.ZERO);
        batch.setPersonnelIgnoredRows(NumberConstants.ZERO);
        batch.setConflictIgnoreRows(NumberConstants.ZERO);
        batch.setOverwriteRows(NumberConstants.ZERO);
        batch.setSuccessRows(NumberConstants.ZERO);
        batch.setFailedRows(NumberConstants.ZERO);
        batch.setExceptionRows(NumberConstants.ZERO);
        batch.setIgnoredRows(NumberConstants.ZERO);
        batch.setImportBy(simpleUser.getUserId());
        batch.setOrgId(simpleUser.getOrgId());
        batch.setTenantId(simpleUser.getTenantId());
        baseMapper.insert(batch);
        return batch;
    }

    /**
     * 上传全流程与过期清理共用看门狗锁，避免解析/附件上传尚在执行时清理暂存。
     *
     * @param batch 可信批次身份
     * @return 按租户组织及批次隔离的暂存锁键
     */
    static String draftLockKey(HrAttImportBatch batch) {
        return "hr:att:import:draft:" + batch.getTenantId() + ":" + batch.getOrgId() + ":" + batch.getId();
    }

    private HrAttImportFile buildImportFile(HrAttImportBatch batch, MultipartFile file, int sequence,
                                            SimpleUserInfo user) {
        String md5;
        try (InputStream input = file.getInputStream()) {
            md5 = DigestUtil.md5Hex(input);
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED, exception);
        }
        HrAttImportFile result = new HrAttImportFile();
        // 统一文件服务需要提前关联文件行ID，因此在批量插入前预生成。
        result.setId(IdWorker.getId());
        result.setBatchId(batch.getId());
        result.setFileSeq(sequence);
        result.setFileName(file.getOriginalFilename());
        result.setFileMd5(md5);
        result.setParseStatus(HrAttImportParseStatusEnum.PENDING.getCode());
        result.setOrgId(user.getOrgId());
        result.setTenantId(user.getTenantId());
        return result;
    }

    private void saveParsedFile(HrAttImportBatch batch, MultipartFile file, HrAttImportFile importFile,
                                Path stagedFile,
                                List<HrAttImportRow> allRows, SimpleUserInfo user) {
        int rowStartIndex = allRows.size();
        long started = System.nanoTime();
        importFile.setParseStatus(HrAttImportParseStatusEnum.PARSING.getCode());
        try {
            fileService.batchUploadFile(new MultipartFile[]{file}, FileObjTypeEnum.HR_ATT_IMPORT_SOURCE.getObjType(),
                    importFile.getId(), true, user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
            long uploaded = System.nanoTime();
            try (BufferedReader reader = Files.newBufferedReader(stagedFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    HrAttImportRow row = JSON.parseObject(line, HrAttImportRow.class);
                    row.setBatchId(batch.getId());
                    row.setImportFileId(importFile.getId());
                    retainValidationData(row);
                    allRows.add(row);
                }
            }
            importFile.setParseStatus(HrAttImportParseStatusEnum.SUCCESS.getCode());
            log.info("考勤导入文件处理完成，batchId={}，fileId={}，rows={}，fileUploadMs={}，prepareRowsMs={}",
                    batch.getId(), importFile.getId(), allRows.size() - rowStartIndex,
                    TimeUnit.NANOSECONDS.toMillis(uploaded - started),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - uploaded));
        } catch (IOException | RuntimeException exception) {
            allRows.subList(rowStartIndex, allRows.size()).clear();
            importFile.setParseStatus(HrAttImportParseStatusEnum.FAILED.getCode());
            importFile.setParseMessage(truncate(exception.getMessage()));
            if (exception instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED, exception);
        }
    }

    /** 仅暂存服务端解析结果，不启用JSON类型自动识别，不依赖多态反序列化。 */
    private Path stageParsedFile(MultipartFile file, HrAttImportSourceEnum source, HrAttImportTypeEnum type,
                                 SimpleUserInfo user) {
        Path staged = null;
        try {
            // shortcut: 单文件仍按既有5万行上限解析，扩大单文件规模时再接逐行业务转换。
            List<HrAttImportParseResultDto> parsed = hrAttImportParseService.parse(file, source, type);
            staged = Files.createTempFile("hr-att-import-", ".jsonl");
            try (BufferedWriter writer = Files.newBufferedWriter(staged, StandardCharsets.UTF_8)) {
                for (HrAttImportParseResultDto item : parsed) {
                    writer.write(JSON.toJSONString(toImportRow(new HrAttImportBatch(), new HrAttImportFile(), item, user)));
                    writer.newLine();
                }
            }
            return staged;
        } catch (IOException | RuntimeException exception) {
            if (staged != null) {
                deleteStagedFile(staged);
            }
            if (exception instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED, exception);
        }
    }

    /** 全批校验只读取是否解析成功及原始结束日期精度，不持有来源/标准化大JSON。 */
    private void retainValidationData(HrAttImportRow row) {
        String endText = row.getOriginalDataJson() == null ? null
                : JSON.parseObject(row.getOriginalDataJson()).getString("endTimeText");
        row.setOriginalDataJson(JSON.toJSONString(Map.of("endTimeText", endText == null ? "" : endText)));
        row.setNormalizedDataJson(row.getNormalizedDataJson() == null ? null : "{}");
    }

    /** 同一事务中每500行恢复完整载荷并写入；随后释放载荷，处理字段不回退为解析初值。 */
    private void saveStagedRows(List<HrAttImportRow> rows, List<Path> stagedFiles) {
        int offset = 0;
        List<HrAttImportRow> part = new ArrayList<>(NumberConstants.FIVE_HUNDRED);
        try {
            for (Path staged : stagedFiles) {
                try (BufferedReader reader = Files.newBufferedReader(staged, StandardCharsets.UTF_8)) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        HrAttImportRow payload = JSON.parseObject(line, HrAttImportRow.class);
                        if (offset >= rows.size() || !Objects.equals(rows.get(offset).getSourceRowNo(), payload.getSourceRowNo())) {
                            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED);
                        }
                        HrAttImportRow row = rows.get(offset++);
                        row.setOriginalDataJson(payload.getOriginalDataJson());
                        row.setNormalizedDataJson(payload.getNormalizedDataJson());
                        part.add(row);
                        if (part.size() == NumberConstants.FIVE_HUNDRED) {
                            hrAttImportRowService.saveRows(part);
                            part.forEach(this::retainValidationData);
                            part.clear();
                        }
                    }
                }
            }
            if (offset != rows.size()) {
                throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED);
            }
            if (!part.isEmpty()) {
                hrAttImportRowService.saveRows(part);
                part.forEach(this::retainValidationData);
            }
        } catch (IOException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FILE_PARSE_FAILED, exception);
        }
    }

    /** 仅清理本次创建的临时文件；失败可观测，不影响已提交业务结果。 */
    private void deleteStagedFile(Path staged) {
        try {
            Files.deleteIfExists(staged);
        } catch (IOException exception) {
            log.warn("考勤导入临时文件清理失败", exception);
        }
    }

    private HrAttImportRow toImportRow(HrAttImportBatch batch, HrAttImportFile file,
                                       HrAttImportParseResultDto parsed,
                                       SimpleUserInfo simpleUser) {
        HrAttImportRow row = new HrAttImportRow();
        row.setBatchId(batch.getId());
        row.setImportFileId(file.getId());
        row.setSourceRowNo(parsed.getRowNo());
        row.setExternalEmployeeName(parsed.getExternalEmployeeName());
        row.setExternalJobNumber(parsed.getExternalJobNumber() == null ? StrUtil.EMPTY : parsed.getExternalJobNumber());
        row.setBusinessDate(parsed.getBusinessDate());
        row.setStartTime(parsed.getStartTime());
        row.setEndTime(parsed.getEndTime());
        row.setDuplicateFlag(NumberConstants.ZERO);
        row.setConflictFlag(NumberConstants.ZERO);
        row.setResultCode(parsed.getResultCode());
        row.setOriginalDataJson(parsed.getSourceDataJson());
        row.setNormalizedDataJson(parsed.getData() == null ? null : JSON.toJSONString(parsed.getData()));
        row.setOrgId(simpleUser.getOrgId());
        row.setTenantId(simpleUser.getTenantId());
        switch (parsed.getParseResult()) {
            case IGNORED -> completeRow(row, HrAttImportResultTypeEnum.IGNORED, parsed.getResultReason());
            case EXCEPTION -> completeRow(row, HrAttImportResultTypeEnum.EXCEPTION, parsed.getResultReason());
            case VALID -> row.setRowStatus(HrAttImportRowStatusEnum.PARSED.getCode());
            default -> {
                // do nothing
            }
        }
        return row;
    }

    private void markBatchDuplicates(List<HrAttImportRow> rows, HrAttImportTypeEnum type) {
        Set<String> keys = new HashSet<>();
        for (HrAttImportRow row : rows) {
            if (row.getResultType() != null) {
                continue;
            }
            String key = duplicateKey(row, type);
            if (!keys.add(key)) {
                row.setDuplicateFlag(NumberConstants.ONE);
                completeRow(row, HrAttImportResultTypeEnum.EXCEPTION, "数据重复");
            }
        }
    }

    private String duplicateKey(HrAttImportRow row, HrAttImportTypeEnum type) {
        List<Object> key = new ArrayList<>();
        key.add(row.getExternalEmployeeName());
        key.add(row.getExternalJobNumber());
        if (type == HrAttImportTypeEnum.DAILY) {
            key.add(row.getBusinessDate().getTime());
        } else {
            key.add(row.getStartTime().getTime());
            key.add(row.getEndTime().getTime());
        }
        return JSON.toJSONString(key);
    }

    /**
     * 仅为日期允许的来源构建或复用人员映射，保留人工选择及忽略记录。
     *
     * @param batch      当前批次
     * @param rows       本批全部来源行
     * @param simpleUser 操作人
     * @return 当前批次全部映射，包含本次新增及更新后的对象，供后续汇总复用
     */
    private Map<Long, HrAttImportMapping> createMappings(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                                         SimpleUserInfo simpleUser) {
        List<HrAttImportRow> active = rows.stream().filter(importRuleService::isMappingRow).toList();
        Map<String, Set<String>> jobsByName = active.stream().collect(Collectors.groupingBy(HrAttImportRow::getExternalEmployeeName,
                Collectors.mapping(HrAttImportRow::getExternalJobNumber, Collectors.toSet())));
        Map<String, List<HrAttImportRow>> groups = active.stream().collect(Collectors.groupingBy(
                row -> personKey(row.getExternalEmployeeName(), row.getExternalJobNumber()), LinkedHashMap::new, Collectors.toList()));
        List<HrAttImportMapping> saved = rows.stream().anyMatch(row -> row.getId() != null)
                ? hrAttImportMappingMapper.selectList(new LambdaQueryWrapper<HrAttImportMapping>()
                .eq(HrAttImportMapping::getBatchId, batch.getId()).eq(HrAttImportMapping::getOrgId, batch.getOrgId())) : List.of();
        Map<String, HrAttImportMapping> existing = saved.stream().collect(Collectors.toMap(
                item -> personKey(item.getExternalEmployeeName(), item.getExternalJobNumber()), Function.identity()));
        List<String> names = groups.entrySet().stream().filter(entry -> existing.get(entry.getKey()) == null
                        || Integer.valueOf(2).equals(existing.get(entry.getKey()).getMappingStatus()))
                .map(entry -> entry.getValue().get(0).getExternalEmployeeName()).distinct().toList();
        Map<String, List<HrAttEmployeeMatchDto>> candidates = names.isEmpty() ? Map.of()
                : hrAttImportMappingMapper.selectEmployeesByNames(names, simpleUser.getOrgId()).stream()
                .collect(Collectors.groupingBy(HrAttEmployeeMatchDto::getEmployeeName));
        List<HrAttImportMapping> inserts = new ArrayList<>();
        List<HrAttImportMapping> updates = new ArrayList<>();
        groups.forEach((key, personRows) -> {
            HrAttImportMapping mapping = existing.get(key);
            if (mapping == null || Integer.valueOf(2).equals(mapping.getMappingStatus())) {
                HrAttImportMapping rebuilt = buildMapping(batch, personRows, jobsByName, candidates, simpleUser);
                if (mapping == null) {
                    // 来源行需在批量写入前关联人员映射，预生成关联ID。
                    rebuilt.setId(IdWorker.getId());
                    inserts.add(rebuilt);
                } else {
                    rebuilt.setId(mapping.getId());
                    if (!Objects.equals(mappingState(mapping), mappingState(rebuilt))) {
                        updates.add(rebuilt);
                    }
                }
                mapping = rebuilt;
            }
            existing.put(key, mapping);
            for (HrAttImportRow row : personRows) {
                row.setMappingId(mapping.getId());
                applyRowMapping(row, mapping);
            }
        });
        // 只按SQL大小分片，片内一次写入，不逐人员发送SQL。
        for (List<HrAttImportMapping> part : CollUtil.split(inserts, NumberConstants.FIVE_HUNDRED)) {
            hrAttImportMappingMapper.insertMappings(part);
        }
        for (List<HrAttImportMapping> part : CollUtil.split(updates, NumberConstants.FIVE_HUNDRED)) {
            hrAttImportMappingMapper.updateMappings(part);
        }
        return existing.values().stream().collect(Collectors.toMap(HrAttImportMapping::getId, Function.identity()));
    }

    /**
     * 自动匹配重建和全量选择保存共用业务快照，未变化时不重复回写操作审计。
     *
     * @param mapping 人员映射
     * @return 不包含派生行数及操作时间的选择快照
     */
    private List<Object> mappingState(HrAttImportMapping mapping) {
        return Arrays.asList(mapping.getMappingStatus(), mapping.getMappingMethod(), mapping.getEmployeeId(), mapping.getUserId(),
                mapping.getEmployeeNo(), mapping.getEmployeeName(), mapping.getEmployeeStatus());
    }

    private String personKey(String name, String jobNumber) {
        return name + "\u0000" + jobNumber;
    }

    /**
     * 重置可纠正的映射结果，保留日期忽略和来源解析异常的独立判定。
     *
     * @param row     日期允许参与映射的来源行
     * @param mapping 当前映射选择
     */
    private void applyRowMapping(HrAttImportRow row, HrAttImportMapping mapping) {
        row.setResultType(null);
        row.setResultReason(null);
        row.setResultCode(null);
        row.setProcessedTime(null);
        row.setConflictFlag(0);
        row.setConflictAction(null);
        row.setCanOverwrite(false);
        row.setConflictTargetsJson(null);
        if (Integer.valueOf(3).equals(mapping.getMappingStatus())) {
            row.setPersonnelAction(2);
            row.setEmployeeId(null);
            row.setEmployeeName(null);
            row.setUserId(null);
            completeRow(row, HrAttImportResultTypeEnum.IGNORED, importRuleService.message("personnelIgnored"));
        } else if (Integer.valueOf(1).equals(mapping.getMappingStatus())) {
            applyMatchedEmployee(row, mapping);
        } else {
            row.setPersonnelAction(null);
            row.setEmployeeId(null);
            row.setEmployeeName(null);
            row.setUserId(null);
            row.setRowStatus(HrAttImportRowStatusEnum.MAPPING.getCode());
        }
    }

    private HrAttImportMapping buildMapping(HrAttImportBatch batch, List<HrAttImportRow> personRows,
                                            Map<String, Set<String>> jobsByName,
                                            Map<String, List<HrAttEmployeeMatchDto>> byName, SimpleUserInfo simpleUser) {
        HrAttImportRow first = personRows.get(0);
        HrAttImportMapping mapping = new HrAttImportMapping();
        mapping.setBatchId(batch.getId());
        mapping.setExternalEmployeeName(first.getExternalEmployeeName());
        mapping.setExternalJobNumber(first.getExternalJobNumber());
        mapping.setRowCount(personRows.size());
        mapping.setOrgId(simpleUser.getOrgId());
        mapping.setTenantId(simpleUser.getTenantId());
        if (jobsByName.getOrDefault(first.getExternalEmployeeName(), Set.of()).size() > NumberConstants.ONE) {
            mapping.setMappingStatus(HrAttImportMappingStatusEnum.PENDING.getCode());
            return mapping;
        }
        List<HrAttEmployeeMatchDto> candidates = distinctEmployees(
                byName.getOrDefault(first.getExternalEmployeeName(), List.of()));
        HrAttEmployeeMatchDto employee = autoMatchedEmployee(candidates, first.getExternalJobNumber());
        if (employee != null) {
            setMatchedMapping(mapping, employee, HrAttImportMappingMethodEnum.AUTO.getCode(), simpleUser.getUserId());
            return mapping;
        }
        mapping.setMappingStatus(HrAttImportMappingStatusEnum.PENDING.getCode());
        return mapping;
    }

    private List<HrAttEmployeeMatchDto> distinctEmployees(List<HrAttEmployeeMatchDto> employees) {
        return new ArrayList<>(employees.stream().collect(Collectors.toMap(HrAttEmployeeMatchDto::getEmployeeId,
                Function.identity(), (first, ignored) -> first, LinkedHashMap::new)).values());
    }

    /**
     * 同名唯一候选且来源工号可核对时，工号不一致不再自动匹配，交由管理员手工确认。
     *
     * @param candidates 同名去重员工
     * @param jobNumber  来源工号，空表示来源未提供
     * @return 可自动匹配的唯一员工，否则为空
     */
    private HrAttEmployeeMatchDto autoMatchedEmployee(List<HrAttEmployeeMatchDto> candidates, String jobNumber) {
        if (candidates.size() != NumberConstants.ONE) {
            return null;
        }
        if (StrUtil.isNotBlank(jobNumber) && !jobNumber.trim().equals(StrUtil.trim(candidates.get(0).getEmployeeNo()))) {
            return null;
        }
        return candidates.get(0);
    }

    private boolean isResigned(Integer employeeStatus) {
        return Objects.equals(employeeStatus, HrEmploymentStatusEnum.RESIGNED.getVal());
    }

    /**
     * 应用一个有效选择，未变化的选择保留匹配来源及操作审计，员工快照变化只刷新快照。
     *
     * @param mapping   本批已存在映射
     * @param item      当前有效选择
     * @param employees 当前组织批量复核的员工
     * @param user      操作人
     * @return 是否存在需要持久化的实际变化
     */
    private boolean applyMappingChoice(HrAttImportMapping mapping, HrAttImportMappingItemReqVo item,
                                       Map<Long, HrAttEmployeeMatchDto> employees, SimpleUserInfo user) {
        if (HrAttImportMappingStatusEnum.IGNORED.getCode().equals(item.getMappingStatus())) {
            if (HrAttImportMappingStatusEnum.IGNORED.getCode().equals(mapping.getMappingStatus())) {
                return false;
            }
            mapping.setMappingStatus(HrAttImportMappingStatusEnum.IGNORED.getCode());
            mapping.setMappingMethod(HrAttImportMappingMethodEnum.IGNORE.getCode());
            mapping.setEmployeeId(null);
            mapping.setEmployeeNo(null);
            mapping.setEmployeeName(null);
            mapping.setEmployeeStatus(null);
            mapping.setUserId(null);
        } else if (HrAttImportMappingStatusEnum.MATCHED.getCode().equals(item.getMappingStatus())
                && JHLongUtil.isNotNullOrZero(item.getEmployeeId())
                && employees.containsKey(item.getEmployeeId())) {
            HrAttEmployeeMatchDto employee = employees.get(item.getEmployeeId());
            if (Objects.equals(mapping.getMappingStatus(), item.getMappingStatus())
                    && Objects.equals(mapping.getEmployeeId(), item.getEmployeeId())) {
                List<Object> before = mappingState(mapping);
                fillEmployeeSnapshot(mapping, employee);
                return !Objects.equals(before, mappingState(mapping));
            }
            setMatchedMapping(mapping, employee, HrAttImportMappingMethodEnum.MANUAL.getCode(), user.getUserId());
        } else {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_MAPPING_INVALID);
        }
        mapping.setOperateBy(user.getUserId());
        mapping.setOperateTime(new Date());
        return true;
    }

    private void setMatchedMapping(HrAttImportMapping mapping, HrAttEmployeeMatchDto employee, int method,
                                   Long operatorId) {
        mapping.setMappingStatus(HrAttImportMappingStatusEnum.MATCHED.getCode());
        mapping.setMappingMethod(method);
        fillEmployeeSnapshot(mapping, employee);
        mapping.setOperateBy(operatorId);
        mapping.setOperateTime(new Date());
    }

    /**
     * 刷新服务端员工身份快照，不将姓名、账号等资料变化误记为人工改选。
     *
     * @param mapping  本批映射
     * @param employee 当前组织员工
     */
    private void fillEmployeeSnapshot(HrAttImportMapping mapping, HrAttEmployeeMatchDto employee) {
        mapping.setEmployeeId(employee.getEmployeeId());
        mapping.setUserId(employee.getUserId());
        mapping.setEmployeeNo(employee.getEmployeeNo());
        mapping.setEmployeeName(employee.getEmployeeName());
        mapping.setEmployeeStatus(employee.getEmployeeStatus());
    }

    private void applyMatchedEmployee(HrAttImportRow row, HrAttImportMapping mapping) {
        row.setPersonnelAction(HrAttImportPersonnelActionEnum.MATCH.getCode());
        row.setEmployeeId(mapping.getEmployeeId());
        row.setUserId(mapping.getUserId());
        row.setEmployeeName(mapping.getEmployeeName());
        row.setRowStatus(HrAttImportRowStatusEnum.PARSED.getCode());
        if (!JHLongUtil.isNotNullOrZero(mapping.getUserId())) {
            row.setResultCode("NO_ORG_USER");
            completeRow(row, HrAttImportResultTypeEnum.IGNORED, importRuleService.message("noUser"));
        } else {
            // 无覆盖目标时的状态在首次INSERT写全，冲突检查后无需再次更新相同行。
            row.setRowStatus(HrAttImportRowStatusEnum.PENDING.getCode());
            row.setCanOverwrite(true);
            row.setConflictTargetsJson("[]");
        }
    }

    /**
     * 确认导入前在批次锁和事务内复核日期、人员与覆盖目标，不组装页面响应。
     *
     * @param batch 已校验可编辑的批次
     * @param user  当前组织操作人
     */
    private void refreshBeforeConfirm(HrAttImportBatch batch, SimpleUserInfo user) {
        List<HrAttImportRow> rows = loadRows(batch);
        Map<Long, List<Object>> persisted = rowStates(rows);
        Map<Long, List<Object>> admissions = rows.stream().collect(Collectors.toMap(HrAttImportRow::getId, this::admissionState));
        importRuleService.filter(batch, rows);
        markBatchDuplicates(rows, HrAttImportTypeEnum.getByCode(batch.getAttendanceType()));
        Map<Long, HrAttImportMapping> mappings = createMappings(batch, rows, user);
        publishAdmissionChanges(rows, persisted, admissions);
        finishPreparation(batch, rows, mappings, persisted);
    }

    /**
     * 只提前发布影响目标查询的员工或准入变化，供保存映射与确认复核共同使用。
     *
     * @param rows       已更新人员及日期规则的来源行
     * @param persisted  数据库已保存的处理状态，提前写入后同步基线
     * @param admissions 修改前的目标查询准入状态
     */
    private void publishAdmissionChanges(List<HrAttImportRow> rows, Map<Long, List<Object>> persisted,
                                         Map<Long, List<Object>> admissions) {
        List<HrAttImportRow> admissionChanges = rows.stream()
                .filter(row -> !Objects.equals(admissions.get(row.getId()), admissionState(row))).toList();
        if (!admissionChanges.isEmpty()) {
            hrAttImportRowService.updateRows(admissionChanges);
            admissionChanges.forEach(row -> persisted.put(row.getId(), rowState(row)));
        }
        log.debug("考勤导入准入复核完成，rows={}，admissionUpdateCount={}", rows.size(), admissionChanges.size());
    }

    /**
     * 原始来源用于行校验与审计，统一读取一次，后续阶段复用对象。
     *
     * @param batch 当前批次
     * @return 按来源文件和行号排序的全部来源行
     */
    private List<HrAttImportRow> loadRows(HrAttImportBatch batch) {
        return hrAttImportRowMapper.selectList(new LambdaQueryWrapper<HrAttImportRow>()
                .eq(HrAttImportRow::getBatchId, batch.getId()).eq(HrAttImportRow::getOrgId, batch.getOrgId())
                .orderByAsc(HrAttImportRow::getImportFileId, HrAttImportRow::getSourceRowNo));
    }

    /**
     * 自动准备钉钉覆盖并更新状态；日期忽略人员不阻断确认。
     *
     * @param batch     当前批次
     * @param rows      本批全部来源行
     * @param mappings  已加载并更新的当前批次映射
     * @param persisted 数据库已保存的处理状态
     */
    private void finishPreparation(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                   Map<Long, HrAttImportMapping> mappings, Map<Long, List<Object>> persisted) {
        Set<Long> pendingIds = mappings.values().stream()
                .filter(mapping -> HrAttImportMappingStatusEnum.PENDING.getCode().equals(mapping.getMappingStatus()))
                .map(HrAttImportMapping::getId).collect(Collectors.toSet());
        boolean pending = rows.stream().anyMatch(row -> row.getResultType() == null && pendingIds.contains(row.getMappingId()));
        if (!pending) {
            prepareConflicts(batch, rows.stream().filter(row -> row.getResultType() == null).toList());
        }
        List<HrAttImportRow> changed = rows.stream()
                .filter(row -> !Objects.equals(persisted.get(row.getId()), rowState(row))).toList();
        if (!changed.isEmpty()) {
            hrAttImportRowService.updateRows(changed);
        }
        batch.setStatus(pending ? HrAttImportBatchStatusEnum.MAPPING.getCode() : HrAttImportBatchStatusEnum.CONFIRMING.getCode());
        refreshCounters(batch, rows);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        batch.setUpdateBy(simpleUser.getUserId());
        baseMapper.updateById(batch);
        log.info("考勤导入准备完成，batchId={}，pending={}，rowUpdateCount={}", batch.getId(), pending, changed.size());
    }

    /**
     * 批量查询覆盖目标并计算行结果，持久化统一由调用方比较完整处理字段后执行。
     *
     * @param batch 当前批次
     * @param rows  已持久化的可导入来源行
     */
    private void prepareConflicts(HrAttImportBatch batch, List<HrAttImportRow> rows) {
        if (CollUtil.isEmpty(rows)) {
            return;
        }
        importRuleService.rejectMappedOverlaps(batch, rows);
        importRuleService.prepareConflicts(batch, rows.stream().filter(row -> row.getResultType() == null).toList());
    }

    /**
     * 比较冲突业务结果，小型目标JSON按结构比较，避免MySQL规范化空白导致重复回写。
     *
     * @param row 来源行
     * @return 业务结果快照；单独刷新处理时间不形成状态变更
     */
    private List<Object> conflictState(HrAttImportRow row) {
        return Arrays.asList(row.getConflictFlag(), row.getConflictAction(), row.getCanOverwrite(),
                row.getConflictTargetsJson() == null ? null : JSON.parseArray(row.getConflictTargetsJson()),
                row.getRowStatus(), row.getResultType(), row.getResultCode(), row.getResultReason());
    }

    /**
     * 只捕获可回写的处理字段，不复制或序列化来源原文和标准化大JSON。
     *
     * @param row 来源行
     * @return 人员选择及处理结果快照
     */
    private List<Object> rowState(HrAttImportRow row) {
        return Arrays.asList(row.getMappingId(), row.getEmployeeId(), row.getUserId(), row.getEmployeeName(),
                row.getDuplicateFlag(), row.getPersonnelAction(), row.getUpdateBy(), conflictState(row));
    }

    /**
     * 批量捕获已持久化来源的状态，后续阶段仅写入变化行。
     *
     * @param rows 已持久化来源行
     * @return 行ID与业务处理状态
     */
    private Map<Long, List<Object>> rowStates(List<HrAttImportRow> rows) {
        return rows.stream().collect(Collectors.toMap(HrAttImportRow::getId, this::rowState));
    }

    /**
     * 与覆盖目标SQL的来源准入保持一致，只提前发布目标员工或可处理资格变化。
     *
     * @param row 来源行
     * @return 员工与批量覆盖查询可见性，与XML条件一致
     */
    private List<Object> admissionState(HrAttImportRow row) {
        boolean visible = row.getResultType() == null || "MAPPED_OVERLAP".equals(row.getResultCode())
                || "TARGET_SOURCE".equals(row.getResultCode());
        return Arrays.asList(row.getEmployeeId(), visible);
    }

    /**
     * 使用本次处理后的来源行计算人员可见性和行数，复用映射对象，不重复查询数据库。
     *
     * @param rows     本批完整来源行
     * @param mappings 已加载的本批映射
     * @return 日期过滤后按姓名、工号及ID稳定排序的映射
     */
    private List<HrAttImportMapping> visibleMappings(List<HrAttImportRow> rows, Map<Long, HrAttImportMapping> mappings) {
        Map<Long, Long> counts = rows.stream().filter(importRuleService::isMappingRow)
                .filter(row -> JHLongUtil.isNotNullOrZero(row.getMappingId()))
                .collect(Collectors.groupingBy(HrAttImportRow::getMappingId, Collectors.counting()));
        return mappings.values().stream().filter(mapping -> counts.containsKey(mapping.getId()))
                .map(mapping -> {
                    mapping.setRowCount(Math.toIntExact(counts.get(mapping.getId())));
                    return mapping;
                })
                .sorted(Comparator.comparing(HrAttImportMapping::getExternalEmployeeName, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(HrAttImportMapping::getExternalJobNumber, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(HrAttImportMapping::getId)).toList();
    }

    /**
     * 复用已加载来源行统计，不为计数重复读取原始及标准化大JSON。
     *
     * @param batch 待更新批次
     * @param rows  本批完整来源行
     */
    private void refreshCounters(HrAttImportBatch batch, List<HrAttImportRow> rows) {
        batch.setTotalRows(rows.size());
        batch.setPersonnelIgnoredRows(count(rows, row -> !importRuleService.isDateIgnored(row) && Objects.equals(row.getPersonnelAction(),
                HrAttImportPersonnelActionEnum.IGNORE.getCode())));
        batch.setConflictIgnoreRows(count(rows, row -> Objects.equals(row.getConflictAction(),
                HrAttImportConflictActionEnum.IGNORE.getCode())));
        batch.setOverwriteRows(count(rows, row -> row.getResultType() == null && Objects.equals(row.getConflictAction(),
                HrAttImportConflictActionEnum.OVERWRITE.getCode())));
        batch.setPlannedRows(count(rows, row -> row.getResultType() == null
                && row.getEmployeeId() != null && Integer.valueOf(1).equals(row.getPersonnelAction())
                && (!Objects.equals(row.getConflictFlag(), NumberConstants.ONE)
                || Objects.equals(row.getConflictAction(), HrAttImportConflictActionEnum.OVERWRITE.getCode()))));
        batch.setSuccessRows(countResult(rows, HrAttImportResultTypeEnum.SUCCESS));
        batch.setFailedRows(countResult(rows, HrAttImportResultTypeEnum.FAILED));
        batch.setExceptionRows(countResult(rows, HrAttImportResultTypeEnum.EXCEPTION));
        batch.setIgnoredRows(countResult(rows, HrAttImportResultTypeEnum.IGNORED));
    }

    private int count(List<HrAttImportRow> rows, Predicate<HrAttImportRow> predicate) {
        return Math.toIntExact(rows.stream().filter(predicate).count());
    }

    private int countResult(List<HrAttImportRow> rows, HrAttImportResultTypeEnum type) {
        return count(rows, row -> Objects.equals(row.getResultType(), type.getCode()));
    }

    /**
     * 使用本次处理对象组装第二步人员与日期信息，不返回计划或最终结果。
     *
     * @param batch      已授权的批次
     * @param rows       完整来源行
     * @param mappings   当前批次映射
     * @param nativeDays 本次权威日期过滤结果
     * @return 上传完成后直接展示的第二步数据
     */
    private HrAttImportUploadRespVo buildUploadResponse(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                                        Map<Long, HrAttImportMapping> mappings, Map<LocalDate, Long> nativeDays) {
        List<HrAttImportMapping> visible = visibleMappings(rows, mappings);
        HrAttImportUploadRespVo response = new HrAttImportUploadRespVo();
        response.setBatchId(batch.getId());
        response.setExternalPersonnelCount(visible.size());
        response.setMatchedPersonnelCount(mappingCount(visible, HrAttImportMappingStatusEnum.MATCHED));
        response.setPendingPersonnelCount(mappingCount(visible, HrAttImportMappingStatusEnum.PENDING));
        response.setIgnoredPersonnelCount(mappingCount(visible, HrAttImportMappingStatusEnum.IGNORED));
        response.setMappings(visible.stream().map(this::toMappingResp).toList());
        response.setDateConflicts(dateSummaryService.build(rows, nativeDays));
        return response;
    }

    /**
     * 只组装第三步计划卡片和附件，不构造人员列表或日期展开组。
     *
     * @param batch      已复核人员和日期的批次
     * @param rows       完整来源行
     * @param nativeDays 本次权威日期过滤结果
     * @return 第三步导入计划
     */
    private HrAttImportPreviewRespVo buildPreviewResponse(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                                          Map<LocalDate, Long> nativeDays) {
        HrAttImportDateConflictRespVo dates = dateSummaryService.summarize(rows, nativeDays);
        HrAttImportPreviewRespVo response = new HrAttImportPreviewRespVo();
        response.setBatchId(batch.getId());
        response.setTotalRows(batch.getTotalRows());
        response.setPlannedRows(batch.getPlannedRows());
        response.setPersonnelIgnoredRows(batch.getPersonnelIgnoredRows());
        response.setIgnoredDayCount(dates.getIgnoredDayCount());
        response.setIgnoredRowCount(dates.getIgnoredRowCount());
        response.setImportableDayCount(dates.getImportableDayCount());
        response.setImportableRowCount(dates.getImportableRowCount());
        response.setFiles(loadSourceFiles(batch));
        return response;
    }

    /**
     * 补充第四步批次和问题摘要，不再读取人员映射或日期统计。
     *
     * @param batch   已授权批次
     * @param summary 第四步结果响应
     * @param operator 当前组织操作人，用于旧报告格式更新
     */
    private void fillBatchResult(HrAttImportBatch batch, HrAttImportResultRespVo summary, SimpleUserInfo operator) {
        summary.setBatch(toBatchResp(batch));
        boolean finished = Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.SUCCESS.getCode())
                || Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.PART_SUCCESS.getCode())
                || Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.FAILED.getCode());
        summary.setProblemRows(finished ? hrAttImportRowMapper.selectProblemRows(batch.getId()) : List.of());
        if (finished) {
            List<Long> reportIds = importWriteService.reportIds(batch, operator);
            summary.setReportRelatedId(CollUtil.isEmpty(reportIds) ? null : reportIds.get(0));
        }
    }

    private int mappingCount(List<HrAttImportMapping> mappings, HrAttImportMappingStatusEnum status) {
        return Math.toIntExact(mappings.stream().filter(item -> Objects.equals(item.getMappingStatus(),
                status.getCode())).count());
    }

    private HrAttImportBatch requireBatch(Long batchId, Long orgId) {
        HrAttImportBatch batch = baseMapper.selectOne(new LambdaQueryWrapper<HrAttImportBatch>()
                .eq(HrAttImportBatch::getId, batchId).eq(HrAttImportBatch::getOrgId, orgId)
                .last(TransactionSynchronizationManager.isActualTransactionActive(), "FOR UPDATE"));
        if (batch == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_NOT_FOUND);
        }
        return batch;
    }

    private void assertEditable(HrAttImportBatch batch) {
        if (!Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.MAPPING.getCode())
                && !Objects.equals(batch.getStatus(), HrAttImportBatchStatusEnum.CONFIRMING.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_BATCH_STATUS_INVALID);
        }
    }

    private void completeRow(HrAttImportRow row, HrAttImportResultTypeEnum result, String reason) {
        row.setRowStatus(HrAttImportRowStatusEnum.COMPLETED.getCode());
        row.setResultType(result.getCode());
        row.setResultReason(truncate(reason));
        row.setProcessedTime(new Date());
    }


    private HrAttImportBatchRespVo toBatchResp(HrAttImportBatch batch) {
        return BeanUtil.copyProperties(batch, HrAttImportBatchRespVo.class);
    }

    private HrAttImportMappingRespVo toMappingResp(HrAttImportMapping mapping) {
        HrAttImportMappingRespVo response = BeanUtil.copyProperties(mapping, HrAttImportMappingRespVo.class);
        response.setSystemEmployeeResigned(mapping.getEmployeeId() == null
                ? null : isResigned(mapping.getEmployeeStatus()));
        return response;
    }

    private FileTypeModel fileModel(Long objId, String code) {
        FileTypeModel model = new FileTypeModel();
        model.setObjId(objId);
        model.setCode(code);
        return model;
    }

    private String truncate(String value) {
        return StrUtil.sub(value == null ? StrUtil.EMPTY : value, NumberConstants.ZERO, NumberConstants.ONE_THOUSAND);
    }
}
