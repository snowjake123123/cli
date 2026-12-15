package com.huake.erp.hr.vo.excel.attendance.dingtalk;

import com.huake.erp.business.vo.req.RowIndex;
import lombok.Getter;
import lombok.Setter;

/**
 * 钉钉加班审批 Excel 行数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttDingTalkOvertimeExcelVo extends RowIndex {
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
     * 钉钉来源加班类型。
     */
    private String overtimeTypeName;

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
     * 钉钉来源加班补偿。
     */
    private String settleTypeName;

    /**
     * 钉钉来源加班原因。
     */
    private String reason;
}
