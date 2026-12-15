package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 每日考勤统计标准化数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttDailyImportDataDto implements HrAttImportData {
    /**
     * 来源全部有效段的上下班点位，最多六处。
     */
    private List<HrAttImportNodeData> nodes;
    /**
     * 外部数量、单位及来源统计原文，避免把未知值当零。
     */
    private String sourceStatisticsJson;
    private Date scheduledOnTime;
    private Date scheduledOffTime;
    private Date actualOnTime;
    private Date actualOffTime;
    private Integer onNodeResult;
    private Integer offNodeResult;
    private Integer attendanceMinutes;
    private Integer workMinutes;
    private Integer lateMinutes;
    private Integer earlyMinutes;
    private Integer leaveMinutes;
    private Integer outMinutes;
    private Integer travelMinutes;
    private Integer overtimeMinutes;
}
