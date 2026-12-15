package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 请假审批标准化数据。
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@Setter
public final class HrAttLeaveImportDataDto implements HrAttImportData {
    /**
     * 钉钉审批编号，直接作为申请单号。
     */
    private String businessCode;
    /**
     * 解析后的审批状态；钉钉仅审批通过且已结束时赋1审核通过。
     */
    private Integer flowStatus;
    /**
     * 钉钉假期类型原文，最长128字符，不强制匹配系统假期类型。
     */
    private String leaveTypeName;
    /** 同组织同名假期身份，未匹配时为空，仍保留来源名称。 */
    private Long leaveTypeId;
    /** 导入解析时冻结的每日换算分钟，不随后续规则修改变化。 */
    private Integer unitMinutes;
    /** 换算时使用的规则版本号。 */
    private Integer ruleVersionNo;
    /**
     * 来源申请事由。
     */
    private String reason;
    /**
     * 可换算的来源分钟数；天制匹配规则时按冻结的日标准换算。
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
