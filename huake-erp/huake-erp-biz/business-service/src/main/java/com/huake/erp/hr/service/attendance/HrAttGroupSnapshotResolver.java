package com.huake.erp.hr.service.attendance;

import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupSpecialDate;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.enums.attendance.HrAttHolidayDateKindEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 从不可变运行快照纯内存解析某业务日的日期规则与班次。
 *
 * <p>特殊日期优先于公共日历，公共日历优先于工作周。组与班次来自明确版本，
 * 公共日历仅由调用方装配本次目标日期；历史人员日的冻结依据由配置装载入口提供。</p>
 *
 * <p>本类不访问数据库、不写缓存。</p>
 *
 * @author lwk
 * @since 2026-10-14
 */
public final class HrAttGroupSnapshotResolver {

    private HrAttGroupSnapshotResolver() {
    }

    /**
     * 解析指定业务日的日期规则。
     *
     * @param snapshot     已校验的运行快照
     * @param businessDate 业务日期
     * @return 日期规则；快照为空时返回 {@code null}
     */
    public static HrAttDayRuleVo resolve(HrAttGroupSnapshot snapshot, Date businessDate) {
        if (snapshot == null || snapshot.getGroup() == null || businessDate == null) {
            return null;
        }
        LocalDate day = toLocalDate(businessDate);
        HrAttGroup group = snapshot.getGroup();

        // 第一优先级：组特殊日期覆盖工作周与节假日
        HrAttGroupSpecialDate specialDate = findSpecialDate(snapshot, day);
        if (specialDate != null) {
            boolean workday = Integer.valueOf(1).equals(specialDate.getDateType());
            HrAttDayRuleVo rule = new HrAttDayRuleVo();
            rule.setDateType(workday ? 1 : 2);
            rule.setShift(workday ? shiftOf(snapshot, specialDate.getShiftVersionId()) : null);
            return rule;
        }

        // 第二优先级：开启自动节假日休时，命中法定节假日日历
        HrAttHolidayDate holidayDate = findHolidayDate(snapshot, day);
        if (holidayDate != null && Integer.valueOf(1).equals(group.getAutoHolidayRestFlag())) {
            HrAttDayRuleVo rule = new HrAttDayRuleVo();
            HrAttHolidayDateKindEnum kind = HrAttHolidayDateKindEnum.fromValue(holidayDate.getDateKind());
            if (kind == HrAttHolidayDateKindEnum.FESTIVAL || kind == HrAttHolidayDateKindEnum.REST) {
                // 节假日、连休休息日均自动排休，但分别保留对应日期类型。
                rule.setDateType(kind.toDateType());
                return rule;
            }
            // 调休上班日走工作周班次，工作周未配班次时兜底快捷班次
            rule.setDateType(1);
            HrAttGroupWorkday workday = findWorkday(snapshot, day);
            Long shiftVersionId = workday == null || workday.getShiftVersionId() == null
                    ? group.getQuickShiftVersionId() : workday.getShiftVersionId();
            rule.setShift(shiftOf(snapshot, shiftVersionId));
            return rule;
        }

        // 第三优先级：回落组工作周
        HrAttGroupWorkday workday = findWorkday(snapshot, day);
        boolean working = workday != null && Integer.valueOf(1).equals(workday.getDateType());
        HrAttDayRuleVo rule = new HrAttDayRuleVo();
        rule.setDateType(working ? 1 : 2);
        rule.setShift(working ? shiftOf(snapshot, workday.getShiftVersionId()) : null);
        return rule;
    }

    /**
     * 查询快照内指定日期的特殊日期声明。
     */
    private static HrAttGroupSpecialDate findSpecialDate(HrAttGroupSnapshot snapshot, LocalDate day) {
        List<HrAttGroupSpecialDate> rows = snapshot.getSpecialDates() == null
                ? List.of() : snapshot.getSpecialDates();
        for (HrAttGroupSpecialDate row : rows) {
            if (row == null || row.getSpecialDate() == null) {
                continue;
            }
            if (day.equals(toLocalDate(row.getSpecialDate()))) {
                return row;
            }
        }
        return null;
    }

    /**
     * 查询快照内该业务日周几对应的工作周声明。
     */
    private static HrAttGroupWorkday findWorkday(HrAttGroupSnapshot snapshot, LocalDate day) {
        int weekDay = businessWeekDay(day);
        List<HrAttGroupWorkday> rows = snapshot.getWorkdays() == null ? List.of() : snapshot.getWorkdays();
        for (HrAttGroupWorkday row : rows) {
            if (row != null && Objects.equals(row.getWeekDay(), weekDay)) {
                return row;
            }
        }
        return null;
    }

    /**
     * 查询快照内指定日期的法定节假日明细。
     *
     * <p>同一日期命中多条时沿用批量口径：按 holiday_date、id 升序取后者覆盖。</p>
     */
    private static HrAttHolidayDate findHolidayDate(HrAttGroupSnapshot snapshot, LocalDate day) {
        List<HrAttHolidayDate> candidates = new ArrayList<>();
        for (HrAttHolidayDate date : snapshot.getHolidays() == null
                ? List.<HrAttHolidayDate>of() : snapshot.getHolidays()) {
            if (date != null && date.getHolidayDate() != null
                    && day.equals(toLocalDate(date.getHolidayDate()))) {
                candidates.add(date);
            }
        }
        candidates.sort(Comparator.comparing(HrAttHolidayDate::getHolidayDate)
                .thenComparing(item -> item.getId() == null ? 0L : item.getId()));
        return candidates.isEmpty() ? null : candidates.get(candidates.size() - 1);
    }

    /**
     * 查询快照内指定班次的冻结内容。
     *
     * @param snapshot 运行快照
     * @param shiftVersionId 班次版本ID，可为空
     * @return 班次冻结内容；未收录时返回 {@code null}
     */
    public static HrAttShiftRuleSnapshot shiftSnapshotOf(HrAttGroupSnapshot snapshot, Long shiftVersionId) {
        if (shiftVersionId == null || snapshot.getShifts() == null) {
            return null;
        }
        for (HrAttShiftRuleSnapshot shift : snapshot.getShifts()) {
            if (shift != null && shift.getShift() != null
                    && Objects.equals(shift.getShift().getShiftVersionId(), shiftVersionId)) {
                return shift;
            }
        }
        return null;
    }

    /**
     * 从快照内取班次。
     *
     * @param snapshot 运行快照
     * @param shiftVersionId 班次版本ID，可为空
     * @return 班次；未收录时返回 {@code null}
     */
    private static HrAttShift shiftOf(HrAttGroupSnapshot snapshot, Long shiftVersionId) {
        HrAttShiftRuleSnapshot shift = shiftSnapshotOf(snapshot, shiftVersionId);
        return shift == null ? null : shift.getShift();
    }

    /**
     * 业务周几：1周一至7周日。
     *
     * @param day 日期
     * @return 业务周几
     */
    public static int businessWeekDay(LocalDate day) {
        DayOfWeek weekDay = day.getDayOfWeek();
        return weekDay == DayOfWeek.SUNDAY ? 7 : weekDay.getValue();
    }

    private static LocalDate toLocalDate(Date date) {
        return HrAttBusinessDate.of(date);
    }
}
