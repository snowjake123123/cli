package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 出差审批标准化数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttTravelImportDataDto implements HrAttImportData {
    /**
     * 钉钉审批编号，直接作为申请单号。
     */
    private String businessCode;
    /**
     * 解析后的审批状态；钉钉仅审批通过且已结束时赋1审核通过。
     */
    private Integer flowStatus;
    /**
     * 来源行程出发城市。
     */
    private String departureCity;
    /**
     * 来源行程目的城市。
     */
    private String destinationCity;
    /**
     * 来源交通工具名称。
     */
    private String transportName;
    /**
     * 来源单程或往返名称。
     */
    private String tripModeName;
    /**
     * 本行行程时长；整单出差天数保留在原始来源快照，不用于推算本行时长。
     */
    private HrAttImportDuration segmentDuration;
    /**
     * 来源申请事由。
     */
    private String reason;
    /**
     * 整单出差天数原文，仅用于整单展示，不用于推算单段时长。
     */
    private String totalDaysText;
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
