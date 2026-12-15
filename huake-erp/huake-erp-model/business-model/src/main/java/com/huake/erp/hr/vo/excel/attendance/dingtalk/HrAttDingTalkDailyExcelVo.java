package com.huake.erp.hr.vo.excel.attendance.dingtalk;

import com.huake.erp.business.vo.req.RowIndex;
import lombok.Getter;
import lombok.Setter;

/**
 * 钉钉每日考勤统计 Excel 行数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttDingTalkDailyExcelVo extends RowIndex {
    /**
     * 钉钉来源姓名。
     */
    private String employeeName;

    /**
     * 钉钉来源工号。
     */
    private String jobNumber;

    /**
     * 钉钉来源日期。
     */
    private String attendanceDateText;

    /**
     * 钉钉来源班次。
     */
    private String shiftText;

    /**
     * 钉钉来源上班1打卡时间。
     */
    private String actualOnTimeText;

    /**
     * 钉钉来源上班1打卡结果。
     */
    private String onResultText;

    /**
     * 钉钉来源下班1打卡时间。
     */
    private String actualOffTimeText;

    /**
     * 钉钉来源下班1打卡结果。
     */
    private String offResultText;

    /**
     * 钉钉来源上班2打卡时间。
     */
    private String actualOn2TimeText;

    /**
     * 钉钉来源上班2打卡结果。
     */
    private String on2ResultText;

    /**
     * 钉钉来源下班2打卡时间。
     */
    private String actualOff2TimeText;

    /**
     * 钉钉来源下班2打卡结果。
     */
    private String off2ResultText;

    /**
     * 钉钉来源上班3打卡时间。
     */
    private String actualOn3TimeText;

    /**
     * 钉钉来源上班3打卡结果。
     */
    private String on3ResultText;

    /**
     * 钉钉来源下班3打卡时间。
     */
    private String actualOff3TimeText;

    /**
     * 钉钉来源下班3打卡结果。
     */
    private String off3ResultText;

    /**
     * 钉钉来源关联的审批单。
     */
    private String applicationText;

    /**
     * 钉钉来源休息天数。
     */
    private String restDaysText;

    /**
     * 钉钉来源出勤天数。
     */
    private String attendanceDaysText;

    /**
     * 钉钉来源工作时长。
     */
    private String workDurationText;

    /**
     * 钉钉来源迟到时长。
     */
    private String lateDurationText;

    /**
     * 钉钉来源早退时长。
     */
    private String earlyDurationText;

    /**
     * 钉钉来源出差时长。
     */
    private String travelDurationText;

    /**
     * 钉钉来源外出时长。
     */
    private String outDurationText;

    /**
     * 钉钉来源加班总时长。
     */
    private String overtimeDurationText;
}
