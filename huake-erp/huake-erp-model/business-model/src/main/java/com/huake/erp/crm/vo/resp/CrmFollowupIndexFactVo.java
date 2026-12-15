package com.huake.erp.crm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 历史回填和业务变更共享的客户待跟进索引事实。
 *
 * @author 杨海生
 * @since 2026-11-25
 */
@Getter
@Setter
public class CrmFollowupIndexFactVo {
    /**
     * 客户 ID。
     */
    private Long customerId;
    /**
     * 分管关系 ID，日程事实不使用该字段。
     */
    private Long chargeUserId;
    /**
     * 当前分管代次。
     */
    private Long assignmentVersion;
    /**
     * 分管人或日程执行人 ID。
     */
    private Long userId;
    /**
     * 用来匹配组织参数的期限规则类型。
     */
    private Integer ruleType;
    /**
     * 待跟进类别。
     */
    private Integer reasonType;
    /**
     * 普通期限的原计时起点所在自然日。
     */
    private Date startAt;
    /**
     * 冻结期限的原截止或日程执行时间。
     */
    private Date deadlineAt;
    /**
     * 冻结期限的原预警时间。
     */
    private Date warningAt;
    /**
     * 来信或建议最新进入待跟进的时间。
     */
    private Date latestTriggeredAt;
    /**
     * 冻结期限使用的原阈值。
     */
    private Integer thresholdDays;
    /**
     * 存在冻结期限快照。缺少快照截止或预警时间时仍按冻结规则判断。
     */
    private boolean frozenPeriod;
    /**
     * 是否来自成交状态切换前保留的期限周期。
     */
    private boolean retainedPeriod;
    /**
     * 保留周期开始覆盖当前规则的时间。归档周期满足恢复条件时直接生效。
     */
    private Date retainedActiveAt;
    /**
     * 待处理来源数量，零表示仅保留历史标记。
     */
    private Long recordCount;
    /**
     * 日程来源 ID。
     */
    private Long scheduleId;
    /**
     * 日程执行实例 ID。
     */
    private Long executeId;
}
