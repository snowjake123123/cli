package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveMapper;
import com.huake.erp.hr.dao.attendance.HrAttOutMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelSegmentMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttOut;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttTravel;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttEmployeeMatchDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportData;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportDuration;
import com.huake.erp.hr.vo.dto.attendance.HrAttTravelImportDataDto;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 钉钉已通过申请只登记历史，不执行审批、额度和节点计算。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Slf4j
@Service
public class HrAttImportedApplyService {
    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttLeaveMapper leaveMapper;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttOutMapper outMapper;
    @Resource
    private HrAttOvertimeMapper overtimeMapper;
    @Resource
    private HrAttTravelMapper travelMapper;
    @Resource
    private HrAttTravelSegmentMapper segmentMapper;
    @Resource
    private HrAttImportParseSupport parseSupport;

    /**
     * 在来源行事务内保存历史申请及本类型副表。
     *
     * @param batch 导入批次
     * @param row 来源行
     * @param employee 已复核的员工
     * @param data 标准化数据
     * @param type 导入类型
     * @param operatorId 操作人ID
     * @return 已保存的历史申请
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public HrAttApply save(HrAttImportBatch batch, HrAttImportRow row, HrAttEmployeeMatchDto employee,
                           HrAttImportData data, HrAttImportTypeEnum type, Long operatorId) {
        log.debug("保存外部历史申请开始，batchId={}，rowId={}，operatorId={}", batch.getId(), row.getId(), operatorId);
        // 1. 保存来源历史主表，不启动流程或资源占用。
        JSONObject source = JSON.parseObject(JSON.toJSONString(data));
        HrAttImportDuration duration = source.getObject("duration", HrAttImportDuration.class);
        // 兼容旧模板仅提供分钟的解析结果，不能在落账时把明确时长再次置空。
        if (duration == null && source.getInteger("durationMinutes") != null) {
            duration = parseSupport.duration(source.getInteger("durationMinutes") + "分钟", 1);
        }
        HrAttApply apply = buildApply(batch, row, employee, data, type, duration);
        saveApplyMaster(apply, type, operatorId);
        // 2. 只使用解析时冻结的来源及换算快照，不在异步落账时重读规则或生成覆盖分钟。
        saveDetail(apply, source, duration, type);
        log.debug("外部申请历史保存完成，batchId={}，rowId={}，applyId={}", batch.getId(), row.getId(), apply.getId());
        return apply;
    }

    /**
     * 保存多程出差历史申请：一条公共申请、一条出差差异和多条按时间排序的行程。
     *
     * @param batch 导入批次
     * @param rows 已按行程时间排序的同组来源行
     * @param employee 已复核员工
     * @param operatorId 操作人ID
     * @return 保存的整单申请
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public HrAttApply saveTravelGroup(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                      HrAttEmployeeMatchDto employee, Long operatorId) {
        HrAttImportRow first = rows.get(0);
        HrAttTravelImportDataDto firstData = JSON.parseObject(first.getNormalizedDataJson(), HrAttTravelImportDataDto.class);
        HrAttImportDuration duration = firstData.getDuration();
        HrAttApply apply = buildApply(batch, first, employee, firstData, HrAttImportTypeEnum.TRAVEL, duration);
        apply.setStartTime(rows.stream().map(HrAttImportRow::getStartTime).min(Date::compareTo).orElseThrow());
        apply.setEndTime(rows.stream().map(HrAttImportRow::getEndTime).max(Date::compareTo).orElseThrow());
        apply.setDurationMinutes(totalTravelMinutes(rows));
        saveApplyMaster(apply, HrAttImportTypeEnum.TRAVEL, operatorId);
        saveTravelGroupDetails(apply, rows, firstData);
        log.debug("多程出差历史保存完成，batchId={}，applyId={}，segments={}", batch.getId(), apply.getId(), rows.size());
        return apply;
    }

    /**
     * 构建外部历史申请公共头，单行程与多程行程组共用。
     */
    private HrAttApply buildApply(HrAttImportBatch batch, HrAttImportRow row, HrAttEmployeeMatchDto employee,
                                  HrAttImportData data, HrAttImportTypeEnum type, HrAttImportDuration duration) {
        JSONObject source = JSON.parseObject(JSON.toJSONString(data));
        HrAttApply apply = new HrAttApply();
        // 覆盖时复用原申请ID，新增由MyBatis-Plus生成；不通过审批编号寻找业务目标。
        apply.setId(row.getTargetId());
        int applyType = switch (type) {
            case LEAVE -> 1;
            case OUT -> 2;
            case TRAVEL -> 3;
            case OVERTIME -> 4;
            default -> throw new IllegalArgumentException("不支持的历史申请类型");
        };
        apply.setApplyType(applyType);
        apply.setBillCode(parseSupport.businessCode(source.getString("businessCode")));
        apply.setClientRequestNo("IMPORT:" + batch.getId() + ":" + row.getId());
        apply.setUserId(employee.getUserId());
        apply.setEmployeeId(employee.getEmployeeId());
        apply.setEmployeeNo(employee.getEmployeeNo());
        apply.setEmployeeName(employee.getEmployeeName());
        apply.setDeptId(employee.getDeptId());
        apply.setDeptName(employee.getDeptName());
        apply.setStartTime(row.getStartTime());
        apply.setEndTime(row.getEndTime());
        apply.setDurationMinutes(duration == null ? null : duration.getMinutes());
        apply.setReason(source.getString("reason"));
        String name = source.getString(type == HrAttImportTypeEnum.LEAVE ? "leaveTypeName"
                : type == HrAttImportTypeEnum.OUT ? "outTypeName" : "overtimeTypeName");
        apply.setSummary(name == null || name.isBlank() ? type.getName() : name);
        apply.setBusinessStatus(3);
        JSONObject original = JSON.parseObject(row.getOriginalDataJson());
        Integer flowStatus = source.getInteger("flowStatus");
        // 钉钉主表状态始终由原始审批结果和流程状态共同确认，不能仅信任旧标准化状态。
        if (Integer.valueOf(1).equals(batch.getSourceType())) {
            flowStatus = parseSupport.isApproved(original.getString("approvalResult"), original.getString("approvalStatus"))
                    ? PcsFlowStateEnum.AGREED.getCode() : null;
        } else if (flowStatus == null && parseSupport.isApproved(original.getString("approvalResult"))) {
            flowStatus = original.containsKey("approvalStatus") ? parseSupport.approvalStatus(original.getString("approvalStatus"))
                    : PcsFlowStateEnum.AGREED.getCode();
        }
        if (!Integer.valueOf(PcsFlowStateEnum.AGREED.getCode()).equals(flowStatus)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_FLOW_STATUS_INVALID);
        }
        apply.setFlowStatus(flowStatus);
        apply.setSource(2);
        apply.setSourceBatchId(batch.getId());
        apply.setSubmitTime(parseSupport.parseDateTime(original.getString("submittedTimeText"), true));
        apply.setApprovedTime(parseSupport.parseDateTime(original.getString("completedTimeText"), true));
        apply.setOrgId(batch.getOrgId());
        return apply;
    }

    /**
     * 新增或覆盖公共申请，覆盖时同步清理旧副表。
     */
    private void saveApplyMaster(HrAttApply apply, HrAttImportTypeEnum type, Long operatorId) {
        if (apply.getId() == null) {
            applyMapper.insert(apply);
            return;
        }
        apply.setUpdateBy(operatorId);
        if (applyMapper.overwriteImported(apply) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        deleteDetail(apply, type);
    }

    /**
     * 只有全部行程均有明确分钟数时才汇总整单分钟，避免用部分行程冒充总时长。
     */
    private Integer totalTravelMinutes(List<HrAttImportRow> rows) {
        long total = 0;
        for (HrAttImportRow row : rows) {
            HrAttTravelImportDataDto data = JSON.parseObject(row.getNormalizedDataJson(), HrAttTravelImportDataDto.class);
            if (data.getDurationMinutes() == null) {
                return null;
            }
            total += data.getDurationMinutes();
        }
        return Math.toIntExact(total);
    }

    private void saveDetail(HrAttApply apply, JSONObject source, HrAttImportDuration duration, HrAttImportTypeEnum type) {
        if (type == HrAttImportTypeEnum.LEAVE) {
            HrAttLeave leave = new HrAttLeave();
            leave.setApplyId(apply.getId());
            leave.setOrgId(apply.getOrgId());
            leave.setLeaveTypeName(source.getString("leaveTypeName"));
            leave.setLeaveTypeId(source.getLong("leaveTypeId"));
            leaveTypeService.requireReferenceTypes(apply.getTenantId(), apply.getOrgId(),
                    Collections.singletonList(leave.getLeaveTypeId()));
            leave.setRuleVersionNo(source.getInteger("ruleVersionNo"));
            leave.setLimitedFlag(0);
            if (duration != null && duration.getUnit() != null) {
                if (Integer.valueOf(3).equals(duration.getUnit())) {
                    String start = source.getString("startTimeText");
                    String end = source.getString("endTimeText");
                    boolean halfDay = start != null && (start.contains("上午") || start.contains("下午"));
                    leave.setDurationUnit(halfDay ? 2 : 1);
                    if (halfDay) {
                        leave.setStartTimeType(start.contains("下午") ? 2 : 1);
                        leave.setEndTimeType(end != null && end.contains("下午") ? 2 : 1);
                    }
                } else {
                    leave.setDurationUnit(3);
                }
            }
            leave.setUnitMinutes(source.getInteger("unitMinutes") != null ? source.getInteger("unitMinutes")
                    : duration != null && duration.getMinutes() != null ? 60 : null);
            leave.setDurationText(duration == null ? null : duration.getText());
            leaveMapper.insert(leave);
        } else if (type == HrAttImportTypeEnum.OUT) {
            HrAttOut out = new HrAttOut();
            out.setApplyId(apply.getId());
            out.setOrgId(apply.getOrgId());
            out.setOutTypeName(source.getString("outTypeName"));
            out.setUnitMinutes(duration != null && duration.getMinutes() != null ? 60 : null);
            out.setDurationText(duration == null ? null : duration.getText());
            outMapper.insert(out);
        } else if (type == HrAttImportTypeEnum.TRAVEL) {
            saveTravel(apply, source, duration);
        } else {
            HrAttOvertime overtime = new HrAttOvertime();
            overtime.setApplyId(apply.getId());
            overtime.setOrgId(apply.getOrgId());
            overtime.setDurationText(duration == null ? null : duration.getText());
            String dateType = source.getString("overtimeTypeName");
            overtime.setOvertimeTypeName(dateType);
            // 未知来源类型允许为空；不能用数字与null嵌套三元表达式触发自动拆箱。
            overtime.setOvertimeDateType(dateType == null ? null : Map.of("工作日", 1, "休息日", 2, "节假日", 3).get(dateType));
            String settle = source.getString("settleTypeName");
            overtime.setSettleType(settle == null ? null : Map.of("加班费", 1, "调休", 2).get(settle));
            overtimeMapper.insert(overtime);
        }
    }

    /**
     * 副表按同一申请完整重建，避免空字段及旧行程残留；失败由外层行事务回滚。
     */
    private void deleteDetail(HrAttApply apply, HrAttImportTypeEnum type) {
        switch (type) {
            case LEAVE -> leaveMapper.delete(new LambdaQueryWrapper<HrAttLeave>()
                    .eq(HrAttLeave::getOrgId, apply.getOrgId()).eq(HrAttLeave::getApplyId, apply.getId()));
            case OUT -> outMapper.delete(new LambdaQueryWrapper<HrAttOut>()
                    .eq(HrAttOut::getOrgId, apply.getOrgId()).eq(HrAttOut::getApplyId, apply.getId()));
            case OVERTIME -> overtimeMapper.delete(new LambdaQueryWrapper<HrAttOvertime>()
                    .eq(HrAttOvertime::getOrgId, apply.getOrgId()).eq(HrAttOvertime::getApplyId, apply.getId()));
            case TRAVEL -> {
                segmentMapper.delete(new LambdaQueryWrapper<HrAttTravelSegment>()
                        .eq(HrAttTravelSegment::getOrgId, apply.getOrgId()).eq(HrAttTravelSegment::getApplyId, apply.getId()));
                travelMapper.delete(new LambdaQueryWrapper<HrAttTravel>()
                        .eq(HrAttTravel::getOrgId, apply.getOrgId()).eq(HrAttTravel::getApplyId, apply.getId()));
            }
            default -> throw new IllegalArgumentException("不支持的历史申请类型");
        }
    }

    private void saveTravel(HrAttApply apply, JSONObject source, HrAttImportDuration duration) {
        Integer halfDays = travelHalfDays(duration);
        HrAttTravel travel = new HrAttTravel();
        travel.setApplyId(apply.getId());
        travel.setOrgId(apply.getOrgId());
        travel.setDurationText(duration == null ? null : duration.getText());
        travel.setDurationHalfDays(halfDays);
        travelMapper.insert(travel);
        HrAttTravelSegment segment = buildTravelSegment(apply, apply.getStartTime(), apply.getEndTime(),
                source, 1, null, duration);
        segmentMapper.insert(segment);
    }

    /**
     * 保存整单出差差异和全部行程，每段绑定自己的来源行，批量写入前显式补齐审计字段。
     */
    private void saveTravelGroupDetails(HrAttApply apply, List<HrAttImportRow> rows,
                                        HrAttTravelImportDataDto firstData) {
        HrAttTravel travel = new HrAttTravel();
        travel.setApplyId(apply.getId());
        travel.setOrgId(apply.getOrgId());
        String totalDays = firstData.getTotalDaysText();
        if (totalDays == null || totalDays.isBlank()) {
            // 兼容字段补齐前已暂存的批次，从原始来源快照读取整单天数。
            totalDays = JSON.parseObject(rows.get(0).getOriginalDataJson()).getString("totalDaysText");
        }
        travel.setDurationText(totalDays == null || totalDays.isBlank()
                ? firstData.getDuration() == null ? null : firstData.getDuration().getText() : totalDays);

        List<HrAttTravelSegment> segments = new ArrayList<>(rows.size());
        Set<String> halfDays = new HashSet<>();
        int seqNo = 1;
        for (HrAttImportRow row : rows) {
            JSONObject source = JSON.parseObject(row.getNormalizedDataJson());
            HrAttImportDuration rowDuration = source.getObject("duration", HrAttImportDuration.class);
            HrAttTravelSegment segment = buildTravelSegment(apply, row.getStartTime(), row.getEndTime(),
                    source, seqNo++, row.getId(), rowDuration);
            collectHalfDays(segment, halfDays);
            segments.add(segment);
        }
        travel.setDurationHalfDays(halfDays.size());
        travelMapper.insert(travel);

        Date now = new Date();
        for (HrAttTravelSegment segment : segments) {
            segment.setId(IdWorker.getId());
            segment.setCreateTime(now);
            segment.setTenantId(apply.getTenantId());
        }
        segmentMapper.insertBatch(segments);
    }

    /**
     * 按单个来源行构建行程，不能复用整组申请时间覆盖本段起止。
     */
    private HrAttTravelSegment buildTravelSegment(HrAttApply apply, Date startTime, Date endTime, JSONObject source,
                                                  Integer seqNo, Long sourceRowId, HrAttImportDuration duration) {
        HrAttTravelSegment segment = new HrAttTravelSegment();
        segment.setApplyId(apply.getId());
        segment.setOrgId(apply.getOrgId());
        segment.setSeqNo(seqNo);
        segment.setSourceRowId(sourceRowId);
        segment.setStartDate(HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(startTime)));
        Date lastInstant = new Date(endTime.getTime() - 1);
        segment.setEndDate(HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(lastInstant)));
        // 副表仅存日期和半日范围，精确时分秒以申请主表及来源快照为准。
        segment.setStartHalf(startTime.toInstant().atZone(HrAttBusinessDate.ZONE).getHour() < 12 ? 1 : 2);
        segment.setEndHalf(lastInstant.toInstant().atZone(HrAttBusinessDate.ZONE).getHour() < 12 ? 1 : 2);
        segment.setDeparture(source.getString("departureCity"));
        segment.setDestination(source.getString("destinationCity"));
        segment.setDurationHalfDays(travelHalfDays(duration));
        HrAttImportDuration segmentDuration = source.getObject("segmentDuration", HrAttImportDuration.class);
        if (segmentDuration != null && segmentDuration.getValue() != null) {
            segment.setDurationHalfDays(travelHalfDays(segmentDuration));
        }
        String transport = source.getString("transportName");
        segment.setTransport(transport == null ? null
                : Map.of("飞机", 1, "火车", 2, "汽车", 3, "轮船", 4, "自驾", 5, "其他", 6).get(transport));
        String tripMode = source.getString("tripModeName");
        segment.setTripMode(tripMode == null ? null : Map.of("单程", 1, "往返", 2).get(tripMode));
        return segment;
    }

    /**
     * 按原生出差口径对全部行程的半日区间去重，避免重复或重叠段重复累计。
     */
    private void collectHalfDays(HrAttTravelSegment segment, Set<String> halfDays) {
        LocalDate start = HrAttBusinessDate.of(segment.getStartDate());
        LocalDate end = HrAttBusinessDate.of(segment.getEndDate());
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            int firstHalf = day.equals(start) ? segment.getStartHalf() : 1;
            int lastHalf = day.equals(end) ? segment.getEndHalf() : 2;
            for (int half = firstHalf; half <= lastHalf; half++) {
                halfDays.add(day + ":" + half);
            }
        }
    }

    /**
     * 仅为可精确表达的天数填写半日数，小时、分钟或非半天倍数保留原始文本。
     *
     * @param duration 来源时长
     * @return 半日数，不适用或超出字段范围时为空
     */
    private Integer travelHalfDays(HrAttImportDuration duration) {
        if (duration == null || !Integer.valueOf(3).equals(duration.getUnit()) || duration.getValue() == null) {
            return null;
        }
        BigDecimal halfDays = duration.getValue().multiply(BigDecimal.valueOf(2));
        if (halfDays.stripTrailingZeros().scale() > 0 || halfDays.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {
            return null;
        }
        return halfDays.intValueExact();
    }
}
