package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 人员确认单状态响应。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@ApiModel("人员确认单状态响应")
public class HrAttConfirmEmployeeRespVo {
    @ApiModelProperty("人员确认单ID")
    private Long id;
    @ApiModelProperty("用户ID")
    private Long userId;
    @ApiModelProperty("员工工号")
    private String employeeNo;
    @ApiModelProperty("员工姓名")
    private String employeeName;
    @ApiModelProperty("部门ID")
    private Long deptId;
    @ApiModelProperty("部门名称")
    private String deptName;
    @ApiModelProperty("发送状态：1未发送 2已发送 3已撤回")
    private Integer sendStatus;
    @ApiModelProperty("确认状态：1未确认 2已确认")
    private Integer confirmStatus;
    @ApiModelProperty("发送次数；0表示未发送底稿")
    private Integer sendTimes;
    @ApiModelProperty("当前发送快照ID")
    private Long currentSnapshotId;
    @ApiModelProperty("本页操作预期发送快照ID；撤回或员工确认时与expectedSendTimes一起原样回传，不得重新查询后替换")
    private Long expectedSnapshotId;
    @ApiModelProperty("本页操作预期发送次数；撤回或员工确认时原样回传")
    private Integer expectedSendTimes;
    @ApiModelProperty("自动撤回处理状态：1无需处理 2处理中 3已完成 4处理失败")
    private Integer autoWithdrawStatus;
    @ApiModelProperty("当前版本确认方式：1员工点击 2系统自动；未确认为空")
    private Integer confirmType;
    @ApiModelProperty("当前版本实际确认时间；未确认为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date confirmTime;
    @ApiModelProperty("当前版本发送时间")
    private Date sendTime;
    @ApiModelProperty("当前版本撤回类型：1管理员手工 2系统自动；未撤回为空")
    private Integer withdrawType;
    @ApiModelProperty("当前版本撤回原因；未撤回为空")
    private String withdrawReason;
    @ApiModelProperty("当前版本撤回时间；未撤回为空")
    private Date withdrawTime;
    @ApiModelProperty("当前版本是否因自动撤回处理中或失败而禁止确认、提醒及重发")
    private Boolean autoWithdrawLocked;
    @ApiModelProperty("是否调取本人签名：0否 1是")
    private Integer signatureFlag;
    @ApiModelProperty("是否自动确认：0否 1是")
    private Integer autoConfirmFlag;
    @ApiModelProperty("自动确认相对发送日的天数")
    private Integer autoConfirmDays;
    @ApiModelProperty("自动确认当天时刻，HH:mm:ss")
    private String autoConfirmTime;
    @ApiModelProperty("当前发送版本的计划自动确认时间")
    private Date planAutoConfirmTime;
    @ApiModelProperty("是否创建日程：0否 1是")
    private Integer scheduleFlag;
    @ApiModelProperty("日程相对发送日的天数")
    private Integer scheduleDays;
    @ApiModelProperty("日程当天时刻，HH:mm:ss")
    private String scheduleTimeOfDay;
    @ApiModelProperty("当前发送版本实际日程时间；未发送时为空")
    private Date scheduleTime;
    @ApiModelProperty("日程提前提醒小时数；未开启日程时为空")
    private Integer scheduleRemindHours;
    @ApiModelProperty("当前发送版本日程提醒时间（日程时间减提前提醒小时数）；未发送或未开启日程时为空")
    private Date scheduleRemindTime;
    @ApiModelProperty("发送失败原因")
    private String sendFailReason;
    @ApiModelProperty("发送重试次数")
    private Integer sendRetryCount;
    @ApiModelProperty("日程联动状态：1无需 2待创建 3已创建 4失败 5已完成")
    private Integer scheduleSyncStatus;
    @ApiModelProperty("日程联动失败原因")
    private String scheduleFailReason;
    @ApiModelProperty("消息联动状态：1无需 2待执行 3成功 4失败")
    private Integer messageSyncStatus;
    @ApiModelProperty("消息联动失败原因")
    private String messageFailReason;
}
