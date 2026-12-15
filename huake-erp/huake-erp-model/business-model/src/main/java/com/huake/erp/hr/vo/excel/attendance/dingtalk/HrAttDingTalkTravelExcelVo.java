package com.huake.erp.hr.vo.excel.attendance.dingtalk;

import com.huake.erp.business.vo.req.RowIndex;
import lombok.Getter;
import lombok.Setter;

/**
 * 钉钉出差审批 Excel 行数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttDingTalkTravelExcelVo extends RowIndex {
    /**
     * 钉钉来源审批编号。
     */
    private String businessCode;

    /**
     * 钉钉来源发起时间。
     */
    private String submittedTimeText;

    /**
     * 钉钉来源完成时间。
     */
    private String completedTimeText;

    /**
     * 钉钉来源审批结果。
     */
    private String approvalResult;

    /**
     * 钉钉来源审批状态。
     */
    private String approvalStatus;

    /**
     * 钉钉来源发起人工号。
     */
    private String jobNumber;

    /**
     * 钉钉来源发起人姓名。
     */
    private String employeeName;

    /**
     * 钉钉来源出差事由。
     */
    private String reason;

    /**
     * 钉钉来源出发城市。
     */
    private String departureCity;

    /**
     * 钉钉来源目的城市。
     */
    private String destinationCity;

    /**
     * 钉钉来源开始时间。
     */
    private String startTimeText;

    /**
     * 钉钉来源结束时间。
     */
    private String endTimeText;

    /**
     * 钉钉来源时长。
     */
    private String durationText;

    /**
     * 钉钉来源出差天数。
     */
    private String totalDaysText;

    /**
     * 钉钉来源交通工具。
     */
    private String transportName;

    /**
     * 钉钉来源单程往返。
     */
    private String tripModeName;
}
