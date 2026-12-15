package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 考勤确认单人员状态。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@TableName("hr_att_confirm_employee")
@ApiModel("考勤人员确认单")
public class HrAttConfirmEmployee implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;
    @ApiModelProperty("确认单ID（hr_att_confirm.id）")
    private Long confirmId;
    @ApiModelProperty("考勤月份冗余，避免按员工月份校验时回连确认单")
    private String statMonth;
    @ApiModelProperty("组织用户ID（业务主体锚点）")
    private Long userId;
    @ApiModelProperty("员工档案ID（可能为空）")
    private Long employeeId;
    @ApiModelProperty("员工工号快照")
    private String employeeNo;
    @ApiModelProperty("员工姓名快照")
    private String employeeName;
    @ApiModelProperty("部门ID快照（主部门），业务发生时的部门")
    private Long deptId;
    @ApiModelProperty("部门名称快照")
    private String deptName;
    @ApiModelProperty("发送状态：1未发送 2已发送 3已撤回")
    private Integer sendStatus;
    @ApiModelProperty("确认状态：1未确认 2已确认；与发送状态正交，撤回不改写已确认值")
    private Integer confirmStatus;
    @ApiModelProperty("当前发送次数，每次发送递增；0 表示尚未发送，底稿为 hr_att_confirm_snapshot 中 send_times=0 的行")
    private Integer sendTimes;
    @ApiModelProperty("当前已发送版本的内容快照ID，未发送为空")
    private Long currentSnapshotId;
    @ApiModelProperty("是否调取用户签名：0否 1是，默认关闭；系统自动确认不得调取或冒用签名")
    private Integer signatureFlag;
    @ApiModelProperty("是否开启系统自动确认：0否 1是，默认关闭")
    private Integer autoConfirmFlag;
    @ApiModelProperty("自动确认相对发送日的天数；发送次日为第1天")
    private Integer autoConfirmDays;
    @ApiModelProperty("自动确认当天时刻，HH:mm:ss，Asia/Shanghai")
    private String autoConfirmTime;
    @ApiModelProperty("计划自动确认时间，开启且发送成功时计算")
    private Date planAutoConfirmTime;
    @ApiModelProperty("是否为员工创建久火日程：0否 1是，默认关闭")
    private Integer scheduleFlag;
    @ApiModelProperty("本次发送计算的日程时间，不得晚于计划自动确认时间")
    private Date scheduleTime;
    @ApiModelProperty("日程相对发送日的天数；发送次日为第1天")
    private Integer scheduleDays;
    @ApiModelProperty("日程当天时刻，HH:mm:ss，Asia/Shanghai")
    private String scheduleTimeOfDay;
    @ApiModelProperty("日程提前提醒小时数，开启日程时为正整数")
    private Integer scheduleRemindHours;
    @ApiModelProperty("久火日程ID，仅发送时开启创建日程且发送成功的人员才有值")
    private Long scheduleId;
    @ApiModelProperty("日程联动：1无需 2待创建 3已创建 4失败 5已完成")
    private Integer scheduleSyncStatus;
    @ApiModelProperty("日程联动失败原因")
    private String scheduleFailReason;
    @ApiModelProperty("消息联动：1无需 2待执行 3成功 4失败")
    private Integer messageSyncStatus;
    @ApiModelProperty("消息联动失败原因")
    private String messageFailReason;
    @ApiModelProperty("当前通知批次ID，渠道状态只允许回写本批次")
    private Long messageBatchId;
    @ApiModelProperty("日程当前动作失败次数，20次后转人工")
    private Integer scheduleRetryCount;
    @ApiModelProperty("日程下次重试时间")
    private Date scheduleNextRetryTime;
    @ApiModelProperty("发送人ID")
    private Long sendBy;
    @ApiModelProperty("最近一次发送时间")
    private Date sendTime;
    @ApiModelProperty("当前发送尝试失败原因")
    private String sendFailReason;
    @ApiModelProperty("当前人员累计发送重试次数")
    private Integer sendRetryCount;
    @ApiModelProperty("确认方式：1员工点击确认 2系统自动确认")
    private Integer confirmType;
    @ApiModelProperty("确认时间")
    private Date confirmTime;
    @ApiModelProperty("撤回类型：1管理员手工撤回 2系统自动撤回")
    private Integer withdrawType;
    @ApiModelProperty("撤回原因，管理员手工撤回必填 1～200 字；系统自动撤回固定表达“正式考勤数据发生变化”")
    private String withdrawReason;
    @ApiModelProperty("撤回人ID，系统自动撤回为空")
    private Long withdrawBy;
    @ApiModelProperty("撤回时间")
    private Date withdrawTime;
    @ApiModelProperty("自动撤回处理状态：1无需处理 2处理中 3已完成 4处理失败；APP 仅作为禁用确认的安全态，不是发送状态枚举")
    private Integer autoWithdrawStatus;
    @ApiModelProperty("创建人ID")
    private Long createBy;
    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("修改人ID")
    private Long updateBy;
    @ApiModelProperty("修改时间")
    private Date updateTime;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
