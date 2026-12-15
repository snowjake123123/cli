package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 五类假勤业务表复用的 Java 字段，不对应独立数据库表。
 *
 * <p>表不含 delete_flag，不继承公共基类；审计字段自声明后供五类假勤实体继承。</p>
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
public abstract class HrAttBusinessBaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改人ID", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty("申请单号，按类型独立规则生成，组织内唯一")
    private String billCode;
    @ApiModelProperty("申请人员工档案ID（可能为空）")
    private Long employeeId;
    @ApiModelProperty("申请人工号快照")
    private String employeeNo;
    @ApiModelProperty("申请人姓名快照")
    private String employeeName;
    @ApiModelProperty("申请人组织用户ID")
    private Long applicantUserId;
    @ApiModelProperty("申请人姓名快照")
    private String applicantName;
    @ApiModelProperty("申请部门ID快照（主部门），业务发生时的部门")
    private Long deptId;
    @ApiModelProperty("申请部门名称快照")
    private String deptName;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("业务开始时间；补卡为补卡时间")
    private Date startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("业务结束时间；补卡为空")
    private Date endTime;
    @ApiModelProperty("申请时长（分钟），提交成功后固化不再重算；出差另在明细存半日数；补卡为空")
    private Integer durationMinutes;
    @ApiModelProperty("申请状态：1草稿 2审批中 3已通过 4已拒绝 5已取消；取消审批中不是状态，由 cancel_flow_status 表达")
    private Integer businessStatus;
    @ApiModelProperty("提交审批状态，沿用 PcsFlowStateEnum 系统原编码")
    private Integer flowStatus;
    @ApiModelProperty("提交流程实例ID，关联 pcs_hi_execution.instId")
    private Long instanceId;
    @ApiModelProperty("取消审批状态，沿用 PcsFlowStateEnum 系统原编码；审批中时原申请仍为已通过并继续生效")
    private Integer cancelFlowStatus;
    @ApiModelProperty("取消流程实例ID")
    private Long cancelInstanceId;
    @ApiModelProperty("数据来源：1原生 2钉钉 3久火模板 4管理员，取 HrAttSourceEnum；补卡固定为1原生")
    private Integer source;
    @ApiModelProperty("外部导入批次ID，原生为空；钉钉导入记录固定只读")
    private Long sourceBatchId;
}
