package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 加班审批标准化数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttOvertimeImportDataDto implements HrAttImportData {
    /**
     * 钉钉审批编号，直接作为申请单号。
     */
    private String businessCode;
    /**
     * 解析后的审批状态；钉钉仅审批通过且已结束时赋1审核通过。
     */
    private Integer flowStatus;
    /**
     * 钉钉加班类型原文，最长128字符，与加班日期类型枚举分开。
     */
    private String overtimeTypeName;
    /**
     * 来源加班补偿名称，可空。
     */
    private String settleTypeName;
    /**
     * 来源申请事由。
     */
    private String reason;
    /**
     * 可换算的来源分钟数，天制或来源缺失时为空。
     */
    private Integer durationMinutes;
    /**
     * 来源时长，保留数量和单位，不以起止时间补造分钟。
     */
    private HrAttImportDuration duration;
    /**
     * 来源开始时间原文，保留纯日期和半日精度。
     */
    private String startTimeText;
    /**
     * 来源结束时间原文。
     */
    private String endTimeText;
}
