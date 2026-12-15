package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

/**
 * 创建并发送考勤确认单请求。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmCreateSendReqVo {
    @NotBlank(message = "{NotBlank.HrAttConfirmCreateSendReqVo.previewId}")
    @ApiModelProperty(value = "预览会话ID", required = true)
    private String previewId;
    @NotBlank(message = "{NotBlank.HrAttConfirmCreateSendReqVo.dataVersion}")
    @ApiModelProperty(value = "预览数据版本", required = true)
    private String dataVersion;
    @ApiModelProperty("会话当前底稿修订令牌；导入后须传回最新令牌，未导入或已恢复系统底稿时不传")
    private String revisionToken;
    @NotNull(message = "{NotNull.HrAttConfirmCreateSendReqVo.signatureFlag}")
    @ApiModelProperty(value = "是否调取本人签名：0否 1是", required = true)
    private Integer signatureFlag;
    @NotNull(message = "{NotNull.HrAttConfirmCreateSendReqVo.autoConfirmFlag}")
    @ApiModelProperty(value = "是否自动确认：0否 1是", required = true)
    private Integer autoConfirmFlag;
    @ApiModelProperty("自动确认：发送后第N天，开启时必填；可选1～7、10、15、30，发送次日为第1天")
    private Integer autoConfirmDays;
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$", message = "{Pattern.HrAttConfirmCreateSendReqVo.autoConfirmTime}")
    @ApiModelProperty(value = "自动确认当天时刻，格式HH:mm:ss；开启时必填，按Asia/Shanghai解释", example = "18:00:00")
    private String autoConfirmTime;
    @NotNull(message = "{NotNull.HrAttConfirmCreateSendReqVo.scheduleFlag}")
    @ApiModelProperty(value = "是否创建日程：0否 1是", required = true)
    private Integer scheduleFlag;
    @ApiModelProperty("日程：发送后第N天，开启时必填；可选1～7、10、15、30，发送次日为第1天")
    private Integer scheduleDays;
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$", message = "{Pattern.HrAttConfirmCreateSendReqVo.scheduleTimeOfDay}")
    @ApiModelProperty(value = "日程当天时刻，格式HH:mm:ss；开启时必填，按Asia/Shanghai解释", example = "18:00:00")
    private String scheduleTimeOfDay;
    @Min(value = 1, message = "{Min.HrAttConfirmCreateSendReqVo.scheduleRemindHours}")
    @ApiModelProperty(value = "日程提前提醒小时数，前端选择后传入正整数；开启日程时必填", example = "3")
    private Integer scheduleRemindHours;
    @NotNull(message = "{NotNull.HrAttConfirmCreateSendReqVo.scopeChecked}")
    @ApiModelProperty(value = "已核对确认人员范围", required = true)
    private Boolean scopeChecked;
    @NotNull(message = "{NotNull.HrAttConfirmCreateSendReqVo.snapshotChecked}")
    @ApiModelProperty(value = "已核对确认底稿", required = true)
    private Boolean snapshotChecked;
}
