package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 客户、分管关系及来源事项对应的一条待跟进原因记录。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("crm_followup_item")
@ApiModel(value = "CrmFollowupItem", description = "客户待跟进原因记录")
public class CrmFollowupItem extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 技术主键。
     */
    @ApiModelProperty("技术主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 租户、组织范围内稳定且幂等的业务身份。
     */
    @ApiModelProperty("稳定业务身份")
    private String code;

    /**
     * 客户 ID。
     */
    @ApiModelProperty("客户 ID")
    private Long customerId;

    /**
     * 当前原因所属人员 ID。
     */
    @ApiModelProperty("当前原因所属人员 ID")
    private Long userId;

    /**
     * 当前分管关系 ID。
     */
    @ApiModelProperty("当前分管关系 ID")
    private Long chargeUserId;

    /**
     * 产生此事项时的分管关系代次。
     */
    @ApiModelProperty("分管关系代次")
    private Long assignmentVersion;

    /**
     * 对外五类原因编码，取值 1 至 5。
     */
    @ApiModelProperty("原因类别：1未跟进、2未下单、3来信、4指导建议、5日程")
    private Integer reasonType;

    /**
     * 对应旧待跟进规则编码，取值 0 至 7。
     */
    @ApiModelProperty("旧规则编码")
    private Integer ruleType;

    /**
     * 来源类型：1期限、2邮件、3指导建议、4日程。
     */
    @ApiModelProperty("来源类型：1期限、2邮件、3指导建议、4日程")
    private Integer sourceType;

    /**
     * 来源主键，例如邮件、建议或日程 ID。
     */
    @ApiModelProperty("来源主键")
    private Long sourceId;

    /**
     * 来源子键，例如日程执行 ID。
     */
    @ApiModelProperty("来源子键")
    private Long sourceSubId;

    /**
     * 发生来源事项时的版本，用于忽略过期变更事件。
     */
    @ApiModelProperty("来源版本")
    private Long sourceVersion;

    /**
     * 首次进入本轮提醒的业务时点。
     */
    @ApiModelProperty("首次触发时间")
    private Date triggeredAt;

    /**
     * 轻量记录标题，不保存邮件正文等完整来源内容。
     */
    @ApiModelProperty("来源轻量摘要")
    private String sourceSummary;

    /**
     * 邮件发件人员轻量快照。
     */
    private String sourceFrom;

    /**
     * 邮件收件人员轻量快照。
     */
    private String sourceTo;

    /**
     * 期限或日程的业务截止时点。
     */
    @ApiModelProperty("业务截止时间")
    private Date deadlineAt;

    /**
     * 进入提醒范围的业务时点。
     */
    @ApiModelProperty("提醒开始时间")
    private Date warningAt;

    /**
     * 状态：0计时中、1待跟进、2已处理、3来源失效、4超出日程窗口。
     */
    @ApiModelProperty("事项状态")
    private Integer itemStatus;

    /**
     * 期限事项的周期序号。
     */
    @ApiModelProperty("期限周期序号")
    private Long cycleNo;

    /**
     * 期限事项原始计时起点。
     */
    @ApiModelProperty("周期计时起点")
    private Date cycleStartAt;

    /**
     * 本周期保存的规则期限天数。
     */
    @ApiModelProperty("规则期限天数")
    private Integer thresholdDays;

    /**
     * 本周期保存的提前预警天数。
     */
    @ApiModelProperty("提前预警天数")
    private Integer advanceDays;

    /**
     * 生成期限时使用的系统参数键。
     */
    @ApiModelProperty("期限系统参数键")
    private String paramKey;

    /**
     * 生成事项时的客户成交状态快照。
     */
    @ApiModelProperty("客户成交状态快照")
    private String dealStatusSnapshot;

    /**
     * 状态条件更新版本。
     */
    @ApiModelProperty("状态版本")
    private Long stateVersion;

    /**
     * 所属组织 ID。
     */
    @ApiModelProperty("所属组织 ID")
    private Long orgId;
}
