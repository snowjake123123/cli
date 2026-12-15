package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.typehandler.HrAttLocalDateTimeTypeHandler;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 行政考勤申请公共主表。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_apply", excludeProperty = "deleteFlag", autoResultMap = true)
@ApiModel("行政考勤申请")
@EqualsAndHashCode(callSuper = true)
public class HrAttApply extends HrAttApplyBaseModel {

    @Serial
    private static final long serialVersionUID = 4057007357958704639L;

    @ApiModelProperty("申请类型：1请假 2外出 3出差 4加班 5补卡")
    private Integer applyType;

    @ApiModelProperty("流程路由使用的假期类型名称，发起流程时从请假快照赋值，不落库")
    @TableField(exist = false)
    private String leaveTypeName;

    @ApiModelProperty("排他网关自然日天数，开始日期至结束日期首尾均计入，不落库")
    @TableField(exist = false)
    private BigDecimal durationDays;

    /**
     * 原生申请使用系统编号规则，钉钉历史直接保存来源审批编号；组织内唯一。
     */
    @ApiModelProperty("申请单号；原生系统生成，钉钉保存来源审批编号")
    private String billCode;

    @ApiModelProperty("调用方幂等请求号")
    private String clientRequestNo;

    @ApiModelProperty("申请请求内容指纹")
    private String requestFingerprint;

    @ApiModelProperty("组织用户ID（业务主体）")
    private Long userId;

    @ApiModelProperty("员工档案ID快照")
    private Long employeeId;

    @ApiModelProperty("工号快照")
    private String employeeNo;

    @ApiModelProperty("申请人姓名快照")
    private String employeeName;

    @ApiModelProperty("部门ID快照")
    private Long deptId;

    @ApiModelProperty("部门名称快照")
    private String deptName;

    @ApiModelProperty("流程路由使用的申请人在当前组织拥有的角色ID集合，逗号分隔，仅发起流程时赋值，不落库")
    @TableField(exist = false)
    private String roleIds;

    @ApiModelProperty("申请摘要")
    private String summary;

    @ApiModelProperty("业务开始时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date startTime;

    @ApiModelProperty("业务结束时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date endTime;

    @ApiModelProperty("固化时长（分钟）")
    private Integer durationMinutes;

    @ApiModelProperty("申请原因")
    private String reason;

    @ApiModelProperty("业务状态：1草稿 2审批中 3已通过 4已拒绝 5已取消")
    private Integer businessStatus;

    @ApiModelProperty("数据来源")
    private Integer source;

    @ApiModelProperty("来源批次ID")
    private Long sourceBatchId;

    @ApiModelProperty("归属考勤组ID")
    private Long groupId;

    @ApiModelProperty("提交流程状态")
    private Integer flowStatus;

    @ApiModelProperty("提交流程实例instId")
    private Long instanceId;

    @ApiModelProperty("取消流程状态")
    private Integer cancelFlowStatus;

    @ApiModelProperty("取消流程实例instId")
    private Long cancelInstanceId;

    @ApiModelProperty("取消原因")
    private String cancelReason;

    @ApiModelProperty("修改流程状态")
    private Integer modifyFlowStatus;

    @ApiModelProperty("最近修改流程实例ID")
    private Long modifyInstanceId;

    @ApiModelProperty("审批中的产假修改表单快照")
    private String modifySnapshot;

    @ApiModelProperty("最近提交时间")
    private Date submitTime;

    @ApiModelProperty("最终审批通过时间，用于附件维护窗口起算")
    private Date approvedTime;
}
