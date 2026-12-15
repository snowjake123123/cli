package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayNodeMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttHolidayDateMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportMappingMapper;
import com.huake.erp.hr.dao.attendance.HrAttImportRowMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.enums.attendance.HrAttExemptTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportResultTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttNodeResultEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.service.attendance.internal.HrAttImportDateGuard;
import com.huake.erp.hr.vo.dto.attendance.HrAttDailyImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttEmployeeMatchDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportConflictTarget;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportData;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportNodeData;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOutImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeImportDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttTravelImportDataDto;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 普通来源行独立事务落账，多程出差按审批组整单落账，外部历史不能覆盖原生数据。
 *
 * @author xiaokang
 * @since 2026-08-11
 */
@Slf4j
@Service
public class HrAttImportRowWriteService {
    /**
     * 多程出差必须一致的审批头字段，行程字段不参与比较。
     */
    private static final List<String> TRAVEL_HEADER_FIELDS = List.of(
            "submittedTimeText", "completedTimeText", "approvalResult", "approvalStatus", "reason", "totalDaysText");
    /**
     * 来源班次文本中的非工作日标识；法定节假日与普通休息日再按组织节假日库区分。
     */
    private static final Pattern NON_WORKING_SHIFT_PATTERN = Pattern.compile("休息|节假日|放假");

    @Resource
    private HrAttImportRowMapper rowMapper;
    @Resource
    private HrAttImportMappingMapper mappingMapper;
    @Resource
    private HrAttDayResultMapper resultMapper;
    @Resource
    private HrAttHolidayDateMapper holidayDateMapper;
    @Resource
    private HrAttDayNodeMapper nodeMapper;
    @Resource
    private HrAttPunchEventMapper eventMapper;
    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttApplyService applyService;
    @Resource
    private HrAttConfirmChangeService confirmChangeService;
    @Resource
    private HrAttImportRuleService rules;
    @Resource
    private HrAttImportParseSupport parseSupport;

