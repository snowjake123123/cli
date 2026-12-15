package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.i18n.I18nParam;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 按可见客户及原因所属人员分组的待跟进原因查询结果。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
public class CrmFollowupSummaryRowVo {

    /**
     * 客户 ID。
     */
    private Long customerId;

    /**
     * 分管关系 ID；团队直接查询的日程来源为空。
     */
    private Long chargeUserId;

    /**
     * 强开候选使用的分管代次。
     */
    private Long assignmentVersion;

    /** 强开通知所用的原分管创建人。 */
    private Long createBy;

    /**
     * 原因所属人员 ID；团队日程为实际被指派人。
     */
    private Long userId;

    /**
     * 原因所属人员当前姓名。
     */
    private String userName;

    /**
     * 五类原因编码。
     */
    private Integer reasonType;

    /**
     * 期限规则类型：0 新增客户未跟进、1 未成交未跟进、2 未成交未下单、3 成交未跟进、4 成交未下单。
     */
    private Integer ruleType;

    /**
     * 该期限规则保存的天数快照；非期限原因或历史快照缺失时为空。
     */
    private Integer thresholdDays;

    /**
     * 旧标记已生成的待跟进原因文案。
     */
    private String followedUpReason;

    /**
     * 旧标记的原因国际化参数，沿用原列表转换方式。
     */
    private I18nParam followedUpReasonI18n;

    /**
     * 当前未解除的新来源记录数；旧标记为零。
     */
    private Long recordCount;

    /**
     * true 表示本行仅能由旧原因投影确认。
     */
    private Boolean legacyOnly;

    /**
     * 原因当前最新触发时点。
     */
    private Date latestTriggeredAt;

    /**
     * 当前有效原因事项的截止时点。
     */
    private Date deadlineAt;

    /**
     * 当前有效原因事项的预警开始时点。
     */
    private Date warningAt;
}
