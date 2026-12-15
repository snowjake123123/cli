package com.huake.erp.hr.vo.excel.attendance.template;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.Getter;
import lombok.Setter;

/**
 * 久火模板每日考勤统计 Excel 行数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttTemplateDailyExcelVo extends RowIndex {
    @ExcelProperty(value = "姓名", index = 0)
    private String employeeName;
    @ExcelProperty(value = "工号", index = 1)
    private String jobNumber;
    @ExcelProperty(value = "日期", index = 2)
    private String attendanceDateText;
    @ExcelProperty(value = "班次", index = 3)
    private String shiftText;
    @ExcelProperty(value = "上班时间", index = 4)
    private String actualOnTimeText;
    @ExcelProperty(value = "上班结果", index = 5)
    private String onResultText;
    @ExcelProperty(value = "下班时间", index = 6)
    private String actualOffTimeText;
    @ExcelProperty(value = "下班结果", index = 7)
    private String offResultText;
    @ExcelProperty(value = "出勤时长", index = 8)
    private String attendanceHoursText;
    @ExcelProperty(value = "工作时长", index = 9)
    private String workHoursText;
    @ExcelProperty(value = "迟到时长", index = 10)
    private String lateHoursText;
    @ExcelProperty(value = "早退时长", index = 11)
    private String earlyHoursText;
    @ExcelProperty(value = "请假时长", index = 12)
    private String leaveHoursText;
    @ExcelProperty(value = "外出时长", index = 13)
    private String outHoursText;
    @ExcelProperty(value = "出差时长", index = 14)
    private String travelHoursText;
    @ExcelProperty(value = "加班时长", index = 15)
    private String overtimeHoursText;
}