    /**
     * 锁内复核来源行和冲突快照，将正式数据与成功标记一并提交。
     *
     * @param row        分片批量加载的完整来源行
     * @param batch      可信批次
     * @param employee   当前员工快照
     * @param operatorId 操作人ID
     * @param billOwners 当前分片按数据库排序规则批量查询的编号占用
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void writeRow(HrAttImportRow row, HrAttImportBatch batch, HrAttEmployeeMatchDto employee,
                         Long operatorId, List<HrAttImportConflictTarget> billOwners) {
        if (row == null || row.getResultType() != null) {
            return;
        }
        if (Integer.valueOf(1).equals(batch.getSourceType()) && !Integer.valueOf(1).equals(batch.getAttendanceType())) {
            // 待执行旧批次也在消费前复核；不合格审批只忽略，不能保存为久火已通过申请。
            JSONObject original = JSON.parseObject(row.getOriginalDataJson());
            if (!parseSupport.isApproved(original.getString("approvalResult"), original.getString("approvalStatus"))) {
                row.setResultCode("APPROVAL_IGNORE");
                complete(row, HrAttImportResultTypeEnum.IGNORED, rules.message("approvalIgnored"), operatorId);
                return;
            }
        }
        if (employee != null && !JHLongUtil.isNotNullOrZero(employee.getUserId())) {
            row.setResultCode("NO_ORG_USER");
            complete(row, HrAttImportResultTypeEnum.IGNORED, rules.message("noUser"), operatorId);
            return;
        }
        if (employee == null || !Objects.equals(employee.getUserId(), row.getUserId())) {
            complete(row, HrAttImportResultTypeEnum.EXCEPTION, rules.message("employeeChanged"), operatorId);
            return;
        }
        row.setUpdateBy(operatorId);
        boolean daily = Integer.valueOf(1).equals(batch.getAttendanceType());
        // 与原生提交统一顺序：先申请人行锁，再员工两锁，最后组织日期锁。
        // 只锁历史身份，不要求离职账号仍可登录；物理账号已删时不存在原生提交竞争。
        mappingMapper.lockHistoricalUser(batch.getOrgId(), employee.getUserId());
        List<String> employeeLocks = daily ? HrAttDayChangeLocks.acquireForImport(batch.getTenantId(),
                batch.getOrgId(), employee.getUserId(), row.getBusinessDate()) : List.of();
        try {
            List<String> dates = HrAttImportDateGuard.acquire(batch.getTenantId(), batch.getOrgId(),
                    rules.firstDay(row), rules.lastDay(row));
            try {
                writeLocked(batch, row, employee, operatorId, billOwners);
            } finally {
                HrAttDayChangeLocks.release(dates);
            }
        } finally {
            HrAttDayChangeLocks.release(employeeLocks);
        }
    }

    /**
     * 多程出差整组写入：同一审批只创建一张申请，所有来源行共享申请ID并分别保留成功结果。
     *
     * @param rows 全批同一员工、同一审批编号的来源行
     * @param batch 已授权的出差批次
     * @param employee 当前员工快照
     * @param operatorId 操作人ID
     * @param billOwners 当前审批编号的数据库占用结果
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void writeTravelGroup(List<HrAttImportRow> rows, HrAttImportBatch batch, HrAttEmployeeMatchDto employee,
                                 Long operatorId, List<HrAttImportConflictTarget> billOwners) {
        rows.sort(Comparator.comparing(HrAttImportRow::getStartTime)
                .thenComparing(HrAttImportRow::getEndTime)
                .thenComparing(HrAttImportRow::getImportFileId)
                .thenComparing(HrAttImportRow::getSourceRowNo)
                .thenComparing(HrAttImportRow::getId));
        validateTravelGroup(rows, batch, employee);
        for (HrAttImportRow row : rows) {
            row.setUpdateBy(operatorId);
        }
        // 与单行申请导入一致，先申请人行锁，再按整组日期范围取得组织日期锁。
        mappingMapper.lockHistoricalUser(batch.getOrgId(), employee.getUserId());
        LocalDate firstDay = rows.stream().map(rules::firstDay).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate lastDay = rows.stream().map(rules::lastDay).max(Comparator.naturalOrder()).orElseThrow();
        List<String> dates = HrAttImportDateGuard.acquire(batch.getTenantId(), batch.getOrgId(), firstDay, lastDay);
        try {
            writeTravelGroupLocked(rows, batch, employee, operatorId, billOwners);
        } finally {
            HrAttDayChangeLocks.release(dates);
        }
    }

    /**
     * 复核多程审批头和员工身份，行程字段允许逐行不同。
     */
    private void validateTravelGroup(List<HrAttImportRow> rows, HrAttImportBatch batch,
                                     HrAttEmployeeMatchDto employee) {
        if (rows == null || rows.size() < 2) {
            throw new IllegalArgumentException("多程出差组至少需要两条来源行");
        }
        HrAttImportRow first = rows.get(0);
        String billCode = JSON.parseObject(first.getNormalizedDataJson()).getString("businessCode");
        if (employee == null || !JHLongUtil.isNotNullOrZero(employee.getUserId())) {
            throw travelGroupError(rows, billCode, rules.message("noUser"));
        }
        JSONObject expected = JSON.parseObject(first.getOriginalDataJson());
        List<String> differences = new ArrayList<>();
        for (HrAttImportRow row : rows) {
            if (!Objects.equals(row.getOrgId(), batch.getOrgId()) || !Objects.equals(row.getBatchId(), batch.getId())
                    || row.getResultType() != null) {
                throw travelGroupError(rows, billCode, "来源行状态已变化，请重试");
            }
            if (!Objects.equals(row.getEmployeeId(), employee.getEmployeeId())
                    || !Objects.equals(row.getUserId(), employee.getUserId())) {
                differences.add("匹配员工");
            }
            if (!Objects.equals(row.getExternalEmployeeName(), first.getExternalEmployeeName())
                    || !Objects.equals(row.getExternalJobNumber(), first.getExternalJobNumber())) {
                differences.add("发起人信息");
            }
            JSONObject current = JSON.parseObject(row.getOriginalDataJson());
            for (String field : TRAVEL_HEADER_FIELDS) {
                if (!Objects.equals(expected.getString(field), current.getString(field))) {
                    differences.add(travelHeaderName(field));
                }
            }
            String currentBillCode = JSON.parseObject(row.getNormalizedDataJson()).getString("businessCode");
            if (!Objects.equals(billCode, currentBillCode) || row.getStartTime() == null || row.getEndTime() == null) {
                differences.add("审批编号或行程时间");
            }
        }
        if (!differences.isEmpty()) {
            String fields = differences.stream().distinct().collect(Collectors.joining("、"));
            throw travelGroupError(rows, billCode, "审批头字段不一致：" + fields);
        }
    }

