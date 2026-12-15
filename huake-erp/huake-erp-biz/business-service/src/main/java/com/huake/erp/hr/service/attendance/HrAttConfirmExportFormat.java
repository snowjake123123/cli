package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmLeaveFactDto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.TimeZone;

/**
 * 确认结果、凭证清单和PDF共用的冻结数据展示口径。
 *
 * @author sunxk
 * @since 2026-10-18
 */
public final class HrAttConfirmExportFormat {
    public static final String MISSING = "历史未留存";
    public static final List<String> METRIC_HEAD = List.of("应出勤天数", "实际出勤天数", "平均工时", "迟到次数",
            "严重迟到次数", "旷工迟到次数", "早退次数", "缺卡次数");
    public static final List<String> METRIC_TAIL = List.of("加班时长", "补卡次数", "外出次数", "外出时长", "出差次数", "出差时长");

    private HrAttConfirmExportFormat() {
    }

    /**
     * 北京时间统一精确到秒，禁止使用服务器默认时区。
     */
    public static String time(Date date) {
        return format(date, "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 文件时间和业务日期均采用北京时间。
     */
    public static String format(Date date, String pattern) {
        if (date == null) {
            return "";
        }
        SimpleDateFormat formatter = new SimpleDateFormat(pattern);
        formatter.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        return formatter.format(date);
    }

    /**
     * 非业务文本允许为空；历史业务字段缺失需使用fact。
     */
    public static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    /**
     * 缺失不伪造为零。
     */
    public static Object fact(Object value) {
        return value == null ? MISSING : value;
    }

    /**
     * 工时使用冻结的整数分钟，不重新计算平均值。
     */
    public static String work(Integer minutes) {
        return minutes == null ? MISSING : minutes / 60 + "小时" + minutes % 60 + "分钟";
    }

    /**
     * 小时值只做单位换算，保留快照已有的业务精度，不重新取整。
     */
    public static Object hours(Integer minutes) {
        return minutes == null ? MISSING : BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    /**
     * 出差半日数转天数。
     */
    public static Object travel(Integer halves) {
        return halves == null ? MISSING : BigDecimal.valueOf(halves).divide(BigDecimal.valueOf(2)).stripTrailingZeros();
    }

    /**
     * 请假日换算只采用该快照保存的日标准。
     */
    public static String leave(HrAttConfirmLeaveFactDto leave, boolean pdf) {
        Integer minutes = leave.getLeaveMinutes();
        if (minutes == null) {
            return MISSING;
        }
        if (minutes == 0) {
            return pdf ? "—" : "0";
        }
        Integer unit = leave.getUnitMinutes();
        if (unit == null || unit <= 0) {
            return MISSING;
        }
        return minutes / unit + "天" + hours(minutes % unit) + "小时";
    }

    /**
     * 统一确认方式中文。
     */
    public static String confirmType(Integer type) {
        return Objects.equals(type, 2) ? "系统自动确认" : Objects.equals(type, 1) ? "员工点击确认" : "";
    }

    /**
     * 清单签名三态。
     */
    public static String signature(Integer type, Integer flag) {
        return Objects.equals(type, 2) ? "系统自动确认" : Objects.equals(flag, 1) ? "已调取" : "未调取";
    }

    /**
     * 结果业务指标按模板顺序，未发送保持空白，旧缺失字段显示历史未留存。
     */
    public static List<Object> metrics(HrAttConfirmSnapshot snapshot, List<HrAttConfirmLeaveFactDto> types,
                                       List<HrAttConfirmLeaveFactDto> leaves) {
        if (snapshot == null) {
            return new ArrayList<>(Collections.nCopies(METRIC_HEAD.size() + types.size() * 2 + METRIC_TAIL.size(), ""));
        }
        List<Object> result = new ArrayList<>(Arrays.asList(fact(snapshot.getNeedAttendDays()), fact(snapshot.getActualAttendDays()),
                work(snapshot.getAvgWorkMinutes()), fact(snapshot.getLateCount()), fact(snapshot.getSevereLateCount()),
                fact(snapshot.getAbsentLateCount()), fact(snapshot.getEarlyLeaveCount()), fact(snapshot.getMissingCount())));
        for (HrAttConfirmLeaveFactDto type : types) {
            HrAttConfirmLeaveFactDto value = leaves.stream().filter(item -> Objects.equals(item.getLeaveTypeId(), type.getLeaveTypeId()))
                    .findFirst().orElse(null);
            if (value == null) {
                Object empty = snapshot.getExportEvidenceVersion() == null ? MISSING : 0;
                result.add(empty);
                result.add(empty);
            } else {
                result.add(fact(value.getApplyCount()));
                result.add(Objects.equals(value.getLeaveMinutes(), 0) ? 0 : leave(value, false));
            }
        }
        result.addAll(Arrays.asList(hours(snapshot.getOvertimeMinutes()), fact(snapshot.getPatchCount()),
                fact(snapshot.getOutApplyCount()), hours(snapshot.getOutMinutes()), fact(snapshot.getTravelApplyCount()), travel(snapshot.getTravelHalfDays())));
        return result;
    }
}
