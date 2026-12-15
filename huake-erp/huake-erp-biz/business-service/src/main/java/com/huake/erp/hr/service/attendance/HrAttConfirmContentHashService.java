package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshotDay;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmLeaveFactDto;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/**
 * 考勤确认系统底稿与人工修订共用的展示内容哈希。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
public class HrAttConfirmContentHashService {
    /**
     * 排除主键、发送版本和审计字段，仅以展示内容计算稳定哈希。
     */
    public String hash(HrAttConfirmSnapshot snapshot, List<HrAttConfirmSnapshotDay> days,
                       List<HrAttConfirmLeaveFactDto> leaves) {
        if (snapshot.getHashVersion() == null || snapshot.getHashVersion() == 1) {
            return legacyHash(snapshot, days, leaves);
        }
        if (snapshot.getHashVersion() != 2) {
            throw new IllegalArgumentException("Unsupported attendance content hash version");
        }
        return stableHash(snapshot, days, leaves);
    }

    /**
     * 保留历史字节协议；新增的协议元数据必须清空，避免旧快照因新增实体字段失效。
     */
    private String legacyHash(HrAttConfirmSnapshot snapshot, List<HrAttConfirmSnapshotDay> days,
                              List<HrAttConfirmLeaveFactDto> leaves) {
        HrAttConfirmSnapshot display = new HrAttConfirmSnapshot();
        BeanUtils.copyProperties(snapshot, display);
        display.setId(null);
        display.setConfirmId(null);
        display.setConfirmEmployeeId(null);
        display.setSendTimes(null);
        display.setSnapshotType(null);
        display.setRevisionId(null);
        display.setEvidenceHash(null);
        display.setExportEvidenceVersion(null);
        display.setExportEvidenceHash(null);
        display.setOrgName(null);
        display.setConfirmName(null);
        display.setDataDeadline(null);
        display.setPlanAutoConfirmTime(null);
        display.setContentHash(null);
        display.setHashVersion(null);
        display.setSourceContentHash(null);
        display.setDataTime(null);
        display.setCreateBy(null);
        display.setCreateTime(null);
        display.setUpdateBy(null);
        display.setUpdateTime(null);
        display.setOrgId(null);
        display.setTenantId(null);
        StringBuilder content = new StringBuilder(JSON.toJSONString(display));
        for (HrAttConfirmSnapshotDay day : days) {
            content.append('|').append(day.getBizDate()).append(',').append(day.getDateType())
                    .append(',').append(day.getDayStatus()).append(',').append(day.getDayExceptionType())
                    .append(',').append(day.getNodeCount()).append(',').append(day.getLateCount())
                    .append(',').append(day.getSevereLateCount()).append(',').append(day.getAbsentLateCount())
                    .append(',').append(day.getEarlyLeaveCount()).append(',').append(day.getMissingCount())
                    .append(',').append(day.getAttendanceMinutes()).append(',').append(day.getLateMinutes())
                    .append(',').append(day.getEarlyMinutes()).append(',').append(day.getLeaveMinutes())
                    .append(',').append(day.getOutMinutes()).append(',').append(day.getTravelMinutes())
                    .append(',').append(day.getOvertimeMinutes()).append(',').append(day.getSource());
        }
        content.append('|').append(JSON.toJSONString(leaves));
        return digest(content.toString());
    }

    /**
     * v2仅序列化显式有序的标量数组，日期固定为业务日；实体增加字段不改变历史协议。
     */
    private String stableHash(HrAttConfirmSnapshot snapshot, List<HrAttConfirmSnapshotDay> days,
                              List<HrAttConfirmLeaveFactDto> leaves) {
        List<Object> summary = Arrays.asList(snapshot.getUserId(), snapshot.getEmployeeId(), snapshot.getEmployeeNo(),
                snapshot.getEmployeeName(), snapshot.getDeptId(), snapshot.getDeptName(), snapshot.getStatMonth(),
                snapshot.getNeedAttendDays(), snapshot.getActualAttendDays(), snapshot.getAvgWorkMinutes(),
                snapshot.getAttendMinutes(), snapshot.getRestDays(), snapshot.getPunchDays(), snapshot.getNormalDays(),
                snapshot.getAbnormalDays(), snapshot.getFullLeaveDays(), snapshot.getNoNeedDays(),
                snapshot.getLateCount(), snapshot.getSevereLateCount(), snapshot.getAbsentLateCount(),
                snapshot.getEarlyLeaveCount(), snapshot.getMissingCount(), snapshot.getFieldPunchCount(),
                snapshot.getPatchCount(), snapshot.getOutMinutes(), snapshot.getTravelHalfDays(), snapshot.getOvertimeMinutes(),
                snapshot.getLeaveApplyCount(), snapshot.getOutApplyCount(), snapshot.getTravelApplyCount(),
                snapshot.getOvertimeApplyCount());
        List<List<Object>> dayValues = days.stream()
                .sorted(Comparator.comparing(day -> HrAttBusinessDate.of(day.getBizDate())))
                .map(day -> Arrays.<Object>asList(HrAttBusinessDate.text(HrAttBusinessDate.of(day.getBizDate())),
                        day.getDateType(), day.getDayStatus(), day.getDayExceptionType(), day.getNodeCount(),
                        day.getLateCount(), day.getSevereLateCount(), day.getAbsentLateCount(), day.getEarlyLeaveCount(),
                        day.getMissingCount(), day.getAttendanceMinutes(), day.getLateMinutes(), day.getEarlyMinutes(),
                        day.getLeaveMinutes(), day.getOutMinutes(), day.getTravelMinutes(), day.getOvertimeMinutes(),
                        day.getSource())).toList();
        List<List<Object>> leaveValues = leaves.stream()
                .sorted(Comparator.comparing(HrAttConfirmLeaveFactDto::getLeaveTypeId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(leave -> Arrays.<Object>asList(leave.getLeaveTypeId(), leave.getLeaveTypeName(), leave.getUnitMinutes(),
                        leave.getApplyCount(), leave.getLeaveMinutes())).toList();
        return digest(JSON.toJSONString(Arrays.asList(2, summary, dayValues, leaveValues)));
    }

    /**
     * 班次与实际打卡证据独立摘要，不改变数值底稿哈希的含义。
     */
    public String evidenceHash(List<HrAttConfirmSnapshotDay> days) {
        return digest(JSON.toJSONString(days.stream().map(day -> Arrays.asList(
                day.getBizDate().getTime(), day.getShiftName(),
                day.getOn1ActualTime() == null ? null : day.getOn1ActualTime().getTime(),
                day.getOff1ActualTime() == null ? null : day.getOff1ActualTime().getTime(),
                day.getOn2ActualTime() == null ? null : day.getOn2ActualTime().getTime(),
                day.getOff2ActualTime() == null ? null : day.getOff2ActualTime().getTime(),
                day.getOn3ActualTime() == null ? null : day.getOn3ActualTime().getTime(),
                day.getOff3ActualTime() == null ? null : day.getOff3ActualTime().getTime())).toList()));
    }

    /**
     * 统一使用UTF-8与SHA-256，不依赖容器默认编码。
     */
    private String digest(String content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /**
     * 新协议包含完整节点，不改变旧版数值和三组节点哈希的计算结果。
     */
    public String exportEvidenceHash(List<HrAttConfirmSnapshotDay> days) {
        return digest(JSON.toJSONString(days.stream().map(day -> Arrays.asList(day.getBizDate().getTime(),
                day.getPunchNodesJson(), day.getShiftScheduledText(), day.getHolidayName(), day.getTravelHalfDays())).toList()));
    }
}