    /**
     * 锁内合并整组冲突目标，一次保存申请和全部行程。
     */
    private void writeTravelGroupLocked(List<HrAttImportRow> rows, HrAttImportBatch batch,
                                        HrAttEmployeeMatchDto employee, Long operatorId,
                                        List<HrAttImportConflictTarget> billOwners) {
        String billCode = JSON.parseObject(rows.get(0).getNormalizedDataJson()).getString("businessCode");
        for (HrAttImportRow row : rows) {
            rules.filterCurrent(batch, row);
            if (row.getResultType() != null || !rules.refreshTargets(batch, row)) {
                throw travelGroupError(rows, billCode, "存在日期限制或覆盖冲突，整单未导入");
            }
        }
        List<HrAttImportConflictTarget> targets = rows.stream()
                .flatMap(row -> JSON.parseArray(row.getConflictTargetsJson(), HrAttImportConflictTarget.class).stream())
                .collect(Collectors.collectingAndThen(Collectors.toMap(HrAttImportConflictTarget::getTargetId,
                        target -> target, (first, ignored) -> first), map -> new ArrayList<>(map.values())));
        List<Long> targetIds = targets.stream().map(HrAttImportConflictTarget::getTargetId).distinct().sorted().toList();
        if (billOwners.stream().anyMatch(owner -> !targetIds.contains(owner.getTargetId()))) {
            boolean sameBatch = billOwners.stream().anyMatch(owner -> Objects.equals(owner.getSourceBatchId(), batch.getId()));
            throw new ServiceException(sameBatch ? HrErrorCode.HR_ATT_IMPORT_BILL_CODE_DUPLICATED
                    : HrErrorCode.HR_ATT_IMPORT_BILL_CODE_OCCUPIED, billCode);
        }
        Long reusedId = billOwners.isEmpty() ? targetIds.stream().findFirst().orElse(null) : billOwners.get(0).getTargetId();
        List<Long> cancelledIds = targetIds.stream().filter(id -> !Objects.equals(id, reusedId)).toList();
        if (!cancelledIds.isEmpty()) {
            int changed = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                    .eq(HrAttApply::getOrgId, batch.getOrgId()).eq(HrAttApply::getSource, 2)
                    .eq(HrAttApply::getBusinessStatus, 3)
                    .in(HrAttApply::getId, cancelledIds)
                    .set(HrAttApply::getBusinessStatus, 5).set(HrAttApply::getUpdateBy, operatorId)
                    .set(HrAttApply::getUpdateTime, new Date()));
            if (changed != cancelledIds.size()) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
            }
        }
        for (HrAttImportRow row : rows) {
            row.setTargetId(reusedId);
        }
        HrAttApply apply = applyService.saveImportedTravelGroup(batch, rows, employee, operatorId);
        completeTravelGroup(rows, apply.getId(), operatorId);
    }

    /**
     * 正式申请与全部来源行成功标记在同一事务提交，行号、原文和目标申请均不丢失。
     */
    private void completeTravelGroup(List<HrAttImportRow> rows, Long applyId, Long operatorId) {
        Date now = new Date();
        for (HrAttImportRow row : rows) {
            row.setTargetId(applyId);
            row.setResultType(HrAttImportResultTypeEnum.SUCCESS.getCode());
            row.setResultReason(Integer.valueOf(2).equals(row.getConflictAction()) ? rules.message("overwritten") : null);
            row.setRowStatus(6);
            row.setProcessedTime(now);
            row.setUpdateBy(operatorId);
            row.setUpdateTime(now);
        }
        if (rowMapper.updateRows(rows) != rows.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
    }

    /**
     * 生成包含审批编号和全部来源位置的组级业务异常。
     */
    private ServiceException travelGroupError(List<HrAttImportRow> rows, String billCode, String detail) {
        String sourceRows = rows.stream().map(row -> row.getImportFileId() + ":" + row.getSourceRowNo())
                .collect(Collectors.joining("、"));
        return new ServiceException(HrErrorCode.HR_ATT_IMPORT_TRAVEL_GROUP_INVALID, billCode, detail, sourceRows);
    }

    /**
     * 审批头字段在错误报告中的中文名称。
     */
    private String travelHeaderName(String field) {
        return switch (field) {
            case "submittedTimeText" -> "发起时间";
            case "completedTimeText" -> "完成时间";
            case "approvalResult" -> "审批结果";
            case "approvalStatus" -> "审批状态";
            case "reason" -> "出差事由";
            case "totalDaysText" -> "出差天数";
            default -> field;
        };
    }

    private void writeLocked(HrAttImportBatch batch, HrAttImportRow row, HrAttEmployeeMatchDto employee,
                             Long operatorId, List<HrAttImportConflictTarget> billOwners) {
        // 1. 组织原生日结果保护优先，锁内按最新目标自动覆盖钉钉历史。
        rules.filterCurrent(batch, row);
        if (row.getResultType() != null) {
            rowMapper.updateById(row);
            return;
        }
        if (!rules.refreshTargets(batch, row)) {
            complete(row, HrAttImportResultTypeEnum.EXCEPTION, row.getResultReason(), operatorId);
            return;
        }
        // 2. 映射保存和确认阶段已批量排除同批目标重叠，消费阶段不再逐行重复查询本批结果。
        if (Integer.valueOf(1).equals(batch.getAttendanceType())) {
            row.setTargetId(writeDaily(row, batch, employee, operatorId));
        } else {
            row.setTargetId(writeApproval(row, batch, employee, operatorId, billOwners));
        }
        // 3. 业务成功和来源成功同事务，重投不能重复创建正式数据。
        complete(row, HrAttImportResultTypeEnum.SUCCESS,
                Integer.valueOf(2).equals(row.getConflictAction()) ? rules.message("overwritten") : null, operatorId);
        log.debug("考勤导入行落账完成，batchId={}，rowId={}，targetId={}", batch.getId(), row.getId(), row.getTargetId());
    }

    private Long writeDaily(HrAttImportRow row, HrAttImportBatch batch, HrAttEmployeeMatchDto employee, Long operatorId) {
        HrAttDailyImportDataDto data = JSON.parseObject(row.getNormalizedDataJson(), HrAttDailyImportDataDto.class);
        HrAttDayResult result = resultMapper.selectOne(new LambdaQueryWrapper<HrAttDayResult>()
                .eq(HrAttDayResult::getOrgId, batch.getOrgId()).eq(HrAttDayResult::getUserId, employee.getUserId())
                .eq(HrAttDayResult::getAttendanceDate, row.getBusinessDate()));
        boolean insert = result == null;
        if (result != null && !Integer.valueOf(2).equals(result.getSource())) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_OVERWRITE_FORBIDDEN);
        }
        List<HrAttDayNode> oldNodes = nodeMapper.selectList(new LambdaQueryWrapper<HrAttDayNode>()
                .eq(HrAttDayNode::getOrgId, batch.getOrgId()).eq(HrAttDayNode::getUserId, employee.getUserId())
                .eq(HrAttDayNode::getAttendanceDate, row.getBusinessDate()));
        if (oldNodes.stream().anyMatch(node -> !Integer.valueOf(2).equals(node.getSource()))) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_OVERWRITE_FORBIDDEN);
        }
        List<HrAttPunchEvent> facts = buildFacts(row, batch, employee, data);
        eventMapper.update(null, new LambdaUpdateWrapper<HrAttPunchEvent>()
                .eq(HrAttPunchEvent::getOrgId, batch.getOrgId()).eq(HrAttPunchEvent::getUserId, employee.getUserId())
                .eq(HrAttPunchEvent::getAttendanceDate, row.getBusinessDate()).eq(HrAttPunchEvent::getSource, 2)
                .eq(HrAttPunchEvent::getValidStatus, 1).set(HrAttPunchEvent::getValidStatus, 2)
                .set(HrAttPunchEvent::getInvalidReasonType, 2).set(HrAttPunchEvent::getUpdateBy, operatorId)
                .set(HrAttPunchEvent::getUpdateTime, new Date()));
        if (!facts.isEmpty()) {
            eventMapper.insert(facts);
        }
        List<HrAttDayNode> nodes = syncNodes(row, batch, data, oldNodes, facts);
        result = insert ? new HrAttDayResult() : result;
        fillResult(result, row, batch, employee, data, nodes);
        // 自定义SQL使用读取版本CAS并递增，成功后只同步内存版本，避免插件和SQL重复递增。
        if ((insert ? resultMapper.insert(result) : resultMapper.updateImportedResult(result)) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        if (!insert) {
            result.setVersion(result.getVersion() + 1);
        }
        confirmChangeService.recordForUserDay(batch.getOrgId(), employee.getUserId(), row.getBusinessDate(), 6,
                "系统（考勤导入，批次单号：" + batch.getBatchNo() + "）");
        return result.getId();
    }

    private List<HrAttPunchEvent> buildFacts(HrAttImportRow row, HrAttImportBatch batch,
                                             HrAttEmployeeMatchDto employee, HrAttDailyImportDataDto data) {
        List<HrAttPunchEvent> facts = new ArrayList<>();
        for (HrAttImportNodeData source : data.getNodes()) {
            if (source.getActualTime() == null) {
                continue;
            }
            HrAttPunchEvent fact = new HrAttPunchEvent();
            // 节点在批量写入前引用事实ID，故预生成关联主键。
            fact.setId(IdWorker.getId());
            fact.setUserId(employee.getUserId());
            fact.setEmployeeId(employee.getEmployeeId());
            fact.setEmployeeName(employee.getEmployeeName());
            fact.setDeptId(employee.getDeptId());
            fact.setDeptName(employee.getDeptName());
            fact.setAttendanceDate(row.getBusinessDate());
            fact.setEventType(source.getDirection());
            fact.setEventTime(source.getActualTime());
            fact.setTargetScheduledTime(source.getScheduledTime());
            fact.setTargetNodeScene(1);
            fact.setValidStatus(1);
            fact.setCountResultFlag(0);
            fact.setFieldFlag(0);
            fact.setUpdatedFlag(0);
            fact.setSource(2);
            fact.setSourceBatchId(batch.getId());
            fact.setRemark(nodeKey(source));
            fact.setCreateTime(new Date());
            fact.setOrgId(batch.getOrgId());
            fact.setTenantId(batch.getTenantId());
            facts.add(fact);
        }
        return facts;
    }

    private List<HrAttDayNode> syncNodes(HrAttImportRow row, HrAttImportBatch batch, HrAttDailyImportDataDto data,
                                         List<HrAttDayNode> oldNodes, List<HrAttPunchEvent> facts) {
        Map<String, HrAttDayNode> old = oldNodes.stream().filter(node -> node.getNodeKey() != null)
                .collect(Collectors.toMap(HrAttDayNode::getNodeKey, Function.identity()));
        Map<String, HrAttPunchEvent> evidence = facts.stream()
                .collect(Collectors.toMap(HrAttPunchEvent::getRemark, Function.identity()));
        List<HrAttDayNode> current = new ArrayList<>();
        List<HrAttDayNode> inserts = new ArrayList<>();
        for (HrAttImportNodeData source : data.getNodes()) {
            HrAttDayNode node = old.remove(nodeKey(source));
            boolean insert = node == null;
            node = insert ? new HrAttDayNode() : node;
            fillNode(node, source, row, batch, evidence.get(nodeKey(source)));
            current.add(node);
            if (insert) {
                inserts.add(node);
            }
        }
        List<HrAttDayNode> updates = current.stream().filter(node -> node.getId() != null)
                .collect(Collectors.toCollection(ArrayList::new));
        for (HrAttDayNode node : oldNodes) {
            if (!current.contains(node)) {
                node.setValidFlag(0);
                node.setActualTime(null);
                node.setNodeResult(null);
                node.setEvidenceId(null);
                node.setEvidenceType(null);
                node.setUpdateTime(new Date());
                updates.add(node);
            }
        }
        if (!updates.isEmpty() && nodeMapper.updateNodes(updates) != updates.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        if (!inserts.isEmpty()) {
            nodeMapper.insert(inserts);
        }
        return current;
    }

    private void fillNode(HrAttDayNode node, HrAttImportNodeData source, HrAttImportRow row,
                          HrAttImportBatch batch, HrAttPunchEvent fact) {
        node.setUserId(row.getUserId());
        node.setEmployeeId(row.getEmployeeId());
        node.setAttendanceDate(row.getBusinessDate());
        node.setNodeKey(nodeKey(source));
        node.setSeqNo((source.getSegmentNo() - 1) * 2 + source.getDirection());
        node.setSegmentNo(source.getSegmentNo());
        node.setWorkPairNo(source.getSegmentNo());
        node.setNodeDirection(source.getDirection());
        node.setNodeScene(1);
        node.setNodeSource(1);
        node.setShiftScheduledTime(source.getShiftScheduledTime());
        node.setScheduledTime(source.getScheduledTime());
        node.setActualTime(source.getActualTime());
        Integer exemptType = source.getExemptType();
        // 已解析待落库的批次可能仍使用旧免卡编码。
        if (exemptType == null && Integer.valueOf(7).equals(source.getResult())) {
            exemptType = HrAttExemptTypeEnum.NO_PUNCH_DAY.getCode();
        }
        node.setNodeResult(exemptType == null ? HrAttNodeResultEnum.normalize(source.getResult()) : null);
        node.setValidFlag(1);
        node.setEvidenceId(fact == null ? null : fact.getId());
        node.setEvidenceType(fact == null ? null : 3);
        node.setExemptFlag(exemptType == null ? 0 : 1);
        node.setExemptType(exemptType);
        node.setLateMinutes(null);
        node.setEarlyMinutes(null);
        node.setGroupVersionId(null);
        node.setWindowStart(null);
        node.setWindowEnd(null);
        node.setSource(2);
        node.setCreateTime(node.getCreateTime() == null ? new Date() : node.getCreateTime());
        node.setUpdateTime(new Date());
        node.setOrgId(batch.getOrgId());
        node.setTenantId(batch.getTenantId());
    }

    private void fillResult(HrAttDayResult result, HrAttImportRow row, HrAttImportBatch batch,
                            HrAttEmployeeMatchDto employee, HrAttDailyImportDataDto data,
                            List<HrAttDayNode> nodes) {
        Long operatorId = row.getUpdateBy();
        result.setVersion(result.getVersion() == null ? 0 : result.getVersion());
        result.setEmployeeId(employee.getEmployeeId());
        result.setUserId(employee.getUserId());
        result.setEmployeeNo(employee.getEmployeeNo());
        result.setEmployeeName(employee.getEmployeeName());
        result.setDeptId(employee.getDeptId());
        result.setDeptName(employee.getDeptName());
        result.setAttendanceDate(row.getBusinessDate());
        result.setSource(2);
        result.setSourceBatchId(batch.getId());
        result.setCreateBy(result.getCreateBy() == null ? operatorId : result.getCreateBy());
        result.setCreateTime(result.getCreateTime() == null ? new Date() : result.getCreateTime());
        result.setUpdateBy(operatorId);
        result.setUpdateTime(new Date());
        result.setOrgId(batch.getOrgId());
        result.setTenantId(batch.getTenantId());
        result.setGroupVersionId(null);
        result.setShiftVersionId(null);
        result.setCalendarDateKind(null);
        result.setCalendarHolidayName(null);
        result.setDateType(null);
        result.setPunchWindowStart(null);
        result.setPunchWindowEnd(null);
        result.setLateMinutes(data.getLateMinutes());
        result.setEarlyMinutes(data.getEarlyMinutes());
        result.setLeaveMinutes(data.getLeaveMinutes());
        result.setOutMinutes(data.getOutMinutes());
        result.setTravelMinutes(data.getTravelMinutes());
        result.setOvertimeMinutes(data.getOvertimeMinutes());
        result.setNodeCount(nodes.size());
        result.setLateCount(count(nodes, HrAttNodeResultEnum.LATE));
        result.setSevereLateCount(count(nodes, HrAttNodeResultEnum.SEVERE_LATE));
        result.setAbsentLateCount(count(nodes, HrAttNodeResultEnum.ABSENT_LATE));
        result.setEarlyLeaveCount(count(nodes, HrAttNodeResultEnum.EARLY));
        result.setMissingCount(count(nodes, HrAttNodeResultEnum.MISSING));
        result.setPunchFlag(nodes.stream().anyMatch(node -> node.getActualTime() != null) ? 1 : 0);
        result.setDayExceptionType(HrAttDaySlotProjector.dayExceptionType(nodes));
        result.setDayStatus(HrAttDaySlotProjector.dayStatus(nodes, zero(data.getLeaveMinutes()),
                zero(data.getOutMinutes()), zero(data.getTravelMinutes())));
        nodes.stream().filter(node -> Integer.valueOf(1).equals(node.getExemptFlag()))
                .map(HrAttDayNode::getExemptType).filter(type -> type != null && type >= 1 && type <= 3).min(Integer::compareTo)
                .ifPresent(result::setDayStatus);
        if (Integer.valueOf(4).equals(result.getDayStatus()) && nodes.stream().anyMatch(HrAttDaySlotProjector::hasPendingResult)) {
            result.setDayStatus(null);
        }
        JSONObject statistics = JSON.parseObject(data.getSourceStatisticsJson());
        if (statistics == null) {
            statistics = new JSONObject();
        }
        JSONObject overtime = statistics.getJSONObject("overtime");
        BigDecimal overtimeValue = overtime == null ? null : overtime.getBigDecimal("value");
        boolean hasOvertime = (data.getOvertimeMinutes() != null && data.getOvertimeMinutes() > 0)
                || (overtimeValue != null && overtimeValue.signum() > 0);
        String shiftText = statistics.getString("shiftText");
        if (nonWorkingShift(shiftText)) {
            // 来源只标明非工作日，法定节假日与休息日按组织节假日库区分，避免节假日加班行被当作工作日。
            HrAttHolidayDate statutory = statutoryHoliday(batch.getOrgId(), row.getBusinessDate());
            result.setDateType(statutory == null ? 2 : 3);
            if (statutory != null) {
                result.setCalendarDateKind(statutory.getDateKind());
                result.setCalendarHolidayName(statutory.getHolidayName());
            }
            if (!hasOvertime && nodes.stream().allMatch(node -> Integer.valueOf(1).equals(node.getExemptFlag()))) {
                result.setDayStatus(6);
            } else if (nodes.isEmpty()) {
                result.setDayStatus(null);
            }
        } else if (nodes.isEmpty()) {
            result.setDayStatus(null);
        } else if (shiftText != null && !shiftText.isBlank()) {
            result.setDateType(1);
        }
        Integer dueFlag = HrAttDayCalculator.dueAttendanceFlag(result.getDateType());
        Integer actualFlag = importedActualAttendanceFlag(nodes, dueFlag, hasOvertime);
        result.setDueAttendanceFlag(dueFlag);
        result.setActualAttendanceFlag(actualFlag);
        // 非工作日复用源报表的加班总时长；工作日缺少计划净工时，保留空值。
        result.setDueMinutes(Integer.valueOf(0).equals(dueFlag) ? zero(data.getOvertimeMinutes()) : null);
        Integer workMinutes = data.getWorkMinutes();
        if (Integer.valueOf(0).equals(dueFlag) && Integer.valueOf(1).equals(actualFlag)
                && (workMinutes == null || workMinutes == 0)
                && zero(data.getOvertimeMinutes()) > 0) {
            workMinutes = data.getOvertimeMinutes();
        }
        result.setAttendanceMinutes(workMinutes);
        // 固定槽展示源基础班次，真实节点应卡时间不能因申请推移信息缺失而被伪造。
        List<HrAttDayNode> fixed = nodes.stream().map(node -> {
            HrAttDayNode copy = BeanUtil.copyProperties(node, HrAttDayNode.class);
            copy.setScheduledTime(node.getShiftScheduledTime());
            return copy;
        }).toList();
        HrAttDaySlotProjector.project(result, fixed);
    }

    /**
     * 判断来源班次是否为非工作日。
     *
     * @param shiftText 来源班次文本
     * @return 休息、节假日或放假为true
     */
    private boolean nonWorkingShift(String shiftText) {
        return shiftText != null && NON_WORKING_SHIFT_PATTERN.matcher(shiftText).find();
    }

    /**
     * 非工作日行才查询一次组织节假日库；仅日期性质为节假日的记录才算法定节假日。
     *
     * @param orgId 组织ID
     * @param date 业务日期
     * @return 命中的法定节假日日期，普通休息日为空
     */
    private HrAttHolidayDate statutoryHoliday(Long orgId, Date date) {
        return holidayDateMapper.selectEffectiveDates(orgId, List.of(HrAttBusinessDate.of(date))).stream()
                .filter(holiday -> Integer.valueOf(1).equals(holiday.getDateKind())).findFirst().orElse(null);
    }

    /**
     * 以外部历史节点判定出勤。
     *
     * @param nodes 已导入的有效日节点
     * @param dueFlag 源班次日期类型对应的应出勤标记
     * @param hasOvertime 源报表是否记录了正数加班时长
     * @return 实际出勤标记，日期类型未知时为空
     */
    private Integer importedActualAttendanceFlag(List<HrAttDayNode> nodes, Integer dueFlag, boolean hasOvertime) {
        if (dueFlag == null) {
            return null;
        }
        if (dueFlag == 0) {
            return HrAttDayCalculator.overtimeAttendanceFlag(nodes, hasOvertime);
        }
        // ponytail: 源报表未区分加班节点，有加班时只采信已关联原班次的节点；明确标记节点类型后可直接按类型过滤。
        return nodes.stream().filter(node -> !hasOvertime || node.getShiftScheduledTime() != null)
                .anyMatch(HrAttDayCalculator::hasAttendancePunch) ? 1 : 0;
    }

    private Long writeApproval(HrAttImportRow row, HrAttImportBatch batch, HrAttEmployeeMatchDto employee,
                               Long operatorId, List<HrAttImportConflictTarget> billOwners) {
        HrAttImportTypeEnum type = HrAttImportTypeEnum.getByCode(batch.getAttendanceType());
        HrAttImportData data = switch (type) {
            case LEAVE -> JSON.parseObject(row.getNormalizedDataJson(), HrAttLeaveImportDataDto.class);
            case OVERTIME -> JSON.parseObject(row.getNormalizedDataJson(), HrAttOvertimeImportDataDto.class);
            case TRAVEL -> JSON.parseObject(row.getNormalizedDataJson(), HrAttTravelImportDataDto.class);
            case OUT -> JSON.parseObject(row.getNormalizedDataJson(), HrAttOutImportDataDto.class);
            default -> throw new IllegalArgumentException("不支持的申请导入类型");
        };
        List<HrAttImportConflictTarget> targets = JSON.parseArray(row.getConflictTargetsJson(), HrAttImportConflictTarget.class);
        List<Long> targetIds = targets.stream().map(HrAttImportConflictTarget::getTargetId).distinct().sorted().toList();
        // 覆盖和取消前先留存旧申请范围，避免改写后无法补登原自然月的确认变化。
        List<HrAttApply> beforeApplies = targetIds.isEmpty() ? List.of() : applyMapper.selectList(
                new LambdaQueryWrapper<HrAttApply>().eq(HrAttApply::getOrgId, batch.getOrgId())
                        .eq(HrAttApply::getSource, 2).in(HrAttApply::getId, targetIds));
        JSONObject source = JSON.parseObject(row.getNormalizedDataJson());
        // 先校验占号，再取消或覆盖旧数据；占号记录不允许扩充业务目标集合。
        if (billOwners.stream().anyMatch(owner -> !targetIds.contains(owner.getTargetId()))) {
            boolean sameBatch = billOwners.stream().anyMatch(owner -> Objects.equals(owner.getSourceBatchId(), batch.getId()));
            throw new ServiceException(sameBatch ? HrErrorCode.HR_ATT_IMPORT_BILL_CODE_DUPLICATED
                    : HrErrorCode.HR_ATT_IMPORT_BILL_CODE_OCCUPIED, source.getString("businessCode"));
        }
        Long reusedId = billOwners.isEmpty() ? targetIds.stream().findFirst().orElse(null) : billOwners.get(0).getTargetId();
        List<Long> cancelledIds = targetIds.stream().filter(id -> !Objects.equals(id, reusedId)).toList();
        if (!cancelledIds.isEmpty()) {
            int changed = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                    .eq(HrAttApply::getOrgId, batch.getOrgId()).eq(HrAttApply::getSource, 2)
                    .eq(HrAttApply::getBusinessStatus, 3)
                    .in(HrAttApply::getId, cancelledIds)
                    .set(HrAttApply::getBusinessStatus, 5).set(HrAttApply::getUpdateBy, operatorId)
                    .set(HrAttApply::getUpdateTime, new Date()));
            if (changed != cancelledIds.size()) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
            }
        }
        row.setTargetId(reusedId);
        HrAttApply saved = applyService.saveImportedApproval(batch, row, employee, data, type, operatorId);
        List<HrAttApply> confirmApplies = new ArrayList<>(beforeApplies.size() + 1);
        confirmApplies.addAll(beforeApplies);
        confirmApplies.add(saved);
        // 新旧范围在同一行事务内按员工自然月去重登记，与申请及来源成功标记共同提交。
        confirmChangeService.recordForApplyRanges(batch.getOrgId(), confirmApplies, 6,
                "系统（考勤导入，批次单号：" + batch.getBatchNo() + "）");
        return saved.getId();
    }

    private void complete(HrAttImportRow row, HrAttImportResultTypeEnum type, String reason, Long operatorId) {
        row.setResultType(type.getCode());
        row.setResultReason(reason);
        row.setRowStatus(6);
        row.setProcessedTime(new Date());
        row.setUpdateBy(operatorId);
        row.setUpdateTime(new Date());
        if (rowMapper.updateById(row) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
    }

    private String nodeKey(HrAttImportNodeData source) {
        return "DING:" + source.getSegmentNo() + ":" + source.getDirection();
    }

    private int count(List<HrAttDayNode> nodes, HrAttNodeResultEnum value) {
        return Math.toIntExact(nodes.stream().filter(node -> value.getCode().equals(node.getNodeResult())).count());
    }

    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
